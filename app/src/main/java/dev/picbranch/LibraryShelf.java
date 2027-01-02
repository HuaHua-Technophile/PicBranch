package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.IntentSender;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.core.AlbumStats;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.source.Sources;
import dev.picbranch.source.SystemAlbum;
import dev.picbranch.ui.PhotoExifRecovery;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;

/** Each source tab keeps its scroll anchor across view mode and lifecycle changes. */
final class LibraryShelf extends LinearLayout {
    static final class Album {
        final String key,name,location,displayTitle,sourceType;
        final int count,videoCount;
        final Entry cover;
        final AlbumStats stats;
        final long generation,revision;
        final boolean readable;

        Album(String key, String name, String location, int count, Entry cover, long generation) {
            this(key,name,location,count,cover,generation,-1,null,null);
        }
        Album(String key,String name,String location,int count,Entry cover,long generation,long revision,
              String displayTitle,AlbumStats stats) {
            this(key,name,location,count,0,cover,generation,revision,displayTitle,stats);
        }
        Album(String key,String name,String location,int count,int videoCount,Entry cover,long generation,long revision,
              String displayTitle,AlbumStats stats) {
            this(key,name,location,count,videoCount,cover,generation,revision,displayTitle,stats,null);
        }
        Album(String key,String name,String location,int count,int videoCount,Entry cover,long generation,long revision,
              String displayTitle,AlbumStats stats,String sourceType){
            this(key,name,location,count,videoCount,cover,generation,revision,displayTitle,stats,sourceType,true);
        }
        private Album(String key,String name,String location,int count,int videoCount,Entry cover,long generation,long revision,
              String displayTitle,AlbumStats stats,String sourceType,boolean readable){
            this.readable=readable;
            this.key=key;
            this.name=name;
            this.location=location;
            this.count=count;
            this.videoCount=videoCount;
            this.cover=cover;
            this.generation=generation;
            this.revision=revision;
            this.displayTitle=displayTitle;
            this.stats=stats;
            this.sourceType=sourceType;
        }
        static Album restricted(String key,String name,String displayTitle){
            return new Album(key,name,"",0,0,null,0,-1,displayTitle,null,null,false);
        }
        long sortValue(BrowseOrder order){return stats==null?-1:stats.value(order);}
        String countLabel(){
            if(Catalog.FAVORITES.equals(key))return Integer.toString(count);
            if(videoCount==0)return AppLanguage.quantity(R.plurals.pb_home_photo_count,count,count);
            String clips=AppLanguage.quantity(R.plurals.pb_home_video_count,videoCount,videoCount);
            return count==0?clips:text(R.string.pb_home_count_with_video,AppLanguage.quantity(R.plurals.pb_home_photo_count_mixed,count,count),clips);
        }

        String countOrProgressLabel(boolean showCount,boolean showProgress,ReadingProgress.Mark mark){
            if(!showCount || !readable)return null;
            return showProgress && mark!=null?mark.label(count):countLabel();
        }

        String title(){return displayTitle!=null?displayTitle:sourceName();}

        boolean shareRoot(){
            int firstSlash=name.indexOf('/');
            return key.startsWith("smb.") && firstSlash>=0 && firstSlash==name.lastIndexOf('/');
        }

        String sourceName(){
            if(!key.startsWith("smb."))return name;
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
    private final AlbumPresentation presentation;
    private final long coverEpoch;
    private final UiSpacing spacing;
    private final RecyclerView list;
    private final GridThumbnailSpacing thumbnailEdges=new GridThumbnailSpacing();
    private final GridLayoutManager layout;
    private final ShelfAlbums adapter;
    private final Button manageAccess,requestAccess;
    private final LinearLayout manageBar;
    private final TextView partialMediaStatus,noMediaStatus;
    private final ScrollView permissionArea;
    private final HomePhotoFeed photos;
    private AlertDialog sortDialog,recoveryDialog;
    private boolean recoveryCheck;
    private final Runnable mediaChanges=this::mediaChanged;
    private final Runnable scanChanges=this::queueScanUpdate;
    private final Runnable updateCounts=this::readScanChanges;
    private boolean scanUpdatePending, scanUpdateRunning, scanUpdateAgain;
    private volatile int version;
    private boolean albumsNeedAccessCheck,showFavorites;
    private boolean active,pageVisible,showingHidden,askingDelete,loadedWithVideos,listStats,rebuildingAccess;
    private final String[] anchorKey=new String[2];
    private final int[] anchorTop=new int[2],fallbackPosition=new int[2];
    private int section,topInset,bottomInset;
    private PendingMediaDeletion pendingMedia;

    LibraryShelf(MainActivity host, ExecutorService io, Bundle state) {
        super(host);
        this.host=host;
        this.io=io;
        if(state!=null && host.albumDeletePending())pendingMedia=PendingMediaDeletion.restore(state);
        spacing=UiSpacing.get(host);
        App app=App.get(host);
        catalog=app.catalog();
        coverEpoch=catalog.nextCoverGeneration();
        sources=app.sources();
        prefs=new Prefs(host);
        progress=new ReadingProgress(host);
        presentation=new AlbumPresentation(host);
        showFavorites=state!=null && state.getBoolean("shelf.favorites");
        showingHidden=state!=null && state.getBoolean("shelf.showHidden");
        setOrientation(VERTICAL);
        manageAccess=permissionButton(GlassPane.Layer.CONTROL);
        manageBar=new LinearLayout(host);
        manageBar.setOrientation(VERTICAL);
        partialMediaStatus=accessSummary();
        manageBar.addView(partialMediaStatus,-1,-2);
        manageBar.addView(manageAccess,-2,-2);
        LayoutParams accessLayout=new LayoutParams(-2,-2);
        accessLayout.setMarginStart(space(3));
        accessLayout.bottomMargin=space(5);
        addView(manageBar,accessLayout);

        list=new MediaRecyclerView(host,null);
        list.setItemAnimator(null);
        list.setClipToPadding(false);
        list.setContentDescription(text(R.string.pb_home_album_list_desc));
        layout=new MediaGridLayoutManager(host,2);
        adapter=new ShelfAlbums(host,prefs,progress,new ShelfAlbums.Actions(){
            @Override public void browse(Album album) {
                if(Catalog.FAVORITES.equals(album.key))setFavorites(true);
                else if(album.readable)host.openAlbum(album.key,album.title());
                else Toast.makeText(host,text(R.string.pb_source_folder_permissions),Toast.LENGTH_LONG).show();
            }
            @Override public void select(Album album){host.toggleSelection(album.key);}
            @Override public boolean selected(Album album){return host.selectionContains(album.key);}
            @Override public void hiddenAlbums(){
                host.endSelection();
                showingHidden=!showingHidden;anchorKey[0]=null;reload();layout.scrollToPositionWithOffset(0,0);
            }
            @Override public void retry() { reload(); }
            @Override public void addConnection(){host.showAddConnections();}
        });
        layout.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup(){
            @Override public int getSpanSize(int pos) {
                return adapter.isAlbum(pos) ? 1 : layout.getSpanCount();
            }
        });
        list.setLayoutManager(layout);
        list.addItemDecoration(thumbnailEdges);
        new GridPinch(list,layout,pos->adapter.isAlbum(pos)?adapter.keyAt(pos):null,columns->{
            prefs.setHomeColumns(columns);
            adapter.configure(true);
            layout.setSpanCount(columns);
            thumbnailEdges.configure(list,prefs.homeThumbnailSpacing());
        });
        list.setAdapter(adapter);
        FrameLayout body=new FrameLayout(host);
        body.addView(list,-1,-1);
        photos=new HomePhotoFeed(host,state);
        body.addView(photos,-1,-1);
        permissionArea=new ScrollView(host);
        permissionArea.setFillViewport(true);
        FrameLayout permissionContent=new FrameLayout(host);
        permissionArea.addView(permissionContent,-1,-2);
        requestAccess=permissionButton(GlassPane.Layer.SELECTED);
        noMediaStatus=accessSummary();
        FrameLayout.LayoutParams cardLayout=new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER);
        cardLayout.setMarginStart(space(16));
        cardLayout.setMarginEnd(space(16));
        permissionContent.addView(permissionCard(),cardLayout);
        body.addView(permissionArea,-1,-1);
        addView(body,new LayoutParams(-1,0,1));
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
    private int space(int value){return spacing.px(getContext(),value);}
    private Button permissionButton(GlassPane.Layer layer){
        Button button=new Button(host);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTextColor(Appearance.color(host,R.color.pb_accent));
        button.setMinHeight(dp(48));
        button.setPadding(space(16),space(6),space(16),space(6));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(Appearance.color(host,R.color.pb_ripple)),
                GlassPane.surface(host,14,layer),null));
        button.setOnClickListener(v->host.requestLibraryAccess(!traversal() && sources.showSystemVideos()));
        return button;
    }
    private TextView accessSummary(){
        TextView summary=BrowseVisual.label(host,12);
        summary.setTextColor(Appearance.color(host,R.color.pb_secondary));
        summary.setPaddingRelative(space(10),space(3),space(10),space(3));
        BrowseVisual.icon(summary,R.drawable.ic_visual_lock);
        return summary;
    }

    private LinearLayout permissionCard(){
        LinearLayout card=new LinearLayout(host);
        card.setOrientation(VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setMinimumWidth(dp(264));
        card.setPadding(space(24),space(22),space(24),space(22));
        card.setBackground(GlassPane.panel(card,24));
        CompactShadow.lift(card,24);
        ImageView icon=new ImageView(host);
        icon.setImageResource(R.drawable.ic_home_photos);
        icon.setImageTintList(ColorStateList.valueOf(Appearance.color(host,R.color.pb_accent)));
        icon.setPadding(dp(10),dp(10),dp(10),dp(10));
        icon.setBackground(GlassPane.surface(host,14,GlassPane.Layer.CONTROL));
        icon.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        card.addView(icon,dp(44),dp(44));
        TextView title=new TextView(host);
        title.setText(text(R.string.pb_home_album_access_missing));
        title.setTextColor(Appearance.color(host,R.color.pb_text));
        title.setTextSize(18);
        title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        ViewCompat.setAccessibilityHeading(title,true);
        LayoutParams heading=new LayoutParams(-2,-2);
        heading.topMargin=space(12);
        card.addView(title,heading);
        card.addView(noMediaStatus,-2,-2);
        LayoutParams action=new LayoutParams(-1,-2);
        action.topMargin=space(14);
        card.addView(requestAccess,action);
        return card;
    }
    void mode(String mode) {
        if(traversal()){
            prefs.setHomeFeedGrid(section==0,"albums".equals(mode));
            presentationChanged();
            return;
        }
        if(mode.equals(prefs.home()))return;
        prefs.setHome(mode);
        presentationChanged();
    }

    boolean hasFavoriteMedia(){return section==1 && (showFavorites || traversal() && prefs.includeFavorites());}
    boolean favoritesOpen(){return section==1 && showFavorites;}
    boolean traversal(){return favoritesOpen() || prefs.homeTraversal(section==0);}
    void favoritesChanged(){
        photos.favoritesChanged();
        if(traversal())updateListVisibility();else reload();
    }
    void setFavorites(boolean open){
        if(open==showFavorites)return;
        host.closeSearch();
        host.endSelection();
        rememberAnchor();
        showFavorites=open;
        version++;
        presentationChanged();
        loadForAccess(false);
        host.favoritesNavigationChanged();
    }

    void traversal(boolean value){
        if(favoritesOpen()){setFavorites(false);if(!value)return;}
        if(traversal()==value)return;
        host.endSelection();
        rememberAnchor();
        prefs.setHomeTraversal(section==0,value);
        version++;
        presentationChanged();
        loadForAccess(false);
    }

    void pageVisible(boolean visible){
        pageVisible=visible;
        updateListVisibility();
    }
    void insets(int top,int bottom){
        if(topInset==top && bottomInset==bottom)return;
        topInset=top;bottomInset=bottom;
        updateInsets();
    }
    void listen(RecyclerView.OnScrollListener listener){list.addOnScrollListener(listener);photos.listen(listener);}
    void selectionChanged(boolean active){
        if(traversal())photos.selectionChanged(active);
        else adapter.selectionChanged(list,active);
    }
    List<SelectionBar.Action> selectionActions(Set<String> keys){
        if(keys.isEmpty())return List.of();
        if(traversal())return photos.selectionActions(keys,(source,items)->deleteHomePhotos(keys,source,items));
        List<Album> selected=adapter.selectedAlbums(keys);
        if(selected.size()!=keys.size())return List.of();
        List<SelectionBar.Action> actions=new ArrayList<>();
        if(selected.stream().allMatch(album->album.readable))
            actions.add(FavoriteSelection.albums(host,prefs,albumKeys(selected),()->host.selectionMatches(keys)));
        if(selected.size()==1){
            Album album=selected.get(0);
            actions.addAll(0,albumActions(album,keys));
            ReadingProgress.Mark mark=progress.get(album.key);
            if(album.readable && mark!=null)
                actions.add(0,new SelectionBar.Action(R.drawable.ic_home_recent,R.string.pb_home_resume_reading,()->{
                    host.endSelection();
                    host.gallery(album.key,album.title(),mark.id);
                }));
            return actions;
        }
        if(section!=0){
            actions.add(0,new SelectionBar.Action(R.drawable.ic_visual_unlink,R.string.pb_selection_remove_imports,
                    ()->removeImports(selected)));
            return actions;
        }
        if(android.os.Build.VERSION.SDK_INT>=30 && sources.libraryAccess()==Sources.LibraryAccess.FULL
                && selected.stream().allMatch(album->album.readable && album.count>0))
            actions.add(new SelectionBar.Action(R.drawable.ic_visual_delete,R.string.pb_home_delete_album_photos,
                    ()->requestSystemDelete(keys,request->sources.prepareAlbumDeletion(albumKeys(selected),request::add))));
        boolean hidden=presentation.hidden(selected.get(0).key);
        if(selected.stream().allMatch(album->presentation.hidden(album.key)==hidden))
            actions.add(visibilityAction(selected,hidden));
        return actions;
    }

    private static List<String> albumKeys(List<Album> albums){
        List<String> keys=new ArrayList<>(albums.size());
        for(Album album:albums)keys.add(album.key);
        return keys;
    }

    private SelectionBar.Action visibilityAction(List<Album> albums,boolean hidden){
        return new SelectionBar.Action(hidden?R.drawable.ic_visual_visible:R.drawable.ic_visual_hidden,
                hidden?R.string.pb_home_unhide:R.string.pb_home_hide,()->{
            presentation.hide(albumKeys(albums),!hidden);
            host.endSelection();
            photos.systemPhotosChanged();
            reload();
        });
    }
    void search(String query){
        if(traversal()){photos.search(query);return;}
        rememberAnchor();
        if(!adapter.search(query))return;
        if(adapter.filtering() || anchorKey[section]==null)layout.scrollToPositionWithOffset(0,0);
        else restoreAnchor();
    }
    void select(boolean system){
        int next=system?0:1;
        if(next!=section){
            rememberAnchor();
            section=next;
            adapter.select(system);
            updateAccess();
            updateListVisibility();
            syncToolbar();
            if(anchorKey[section]==null)layout.scrollToPositionWithOffset(0,0);
            else restoreAnchor();
        }
        if(!traversal() && (albumsNeedAccessCheck || !adapter.loaded() || sources.showSystemVideos()!=loadedWithVideos))
            loadForAccess(false);
    }
    void presentationChanged() {
        rememberAnchor();
        boolean grid="albums".equals(prefs.home());
        boolean showListStats=!grid && prefs.homeListUsesStats();
        boolean requestStats=showListStats && !listStats;
        listStats=showListStats;
        syncToolbar();
        photos.presentationChanged();
        adapter.configure(grid);
        int spans=grid?prefs.homeColumns():1;
        if(layout.getSpanCount()!=spans)layout.setSpanCount(spans);
        thumbnailEdges.configure(list,grid?prefs.homeThumbnailSpacing():null);
        updateInsets();
        restoreAnchor();
        if(requestStats && adapter.loaded())reload();
    }
    private void syncToolbar(){
        boolean traverse=traversal();
        host.showHomeScope(traverse);
        host.showHomeMode(traverse?prefs.homeFeedGrid(section==0):"albums".equals(prefs.home()));
        AlbumPresentation.Order order=favoritesOpen()?new AlbumPresentation.Order(
                presentation.order(Catalog.FAVORITES),presentation.descending(Catalog.FAVORITES)):traverse?photos.order(section==0):presentation.shelfOrder(section==0);
        host.showHomeSort(order.field().label(),order.descending());
    }
    void showSort(){
        if(traversal()){photos.showSort();return;}
        if(sortDialog!=null && sortDialog.isShowing())return;
        boolean system=section==0;
        AlbumPresentation.Order current=presentation.shelfOrder(system);
        List<BrowseOrder> fields=new ArrayList<>(List.of(BrowseOrder.TAKEN,BrowseOrder.NAME,BrowseOrder.MODIFIED));
        if(system)fields.add(BrowseOrder.ADDED);
        else if(sources.keys().stream().anyMatch(key->key.startsWith("smb.")))
            fields.addAll(List.of(BrowseOrder.CREATED,BrowseOrder.ACCESSED,BrowseOrder.CHANGED));
        fields.add(BrowseOrder.SIZE);
        fields.add(BrowseOrder.DEFAULT);
        List<String> labels=new ArrayList<>(fields.size());
        for(BrowseOrder field:fields)labels.add(switch(field){
            case NAME -> text(R.string.pb_home_sort_album_name);
            case SIZE -> text(R.string.pb_home_sort_size);
            case DEFAULT -> field.label();
            case ACCESSED,CREATED,CHANGED -> text(R.string.pb_home_sort_last_image_smb,field.label());
            default -> text(R.string.pb_home_sort_last_image,field.label());
        });
        sortDialog=SortDialog.showInline(host,system?text(R.string.pb_home_sort_system):text(R.string.pb_home_sort_custom),labels,fields,
                fields.indexOf(current.field()),current.descending(),(index,descending)->{
                    BrowseOrder field=fields.get(index);
                    presentation.sortShelf(system,field,descending);
                    syncToolbar();
                    boolean loadStats=!system && presentation.shelfOrder(false).usesStats();
                    if(!loadStats)adapter.resort();
                    int page=system?0:1;
                    anchorKey[page]=null;
                    fallbackPosition[page]=anchorTop[page]=0;
                    if(section==page)layout.scrollToPositionWithOffset(0,0);
                    if(loadStats)reload();
                });
    }
    private List<SelectionBar.Action> albumActions(Album album,Set<String> selection){
        boolean system=album.key.startsWith("media.");
        List<SelectionBar.Action> actions=new ArrayList<>();
        actions.add(new SelectionBar.Action(R.drawable.ic_selection_edit,R.string.pb_action_edit_title,
                ()->AlbumPresentation.edit(host,text(R.string.pb_home_edit_album_title),presentation.title(album.key,null,""),
                        false,name->{presentation.setTitle(album.key,null,name);reload();})));
        if(album.readable && (!system || album.count>0)){
            actions.add(new SelectionBar.Action(R.drawable.ic_home_photos,R.string.pb_action_change_cover,()->{
                host.endSelection();
                host.startActivity(new Intent(host,ExplorerActivity.class).putExtra("key",album.key)
                        .putExtra("label",album.title()).putExtra(AlbumPresentation.PICK_COVER,true));
            }));
        }
        actions.add(system?visibilityAction(List.of(album),presentation.hidden(album.key)):
                new SelectionBar.Action(R.drawable.ic_visual_unlink,R.string.pb_home_remove_album,()->removeImports(List.of(album))));
        if(album.readable){
            actions.add(new SelectionBar.Action(R.drawable.ic_visual_rename,R.string.pb_home_rename_folder,
                    ()->parentRequired(album,false)));
        }
        if(album.readable && (!system || album.count>0)){
            SelectionBar.Action delete=new SelectionBar.Action(R.drawable.ic_visual_delete,
                    system?R.string.pb_home_delete_album_photos:R.string.pb_action_delete,
                    system?()->deleteSystem(album,selection):()->parentRequired(album,true));
            if(system)actions.add(0,delete);
            else actions.add(delete);
        }
        return actions;
    }
    private void removeImports(List<Album> albums){
        boolean single=albums.size()==1;
        Set<String> keys=Set.copyOf(albumKeys(albums));
        String description=single?text(R.string.pb_home_remove_album_description,albums.get(0).title()):
                text(R.string.pb_selection_remove_imports_confirmation,albums.size());
        description+="\n\n"+text(R.string.pb_remove_retention);
        String title=text(single?R.string.pb_home_remove_album_title:R.string.pb_selection_remove_imports);
        String confirm=text(single?R.string.pb_home_remove_album:R.string.pb_selection_remove_imports);
        View explanation=new BrowseVisual.Diagram(host).row(R.drawable.ic_visual_unlink,0,description).scroll();
        AlbumPresentation.show(host,Appearance.dialog(host).setTitle(title)
                .setView(explanation).setNegativeButton(text(R.string.pb_action_cancel),null)
                .setPositiveButton(confirm,(d,w)->{
                    host.endSelection();
                    io.execute(()->{
                        Set<String> removed=new java.util.HashSet<>();
                        for(String key:keys)if(sources.forget(key))removed.add(key);
                        host.runOnUiThread(()->{
                            if(removed.size()!=keys.size())
                                Toast.makeText(host.getApplicationContext(),text(R.string.pb_remove_partial,
                                        removed.size(),keys.size()),Toast.LENGTH_LONG).show();
                            if(!active)return;
                            photos.customSourcesChanged();
                            List<Album> shown=adapter.importedAlbums(),remaining=new ArrayList<>(shown);
                            if(remaining.removeIf(item->removed.contains(item.key)))adapter.updateImported(shown,remaining);
                            loadForAccess(false);
                        });
                    });
                }));
    }
    private void parentRequired(Album album,boolean delete){
        String sourceName=album.sourceName();
        int title=delete?R.string.pb_home_delete_source_folder:R.string.pb_home_rename_source_folder;
        if(album.shareRoot()){
            AlbumPresentation.show(host,Appearance.dialog(host).setTitle(text(title))
                    .setView(new BrowseVisual.Diagram(host)
                            .row(R.drawable.ic_home_network,0,sourceName)
                            .row(R.drawable.ic_visual_alert,0,text(R.string.pb_visual_smb_manage_share)).scroll())
                    .setPositiveButton(text(R.string.pb_action_close),null));
            return;
        }
        View guide=new BrowseVisual.Diagram(host)
                .row(R.drawable.ic_home_folder,0,text(R.string.pb_visual_parent_folder))
                .row(R.drawable.ic_home_folder,1,sourceName)
                .row(R.drawable.ic_multiselect,2,text(R.string.pb_selection_hold_item))
                .row(0,0,text(R.string.pb_home_add_parent_first,sourceName)).scroll();
        AlbumPresentation.show(host,Appearance.dialog(host).setTitle(text(title)).setView(guide)
                .setNegativeButton(text(R.string.pb_action_back),null)
                .setPositiveButton(text(R.string.pb_home_add_source),(d,w)->host.showAddConnections()));
    }
    private void deleteSystem(Album album,Set<String> selection){
        if(askingDelete || host.albumDeletePending())return;
        if(android.os.Build.VERSION.SDK_INT<30 || sources.libraryAccess()!=Sources.LibraryAccess.FULL){
            AlbumPresentation.show(host,Appearance.dialog(host).setTitle(text(R.string.pb_home_delete_album_photos))
                    .setView(new BrowseVisual.Diagram(host)
                            .row(R.drawable.ic_home_photos,0,album.title())
                            .row(R.drawable.ic_multiselect,1,text(R.string.pb_selection_hold_item))
                            .row(0,0,text(R.string.pb_home_batch_delete_hint)).scroll())
                    .setPositiveButton(text(R.string.pb_home_open_album),(d,w)->host.openAlbum(album.key,album.title())).setNegativeButton(text(R.string.pb_action_cancel),null));return;
        }
        requestSystemDelete(selection,request->sources.prepareAlbumDeletion(List.of(album.key),request::add));
    }
    @FunctionalInterface
    private interface DeleteRequest { IntentSender prepare(PendingMediaDeletion request) throws java.io.IOException; }

    private void deleteHomePhotos(Set<String> selection,String source,List<Entry> items){
        if(!host.selectionMatches(selection))return;
        if(source==null){
            requestSystemDelete(selection,request->{
                IntentSender sender=sources.prepareSelectedHomeMediaDelete(items);
                for(Entry item:items){
                    HomePhotoId photo=HomePhotoId.unpack(item.id);
                    request.addHome(App.get(host),photo.source(),photo.id());
                }
                return sender;
            });
            return;
        }
        if(!sources.canOfferHomeDelete(source))return;
        List<Entry> originals=new ArrayList<>(items.size());
        StringBuilder names=new StringBuilder();
        for(Entry item:items){
            HomePhotoId photo=HomePhotoId.unpack(item.id);
            if(photo==null || !source.equals(photo.source()) || !item.isImage())return;
            originals.add(item.withIdentity(photo.id()));
            if(originals.size()<=5){
                if(names.length()>0)names.append('\n');
                if(item.relativeFolder!=null && !item.relativeFolder.isEmpty())names.append(item.relativeFolder).append('/');
                names.append(item.name);
            }
        }
        if(items.size()>5)names.append("\n…");
        AlbumPresentation.show(host,Appearance.dialog(host)
                .setTitle(text(R.string.pb_selection_delete_title,items.size()))
                .setMessage(text(R.string.pb_selection_delete_body,names.toString()))
                .setNegativeButton(text(R.string.pb_action_cancel),null)
                .setPositiveButton(text(R.string.pb_action_confirm_delete),(dialog,which)->{
                    if(host.selectionMatches(selection) && sources.canOfferHomeDelete(source))
                        host.deleteImportedPhotos(source,originals);
                }));
    }

    private void requestSystemDelete(Set<String> selection,DeleteRequest deletion){
        if(askingDelete || host.albumDeletePending())return;
        askingDelete=true;
        io.execute(()->{
            IntentSender sender=null;String error=null;
            PendingMediaDeletion requested=new PendingMediaDeletion();
            try{sender=deletion.prepare(requested);}
            catch(java.io.IOException failure){error=AppLanguage.error(failure,R.string.pb_home_batch_delete_error);}
            catch(RuntimeException failure){error=text(R.string.pb_home_batch_delete_rejected);}
            IntentSender request=sender;String message=error;
            host.runOnUiThread(()->{
                askingDelete=false;
                if(!active || host.isFinishing() || host.isDestroyed())return;
                if(!host.selectionMatches(selection))return;
                if(request!=null){
                    pendingMedia=requested;
                    host.confirmSystemAlbumDelete(request);
                    if(!host.albumDeletePending())pendingMedia=null;
                }
                else Toast.makeText(host,message==null?text(R.string.pb_home_batch_delete_error):message,Toast.LENGTH_LONG).show();
            });
        });
    }
    private void checkInterruptedEdit(){
        if(recoveryCheck || recoveryDialog!=null)return;
        recoveryCheck=true;
        io.execute(()->{
            PhotoExifRecovery pending=PhotoExifRecovery.pending(host);
            host.runOnUiThread(()->{
                recoveryCheck=false;
                if(pending==null || !active || host.isFinishing() || host.isDestroyed())return;
                String date=java.text.DateFormat.getDateTimeInstance().format(new java.util.Date(pending.timestamp()));
                recoveryDialog=Appearance.dialog(host).setTitle(text(R.string.pb_recovery_title))
                        .setMessage(text(R.string.pb_recovery_explain,date))
                        .setNegativeButton(text(R.string.pb_action_cancel),null)
                        .setPositiveButton(text(R.string.pb_recovery_export),(dialog,which)->{
                            recoveryCheck=true;
                            io.execute(()->{
                                int result;
                                try{pending.export(host);result=R.string.pb_recovery_done;}
                                catch(java.io.IOException | RuntimeException failure){result=R.string.pb_recovery_failed;}
                                int message=result;
                                host.runOnUiThread(()->{
                                    recoveryCheck=false;
                                    Toast.makeText(host.getApplicationContext(),text(message),Toast.LENGTH_LONG).show();
                                });
                            });
                        }).create();
                recoveryDialog.setOnDismissListener(d->recoveryDialog=null);
                recoveryDialog.show();
                Appearance.styleDialog(host,recoveryDialog);
            });
        });
    }

    void resume() {
        active=true;
        catalog.listenLibrary(mediaChanges);
        checkInterruptedEdit();
        catalog.listen(scanChanges);
        photos.permissionsChanged();
        presentationChanged();
        loadForAccess(false);
    }
    void pause() {
        if(sortDialog!=null){sortDialog.dismiss();sortDialog=null;}
        rememberAnchor();
        active=false;version++;
        photos.pause();
        catalog.unlistenLibrary(mediaChanges);
        catalog.unlisten(scanChanges);
        removeCallbacks(updateCounts);scanUpdatePending=false;scanUpdateAgain=false;
    }
    void permissionsChanged() {
        photos.permissionsChanged();
        loadForAccess(true);
    }
    void systemDeleteFinished(boolean approved){
        PendingMediaDeletion requested=pendingMedia;
        pendingMedia=null;
        if(!approved)return;
        // RESULT_OK applies only to the exact URIs submitted, never to later album additions.
        if(requested!=null){
            App app=App.get(host);
            io.execute(()->requested.reconcile(app));
        }
        photos.systemPhotosChanged();
        loadForAccess(false);
    }
    void close(){
        if(recoveryDialog!=null)recoveryDialog.dismiss();
        photos.close();
    }

    private void mediaChanged(){
        photos.systemPhotosChanged();
        if(traversal()){
            updateAccess();
            updateListVisibility();
        }else reload();
    }
    private void loadForAccess(boolean permissionResult) {
        if(!active)return;
        // Returning from the permission picker can revoke previously visible thumbnails.
        rememberAnchor();
        // A traversal tab can stay active while an album grid is retained off screen.
        // Remove revoked covers from that snapshot before it can be shown again.
        List<Album> old=adapter.importedAlbums(),filtered=null;
        for(int i=0;i<old.size();i++){
            Album album=old.get(i);
            if(!album.readable || photos.readableImports().contains(album.key))continue;
            if(filtered==null)filtered=new ArrayList<>(old);
            filtered.set(i,Album.restricted(album.key,album.name,album.displayTitle));
        }
        if(filtered!=null)adapter.updateImported(old,filtered);
        albumsNeedAccessCheck=traversal();
        rebuildingAccess=!traversal();
        updateAccess();
        updateListVisibility();
        if(permissionResult)sources.invalidateSystemAlbums();
        reload();
    }
    private void updateListVisibility(){
        // System permission can invalidate old media. Imported albums use their own grants.
        boolean traverse=traversal();
        list.setVisibility(traverse?GONE:rebuildingAccess && (section==0 || !adapter.loaded())?INVISIBLE:VISIBLE);
        photos.show(section==0,traverse,active && pageVisible,
                section!=0 || mediaAccess()!=Sources.LibraryAccess.NONE,favoritesOpen());
    }

    private Sources.LibraryAccess mediaAccess(){return traversal()?sources.libraryAccess():sources.explorerLibraryAccess();}

    private void updateAccess(){
        Sources.LibraryAccess permission=mediaAccess();
        boolean missing=permission==Sources.LibraryAccess.NONE;
        permissionArea.setVisibility(section==0 && missing?VISIBLE:GONE);
        manageBar.setVisibility(section==0 && permission==Sources.LibraryAccess.PARTIAL?VISIBLE:GONE);
        boolean videos=!traversal() && sources.showSystemVideos();
        String breakdown=videos?text(R.string.pb_visual_access_photos,accessLabel(sources.libraryAccess()))
                +"\n"+text(R.string.pb_visual_access_videos,accessLabel(sources.videoAccess())):"";
        for(TextView summary:new TextView[]{partialMediaStatus,noMediaStatus}){
            summary.setText(breakdown);
            summary.setVisibility(videos?VISIBLE:GONE);
        }
        requestAccess.setText(videos?text(R.string.pb_home_grant_media):text(R.string.pb_home_grant_photos));
        manageAccess.setText(videos?text(R.string.pb_home_manage_media):text(R.string.pb_home_manage_photos));
        adapter.systemAccessRequired(missing);
        updateInsets();
    }
    private String accessLabel(Sources.LibraryAccess access){
        return text(switch(access){
            case FULL->R.string.pb_visual_access_full;
            case PARTIAL->R.string.pb_visual_access_limited;
            case NONE->R.string.pb_visual_access_none;
        });
    }
    private void updateInsets(){
        boolean prompt=manageBar.getVisibility()==VISIBLE;
        LayoutParams params=(LayoutParams)manageBar.getLayoutParams();
        int margin=prompt?topInset:0;
        boolean grid=traversal()?prefs.homeFeedGrid(section==0):"albums".equals(prefs.home());
        int horizontal=space(3+(grid?LibraryFrame.CONTENT_GUTTER_DP:0));
        if(params.topMargin!=margin || params.getMarginStart()!=horizontal){
            params.topMargin=margin;
            params.setMarginStart(horizontal);
            manageBar.setLayoutParams(params);
        }
        if(permissionArea.getPaddingTop()!=topInset || permissionArea.getPaddingBottom()!=bottomInset)
            permissionArea.setPadding(0,topInset,0,bottomInset);
        list.setPadding(0,prompt?0:topInset,0,bottomInset);
        photos.insets(prompt?0:topInset,bottomInset);
    }
    void save(Bundle state) {
        rememberAnchor();
        if(host.albumDeletePending() && pendingMedia!=null)pendingMedia.save(state);
        state.putBoolean("shelf.favorites",showFavorites);
        photos.save(state);
        state.putBoolean("shelf.showHidden",showingHidden);
        for(int i=0;i<2;i++){
            state.putString("shelf.anchor."+i,anchorKey[i]);
            state.putInt("shelf.anchorTop."+i,anchorTop[i]);
            state.putInt("shelf.fallback."+i,fallbackPosition[i]);
        }
    }
    private void rememberAnchor() {
        if(adapter.filtering() || !list.isShown() || list.hasPendingAdapterUpdates() || !adapter.loaded())return;
        int position=layout.findFirstVisibleItemPosition();
        if(position<0 || position>=adapter.getItemCount())return;
        View view=layout.findViewByPosition(position);
        if(view==null)return;
        anchorKey[section]=adapter.keyAt(position);
        fallbackPosition[section]=position;
        anchorTop[section]=layout.getDecoratedTop(view)-list.getPaddingTop();
    }
    private void restoreAnchor() {
        if(adapter.filtering() || anchorKey[section]==null || !adapter.loaded())return;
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
        boolean collectStats=listStats || presentation.shelfOrder(false).usesStats();
        boolean includeVideos=sources.showSystemVideos();
        io.execute(()->{
            List<Album> next=null;
            try{
                for(int i=0;i<old.size() && request==version;i++){
                    Album album=old.get(i);
                    if(!album.readable)continue;
                    Catalog.State scan=catalog.state(album.key);
                    if(scan==null || scan.revision==album.revision)continue;
                    if(next==null)next=new ArrayList<>(old);
                    var preview=catalog.indexedAlbumPreview(album.key,presentation.cover(album.key,null),includeVideos);
                    AlbumStats stats=scan.scanning || scan.capturePending?album.stats:null;
                    if(collectStats && stats==null)stats=catalog.indexedAlbumStats(album.key);
                    next.set(i,new Album(album.key,album.name,album.location,preview.photos(),preview.videos(),preview.cover(),scan.generation,
                            scan.revision,album.displayTitle,stats,album.sourceType));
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
        if(!active || traversal())return;
        int request=++version;
        boolean showHidden=showingHidden;
        boolean collectStats=listStats || presentation.shelfOrder(false).usesStats();
        boolean includeVideos=sources.showSystemVideos();
        loadedWithVideos=includeVideos;
        Map<String,Album> previous=new HashMap<>();
        for(Album album:adapter.importedAlbums())previous.put(album.key,album);
        io.execute(()->{
            if(request!=version)return;
            List<Album> system=new ArrayList<>(), imported=new ArrayList<>();
            boolean systemFailed=false,importFailed=false;
            int hidden=0;
            try{
                for(SystemAlbum bucket:sources.systemAlbums()){
                    if(request!=version)return;
                    boolean filtered=presentation.hidden(bucket.key);
                    if(filtered)hidden++;
                    if(filtered!=showHidden)continue;
                    Entry cover=catalog.systemCover(bucket.key,presentation.cover(bucket.key,null),bucket.cover);
                    system.add(new Album(bucket.key,bucket.label(),bucket.volume+" / "+bucket.directory,
                            bucket.count,bucket.videoCount,cover,coverEpoch,-1,presentation.title(bucket.key,null,null),bucket.stats));
                }
            }catch(Exception failure){systemFailed=true;}
            try{
                var readable=new java.util.HashSet<>(sources.homeReadableKeys());
                for(String key:sources.keys()){
                    if(request!=version)return;
                    if(!readable.contains(key)){
                        imported.add(Album.restricted(key,text(R.string.pb_source_local),presentation.title(key,null,null)));
                        continue;
                    }
                    String name=sources.label(key);
                    String location=key.startsWith("smb.") ? name : sources.location(key);
                    Catalog.State scan=catalog.state(key);
                    var preview=catalog.indexedAlbumPreview(key,presentation.cover(key,null),includeVideos);
                    long revision=scan==null?-1:scan.revision;
                    Album old=previous.get(key);
                    AlbumStats stats=old!=null && (old.revision==revision || scan!=null && (scan.scanning || scan.capturePending))?old.stats:null;
                    if(collectStats && stats==null)stats=catalog.indexedAlbumStats(key);
                    imported.add(new Album(key,name,location,preview.photos(),preview.videos(),preview.cover(),scan==null?coverEpoch:scan.generation,
                            revision,presentation.title(key,null,null),stats,sources.importedTypeLabel(key)));
                }
            }catch(RuntimeException failure){importFailed=true;}
            int favoriteCount=0;
            try{favoriteCount=catalog.explorerCount(Catalog.FAVORITES,null,true,true);}
            catch(RuntimeException unavailable){importFailed=true;}
            int count=favoriteCount;
            boolean retrySystem=systemFailed,retryImport=importFailed;
            int hiddenCount=hidden;
            host.runOnUiThread(()->{
                if(!active || version!=request)return;
                rememberAnchor();
                adapter.hiddenAlbums(hiddenCount,showHidden);
                adapter.favorites(count);
                adapter.replace(system,imported,retrySystem,retryImport);
                rebuildingAccess=false;
                updateListVisibility();
                restoreAnchor();
                queueScanUpdate();
            });
        });
    }
}
