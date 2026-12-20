package dev.picbranch.ui;

import dev.picbranch.Diagnostics;

import static dev.picbranch.AppLanguage.text;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.AudioAttributes;
import android.media.MediaDataSource;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.widget.ScrollView;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.picbranch.App;
import dev.picbranch.Appearance;
import dev.picbranch.BranchActivity;
import dev.picbranch.ChromeIconButton;
import dev.picbranch.CompactShadow;
import dev.picbranch.DialogChoice;
import dev.picbranch.R;
import dev.picbranch.SelectionPlayback;
import dev.picbranch.UiSpacing;
import dev.picbranch.core.Entry;
import java.io.IOException;
import dev.picbranch.AppLanguage;
import java.text.NumberFormat;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Plays one authorized video without routing it through the image decoder. */
public final class VideoActivity extends BranchActivity {
    private static final ExecutorService IO=Executors.newFixedThreadPool(2);
    private static final float[] RATES={.5f,.75f,1f,1.25f,1.5f,2f};
    private static final int NORMAL_RATE=2;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Runnable tick=this::refreshProgress;
    private final VideoPosition position=new VideoPosition();
    private enum PlayAction{
        PLAY(R.string.pb_reader_video_play,R.drawable.ic_reader_play),
        PAUSE(R.string.pb_reader_video_pause,R.drawable.ic_reader_pause),
        REPLAY(R.string.pb_reader_video_replay,R.drawable.ic_reader_replay);
        final int label,icon;
        PlayAction(int label,int icon){this.label=label;this.icon=icon;}
    }
    private static final PlayAction[] PLAY_ACTIONS=PlayAction.values();
    private String source,id;
    private List<SelectionPlayback.Track> queuedVideos=List.of();
    private int queueIndex;
    private TextView title;
    private ChromeIconButton queueNext;
    private VideoSurface surface;
    private ScrollView feedback;
    private TextView status,time;
    private Button play,speed,retry;
    private PlayAction playAction;
    private boolean compactPlay,compactSpeed;
    private PlaybackSeekBar seek;
    private UiSpacing uiSpacing;
    private AlertDialog speedDialog;
    private OpenVideo video;
    // A SurfaceView permits only one producer. Do not attach a new player until
    // the previous native release has returned. Never block the UI thread.
    private CompletableFuture<Void> released=CompletableFuture.completedFuture(null);
    private Future<?> opening;
    private boolean visible,prepared,wantsPlay=true,started;
    private int generation,rate=NORMAL_RATE,appliedRate=NORMAL_RATE;

    public static Intent openIntent(Context context,String source,Entry entry){
        return new Intent(context,VideoActivity.class).putExtra("source",source)
                .putExtra("videoId",entry.id).putExtra("name",entry.name);
    }

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        Diagnostics.log(Diagnostics.Event.VIDEO);
        uiSpacing=UiSpacing.get(this);
        source=getIntent().getStringExtra("source");
        id=getIntent().getStringExtra("videoId");
        if(SelectionPlayback.requested(getIntent())){
            queuedVideos=SelectionPlayback.opened(getIntent(),state);
            queueIndex=state==null?SelectionPlayback.start(getIntent()):state.getInt("queueIndex");
            String expected=state==null?null:state.getString("queueItem");
            // An earlier item may have been removed. Never resume its timestamp on a different video.
            if(expected!=null){
                queueIndex=-1;
                for(int i=0;i<queuedVideos.size();i++){
                    if(expected.equals(queuedVideos.get(i).packedId())){queueIndex=i;break;}
                }
            }
            if(queueIndex<0 || queueIndex>=queuedVideos.size()
                    || queuedVideos.stream().anyMatch(track->!track.entry().isVideo())){
                android.widget.Toast.makeText(this,text(R.string.pb_selection_queue_empty),android.widget.Toast.LENGTH_SHORT).show();
                id=null;
                finish();
                return;
            }
            setQueuedIdentity();
        }
        if(source==null || id==null){finish();return;}
        if(state!=null){
            position.restore(state.getInt("position"));
            wantsPlay=state.getBoolean("playing");
            rate=Math.max(0,Math.min(RATES.length-1,state.getInt("rate",NORMAL_RATE)));
        }
        Appearance.systemBars(this,false);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ink(R.color.pb_background));
        root.setOnApplyWindowInsetsListener((v,in)->{
            v.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),
                    in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());
            return in.consumeSystemWindowInsets();
        });
        LinearLayout header=row();
        header.addView(new ChromeIconButton(this,R.drawable.ic_explorer_back,text(R.string.pb_action_back),this::finish),dp(48),dp(48));
        title=label(18,R.color.pb_text);
        // Defer filenames until the current source has granted access to the descriptor.
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        if(!queuedVideos.isEmpty()){
            queueNext=new ChromeIconButton(this,android.R.drawable.ic_media_next,text(R.string.pb_selection_queue_next_video),this::advanceQueue);
            queueNext.setVisibility(hasNext()?View.VISIBLE:View.GONE);
            header.addView(queueNext,dp(48),dp(48));
        }
        root.addView(header,-1,-2);

        FrameLayout stage=new FrameLayout(this);
        stage.setBackgroundColor(0xff000000);
        surface=new VideoSurface(this);
        stage.addView(surface,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
        surface.getHolder().addCallback(new SurfaceHolder.Callback(){
            @Override public void surfaceCreated(SurfaceHolder holder){
                if(video!=null)video.player.setDisplay(holder);
            }
            @Override public void surfaceChanged(SurfaceHolder holder,int format,int width,int height){}
            @Override public void surfaceDestroyed(SurfaceHolder holder){
                if(video!=null)video.player.setDisplay(null);
            }
        });
        addBarShadow(stage,Gravity.TOP,false);
        addBarShadow(stage,Gravity.BOTTOM,true);
        addFeedback(stage);
        root.addView(stage,new LinearLayout.LayoutParams(-1,0,1));

        seek=new PlaybackSeekBar(this);
        seek.setContentDescription(text(R.string.pb_reader_video_progress));
        seek.setMinimumHeight(dp(48));
        seek.setVisibility(View.GONE);
        seek.bind(()->{},this::showTime,value->{
            if(prepared && video!=null)seekTo(value);
        },this::refreshProgress);
        root.addView(seek,-1,-2);
        LinearLayout controls=new VideoControls();
        play=button("",this::togglePlayback);
        play.setMinimumWidth(dp(48));
        setPlayAction(PlayAction.PLAY);
        play.setVisibility(View.GONE);
        controls.addView(play,-2,-2);
        time=label(13,R.color.pb_secondary);
        time.setGravity(Gravity.CENTER);
        controls.addView(time,new LinearLayout.LayoutParams(0,-2,1));
        speed=button("",this::chooseSpeed);
        updateSpeedLabel();
        controls.addView(speed,-2,-2);
        root.addView(controls,-1,-2);
        setContentView(root);
        showTime(position.resume());
    }

    private void addBarShadow(FrameLayout stage,int gravity,boolean above){
        View shadow=new View(this);
        shadow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        shadow.setBackground(CompactShadow.edge(above));
        stage.addView(shadow,new FrameLayout.LayoutParams(-1,dp(CompactShadow.EDGE_DP),gravity));
    }

    private void addFeedback(FrameLayout stage){
        feedback=new ScrollView(this);
        feedback.setFillViewport(true);
        feedback.setVerticalScrollBarEnabled(false);
        feedback.setOverScrollMode(View.OVER_SCROLL_NEVER);

        var screen=getResources().getConfiguration();
        boolean inline=screen.screenHeightDp<370 && screen.screenWidthDp>=320;
        LinearLayout message=new LinearLayout(this);
        message.setOrientation(inline?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        message.setGravity(Gravity.CENTER);
        message.setPaddingRelative(space(16),space(4),space(16),space(4));
        status=label(16,R.color.pb_text);
        status.setTextColor(0xfff6f7f1);
        status.setGravity(Gravity.CENTER);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        message.addView(status,new LinearLayout.LayoutParams(inline?0:-1,-2,inline?1:0));

        retry=button(text(R.string.pb_action_retry),this::load);
        retry.setMinWidth(dp(48));
        retry.setTextColor(ink(R.color.pb_on_accent));
        GradientDrawable fill=new GradientDrawable();
        fill.setCornerRadius(dp(10));
        fill.setColor(ink(R.color.pb_accent));
        retry.setBackground(new RippleDrawable(ColorStateList.valueOf(ink(R.color.pb_ripple)),fill,null));
        LinearLayout.LayoutParams action=new LinearLayout.LayoutParams(-2,-2);
        if(inline)action.setMarginStart(space(10));
        else action.topMargin=space(8);
        message.addView(retry,action);
        retry.setVisibility(View.GONE);

        feedback.addView(message,-1,-2);
        stage.addView(feedback,-1,-1);
    }

    @Override protected void onStart(){
        super.onStart();
        visible=true;
        if(id!=null)load();
    }

    @Override protected void onStop(){
        visible=false;
        if(title!=null)title.setText("");
        samplePosition();
        if(started && video!=null)try {video.player.pause();}catch(IllegalStateException ignored){}
        if(speedDialog!=null){speedDialog.dismiss();speedDialog=null;}
        discard();
        super.onStop();
    }

    @Override protected void onSaveInstanceState(Bundle state){
        samplePosition();
        state.putInt("position",position.resume());
        state.putInt("rate",rate);
        state.putBoolean("playing",wantsPlay);
        state.putInt("queueIndex",queueIndex);
        if(queueIndex>=0 && queueIndex<queuedVideos.size()){
            String item=queuedVideos.get(queueIndex).packedId();
            if(item.length()<=24000)state.putString("queueItem",item);
        }
        SelectionPlayback.save(getIntent(),state);
        super.onSaveInstanceState(state);
    }

    private boolean hasNext(){return queueIndex+1<queuedVideos.size();}

    private void setQueuedIdentity(){
        SelectionPlayback.Track track=queuedVideos.get(queueIndex);
        source=track.source();
        id=track.entry().id;
    }

    private void advanceQueue(){
        if(!visible || !hasNext())return;
        discard();
        position.restore(0);
        wantsPlay=true;
        queueIndex++;
        setQueuedIdentity();
        title.setText("");
        queueNext.setVisibility(hasNext()?View.VISIBLE:View.GONE);
        showTime(0);
        loadCurrent();
    }

    private void load(){
        discard();
        loadCurrent();
    }

    private void loadCurrent(){
        int version=generation;
        String wantedSource=source;
        String wantedId=id;
        status.setText(text(R.string.pb_reader_video_loading));
        feedback.setVisibility(View.VISIBLE);
        feedback.scrollTo(0,0);
        retry.setVisibility(View.GONE);
        play.setEnabled(false);
        play.setVisibility(View.GONE);
        seek.setVisibility(View.GONE);
        seek.setEnabled(false);
        opening=released.thenRunAsync(()->{
            MediaPlayer player=null;
            MediaDataSource network=null;
            try {
                player=new MediaPlayer();
                var sources=App.get(this).sources();
                player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build());
                if(wantedSource.startsWith("smb.")){
                    network=sources.openSmbVideo(wantedSource,wantedId);
                    player.setDataSource(network);
                }else player.setDataSource(getApplicationContext(),sources.videoUri(wantedSource,wantedId));
                OpenVideo next=new OpenVideo(player,network);
                main.post(()->accept(version,next));
            } catch(IOException | RuntimeException error){
                if(player!=null)new OpenVideo(player,network).close();
                main.post(()->{
                    if(visible && version==generation){
                        Diagnostics.log(Diagnostics.Event.VIDEO_OPEN_FAILED,error);
                        showError();
                    }
                });
            }
        },IO);
    }

    private void accept(int version,OpenVideo next){
        if(!visible || version!=generation){
            IO.execute(next::close);
            return;
        }
        video=next;
        title.setText(queuedVideos.isEmpty()?getIntent().getStringExtra("name"):queuedVideos.get(queueIndex).entry().name);
        appliedRate=NORMAL_RATE;
        MediaPlayer player=next.player;
        if(surface.getHolder().getSurface().isValid())player.setDisplay(surface.getHolder());
        player.setScreenOnWhilePlaying(true);
        player.setOnPreparedListener(current->{
            if(video!=next)return;
            prepared=true;
            feedback.setVisibility(View.GONE);
            seek.setMax(Math.max(0,current.getDuration()));
            seek.setEnabled(seek.getMax()>0);
            seek.setVisibility(seek.getMax()>0?View.VISIBLE:View.GONE);
            play.setEnabled(true);
            play.setVisibility(View.VISIBLE);
            int resume=position.resume();
            if(resume>0 && seek.getMax()>0){
                seekTo(Math.min(resume,seek.getMax()));
                refreshProgress();
            }else{
                position.restore(0);
                if(wantsPlay)startPlayback();else refreshProgress();
            }
        });
        player.setOnSeekCompleteListener(current->{
            if(video!=next || !position.seeking())return;
            try {
                int pending=position.completeSeek(current::getCurrentPosition);
                if(pending!=VideoPosition.NO_SEEK){sendSeek(pending);return;}
                if(wantsPlay && !started)startPlayback();else refreshProgress();
            }catch(IllegalStateException stopped){showError();}
        });
        player.setOnVideoSizeChangedListener((current,width,height)->{
            if(video==next)surface.aspect(width,height);
        });
        player.setOnCompletionListener(current->{
            if(video!=next)return;
            started=false;
            // An end event for the old position must not erase a newer user seek.
            if(position.complete()){
                if(wantsPlay && visible && hasNext()){
                    advanceQueue();
                    return;
                }
                wantsPlay=false;
            }
            refreshProgress();
        });
        player.setOnErrorListener((current,what,extra)->{
            if(video==next)showError();
            return true;
        });
        try{player.prepareAsync();}
        catch(RuntimeException error){showError();}
    }

    private void seekTo(int value){
        int pending=position.requestSeek(value);
        seek.setProgress(value);
        showTime(value);
        if(pending!=VideoPosition.NO_SEEK)sendSeek(pending);
    }

    private void sendSeek(int target){
        try{video.player.seekTo(target,MediaPlayer.SEEK_CLOSEST);}
        catch(RuntimeException stopped){showError();}
    }

    private void togglePlayback(){
        if(!prepared || video==null)return;
        try {
            if(wantsPlay){
                wantsPlay=false;
                if(started){video.player.pause();started=false;}
                refreshProgress();
            }else{
                wantsPlay=true;
                if(position.ended())seekTo(0);
                if(position.seeking())refreshProgress();else if(video!=null)startPlayback();
            }
        }catch(IllegalStateException stopped){showError();}
    }

    private void startPlayback(){
        try {
            video.player.start();
            started=true;
            applySpeed();
            refreshProgress();
        }catch(RuntimeException failed){showError();}
    }

    private void chooseSpeed(){
        if(speedDialog!=null && speedDialog.isShowing())return;
        String[] labels=new String[RATES.length];
        for(int i=0;i<labels.length;i++)labels[i]=rateLabel(i);
        speedDialog=DialogChoice.create(this,text(R.string.pb_reader_video_speed_title),labels,rate,NORMAL_RATE,this::changeSpeed,null);
        DialogChoice.show(this,speedDialog);
    }

    private void changeSpeed(int item){
        rate=item;
        updateSpeedLabel();
        if(started && video!=null)applySpeed();
    }

    private void applySpeed(){
        try{
            video.player.setPlaybackParams(new PlaybackParams().allowDefaults().setSpeed(RATES[rate]));
            appliedRate=rate;
        }
        catch(RuntimeException unsupported){
            rate=appliedRate;
            updateSpeedLabel();
            android.widget.Toast.makeText(this,text(R.string.pb_reader_video_speed_error),android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private static String rateLabel(int index){
        NumberFormat format=NumberFormat.getNumberInstance(AppLanguage.locale());
        format.setMaximumFractionDigits(2);
        return format.format(RATES[index])+"×";
    }
    private void updateSpeedLabel(){
        String multiplier=rateLabel(rate),name=text(R.string.pb_reader_video_speed,multiplier);
        speed.setText(compactSpeed?multiplier:name);
        speed.setContentDescription(name);
        speed.setTooltipText(compactSpeed?name:null);
    }

    private void refreshProgress(){
        main.removeCallbacks(tick);
        if(!visible || !prepared || video==null)return;
        MediaPlayer player=video.player;
        try {
            if(position.canSample())position.observe(player.getCurrentPosition());
            setPlayAction(wantsPlay?PlayAction.PAUSE:position.ended()?PlayAction.REPLAY:PlayAction.PLAY);
            if(!seek.dragging()){
                int value=position.display(seek.getMax());
                seek.setProgress(value);
                showTime(value);
            }
            if(started && wantsPlay)main.postDelayed(tick,250);
        }catch(IllegalStateException stopped){showError();}
    }

    private void samplePosition(){
        if(!prepared || video==null || !position.canSample())return;
        try{position.observe(video.player.getCurrentPosition());}catch(IllegalStateException ignored){}
    }

    private void setPlayAction(PlayAction action){
        if(playAction==action)return;
        playAction=action;
        Drawable drawable=getDrawable(action.icon).mutate();
        drawable.setTintList(play.getTextColors());
        play.setCompoundDrawablePadding(UiSpacing.pxFor(this,4));
        play.setCompoundDrawablesRelativeWithIntrinsicBounds(drawable,null,null,null);
        play.setContentDescription(text(action.label));
        applyPlayLabel();
    }

    private void applyPlayLabel(){
        // Center a standalone icon within the same 48dp tap target used by the other controls.
        Drawable glyph=play.getCompoundDrawablesRelative()[0];
        int padding=compactPlay?Math.max(0,(dp(48)-glyph.getIntrinsicWidth())/2):dp(8);
        play.setPaddingRelative(padding,play.getPaddingTop(),padding,play.getPaddingBottom());
        play.setText(compactPlay?"":text(playAction.label));
        play.setTooltipText(compactPlay?text(playAction.label):null);
    }

    private final class VideoControls extends LinearLayout{
        VideoControls(){
            super(VideoActivity.this);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            if(play.getVisibility()==View.VISIBLE && MeasureSpec.getMode(widthSpec)!=MeasureSpec.UNSPECIFIED){
                int maxLabel=0;
                for(PlayAction action:PLAY_ACTIONS)
                    maxLabel=Math.max(maxLabel,(int)Math.ceil(play.getPaint().measureText(text(action.label))));
                int textAction=maxLabel+dp(16)+play.getCompoundDrawablePadding()
                        +play.getCompoundDrawablesRelative()[0].getIntrinsicWidth();
                int timeWidth=(int)Math.ceil(time.getPaint().measureText(time.getText().toString()))+dp(12);
                int speedWidth=(int)Math.ceil(speed.getPaint().measureText(text(R.string.pb_reader_video_speed,rateLabel(rate))))
                        +speed.getPaddingStart()+speed.getPaddingEnd();
                int available=MeasureSpec.getSize(widthSpec);
                boolean playOnly=available<textAction+timeWidth+speedWidth;
                if(compactPlay!=playOnly){
                    compactPlay=playOnly;
                    applyPlayLabel();
                }
                boolean speedOnly=available<dp(48)+timeWidth+speedWidth;
                if(compactSpeed!=speedOnly){
                    compactSpeed=speedOnly;
                    updateSpeedLabel();
                }
            }
            super.onMeasure(widthSpec,heightSpec);
        }
    }

    private void discard(){
        generation++;
        main.removeCallbacks(tick);
        if(opening!=null){opening.cancel(false);opening=null;}
        prepared=false;
        if(seek!=null)seek.interruptDrag();
        started=false;
        position.disconnect();
        OpenVideo prior=video;
        video=null;
        if(prior!=null){
            prior.player.setOnPreparedListener(null);
            prior.player.setOnVideoSizeChangedListener(null);
            prior.player.setOnSeekCompleteListener(null);
            prior.player.setOnCompletionListener(null);
            prior.player.setOnErrorListener(null);
            released=CompletableFuture.runAsync(prior::close,IO).exceptionally(failure->{
                Diagnostics.log(Diagnostics.Event.PLAYBACK_FAILED,failure);
                return null;
            });
        }
    }

    private void showError(){
        Diagnostics.log(Diagnostics.Event.PLAYBACK_FAILED);
        discard();
        status.setText(text(R.string.pb_reader_video_failed));
        feedback.setVisibility(View.VISIBLE);
        play.setEnabled(false);
        play.setVisibility(View.GONE);
        seek.setEnabled(false);
        seek.setVisibility(View.GONE);
        seek.setProgress(position.resume());
        showTime(position.resume());
        retry.setVisibility(View.VISIBLE);
    }

    private void showTime(int millis){
        time.setVisibility(prepared || millis>0?View.VISIBLE:View.INVISIBLE);
        String elapsed=clock(millis);
        if(prepared && seek.getMax()>0)elapsed=text(R.string.pb_reader_video_time_pair,elapsed,clock(seek.getMax()));
        else if(!prepared && millis>0)elapsed=text(R.string.pb_reader_video_last_time,elapsed);
        time.setText(elapsed);
    }
    private static String clock(int millis){
        int seconds=Math.max(0,millis)/1000;
        return seconds>=3600?String.format(AppLanguage.locale(),"%d:%02d:%02d",seconds/3600,seconds/60%60,seconds%60)
                :String.format(AppLanguage.locale(),"%02d:%02d",seconds/60,seconds%60);
    }

    private Button button(String title,Runnable click){
        Button view=new Button(this,null,android.R.attr.borderlessButtonStyle);
        view.setAllCaps(false);
        view.setText(title);
        view.setMinHeight(dp(48));
        view.setOnClickListener(v->click.run());
        return view;
    }
    private TextView label(int sp,int color){
        TextView view=new TextView(this);
        view.setTextSize(sp);
        view.setTextColor(ink(color));
        return view;
    }
    private LinearLayout row(){
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPaddingRelative(space(4),0,space(4),0);
        return row;
    }
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
    private int space(int value){return uiSpacing.px(this,value);}

    private record OpenVideo(MediaPlayer player,MediaDataSource network){
        void close(){
            try{player.release();}
            finally{if(network!=null)try{network.close();}catch(IOException | RuntimeException ignored){}}
        }
    }

    private static final class VideoSurface extends SurfaceView {
        private int width,height;
        VideoSurface(Context context){super(context);}
        void aspect(int nextWidth,int nextHeight){
            if(nextWidth==width && nextHeight==height)return;
            width=nextWidth;
            height=nextHeight;
            requestLayout();
        }
        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int availableWidth=MeasureSpec.getSize(widthSpec),availableHeight=MeasureSpec.getSize(heightSpec);
            if(width<=0 || height<=0){setMeasuredDimension(availableWidth,availableHeight);return;}
            float scale=Math.min((float)availableWidth/width,(float)availableHeight/height);
            setMeasuredDimension(Math.round(width*scale),Math.round(height*scale));
        }
    }
}
