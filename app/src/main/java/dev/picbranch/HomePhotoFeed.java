package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.OperationCanceledException;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.Entry;
import dev.picbranch.core.PhotoTimeline;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.source.Sources;
import dev.picbranch.source.MediaAlbumSource;
import dev.picbranch.ui.GalleryActivity;
import dev.picbranch.ui.PageWindow;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

/** Reuses the explorer's paged media rows in the two source tabs. */
final class HomePhotoFeed extends FrameLayout {
    private final MainActivity host;
    private final Catalog catalog;
    private final Sources sources;
    private final SelectionFileActions fileActions;
    private final Prefs prefs;
    private final AlbumPresentation presentation;
    private final ExplorerDisplay display;
    private final UiSpacing spacing;
    private final ExecutorService reader=Executors.newSingleThreadExecutor();
    private final Pane system,custom,favorites;
    private boolean included;
    private Pane selected;
    private AlertDialog sortDialog;
    private Sources.LibraryAccess previousAccess=Sources.LibraryAccess.NONE;
    private Set<String> readableImports=Set.of();
    private List<String> previousImports=List.of();

    HomePhotoFeed(MainActivity host,Bundle state){
        super(host);
        fileActions=new SelectionFileActions(host);
        this.host=host;
        catalog=App.get(host).catalog();
        sources=App.get(host).sources();
        prefs=new Prefs(host);
        presentation=new AlbumPresentation(host);
        display=new ExplorerDisplay(host);
        spacing=UiSpacing.get(host);
        system=new Pane(Catalog.SYSTEM_FEED,state);
        custom=new Pane(Catalog.CUSTOM_FEED,state);
        favorites=new Pane(Catalog.FAVORITES,state);
        favorites.setVisibility(GONE);
        addView(favorites,-1,-1);
        selected=system;
        addView(system,-1,-1);
        addView(custom,-1,-1);
        setVisibility(GONE);
    }

    void show(boolean systemTab,boolean visible,boolean active,boolean permission,boolean showingFavorites){
        if(included!=prefs.includeFavorites()){included=prefs.includeFavorites();custom.stop(true);}
        Pane next=systemTab?system:showingFavorites?favorites:custom;
        if(selected!=next || !visible)selected.stop(false);
        selected=next;
        system.setVisibility(systemTab?VISIBLE:GONE);
        custom.setVisibility(next==custom?VISIBLE:GONE);
        favorites.setVisibility(next==favorites?VISIBLE:GONE);
        setVisibility(visible && permission?VISIBLE:GONE);
        if(visible && permission && active){
            if(!systemTab && !selected.active)customSourcesChanged();
            selected.start();
        }else selected.stop(systemTab && !permission);
    }

    void permissionsChanged(){
        var access=sources.libraryAccess();
        // A partial grant can change even when Android still reports PARTIAL on resume.
        if(access!=Sources.LibraryAccess.FULL || previousAccess!=access)systemPhotosChanged();
        favoritesChanged();
        previousAccess=access;
        customSourcesChanged();
    }

    void customSourcesChanged(){
        var imports=sources.homeReadableKeys();
        if(!previousImports.equals(imports)){
            custom.stop(true);
            favorites.stop(true);
            var removed=new java.util.HashSet<>(previousImports);
            readableImports=new java.util.HashSet<>(imports);
            removed.removeAll(readableImports);
            for(String key:removed)catalog.invalidateImport(key);
            if(!removed.isEmpty())host.importsRemoved(removed);
        }
        previousImports=imports;
    }

    Set<String> readableImports(){return readableImports;}

    void favoritesChanged(){
        favorites.stop(true);
        if(included)custom.stop(true);
    }
    void systemPhotosChanged(){system.stop(true);favoritesChanged();}

    void presentationChanged(){system.configure();custom.configure();favorites.configure();}

    void search(String value){selected.search(value.trim());}

    void selectionChanged(boolean active){
        selected.restoreLocated=null;
        selected.adapter.selectionChanged(active);
        if(active)selected.selectedItems.keySet().removeIf(key->!host.selectionContains(key));
        else selected.selectedItems.clear();
    }
    List<SelectionBar.Action> selectionActions(Set<String> keys,BiConsumer<String,List<Entry>> delete){
        if(keys.isEmpty() || !selected.selectedItems.keySet().containsAll(keys))return List.of();
        Pane pane=selected;
        List<Entry> items=pane.selectedItems.values().stream().filter(item->keys.contains(item.id)).collect(Collectors.toList());
        List<SelectionBar.Action> actions=new ArrayList<>();
        if(pane.systemTab){
            if(android.os.Build.VERSION.SDK_INT>=30 && sources.libraryAccess()!=Sources.LibraryAccess.NONE)
                actions.add(new SelectionBar.Action(R.drawable.ic_visual_delete,R.string.pb_action_delete,()->delete.accept(null,items)));
        }
        HomePhotoId first=HomePhotoId.unpack(items.get(0).id);
        if(first!=null && (MediaAlbumSource.isMedia(first.source()) || sources.canWriteImport(first.source()))
                && items.stream().allMatch(item->{
            HomePhotoId photo=HomePhotoId.unpack(item.id);
            return photo!=null && first.source().equals(photo.source());
        })){
            if(!pane.systemTab && !MediaAlbumSource.isMedia(first.source()))
                actions.add(new SelectionBar.Action(R.drawable.ic_visual_delete,R.string.pb_action_delete,
                        ()->delete.accept(first.source(),items)));
            List<Entry> originals=items.stream()
                    .map(item->item.withIdentity(HomePhotoId.unpack(item.id).id())).collect(Collectors.toList());
            actions.addAll(0,fileActions.actions(first.source(),originals,()->host.selectionMatches(keys),host::changeHomePhotos));
        }
        FavoriteSelection.add(actions,host,prefs,pane.key,items,()->host.selectionMatches(keys),host::finishFavorites);
        SelectionPhotos.add(actions,host,pane.key,items,()->host.selectionMatches(keys));
        SelectionLocation.add(actions,host,pane.key,items,()->host.selectionMatches(keys),()->
                host.afterLocation(()->{if(pane==selected) pane.restoreLocated=items.get(0);}));
        if(SelectionPlayback.canQueue(items))actions.add(new SelectionBar.Action(R.drawable.ic_selection_queue,
                R.string.pb_playlist_add,()->{
                    if(host.selectionMatches(keys)){
                        PlaylistActions.add(host,pane.key,items,()->host.selectionMatches(keys),host::endSelection);
                    }
                }));
        return actions;
    }

    void insets(int top,int bottom){system.insets(top,bottom);custom.insets(top,bottom);favorites.insets(top,bottom);}

    void listen(RecyclerView.OnScrollListener listener){
        system.list.addOnScrollListener(listener);
        custom.list.addOnScrollListener(listener);
        favorites.list.addOnScrollListener(listener);
    }

    void save(Bundle state){system.save(state);custom.save(state);favorites.save(state);}

    void pause(){
        selected.stop(false);
        if(sortDialog!=null){sortDialog.dismiss();sortDialog=null;}
    }

    void close(){fileActions.close();pause();system.close();custom.close();favorites.close();reader.shutdownNow();}

    AlbumPresentation.Order order(boolean systemTab){
        String key=systemTab?Catalog.SYSTEM_FEED:Catalog.CUSTOM_FEED;
        return new AlbumPresentation.Order(presentation.order(key),presentation.descending(key));
    }

    void showSort(){
        if(sortDialog!=null && sortDialog.isShowing())return;
        Pane pane=selected;
        var order=presentation.order(pane.key);
        boolean wasGrouped=prefs.timeline(pane.systemTab);
        boolean wasDescending=presentation.descending(pane.key);
        List<BrowseOrder> fields=List.of(BrowseOrder.TAKEN,BrowseOrder.NAME,BrowseOrder.MODIFIED,BrowseOrder.SIZE);
        sortDialog=SortDialog.showInline(host,text(R.string.pb_sort_title),fields.stream().map(BrowseOrder::label).collect(Collectors.toList()),
                fields,fields.indexOf(order),wasDescending,prefs,pane.systemTab,(index,descending)->{
                    presentation.sort(pane.key,fields.get(index),descending);
                    if(selected==pane)host.showHomeSort(fields.get(index).label(),descending);
                    boolean headersOnly=wasGrouped!=prefs.timeline(pane.systemTab)
                            && fields.get(index)==order && descending==wasDescending;
                    pane.orderChanged(headersOnly);
                });
    }

    private record Anchor(String id,int position,int offset,boolean header){
        private static final Anchor START=new Anchor(null,0,0,true);

        static Anchor restore(Bundle state,String key){
            return new Anchor(state.getString(key+".anchor"),state.getInt(key+".position"),state.getInt(key+".offset"),state.getBoolean(key+".header",true));
        }

        void save(Bundle state,String key){
            state.putString(key+".anchor",id);
            state.putBoolean(key+".header",header);
            state.putInt(key+".position",position);
            state.putInt(key+".offset",offset);
        }
    }

    private final class Pane extends FrameLayout {
        private final boolean systemTab;
        private final String key;
        private final MediaRecyclerView list;
        private final GridLayoutManager layout;
        private final ExplorerRows adapter;
        private final Map<String,Entry> selectedItems=new LinkedHashMap<>();
        private Entry restoreLocated;
        private final Button message;
        private final TextView scanStatus;
        private boolean showingBack;
        private final GridThumbnailSpacing edges=new GridThumbnailSpacing();
        private final ExplorerListSpacing gaps=new ExplorerListSpacing();
        private final Runnable changed=this::schedule;
        private final Runnable read=this::read;
        private PageWindow window;
        private CancellationSignal loading;
        private boolean active,again,posted,grid,lastReadFailed;
        private int topInset,bottomInset,scrollRevision;
        private String query="",anchoredQuery="";
        private Anchor browseAnchor=Anchor.START,searchAnchor=Anchor.START;
        private long revision=Long.MIN_VALUE;

        Pane(String key,Bundle state){
            super(host);
            this.systemTab=Catalog.SYSTEM_FEED.equals(key);
            this.key=key;
            grid=prefs.homeFeedGrid(systemTab);
            if(state!=null){
                browseAnchor=Anchor.restore(state,key);
                anchoredQuery=state.getString(key+".query","");
                if(!anchoredQuery.isEmpty())searchAnchor=Anchor.restore(state,key+".search");
            }
            list=new MediaRecyclerView(host,()->scrollRevision++);
            list.setId(systemTab?R.id.pb_home_system_feed:Catalog.FAVORITES.equals(key)?R.id.pb_home_favorites_feed:R.id.pb_home_custom_feed);
            list.setClipToPadding(false);
            list.setItemAnimator(null);
            layout=new MediaGridLayoutManager(host,1);
            list.setLayoutManager(layout);
            list.addItemDecoration(edges);
            list.addItemDecoration(gaps);
            adapter=new ExplorerRows(host,key,presentation,catalog,()->{
                Catalog.State stateNow=catalog.state(key);
                return stateNow==null?0:stateNow.generation;
            },!grid,false,this::open,this::toggleRange,
                    entry->host.selectionContains(entry.id));
            adapter.bindTimeline(layout);
            new GridPinch(list,layout,adapter::pinchKey,columns->{
                scrollRevision++;
                display.setThumbnailColumns(columns);
                presentationChanged();
            });
            list.setAdapter(adapter);
            list.addOnScrollListener(new RecyclerView.OnScrollListener(){
                @Override public void onScrollStateChanged(RecyclerView view,int state){
                    if(state==RecyclerView.SCROLL_STATE_DRAGGING)scrollRevision++;
                }
                @Override public void onScrolled(RecyclerView view,int dx,int dy){
                    // Layout can report (0,0) when a new window changes the visible range.
                    if(dx!=0 || dy!=0)scrollRevision++;
                }
            });
            addView(list,-1,-1);
            message=new Button(host,null,android.R.attr.borderlessButtonStyle);
            message.setAllCaps(false);
            message.setTextColor(host.ink(R.color.pb_secondary));
            message.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
            var placement=new LayoutParams(-2,-2,Gravity.CENTER);
            addView(message,placement);
            scanStatus=BrowseVisual.scanStatus(host,R.id.pb_visual_home_scan);
            if(Catalog.FAVORITES.equals(key)){
                scanStatus.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,oright,ob)->syncListPadding());
            }
            addView(scanStatus);
            configure();
            newWindow();
        }

        void configure(){
            boolean nextGrid=prefs.homeFeedGrid(systemTab);
            if(nextGrid!=grid){
                remember();
                grid=nextGrid;
                adapter.listMode(!grid);
                if(window!=null && window.size()>0){
                    Anchor anchor=currentAnchor();
                    layout.scrollToPositionWithOffset(adapter.timeline().row(Math.min(anchor.position(),window.size()-1),anchor.header()),anchor.offset());
                }
            }
            list.setContentDescription(text(grid?R.string.pb_explorer_grid_description:R.string.pb_explorer_list_description));
            layout.setSpanCount(grid?display.thumbnailColumns():1);
            adapter.displayOptions(display,display.density(),display.thumbnailRatio(),display.thumbnailSpacing());
            edges.configure(list,grid?display.thumbnailSpacing():null);
            gaps.configure(list,spacing,grid?null:display.density());
        }

        void start(){
            if(active)return;
            active=true;
            revision=Long.MIN_VALUE;
            catalog.listen(changed);
            window.resumeReads();
            showMessage(false);
            read();
            catalog.enter(key);
        }

        void stop(boolean clear){
            if(active){
                restoreLocated=null;
                remember();
                list.stopScroll();
                active=false;
                catalog.unlisten(changed);
                removeCallbacks(read);
                posted=again=false;
                cancelRead();
                adapter.cancelTouches();
                window.pauseReads();
            }
            if(clear && window.size()>0)newWindow();
        }

        private void cancelRead(){if(loading!=null){loading.cancel();loading=null;}}

        void close(){window.close();adapter.closeFolderPreviews();}

        private void newWindow(){
            cancelRead();
            if(window!=null)window.close();
            String filter=query;
            BrowseOrder order=presentation.order(key);
            boolean descending=presentation.descending(key);
            window=new PageWindow((first,limit,signal)->catalog.explorerPage(key,null,true,false,order,descending,first,limit,filter,signal),
                    adapter::pageChanged);
            adapter.window(window,true);
            adapter.scrollDates(order);
        }

        void search(String value){
            if(query.equals(value))return;
            restoreLocated=null;
            remember();
            list.stopScroll();
            query=value;
            if(!query.equals(anchoredQuery)){
                anchoredQuery=query;
                searchAnchor=Anchor.START;
            }
            newWindow();
            if(active)read();
        }

        void orderChanged(boolean headersOnly){
            list.stopScroll();
            if(headersOnly){
                remember();
                Anchor anchor=currentAnchor();
                setCurrentAnchor(new Anchor(anchor.id(),anchor.position(),anchor.offset(),true));
            }else setCurrentAnchor(Anchor.START);
            newWindow();
            if(active)read();
        }

        private void schedule(){
            if(!active)return;
            Catalog.State state=catalog.state(key);
            if(state==null || state.revision==revision)return;
            revision=state.revision;
            showMessage(lastReadFailed);
            if(loading!=null){again=true;return;}
            if(!posted){posted=true;postDelayed(read,120);}
        }

        private void read(){
            posted=false;
            if(!active)return;
            if(loading!=null){again=true;return;}
            remember();
            CancellationSignal signal=new CancellationSignal();
            loading=signal;
            String filter=query;
            Entry returning=restoreLocated;
            Anchor anchor=currentAnchor();
            int scroll=scrollRevision;
            boolean idle=list.idleForRestore();
            BrowseOrder order=presentation.order(key);
            boolean descending=presentation.descending(key);
            reader.execute(()->{
                try{
                    boolean grouped=prefs.timeline(systemTab) && (!systemTab || sources.libraryAccess()!=Sources.LibraryAccess.NONE);
                    PhotoTimeline days=!grouped?PhotoTimeline.NONE:systemTab
                            ?sources.homeSystemPhotos().timeline(order,descending,filter,signal)
                            :catalog.homeTimeline(key,order,descending,filter,signal);
                    int total=grouped?days.count:catalog.explorerCount(key,null,true,false,filter,signal);
                    int next=total==0?0:Math.min(anchor.position(),total-1);
                    int start=next/PageWindow.BLOCK*PageWindow.BLOCK;
                    List<Entry> loaded=total==0?List.of():catalog.explorerPage(key,null,true,false,order,descending,
                            start,PageWindow.BLOCK,filter,signal);
                    if(total>0 && anchor.id()!=null){
                        int located=-1;
                        for(int i=0;i<loaded.size() && start+i<total;i++){
                            if(anchor.id().equals(loaded.get(i).id)){located=start+i;break;}
                        }
                        if(located<0){
                            signal.throwIfCanceled();
                            located=catalog.explorerPosition(key,null,true,false,order,descending,anchor.id(),false,filter,signal);
                            if(located>=0){
                                located=Math.min(located,total-1);
                                start=located/PageWindow.BLOCK*PageWindow.BLOCK;
                                loaded=catalog.explorerPage(key,null,true,false,order,descending,start,PageWindow.BLOCK,filter,signal);
                            }
                        }
                        if(located>=0)next=located;
                    }
                    int first=start;
                    List<Entry> page=loaded;
                    Entry rechecked=SelectionLocation.revalidate(returning,page,()->{
                        if(total==0 || signal.isCanceled())return null;
                        int position=catalog.explorerPosition(key,null,true,false,order,descending,returning.id,false,filter,signal);
                        if(position<0 || position>=total || signal.isCanceled())return null;
                        List<Entry> one=catalog.explorerPage(key,null,true,false,order,descending,position,1,filter,signal);
                        return one.isEmpty()?null:one.get(0);
                    });
                    int restore=next;
                    host.runOnUiThread(()->{
                        if(!active || loading!=signal)return;
                        adapter.scrollDates(order);
                        boolean same=adapter.replace(total,first,page,days);
                        if(returning!=null && returning==restoreLocated){
                            restoreLocated=null;
                            if(rechecked!=null && host.canRestoreLocatedPhoto())toggleRange(List.of(rechecked));
                        }
                        if(total>0 && !same && idle && scroll==scrollRevision
                                && list.idleForRestore())
                            layout.scrollToPositionWithOffset(days.row(restore,anchor.header()),anchor.offset());
                        showMessage(false);
                        finishRead();
                    });
                }catch(OperationCanceledException cancelled){
                    host.runOnUiThread(()->{if(active && loading==signal)finishRead();});
                }catch(java.io.IOException | RuntimeException failure){
                    host.runOnUiThread(()->{if(active && loading==signal){showMessage(true);finishRead();}});
                }
            });
        }

        private void finishRead(){
            loading=null;
            if(again){again=false;posted=true;postOnAnimation(read);}
        }

        private void showMessage(boolean failed){
            lastReadFailed=failed;
            Catalog.State state=catalog.state(key);
            showScanStatus(failed?null:state);
            if(window.size()>0 && !failed){message.setVisibility(GONE);return;}
            boolean add=!failed && Catalog.CUSTOM_FEED.equals(key) && !included && sources.keys().isEmpty();
            boolean incomplete=!failed && !add && state!=null && !state.complete && !state.scanning;
            boolean refresh=incomplete && !state.capturePending;
            int label=failed?R.string.pb_explorer_retry:add?R.string.pb_home_add_source:
                    incomplete?BrowseVisual.scanLabel(state):state==null || state.scanning?R.string.pb_explorer_loading:
                    !query.isEmpty()?BrowseVisual.emptySearch(state,query,true):Catalog.FAVORITES.equals(key)?R.string.pb_empty_favorites:R.string.pb_home_feed_empty;
            int icon=failed?R.drawable.ic_explorer_refresh:add?R.drawable.ic_visual_folder_add:
                    incomplete?BrowseVisual.scanIcon(state):state==null || state.scanning?0:
                    query.isEmpty()?R.drawable.ic_home_folder:R.drawable.ic_search;
            message.setText(text(label));
            BrowseVisual.icon(message,icon);
            message.setOnClickListener(failed?v->read():add?v->host.showAddConnections():refresh?v->refreshIfCurrent():null);
            message.setClickable(failed || add || refresh);
            message.setFocusable(failed || add || refresh);
            message.setVisibility(VISIBLE);
        }

        private void showScanStatus(Catalog.State state){
            int label=BrowseVisual.scanLabel(state);
            boolean back=Catalog.FAVORITES.equals(key) && (label==0 || window.size()==0);
            if(showingBack!=back){
                showingBack=back;
                LayoutParams position=(LayoutParams)scanStatus.getLayoutParams();
                position.gravity=back?Gravity.TOP|Gravity.START:Gravity.BOTTOM|Gravity.LEFT;
                position.width=back?-1:-2;
                scanStatus.setMinHeight(back?Math.round(48*getResources().getDisplayMetrics().density):0);
                scanStatus.setLayoutParams(position);
                syncListPadding();
            }
            if(back){
                scanStatus.setText(text(R.string.pb_favorites));
                scanStatus.setContentDescription(text(R.string.pb_favorites)+" · "+text(R.string.pb_action_back));
                scanStatus.setGravity(Gravity.CENTER_VERTICAL);
                BrowseVisual.icon(scanStatus,R.drawable.ic_explorer_back);
                scanStatus.setOnClickListener(v->host.onBackPressed());
                scanStatus.setFocusable(true);
                scanStatus.setTooltipText(text(R.string.pb_action_back));
                scanStatus.setVisibility(VISIBLE);
                syncListPadding();
                return;
            }
            scanStatus.setContentDescription(null);
            if(label==0 || window.size()==0){
                scanStatus.setVisibility(GONE);
                syncListPadding();
                return;
            }
            String messageText=text(label);
            if(!messageText.contentEquals(scanStatus.getText())){
                scanStatus.setText(messageText);
                BrowseVisual.icon(scanStatus,BrowseVisual.scanIcon(state));
            }
            scanStatus.setVisibility(VISIBLE);
            boolean refresh=state!=null && !state.scanning && !state.complete && !state.capturePending;
            scanStatus.setOnClickListener(refresh?v->refreshIfCurrent():null);
            scanStatus.setClickable(refresh);
            scanStatus.setFocusable(refresh);
            scanStatus.setTooltipText(refresh?text(R.string.pb_action_refresh):null);
        }

        private void refreshIfCurrent(){
            if(active && selected==this)catalog.refresh(key);
        }

        private void remember(){
            if(!isShown() || window.size()==0 || list.hasPendingAdapterUpdates())return;
            int position=layout.findFirstVisibleItemPosition();
            View first=layout.findViewByPosition(position);
            if(first==null)return;
            int media=adapter.timeline().media(position);
            Entry entry=window.peek(media);
            setCurrentAnchor(new Anchor(entry==null?null:entry.id,media,layout.getDecoratedTop(first)-list.getPaddingTop(),
                    adapter.timeline().header(position) || position==0 && adapter.timeline().headers()==0));
        }

        private Anchor currentAnchor(){return query.isEmpty()?browseAnchor:searchAnchor;}

        private void setCurrentAnchor(Anchor anchor){
            if(query.isEmpty())browseAnchor=anchor;
            else searchAnchor=anchor;
        }

        void insets(int top,int bottom){
            if(topInset==top && bottomInset==bottom)return;
            topInset=top;bottomInset=bottom;
            LayoutParams position=(LayoutParams)scanStatus.getLayoutParams();
            position.topMargin=Catalog.FAVORITES.equals(key)?top:0;
            position.bottomMargin=bottom+space(8);
            scanStatus.setLayoutParams(position);
            syncListPadding();
        }

        private int space(int n){return spacing.px(host,n);}

        private void syncListPadding(){
            int top=topInset+(showingBack && scanStatus.isShown()?scanStatus.getHeight():0);
            if(list.getPaddingTop()!=top || list.getPaddingBottom()!=bottomInset)list.setPadding(0,top,0,bottomInset);
        }

        void save(Bundle state){
            remember();
            browseAnchor.save(state,key);
            if(!anchoredQuery.isEmpty()){
                state.putString(key+".query",anchoredQuery);
                searchAnchor.save(state,key+".search");
            }
        }

        private void toggleRange(List<Entry> entries){
            if(!active || selected!=this || !host.canSelectPhotos())return;
            for(Entry entry:entries){
                if(host.selectionContains(entry.id))selectedItems.remove(entry.id);
                else selectedItems.put(entry.id,entry);
            }
            host.togglePhotos(entries);
        }

        private void open(Entry entry){
            if(!active)return;
            if(entry.isVideo()){
                HomePhotoId item=HomePhotoId.unpack(entry.id);
                if(item!=null)host.startActivity(dev.picbranch.ui.VideoActivity.openIntent(host,item.source(),entry.withIdentity(item.id())));
                return;
            }
            if(!entry.isImage())return;
            host.startActivity(new Intent(host,GalleryActivity.class).putExtra("key",key)
                    .putExtra("label",text(Catalog.FAVORITES.equals(key)?R.string.pb_favorites:R.string.pb_home_all_photos)).putExtra("openId",entry.id)
                    .putExtra("fromExplorer",true).putExtra(AlbumPresentation.SORT,presentation.order(key).name())
                    .putExtra(AlbumPresentation.DESC,presentation.descending(key)).putExtra(Catalog.HOME_SEARCH,query));
        }
    }
}
