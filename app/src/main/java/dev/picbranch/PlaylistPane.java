package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.PlaylistStore.Summary;
import dev.picbranch.SelectionPlayback.Track;
import dev.picbranch.ui.AlbumCover;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** A persistent library page. Only the visible detail resolves media access. */
final class PlaylistPane extends LinearLayout {
    private final MainActivity host;
    private final Runnable navigationChanged;
    private final PlaylistStore store;
    private final List<Track> tracks=new ArrayList<>();
    private final List<Summary> lists=new ArrayList<>();
    private Set<String> readable=Set.of();
    private long current;
    private volatile int generation;
    private Summary selected;
    private RecyclerView library;
    private PlaylistRows rows;
    private LinearLayout heading,controls;
    private TextView title,empty;
    private ProgressBar loading;

    PlaylistPane(MainActivity host,long current,Runnable navigationChanged){
        super(host);
        this.host=host;
        this.current=current;
        this.navigationChanged=navigationChanged;
        store=PlaylistStore.get(host);
        setOrientation(VERTICAL);
    }

    long current(){return current;}

    private void setup(){
        if(library!=null)return;
        loading=new ProgressBar(host);
        LayoutParams spinner=new LayoutParams(dp(42),dp(42));
        spinner.gravity=Gravity.CENTER_HORIZONTAL;
        spinner.topMargin=dp(24);
        addView(loading,spinner);
        heading=line();
        heading.addView(action(R.drawable.ic_explorer_back,R.string.pb_action_back,this::back),dp(48),dp(48));
        title=label(19,true);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        heading.addView(title,new LayoutParams(0,-2,1));
        heading.addView(action(R.drawable.ic_visual_rename,R.string.pb_playlist_rename,this::rename),dp(48),dp(48));
        heading.addView(action(R.drawable.ic_visual_delete,R.string.pb_playlist_delete,this::delete),dp(48),dp(48));
        addView(heading,-1,-2);
        controls=line();
        addView(controls,-1,-2);
        empty=label(15,false);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(20),dp(20),dp(20),dp(20));
        empty.setTextColor(host.ink(R.color.pb_secondary));
        addView(empty,new LayoutParams(-1,0,1));
        library=new MediaRecyclerView(host,null);
        library.setLayoutManager(new LinearLayoutManager(host));
        library.setAdapter(new LibraryRows());
        addView(library,new LayoutParams(-1,0,1));
        rows=new PlaylistRows(host,item->play(item.entry().isVideo(),item),this::remove,this::move);
        rows.setId(R.id.pb_playlist_rows);
        addView(rows,new LayoutParams(-1,0,1));
        heading.setVisibility(GONE);
        controls.setVisibility(GONE);
        empty.setVisibility(GONE);
        library.setVisibility(GONE);
        rows.setVisibility(GONE);
    }

    private record Page(List<Summary> lists,Summary selected,List<Track> tracks,Set<String> readable) {}

    private Page read(long id,int request){
        if(request!=generation)return null;
        List<Summary> summaries=store.lists();
        Summary found=null;
        for(Summary summary:summaries)if(summary.id()==id){found=summary;break;}
        if(found==null)return new Page(summaries,null,List.of(),Set.of());
        List<Track> all=new ArrayList<>(store.tracks(id));
        Map<String,Track> accessible=new HashMap<>();
        for(Track item:SelectionPlayback.readable(host.getApplicationContext(),all,()->request!=generation))
            accessible.put(item.packedId(),item);
        all.replaceAll(item->accessible.getOrDefault(item.packedId(),item));
        return new Page(summaries,found,all,Set.copyOf(accessible.keySet()));
    }

    void reload(){
        if(!host.playlistsActive())return;
        setup();
        // Never leave a stale adapter interactive while a replacement snapshot is in flight.
        if(selected!=null)suspend();
        if(!library.isShown() && !rows.isShown() && !empty.isShown())loading.setVisibility(VISIBLE);
        int request=++generation;
        long id=current;
        PlaylistActions.read(host,()->read(id,request),page->{
            if(request!=generation || !host.playlistsActive())return;
            boolean entering=page.selected()!=null && selected==null;
            selected=page.selected();
            current=selected==null?0:selected.id();
            navigationChanged.run();
            lists.clear();
            lists.addAll(page.lists());
            library.getAdapter().notifyDataSetChanged();
            tracks.clear();
            tracks.addAll(page.tracks());
            readable=page.readable();
            rows.submit(tracks,readable);
            render();
            if(entering)reveal(rows);
        },failure->{
            if(request!=generation || !host.playlistsActive())return;
            suspend();
            loading.setVisibility(GONE);
            empty.setVisibility(VISIBLE);
            empty.setText(text(R.string.pb_playlist_failed)+"  ·  "+text(R.string.pb_action_retry));
            empty.setOnClickListener(v->reload());
        });
    }

    void suspend(){
        generation++;
        if(rows==null)return;
        for(int i=0;i<library.getChildCount();i++)
            ((LibraryRow)library.getChildViewHolder(library.getChildAt(i))).resetIcon();
        rows.submit(List.of(),Set.of());
        tracks.clear();
        readable=Set.of();
        controls.removeAllViews();
        selected=null;
        listVisible(rows,false);
        heading.setVisibility(GONE);
        listVisible(library,false);
        empty.setVisibility(GONE);
    }

    private void reveal(View view){
        stopReveal(view);
        if(!view.isShown() || !android.animation.ValueAnimator.areAnimatorsEnabled())return;
        view.setAlpha(.65f);
        view.setTranslationY(dp(8));
        view.animate().translationY(0).alpha(1).setDuration(175).start();
    }

    private void listVisible(View view,boolean visible){
        if(!visible)stopReveal(view);
        view.setVisibility(visible?VISIBLE:GONE);
    }

    private void stopReveal(View view){
        view.animate().cancel();
        view.setAlpha(1);
        view.setTranslationY(0);
    }

    private void render(){
        loading.setVisibility(GONE);
        boolean detail=selected!=null;
        boolean blank=detail?tracks.isEmpty():lists.isEmpty();
        heading.setVisibility(detail?VISIBLE:GONE);
        controls.setVisibility(detail&&!blank?VISIBLE:GONE);
        listVisible(library,!detail&&!blank);
        listVisible(rows,detail&&!blank);
        empty.setVisibility(blank?VISIBLE:GONE);
        empty.setText(detail?text(R.string.pb_playlist_hint):text(R.string.pb_playlist_empty)+"\n\n"+text(R.string.pb_playlist_create));
        empty.setOnClickListener(detail?null:v->create());
        empty.setClickable(!detail);
        if(!detail)return;
        title.setText(selected.name());
        title.setTooltipText(selected.name());
        controls.removeAllViews();
        int photos=0,videos=0;
        for(Track item:tracks)if(readable.contains(item.packedId())){
            if(item.entry().isVideo())videos++;else photos++;
        }
        if(photos>0)playButton(false,photos);
        if(videos>0)playButton(true,videos);
        if(photos+videos==0)controls.setVisibility(GONE);
    }

    private void playButton(boolean video,int count){
        TextView button=label(14,true);
        button.setText(text(video?R.string.pb_playlist_videos:R.string.pb_playlist_photos)+" · "+count);
        button.setGravity(Gravity.CENTER);
        button.setTextColor(host.ink(R.color.pb_on_accent));
        button.setPaddingRelative(dp(12),dp(8),dp(12),dp(8));
        button.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_reader_play,0,0,0);
        button.setCompoundDrawableTintList(ColorStateList.valueOf(host.ink(R.color.pb_on_accent)));
        button.setCompoundDrawablePadding(dp(4));
        button.setMinHeight(dp(48));
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(host.ink(R.color.pb_accent));
        shape.setCornerRadius(dp(16));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44ffffff),shape,null));
        button.setFocusable(true);
        button.setOnClickListener(v->play(video,null));
        LayoutParams slot=new LayoutParams(0,-2,1);
        slot.setMargins(dp(3),dp(6),dp(3),dp(10));
        controls.addView(button,slot);
    }

    private void play(boolean video,Track first){
        if(selected==null)return;
        int ticket=++generation;
        List<Track> queue=new ArrayList<>();
        for(Track item:tracks)if(item.entry().isVideo()==video)queue.add(item);
        PlaylistActions.read(host,()->SelectionPlayback.readable(host.getApplicationContext(),queue,()->ticket!=generation),available->{
            if(ticket!=generation || !host.hasWindowFocus())return;
            int start=0;
            if(first!=null)while(start<available.size() && !first.identity().equals(available.get(start).identity()))start++;
            if(start>=available.size()){
                Toast.makeText(host,text(R.string.pb_playlist_unavailable),Toast.LENGTH_SHORT).show();
                reload();
            }else host.startActivity(SelectionPlayback.playbackIntent(host,available,start));
        },failure->PlaylistActions.error(host));
    }

    void create(){
        PlaylistActions.edit(host,null,List.of(),this::isShown,()->{
            if(host.playlistsActive())back();
        });
    }

    void back(){
        current=0;
        selected=null;
        navigationChanged.run();
        if(rows==null)return;
        rows.submit(List.of(),Set.of());
        tracks.clear();
        readable=Set.of();
        render();
        reveal(library);
        reload();
    }

    private void open(Summary list){
        listVisible(library,false);
        rows.scrollToPosition(0);
        current=list.id();
        navigationChanged.run();
        reload();
    }

    private void rename(){
        Summary target=selected;
        if(target!=null)PlaylistActions.edit(host,target,List.of(),()->current==target.id()&&isShown(),
                ()->{if(isShown())reload();});
    }

    private void delete(){
        Summary target=selected;
        if(target==null)return;
        confirm(target,R.string.pb_playlist_delete,R.string.pb_playlist_confirm_delete,()->store.delete(target.id()));
    }

    private void remove(Track track){
        Summary target=selected;
        if(target==null || !tracks.contains(track))return;
        confirm(target,R.string.pb_playlist_remove_item,R.string.pb_playlist_confirm_remove,()->store.remove(target.id(),track));
    }

    private void confirm(Summary target,int action,int message,Supplier<Boolean> operation){
        AlbumPresentation.show(host,Appearance.dialog(host).setTitle(text(action))
                .setMessage(text(message,target.name()))
                .setNegativeButton(text(R.string.pb_action_cancel),null)
                .setPositiveButton(text(action),(d,w)->{
                    if(current!=target.id() || !isShown())return;
                    suspend();
                    loading.setVisibility(VISIBLE);
                    int request=generation;
                    PlaylistActions.run(host,operation,changed->{
                        if(!changed)PlaylistActions.error(host);
                        if(request==generation && isShown() && current==target.id())reload();
                    },failure->{
                        PlaylistActions.error(host);
                        if(request==generation && isShown() && current==target.id())reload();
                    });
                }));
    }

    private void move(int from,int to){
        if(selected==null || from<0 || to<0 || from>=tracks.size() || to>=tracks.size())return;
        ++generation;
        long id=current;
        tracks.add(to,tracks.remove(from));
        List<Track> snapshot=List.copyOf(tracks);
        PlaylistActions.run(host,()->store.reorder(id,snapshot),changed->{
            if(!changed)recover(id);
        },failure->recover(id));
    }

    private void recover(long id){
        PlaylistActions.error(host);
        if(isShown() && id==current)reload();
    }

    private final class LibraryRows extends RecyclerView.Adapter<LibraryRow> {
        @Override public int getItemCount(){return lists.size();}
        @Override public LibraryRow onCreateViewHolder(ViewGroup parent,int type){return new LibraryRow();}
        @Override public void onBindViewHolder(LibraryRow row,int position){
            Summary item=lists.get(position);
            row.name.setText(item.name());
            row.count.setText(text(R.string.pb_playlist_count,item.count()));
            row.itemView.setOnClickListener(v->open(item));
            row.cover(item);
        }
        @Override public void onViewRecycled(LibraryRow row){
            row.resetIcon();
        }
    }

    private final class LibraryRow extends RecyclerView.ViewHolder {
        final TextView name=label(17,true),count=label(13,false);
        final ImageView art=icon(R.drawable.ic_playlist);
        volatile int bind;
        void resetIcon(){
            bind++;
            AlbumCover.clear(host,art);
            art.setImageResource(R.drawable.ic_playlist);
            art.setImageTintList(ColorStateList.valueOf(host.ink(R.color.pb_accent)));
            art.setScaleType(ImageView.ScaleType.FIT_CENTER);
            art.setPadding(dp(10),dp(10),dp(10),dp(10));
        }
        void cover(Summary item){
            resetIcon();
            if(item.count()==0)return;
            int request=bind,session=generation;
            PlaylistActions.read(host,()->{
                if(request!=bind || session!=generation)return List.<Track>of();
                Track first=store.firstTrack(item.id());
                if(first==null || !first.entry().isImage())return List.<Track>of();
                return SelectionPlayback.readable(host.getApplicationContext(),List.of(first));
            },available->{
                if(request!=bind || session!=generation || available.isEmpty() || !library.isShown())return;
                Track first=available.get(0);
                art.setPadding(0,0,0,0);
                art.setImageTintList(null);
                Catalog.State state=App.get(host).catalog().state(first.source());
                AlbumCover.showList(host,art,first.source(),first.entry(),state==null?0:state.generation);
            },ignored->{});
        }

        LibraryRow(){
            super(line());
            LinearLayout row=(LinearLayout)itemView;
            var params=new RecyclerView.LayoutParams(-1,-2);
            params.bottomMargin=dp(8);
            row.setLayoutParams(params);
            row.setPaddingRelative(dp(12),dp(12),dp(14),dp(12));
            row.setFocusable(true);
            row.setBackground(new RippleDrawable(ColorStateList.valueOf(host.ink(R.color.pb_ripple)),
                    GlassPane.panel(row,18),null));
            ImageView icon=art;
            icon.setClipToOutline(true);
            GradientDrawable tile=new GradientDrawable();
            tile.setColor(ColorUtils.setAlphaComponent(host.ink(R.color.pb_accent),36));
            tile.setCornerRadius(dp(14));
            icon.setPadding(dp(10),dp(10),dp(10),dp(10));
            icon.setBackground(tile);
            row.addView(icon,dp(48),dp(48));
            LinearLayout labels=new LinearLayout(host);
            labels.setOrientation(VERTICAL);
            labels.setPaddingRelative(dp(14),0,dp(8),0);
            name.setMaxLines(2);
            name.setEllipsize(TextUtils.TruncateAt.END);
            labels.addView(name);
            count.setTextColor(host.ink(R.color.pb_secondary));
            labels.addView(count);
            row.addView(labels,new LayoutParams(0,-2,1));
            row.addView(icon(R.drawable.ic_explorer_path_separator),dp(18),dp(18));
        }
    }

    private ChromeIconButton action(int icon,int label,Runnable click){
        return new ChromeIconButton(host,icon,text(label),click);
    }

    private LinearLayout line(){
        LinearLayout line=new LinearLayout(host);
        line.setGravity(Gravity.CENTER_VERTICAL);
        return line;
    }

    private TextView label(int size,boolean bold){
        TextView view=new TextView(host);
        view.setTextSize(size);
        view.setTextColor(host.ink(R.color.pb_text));
        if(bold)view.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return view;
    }

    private ImageView icon(int res){
        ImageView image=new ImageView(host);
        image.setImageResource(res);
        image.setImageTintList(ColorStateList.valueOf(host.ink(R.color.pb_accent)));
        image.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private int dp(int value){return Math.round(host.getResources().getDisplayMetrics().density*value);}
}
