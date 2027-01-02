package dev.picbranch.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.*;
import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestManager;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import dev.picbranch.App;
import dev.picbranch.Prefs;
import dev.picbranch.Catalog;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.R;
import dev.picbranch.SelectionPlayback;
import java.util.List;
import java.util.concurrent.*;

/** A temporary, read-only view over a fixed order. No history or playback session. */
public final class SelectionPreview {
    private final Activity host;
    private final Dialog dialog;
    private final List<Entry> photos;
    private final String scope;
    private final RequestManager images;
    private final ZoomImage image;
    private final TextView info,status;
    private final Button previous,next;
    private final ExecutorService access=Executors.newSingleThreadExecutor();
    private Future<?> pending;
    private int position,revision;

    public static Dialog open(Activity host,String scope,List<Entry> photos){
        return new SelectionPreview(host,scope,List.copyOf(photos)).dialog;
    }

    private SelectionPreview(Activity host,String scope,List<Entry> photos){
        this.host=host;this.scope=scope;this.photos=photos;
        dialog=new Dialog(host,android.R.style.Theme_Material_NoActionBar);
        Window window=dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        if((host.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0)
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        images=Glide.with(host);
        LinearLayout body=new LinearLayout(dialog.getContext());
        body.setOrientation(LinearLayout.VERTICAL);
        body.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        info=new TextView(body.getContext());
        info.setGravity(Gravity.CENTER);info.setTextColor(Color.WHITE);
        info.setTextSize(15);info.setMaxLines(3);info.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        int pad=Math.round(12*host.getResources().getDisplayMetrics().density);
        info.setPadding(pad,pad,pad,pad);body.addView(info,-1,-2);
        FrameLayout viewport=new FrameLayout(body.getContext());
        body.addView(viewport,new LinearLayout.LayoutParams(-1,0,1));
        image=new ZoomImage(host);
        image.onPageSwipe(direction->show(position+direction));
        image.onAccessibleClick(()->image.zoomAt(.5f,.5f),host.getString(R.string.pb_settings_tap_zoom));
        viewport.addView(image,-1,-1);
        status=new TextView(body.getContext());status.setTextColor(Color.WHITE);
        status.setBackgroundColor(0xc0000000);status.setPadding(pad,pad,pad,pad);
        status.setOnClickListener(v->show(position));
        viewport.addView(status,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
        LinearLayout controls=new LinearLayout(body.getContext());
        controls.setGravity(Gravity.CENTER);body.addView(controls,-1,-2);
        previous=button(controls,R.string.pb_settings_previous_image,()->show(position-1));
        button(controls,R.string.pb_action_back,dialog::dismiss);
        next=button(controls,R.string.pb_settings_next_image,()->show(position+1));
        dialog.setContentView(body);
        dialog.setOnKeyListener((d,key,event)->{
            if(event.getAction()!=KeyEvent.ACTION_UP)return false;
            if(key==KeyEvent.KEYCODE_PAGE_UP)show(position-1);
            else if(key==KeyEvent.KEYCODE_PAGE_DOWN)show(position+1);
            else return false;
            return true;
        });
        dialog.setOnDismissListener(d->{revision++;access.shutdownNow();images.clear(image);});
        dialog.show();
        window.setLayout(-1,-1);
        image.post(()->show(0));
    }

    private static Button button(LinearLayout parent,int label,Runnable onClick){
        Button b=new Button(parent.getContext());
        b.setAllCaps(false);b.setText(label);b.setTextSize(14);b.setOnClickListener(v->onClick.run());
        parent.addView(b,new LinearLayout.LayoutParams(0,-2,1));
        return b;
    }
    private void show(int i){
        if(!dialog.isShowing() || i<0 || i>=photos.size())return;
        int token=++revision;
        position=i;
        previous.setEnabled(i>0);next.setEnabled(i+1<photos.size());
        if(pending!=null)pending.cancel(true);
        image.resetTouchRecognition();
        images.clear(image);
        image.setImageDrawable(null);image.restore(null);
        Entry entry=photos.get(i);
        String path=entry.relativeFolder==null||entry.relativeFolder.isEmpty()?entry.parentName:entry.relativeFolder;
        info.setText(host.getString(R.string.pb_reader_page_counter,i+1,photos.size())+"  ·  "+entry.name
                +(path==null||path.isEmpty()?"":"\n"+path));
        image.setContentDescription(entry.name+" · "+host.getString(R.string.pb_settings_tap_zoom));
        status.setText(R.string.pb_reader_photo_loading);status.setEnabled(false);status.setVisibility(View.VISIBLE);
        HomePhotoId id=Catalog.homeFeed(scope)?HomePhotoId.unpack(entry.id):new HomePhotoId(scope,entry.id);
        if(id==null || Catalog.homeFeed(id.source())){failed();return;}
        var photo=new SelectionPlayback.Track(id.source(),entry.withIdentity(id.id()));
        App app=App.get(host);
        pending=access.submit(()->{
            var available=SelectionPlayback.readable(app,List.of(photo));
            host.runOnUiThread(()->{
                if(!dialog.isShowing() || host.isDestroyed() || token!=revision)return;
                if(available.isEmpty() || !photo.samePhoto(available.get(0))){failed();return;}
                Prefs prefs=new Prefs(host);
                image.render("contain",prefs.rotation(photo.source(),id.id()),prefs.colorFilter(),null);
                var state=app.catalog().state(photo.source());
                var request=new PhotoRequests.Photo(photo.source(),available.get(0).entry(),
                        state==null?app.catalog().nextCoverGeneration():state.generation);
                PhotoRequests.full(images,request,image,image.getWidth(),image.getHeight(),new RequestListener<Drawable>(){
                    @Override public boolean onLoadFailed(GlideException err,Object model,Target<Drawable> target,boolean first){
                        if(token==revision)failed();
                        return false;
                    }
                    @Override public boolean onResourceReady(Drawable d,Object model,Target<Drawable> target,DataSource src,boolean first){
                        if(token==revision)status.setVisibility(View.GONE);
                        return false;
                    }
                });
            });
        });
    }
    private void failed(){
        status.setEnabled(true);status.setText(R.string.pb_reader_retry_photo);status.setVisibility(View.VISIBLE);
    }
}
