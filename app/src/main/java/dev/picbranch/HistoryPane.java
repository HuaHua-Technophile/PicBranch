package dev.picbranch;

import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.view.ViewCompat;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.ViewingHistory.Visit;
import dev.picbranch.source.Sources;
import dev.picbranch.ui.AlbumCover;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;

final class HistoryPane extends FrameLayout {
    private record HistoryRow(Visit visit,int albumCount) {}
    private record Anchor(String source,String image,int position,int offset,boolean grouped,Anchor following) {
        static Anchor read(Bundle state){
            return state==null?null:new Anchor(state.getString("source"),state.getString("image"),
                    state.getInt("position"),state.getInt("offset"),state.getBoolean("grouped"),
                    read(state.getBundle("following")));
        }
        Bundle save(){
            Bundle state=new Bundle();
            state.putString("source",source);state.putString("image",image);
            state.putInt("position",position);state.putInt("offset",offset);state.putBoolean("grouped",grouped);
            if(following!=null)state.putBundle("following",following.save());
            return state;
        }
    }

    private final MainActivity host;
    private final ExecutorService io;
    private final UiSpacing spacing;
    private final RecyclerView list;
    private final ImageButton byPicture,byAlbum,clear;
    private final Prefs prefs;
    private final ViewingHistory history;
    private final HistoryClearDialog clearDialog;
    private final AlbumPresentation presentation;
    private final DateFormat historyDate=DisplayDates.date(DateFormat.MEDIUM);
    private final android.icu.text.RelativeDateTimeFormatter historyRelative=
            android.icu.text.RelativeDateTimeFormatter.getInstance(AppLanguage.locale());
    private final Rows rows=new Rows();
    private final LinearLayoutManager layout;
    private List<Visit> visits=Collections.emptyList();
    private List<HistoryRow> displayed=Collections.emptyList();
    private SearchQuery query=new SearchQuery("");
    private Anchor beforeSearch,pendingViewport;
    private int generation;
    private boolean loaded,grouped;

    HistoryPane(MainActivity host,ExecutorService io,Bundle state){
        super(host);
        this.host=host;this.io=io;
        spacing=UiSpacing.get(host);
        prefs=new Prefs(host);
        presentation=new AlbumPresentation(host);
        history=App.get(host).history();
        clearDialog=new HistoryClearDialog(host,history,removed->{
            reload();
            Toast.makeText(host,removed==0?AppLanguage.text(R.string.pb_history_empty_period):AppLanguage.quantity(R.plurals.pb_history_cleared_count,removed,removed),Toast.LENGTH_SHORT).show();
        });
        grouped=prefs.groupHistoryByAlbum();
        if(state!=null){
            pendingViewport=Anchor.read(state.getBundle("viewport"));
            beforeSearch=Anchor.read(state.getBundle("beforeSearch"));
        }
        list=new RecyclerView(host);
        list.setContentDescription(AppLanguage.text(R.string.pb_history_list));
        list.setClipToPadding(false);
        list.setItemAnimator(null);
        layout=new LinearLayoutManager(host);
        list.setLayoutManager(layout);
        list.setAdapter(rows);
        addView(list,-1,-1);

        byPicture=host.iconButton(R.drawable.ic_history_picture,AppLanguage.text(R.string.pb_history_by_picture),()->groupByAlbum(false));
        byAlbum=host.iconButton(R.drawable.ic_home_folder,AppLanguage.text(R.string.pb_history_by_album),()->groupByAlbum(true));
        clear=host.iconButton(R.drawable.ic_history_clear,AppLanguage.text(R.string.pb_history_clear),clearDialog::show);
        host.styleIcon(clear,false,R.color.pb_text);
        int clearColor=host.ink(R.color.pb_text);
        clear.setImageTintList(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled},new int[0]},
                new int[]{ColorUtils.setAlphaComponent(clearColor,92),clearColor}));
        clear.setEnabled(false);
        updateMode();
    }

    View[] headerActions(){return new View[]{byPicture,byAlbum,clear};}

    void insets(int top,int bottom){list.setPadding(0,top,0,bottom);}
    void listen(RecyclerView.OnScrollListener listener){list.addOnScrollListener(listener);}

    void search(String text){
        SearchQuery next=new SearchQuery(text);
        if(query.sameAs(next))return;
        if(query.isEmpty() && loaded)beforeSearch=viewport();
        query=next;
        publishRows();
        if(query.isEmpty()){
            restoreViewport(beforeSearch);
            beforeSearch=null;
        }else if(loaded)restoreViewport(null);
    }

    Bundle save(){
        Bundle state=new Bundle();
        Anchor anchor=viewport();
        if(anchor!=null)state.putBundle("viewport",anchor.save());
        if(beforeSearch!=null)state.putBundle("beforeSearch",beforeSearch.save());
        return state;
    }

    private Anchor viewport(){
        if(list.hasPendingAdapterUpdates())return pendingViewport;
        int first=layout.findFirstVisibleItemPosition();
        if(first<0 || first>=displayed.size())return pendingViewport;
        View child=layout.findViewByPosition(first);
        if(child==null)return pendingViewport;
        int offset=layout.getDecoratedTop(child)-list.getPaddingTop();
        if(first==0 && offset>=0)return null; // The latest item stays visible at the actual top.
        View next=layout.findViewByPosition(first+1);
        Anchor following=next==null || first+1>=displayed.size()?null:
                anchorAt(first+1,layout.getDecoratedTop(next)-list.getPaddingTop(),null);
        return anchorAt(first,offset,following);
    }

    private Anchor anchorAt(int first,int offset,Anchor following){
        HistoryRow row=displayed.get(first);
        return new Anchor(row.visit().source(),row.albumCount()>0?null:row.visit().picture().id,first,offset,grouped,following);
    }

    private void restoreViewport(Anchor anchor){
        pendingViewport=anchor!=null && anchor.grouped()==grouped?anchor:null;
        if(!loaded)return;
        Anchor target=pendingViewport;
        if(target==null || displayed.isEmpty()){
            pendingViewport=null;
            layout.scrollToPositionWithOffset(0,0);
            return;
        }
        int position=positionOf(target);
        Anchor following=target.following();
        if(following!=null){
            int next=positionOf(following);
            // A revisited photo moves to newest without taking the neighbouring rows with it.
            // If the whole group merely moved together, retain the original first row.
            if(next>=0 && (position<0 || next!=position+1 &&
                    Math.abs(next-following.position())<Math.abs(position-target.position()))){
                target=following;position=next;pendingViewport=following;
            }
        }
        if(position<0)position=Math.min(target.position(),displayed.size()-1);
        layout.scrollToPositionWithOffset(position,target.offset());
    }

    private int positionOf(Anchor anchor){
        for(int i=0;i<displayed.size();i++){
            HistoryRow row=displayed.get(i);
            if(!row.visit().source().equals(anchor.source()))continue;
            String image=row.albumCount()>0?null:row.visit().picture().id;
            if(java.util.Objects.equals(image,anchor.image()))return i;
        }
        return -1;
    }

    void dispose(){
        generation++;
        clearDialog.dismiss();
    }

    void reload(){
        int request=++generation;
        Sources sources=App.get(host).sources();
        clear.setEnabled(history.hasRecords());
        // System thumbnails may no longer be authorized after returning to the app.
        // Existing imported rows can stay visible while the unchanged refresh checks grants.
        if(visits.stream().anyMatch(visit->visit.source().startsWith("media.")))list.setVisibility(INVISIBLE);
        io.execute(()->{
            List<Visit> available=new ArrayList<>();
            Set<String> imported=new HashSet<>(sources.keys());
            Sources.LibraryAccess access=sources.libraryAccess();
            for(Visit visit:history.recent()){
                if(visit.source().startsWith("media.")){
                    if(access!=Sources.LibraryAccess.NONE && authorized(visit.picture().id))available.add(visit);
                }else if(imported.contains(visit.source()))available.add(visit);
            }
            host.runOnUiThread(()->{
                if(host.isDestroyed() || request!=generation)return;
                Anchor anchor=viewport();
                visits=available;loaded=true;
                publishRows();
                restoreViewport(anchor);
                clear.setEnabled(history.hasRecords());
                list.setVisibility(VISIBLE);
            });
        });
    }

    private void groupByAlbum(boolean mode){
        if(grouped==mode)return;
        grouped=mode;
        beforeSearch=null;
        prefs.setGroupHistoryByAlbum(mode);
        updateMode();
        publishRows();
        restoreViewport(null);
    }

    private void updateMode(){
        styleMode(byPicture,!grouped);
        styleMode(byAlbum,grouped);
    }

    private void styleMode(ImageButton button,boolean selected){
        button.setSelected(selected);
        host.styleIcon(button,selected,selected?R.color.pb_accent:R.color.pb_text);
    }

    private void publishRows(){
        List<HistoryRow> next=new ArrayList<>();
        List<Visit> matches=visits;
        if(!query.isEmpty()){
            matches=new ArrayList<>();
            for(Visit visit:visits)
                if(query.matches(visit.picture().name,albumTitle(visit)))matches.add(visit);
        }
        if(grouped){
            // Source IDs distinguish imported and system albums that share a title.
            LinkedHashMap<String,List<Visit>> albums=new LinkedHashMap<>();
            for(Visit visit:matches)albums.computeIfAbsent(visit.source(),key->new ArrayList<>()).add(visit);
            for(List<Visit> album:albums.values()){
                next.add(new HistoryRow(album.get(0),album.size()));
                for(Visit visit:album)next.add(new HistoryRow(visit,0));
            }
        }else for(Visit visit:matches)next.add(new HistoryRow(visit,0));
        displayed=next;
        rows.notifyDataSetChanged();
    }

    private String albumTitle(Visit visit){return presentation.title(visit.source(),null,visit.album());}


    private boolean authorized(String id){
        try(Cursor row=host.getContentResolver().query(Uri.parse(id),
                new String[]{MediaStore.Images.Media._ID},null,null,null)){
            return row!=null && row.moveToFirst();
        } catch(RuntimeException unavailable){return false;}
    }
    private int dp(int size){return Math.round(size*getResources().getDisplayMetrics().density);}
    private int space(int size){return spacing.px(getContext(),size);}
    private TextView text(int size,int color){
        EffectText label=new EffectText(host);
        label.setTextSize(size);label.setTextColor(host.ink(color));
        label.setEffectSurface(EffectText.Surface.WALLPAPER);
        return label;
    }
    private final class Rows extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private static final int EMPTY=0,ALBUM=1,PHOTO=2;

        @Override public int getItemCount(){return loaded?Math.max(1,displayed.size()):0;}
        @Override public int getItemViewType(int position){
            return displayed.isEmpty()?EMPTY:displayed.get(position).albumCount()>0?ALBUM:PHOTO;
        }
        @Override public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent,int type){
            if(type==PHOTO)return new Item(new LinearLayout(host));
            boolean heading=type==ALBUM;
            TextView label=text(heading?15:14,heading?R.color.pb_text:R.color.pb_secondary);
            RecyclerView.LayoutParams params=new RecyclerView.LayoutParams(-1,-2);
            params.setMargins(space(3),0,space(3),space(5));
            label.setLayoutParams(params);
            label.setPadding(space(12),space(heading?12:14),space(12),space(heading?3:14));
            if(heading){
                label.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
                ViewCompat.setAccessibilityHeading(label,true);
            }else{
                label.setBackground(GlassPane.panel(label,15));
            }
            return new RecyclerView.ViewHolder(label){};
        }
        @Override public void onBindViewHolder(RecyclerView.ViewHolder holder,int position){
            if(displayed.isEmpty()){
                ((TextView)holder.itemView).setText(query.isEmpty()?AppLanguage.text(R.string.pb_history_empty):AppLanguage.text(R.string.pb_history_no_results));
                return;
            }
            HistoryRow row=displayed.get(position);
            if(holder instanceof Item item)item.bind(row.visit());
            else ((TextView)holder.itemView).setText(AppLanguage.quantity(R.plurals.pb_history_album_count,row.albumCount(),albumTitle(row.visit()),row.albumCount()));
        }
        @Override public void onViewRecycled(RecyclerView.ViewHolder holder){
            if(holder instanceof Item item){
                item.bound=null;
                AlbumCover.clear(host,item.cover);
            }
        }
    }
    private final class Item extends RecyclerView.ViewHolder{
        private final ImageView cover=new ImageView(host);
        private final TextView title=text(15,R.color.pb_text),detail=text(13,R.color.pb_secondary);
        private Visit bound;
        Item(LinearLayout line){
            super(line);
            RecyclerView.LayoutParams inset=new RecyclerView.LayoutParams(-1,-2);
            inset.setMargins(space(3),0,space(3),space(8));
            line.setLayoutParams(inset);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(space(9),space(8),space(12),space(8));
            line.setFocusable(true);
            line.setBackground(new RippleDrawable(ColorStateList.valueOf(host.ink(R.color.pb_ripple)),
                    GlassPane.panel(line,15),null));
            GradientDrawable thumbnail=new GradientDrawable();
            thumbnail.setColor(host.ink(R.color.pb_placeholder));thumbnail.setCornerRadius(dp(10));
            cover.setBackground(thumbnail);cover.setClipToOutline(true);
            line.addView(cover,dp(54),dp(54));
            LinearLayout labels=new LinearLayout(host);labels.setOrientation(LinearLayout.VERTICAL);
            labels.setPaddingRelative(space(11),0,0,0);
            title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            title.setSingleLine(true);title.setEllipsize(TextUtils.TruncateAt.END);
            detail.setSingleLine(true);detail.setEllipsize(TextUtils.TruncateAt.END);
            labels.addView(title);
            LinearLayout.LayoutParams detailSpace=new LinearLayout.LayoutParams(-1,-2);
            detailSpace.topMargin=space(2);
            labels.addView(detail,detailSpace);
            line.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            line.setOnClickListener(v->{
                int position=getBindingAdapterPosition();
                if(position<0 || position>=displayed.size())return;
                Visit visit=displayed.get(position).visit();
                if(visit!=bound)return;
                host.gallery(visit.source(),albumTitle(visit),visit.picture().id);
            });
        }
        void bind(Visit visit){
            bound=visit;
            title.setText(visit.picture().name);
            String time=DisplayDates.historyTime(visit.time(),System.currentTimeMillis(),historyDate,historyRelative);
            String album=albumTitle(visit);
            detail.setText(grouped?time:album+" · "+time);
            itemView.setContentDescription(AppLanguage.text(R.string.pb_history_item_description,visit.picture().name,album,time));
            AlbumCover.show(host,cover,visit.source(),visit.picture(),visit.generation());
        }
    }
}
