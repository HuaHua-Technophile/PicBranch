package dev.picbranch;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.core.Entry;
import dev.picbranch.source.Sources;
import dev.picbranch.source.SystemAlbum;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;

/** Each source tab keeps its scroll anchor across view mode and lifecycle changes. */
final class LibraryShelf extends LinearLayout {
    static final class Album {
        final String key, name, location;
        final int count;
        final Entry cover;
        final long generation,revision;

        Album(String key, String name, String location, int count, Entry cover, long generation) {
            this(key,name,location,count,cover,generation,-1);
        }
        private Album(String key, String name, String location, int count, Entry cover, long generation,long revision) {
            this.key=key;
            this.name=name;
            this.location=location;
            this.count=count;
            this.cover=cover;
            this.generation=generation;
            this.revision=revision;
        }

        String title() {
            if (!key.startsWith("smb.")) return name;
            int slash=name.lastIndexOf('/');
            return slash>=0 && slash+1<name.length() ? name.substring(slash+1) : name;
        }
    }

    private final MainActivity host;
    private final ExecutorService io;
    private final Catalog catalog;
    private final Sources sources;
    private final Prefs prefs;
    private final ReadingProgress progress;
    private final long coverEpoch;
    private final RecyclerView list;
    private final GridLayoutManager layout;
    private final ShelfAlbums adapter;
    private final Button access;
    private AlertDialog resumeDialog;
    private final Runnable mediaChanges=this::reload;
    private final Runnable scanChanges=this::queueScanUpdate;
    private final Runnable updateCounts=this::readScanChanges;
    private boolean scanUpdatePending, scanUpdateRunning, scanUpdateAgain;
    private volatile int version;
    private boolean active;
    private final String[] anchorKey=new String[2];
    private final int[] anchorTop=new int[2],fallbackPosition=new int[2];
    private int section,topInset,bottomInset;

    LibraryShelf(MainActivity host, ExecutorService io, Bundle state) {
        super(host);
        this.host=host;
        this.io=io;
        App app=App.get(host);
        catalog=app.catalog();
        coverEpoch=catalog.nextCoverGeneration();
        sources=app.sources();
        prefs=new Prefs(host);
        progress=new ReadingProgress(host);
        setOrientation(VERTICAL);
        access=new Button(host);
        access.setAllCaps(false);
        access.setTextSize(14);
        access.setTextColor(Appearance.color(host,R.color.pb_text));
        access.setMinHeight(dp(48));
        access.setPadding(dp(14),dp(4),dp(14),dp(4));
        GradientDrawable accessSurface=new GradientDrawable();
        accessSurface.setCornerRadius(dp(12));
        accessSurface.setColor(Appearance.color(host,R.color.pb_soft));
        access.setBackground(new RippleDrawable(ColorStateList.valueOf(Appearance.color(host,R.color.pb_ripple)),accessSurface,null));
        access.setOnClickListener(v->host.requestLibraryAccess());
        LayoutParams accessLayout=new LayoutParams(-2,-2);
        accessLayout.setMarginStart(dp(3));
        addView(access,accessLayout);

        list=new RecyclerView(host);
        list.setItemAnimator(null);
        list.setClipToPadding(false);
        list.setContentDescription("首页相册");
        layout=new GridLayoutManager(host,2);
        adapter=new ShelfAlbums(host,prefs,progress,new ShelfAlbums.Actions(){
            @Override public void browse(Album album) { host.openAlbum(album.key,album.name); }
            @Override public void resume(Album album,ReadingProgress.Mark mark) { showResume(album,mark); }
            @Override public void add() { host.showAddConnections(); }
            @Override public void retry() { reload(); }
        });
        layout.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup(){
            @Override public int getSpanSize(int pos) {
                return adapter.isAlbum(pos) ? 1 : layout.getSpanCount();
            }
        });
        list.setLayoutManager(layout);
        list.setAdapter(adapter);
        addView(list,new LayoutParams(-1,0,1));
        if(state!=null){
            for(int i=0;i<2;i++){
                anchorKey[i]=state.getString("shelf.anchor."+i);
                anchorTop[i]=state.getInt("shelf.anchorTop."+i);
                fallbackPosition[i]=state.getInt("shelf.fallback."+i);
            }
        }
        updateAccess();
        presentationChanged();
    }

    private int dp(int value) {
        return Math.round(value*getResources().getDisplayMetrics().density);
    }
    void mode(String mode) {
        if(mode.equals(prefs.home()))return;
        prefs.setHome(mode);
        presentationChanged();
    }
    void insets(int top,int bottom){
        if(topInset==top && bottomInset==bottom)return;
        topInset=top;bottomInset=bottom;
        updateInsets();
    }
    void listen(RecyclerView.OnScrollListener listener){list.addOnScrollListener(listener);}
    void select(boolean system){
        int next=system?0:1;
        if(next==section)return;
        rememberAnchor();
        section=next;
        adapter.select(system);
        updateAccess();
        if(anchorKey[section]==null)layout.scrollToPositionWithOffset(0,0);
        else restoreAnchor();
    }
    void presentationChanged() {
        rememberAnchor();
        boolean grid="albums".equals(prefs.home());
        host.showHomeMode(grid);
        adapter.configure(grid);
        int spans=grid?prefs.homeColumns():1;
        if(layout.getSpanCount()!=spans)layout.setSpanCount(spans);
        restoreAnchor();
    }
    private void showResume(Album album,ReadingProgress.Mark mark) {
        if(resumeDialog!=null && resumeDialog.isShowing())return;
        resumeDialog=Appearance.dialog(host).setTitle(album.title()).setMessage(mark.label(album.count))
                .setNegativeButton("取消",null)
                .setPositiveButton("继续上次阅读",(dialog,which)->host.gallery(album.key,album.name,mark.id)).show();
        Appearance.styleDialog(host,resumeDialog);
    }
    void resume() {
        active=true;
        catalog.listenLibrary(mediaChanges);
        catalog.listen(scanChanges);
        presentationChanged();
        loadForAccess(false);
    }
    void pause() {
        if(resumeDialog!=null){resumeDialog.dismiss();resumeDialog=null;}
        rememberAnchor();
        active=false;version++;
        catalog.unlistenLibrary(mediaChanges);
        catalog.unlisten(scanChanges);
        removeCallbacks(updateCounts);scanUpdatePending=false;scanUpdateAgain=false;
    }
    void permissionsChanged() {
        loadForAccess(true);
    }
    private void loadForAccess(boolean permissionResult) {
        if(!active)return;
        // Returning from the permission picker can revoke previously visible thumbnails.
        rememberAnchor();
        updateAccess();
        list.setVisibility(INVISIBLE);
        if(permissionResult)sources.invalidateSystemAlbums();
        reload();
    }
    private void updateAccess(){
        Sources.LibraryAccess permission=sources.libraryAccess();
        access.setVisibility(section!=0||permission==Sources.LibraryAccess.FULL?GONE:VISIBLE);
        access.setText(permission==Sources.LibraryAccess.PARTIAL?"管理允许查看的系统照片":"允许读取系统相册");
        updateInsets();
    }
    private void updateInsets(){
        boolean prompt=access.getVisibility()==VISIBLE;
        LayoutParams params=(LayoutParams)access.getLayoutParams();
        int margin=prompt?topInset+dp(5):0;
        if(params.topMargin!=margin){params.topMargin=margin;access.setLayoutParams(params);}
        list.setPadding(0,prompt?0:topInset,0,bottomInset);
    }
    void save(Bundle state) {
        rememberAnchor();
        for(int i=0;i<2;i++){
            state.putString("shelf.anchor."+i,anchorKey[i]);
            state.putInt("shelf.anchorTop."+i,anchorTop[i]);
            state.putInt("shelf.fallback."+i,fallbackPosition[i]);
        }
    }
    private void rememberAnchor() {
        if(!list.isShown() || list.hasPendingAdapterUpdates() || !adapter.loaded())return;
        int position=layout.findFirstVisibleItemPosition();
        if(position<0 || position>=adapter.getItemCount())return;
        View view=layout.findViewByPosition(position);
        if(view==null)return;
        anchorKey[section]=adapter.keyAt(position);
        fallbackPosition[section]=position;
        anchorTop[section]=layout.getDecoratedTop(view)-list.getPaddingTop();
    }
    private void restoreAnchor() {
        if(anchorKey[section]==null || !adapter.loaded())return;
        int position=adapter.positionOf(anchorKey[section]);
        if(position<0)position=Math.min(fallbackPosition[section],adapter.getItemCount()-1);
        if(position>=0)layout.scrollToPositionWithOffset(position,anchorTop[section]);
    }
    private void queueScanUpdate(){
        if(!active || scanUpdatePending)return;
        if(scanUpdateRunning){scanUpdateAgain=true;return;}
        scanUpdatePending=true;postDelayed(updateCounts,180);
    }
    private void readScanChanges(){
        scanUpdatePending=false;
        List<Album> old=adapter.importedAlbums();
        if(!active || old.isEmpty())return;
        int request=version;scanUpdateRunning=true;
        io.execute(()->{
            List<Album> next=null;
            try{
                for(int i=0;i<old.size() && request==version;i++){
                    Album album=old.get(i);
                    Catalog.State scan=catalog.state(album.key);
                    if(scan==null || scan.revision==album.revision)continue;
                    if(next==null)next=new ArrayList<>(old);
                    Entry cover=album.cover;
                    if(scan.count==0)cover=null;
                    else if(cover==null || !scan.scanning || scan.generation!=album.generation){
                        List<Entry> first=catalog.page(album.key,0,1);
                        cover=first.isEmpty()?null:first.get(0);
                    }
                    next.set(i,new Album(album.key,album.name,album.location,scan.count,cover,scan.generation,scan.revision));
                }
            }catch(RuntimeException unavailable){/* Keep the last usable snapshot until the next source update. */}
            List<Album> updates=next;
            host.runOnUiThread(()->{
                scanUpdateRunning=false;
                if(active && request==version && updates!=null)adapter.updateImported(old,updates);
                if(scanUpdateAgain){scanUpdateAgain=false;queueScanUpdate();}
            });
        });
    }
    private void reload() {
        if(!active)return;
        int request=++version;
        io.execute(()->{
            if(request!=version)return;
            List<Album> system=new ArrayList<>(), imported=new ArrayList<>();
            boolean systemFailed=false,importFailed=false;
            try{
                for(SystemAlbum bucket:sources.systemAlbums()){
                    if(request!=version)return;
                    system.add(new Album(bucket.key,bucket.label,bucket.volume+" / "+bucket.directory,
                            bucket.count,bucket.cover,coverEpoch));
                }
            }catch(Exception failure){systemFailed=true;}
            try{
                for(String key:sources.keys()){
                    if(request!=version)return;
                    String name=sources.label(key);
                    String location=key.startsWith("smb.") ? name : sources.location(key);
                    Catalog.State scan=catalog.state(key);
                    int count=catalog.indexedCount(key);
                    List<Entry> first=count==0?Collections.emptyList():catalog.page(key,0,1);
                    imported.add(new Album(key,name,location,count,first.isEmpty()?null:first.get(0),
                            scan==null?coverEpoch:scan.generation,scan==null?-1:scan.revision));
                }
            }catch(RuntimeException failure){importFailed=true;}
            boolean retrySystem=systemFailed,retryImport=importFailed;
            host.runOnUiThread(()->{
                if(!active || version!=request)return;
                rememberAnchor();
                adapter.replace(system,imported,retrySystem,retryImport);
                list.setVisibility(VISIBLE);
                restoreAnchor();
                queueScanUpdate();
            });
        });
    }
}
