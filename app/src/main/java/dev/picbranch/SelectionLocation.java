package dev.picbranch;

import android.app.Activity;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Toast;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.source.MediaAlbumSource;
import java.util.List;
import java.util.function.BooleanSupplier;

/** A separate directory lets Back restore the exact search, including its viewport. */
final class SelectionLocation {
    static final String TARGET="locate.mediaId", VIDEO="locate.video";

    private SelectionLocation(){}

    static void add(List<SelectionBar.Action> actions,Activity host,String scope,List<Entry> items,
                    BooleanSupplier stillSelected){
        add(actions,host,scope,items,stillSelected,()->{});
    }

    static void add(List<SelectionBar.Action> actions,Activity host,String scope,List<Entry> items,
                    BooleanSupplier stillSelected,Runnable launched){
        if(items.size()!=1)return;
        Entry file=items.get(0);
        if(file.directory || !file.isImage() && !file.isVideo())return;
        boolean feed=Catalog.homeFeed(scope);
        HomePhotoId target=feed?HomePhotoId.unpack(file.id):new HomePhotoId(scope,file.id);
        if(target==null || Catalog.homeFeed(target.source()))return;
        actions.add(new SelectionBar.Action(R.drawable.ic_locate_folder,R.string.pb_locate_folder,()->{
            if(host.isFinishing() || host.isDestroyed() || !stillSelected.getAsBoolean())return;
            if(!App.get(host).catalog().canShowAlbum(target.source())){
                Toast.makeText(host,R.string.pb_source_folder_permissions,Toast.LENGTH_SHORT).show();
                return;
            }
            // Use the caller's already resolved display name. Do not query SAF on the UI thread.
            String label=feed?file.parentName:host.getIntent().getStringExtra("label");
            if(label==null || label.isEmpty())label=MediaAlbumSource.isMedia(target.source())
                    ?App.get(host).sources().label(target.source()):host.getString(R.string.pb_explorer_album_fallback);
            host.startActivity(new Intent(host,ExplorerActivity.class).putExtra("key",target.source())
                    .putExtra("label",label).putExtra(TARGET,target.id()).putExtra(VIDEO,file.isVideo()));
            if(MediaAlbumSource.isMedia(target.source()))launched.run();
        }));
    }

    /** A partial grant can be changed while in the directory. Only a fresh row in
     * the original scope, with its original metadata, can restore the single tap. */
    static Entry revalidate(Entry old,List<Entry> page,java.util.function.Supplier<Entry> outsidePage){
        if(old==null)return null;
        Entry candidate=null;
        for(Entry row:page)if(old.id.equals(row.id)){candidate=row;break;}
        if(candidate==null)candidate=outsidePage.get();
        return candidate!=null && old.id.equals(candidate.id) && !candidate.directory
                && old.name.equals(candidate.name) && java.util.Objects.equals(old.mime,candidate.mime)
                && old.size==candidate.size && old.modified==candidate.modified?candidate:null;
    }

    /** Outline only the current holder; a recycled tile must never inherit the marker. */
    static Runnable highlight(RecyclerView grid,View tile){
        float density=grid.getResources().getDisplayMetrics().density;
        var outline=new GradientDrawable();
        outline.setCornerRadius(8*density);
        outline.setStroke(Math.round(3*density),Appearance.color(grid.getContext(),R.color.pb_accent));
        outline.setBounds(0,0,tile.getWidth(),tile.getHeight());
        tile.getOverlay().add(outline);
        class Marker implements View.OnAttachStateChangeListener,View.OnLayoutChangeListener,Runnable {
            public void onViewAttachedToWindow(View v){}
            public void onViewDetachedFromWindow(View v){run();}
            public void onLayoutChange(View v,int l,int t,int r,int b,int oldL,int oldT,int oldR,int oldB){
                outline.setBounds(0,0,r-l,b-t);
            }
            public void run(){
                tile.getOverlay().remove(outline);
                tile.removeOnAttachStateChangeListener(this);
                tile.removeOnLayoutChangeListener(this);
                tile.removeCallbacks(this);
            }
        }
        Marker marker=new Marker();
        tile.addOnAttachStateChangeListener(marker);
        tile.addOnLayoutChangeListener(marker);
        tile.postDelayed(marker,2200);
        return marker;
    }
}
