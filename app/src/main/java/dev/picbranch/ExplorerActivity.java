package dev.picbranch;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.IntentSender;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.SystemClock;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.core.Entry;
import dev.picbranch.core.PhotoSearch;
import dev.picbranch.core.PhotoTimeline;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.source.MediaAlbumSource;
import dev.picbranch.source.Sources;
import dev.picbranch.ui.GalleryActivity;
import dev.picbranch.ui.PageWindow;
import dev.picbranch.ui.VideoActivity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** The same album browser is used from both presentations of the shelf. */
public final class ExplorerActivity extends BranchActivity {
    private static final int WRITE_PHOTO=41, DELETE_PERMISSION=42, DELETE_SELECTION=43, CHANGE_SELECTION=44;
    private static final String DISPLAY_DRAFT="explorerDisplayDraft";
    private static final long LIVE_READ_INTERVAL_MS=160;
    private static final long DELETE_FEEDBACK_MS=3000;
    private final ArrayList<Folder> trail=new ArrayList<>();
    private final ThreadPoolExecutor loader=new ThreadPoolExecutor(1,1,5,TimeUnit.SECONDS,new LinkedBlockingQueue<>());
    private final Runnable changed=this::catalogChanged;
    private final Runnable read=this::readDirectory;
    private final GridThumbnailSpacing thumbnailEdges=new GridThumbnailSpacing();
    private final ExplorerListSpacing listSpacing=new ExplorerListSpacing();
    private final BrowseSelection selection=new BrowseSelection();
    private ExplorerSelectionState pendingSelection;
    private final LinkedHashMap<String,Entry> selectedEntries=new LinkedHashMap<>();
    private Catalog catalog;
    private Prefs prefs;
    private UiSpacing uiSpacing;
    private ExplorerDisplay display;
    private AlbumPresentation presentation;
    private BrowseOrder order;
    private boolean descending,pickingCover,traversing,includeVideos,readFailed,searching;
    private boolean fromShelf,returningHome,enteredInTraversal;
    private String locationTarget,locationHighlight;
    private Entry locatedSelection,restoreLocated;
    private int locationDepth;
    private String searchQuery="";
    private Anchor searchAnchor=new Anchor();
    private int thumbnailColumns;
    private ThumbnailRatio thumbnailRatio;
    private DisplayDensity displayDensity;
    private ThumbnailSpacing thumbnailSpacing;
    private String coverFolder,pendingId,pendingName;
    private ArrayList<String> pendingBatchIds;
    private boolean preparingBatchConsent;
    private SelectionFileActions fileActions;
    private ExplorerMutation.Change pendingChange;
    private ExplorerMutation mutation;
    private final List<Entry> deletedFromWindow=new ArrayList<>();
    private String key;
    private MediaRecyclerView files;
    private GridLayoutManager layout;
    private ExplorerRows adapter;
    private PageWindow rows;
    private CancellationSignal directoryQuery;
    private ExplorerChrome navigation;
    private LinearLayout messages;
    private TextView empty,noticeTitle;
    private GlassPane deleteFeedback;
    private TextView deleteMessage;
    private ProgressBar deleteProgress;
    private final Runnable hideDeleteFeedback=()->deleteFeedback.setVisibility(View.GONE);
    private Button retry;
    private View noPictures;
    private int motion,restoreSequence;
    private volatile int request;
    private boolean active,listMode,pendingAnchor,loading,readAgain,resolved;
    private long lastRevision=Long.MIN_VALUE;
    private boolean readingCaptureTimes;
    private long emptyScanRevision=Long.MIN_VALUE;
    private long lastReadStarted;
    private boolean readPosted;
    private AlertDialog sortDialog;

    private final class ExplorerViewport extends FrameLayout {
        ExplorerViewport(){
            super(ExplorerActivity.this);
            // Let the glass inside the wrap-content toolbar cast its shadow into the viewport.
            setClipChildren(false);
        }

        @Override public boolean dispatchTouchEvent(MotionEvent event){
            if(navigation.blocksAlbumTouches())return true;
            return super.dispatchTouchEvent(event);
        }

        @Override protected void onMeasure(int widthSpec,int heightSpec){
            int available=MeasureSpec.getSize(heightSpec)-getPaddingTop()-getPaddingBottom();
            navigation.compactSearch(searching && MeasureSpec.getMode(heightSpec)!=MeasureSpec.UNSPECIFIED && available<dp(240));
            // Reserve the measured glass height before the first row or empty state is laid out.
            measureChildWithMargins(navigation,widthSpec,0,heightSpec,0);
            int top=navigation.getMeasuredHeight()+space(6);
            if(messages.getPaddingTop()!=top)messages.setPadding(0,top,0,0);
            updateFilePadding(top);
            super.onMeasure(widthSpec,heightSpec);
        }
    }

    private static final class Folder {
        final String id,name;
        final Anchor directory,recursive;
        Folder(String id,String name){
            this.id=id;this.name=name;
            directory=new Anchor();recursive=new Anchor();
        }
        Folder(Bundle state){
            id=state.getString("id");name=state.getString("name");
            Bundle savedDirectory=state.getBundle("directory");
            Bundle savedRecursive=state.getBundle("recursive");
            directory=new Anchor(savedDirectory==null && !state.getBoolean("flat")?state:savedDirectory);
            recursive=new Anchor(savedRecursive==null && state.getBoolean("flat")?state:savedRecursive);
        }
        Anchor anchor(boolean flat){return flat?recursive:directory;}
        Bundle save(){
            Bundle state=new Bundle();
            state.putString("id",id);state.putString("name",name);
            state.putBundle("directory",directory.save());state.putBundle("recursive",recursive.save());
            return state;
        }
    }
    private static final class Anchor {
        int position,offset;
        String item;
        boolean folder,header=true;
        Anchor(){}
        Anchor(Bundle state){if(state!=null)read(state);}
        Anchor(Anchor source){
            position=source.position;offset=source.offset;item=source.item;folder=source.folder;header=source.header;
        }
        void read(Bundle state){
            position=state.getInt("position");offset=state.getInt("offset");
            item=state.getString("anchor");folder=state.getBoolean("folder");
            header=state.getBoolean("header",true);
        }
        Bundle save(){
            Bundle state=new Bundle();state.putInt("position",position);state.putInt("offset",offset);
            state.putString("anchor",item);state.putBoolean("folder",folder);state.putBoolean("header",header);return state;
        }
    }
    private Folder folder(){return trail.get(trail.size()-1);}
    private boolean showScopes(){return !pickingCover && !MediaAlbumSource.isMedia(key);}
    private boolean recursiveListing(){return pickingCover || traversing;}
    private Anchor anchor(){return searching?searchAnchor:folder().anchor(recursiveListing());}

    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        Diagnostics.log(Diagnostics.Event.BROWSE);
        key=getIntent().getStringExtra("key");
        uiSpacing=UiSpacing.get(this);
        if(key==null){finish();return;}
        String label=getIntent().getStringExtra("label");
        pickingCover=getIntent().getBooleanExtra(AlbumPresentation.PICK_COVER,false);
        fromShelf=!pickingCover && AlbumEntry.fromShelf(getIntent());
        if(fromShelf)AlbumEntry.windowMotion(this);
        coverFolder=getIntent().getStringExtra(AlbumPresentation.COVER_FOLDER);
        if(!pickingCover && !fromShelf){
            locationTarget=saved==null?getIntent().getStringExtra(SelectionLocation.TARGET)
                    :saved.getString(SelectionLocation.TARGET);
            if(saved!=null)locationDepth=saved.getInt("locationDepth");
        }
        if(saved==null){
            enteredInTraversal=fromShelf && showScopes();
            traversing=enteredInTraversal;
        }else{
            ArrayList<Bundle> folders=saved.getParcelableArrayList("trail");
            if(folders!=null)for(Bundle f:folders){
                if(f.getBoolean("flat") && !trail.isEmpty()){
                    folder().recursive.read(f);
                    traversing=true;
                }else trail.add(new Folder(f));
            }
            traversing=showScopes() && saved.getBoolean("traversing",traversing);
            enteredInTraversal=traversing && fromShelf && saved.getBoolean("enteredInTraversal");
            searching=saved.getBoolean("searching");
            if(searching){
                searchQuery=normalizeQuery(saved.getString("searchQuery"));
                searchAnchor=new Anchor(saved.getBundle("searchAnchor"));
            }
        }
        if(trail.isEmpty())trail.add(new Folder(coverFolder,label==null?AppLanguage.text(R.string.pb_explorer_album_fallback):label));
        if(saved!=null && searching && searchQuery.isEmpty() && saved.getBundle("searchAnchor")==null)
            searchAnchor=new Anchor(folder().anchor(recursiveListing()));
        catalog=App.get(this).catalog();prefs=new Prefs(this);listMode=prefs.explorerGrid().equals("list");
        display=new ExplorerDisplay(this);includeVideos=display.includeVideos();
        thumbnailColumns=display.thumbnailColumns();thumbnailRatio=display.thumbnailRatio();displayDensity=display.density();
        thumbnailSpacing=display.thumbnailSpacing();
        presentation=new AlbumPresentation(this);order=presentation.order(key);descending=presentation.descending(key);
        ExplorerMutation previous=(ExplorerMutation)getLastNonConfigurationInstance();
        mutation=previous==null?new ExplorerMutation(this):previous;
        fileActions=new SelectionFileActions(this,()->{
            List<ExplorerMoveDialog.Folder> path=new ArrayList<>();
            for(Folder f:trail)path.add(new ExplorerMoveDialog.Folder(f.id,f.id==null?presentation.title(key,null,f.name):f.name));
            return path;
        });
        if(saved!=null){
            pendingId=saved.getString("pendingId");pendingName=saved.getString("pendingName");
            pendingBatchIds=saved.getStringArrayList("pendingBatchIds");
            pendingChange=ExplorerMutation.Change.restore(saved.getBundle("pendingSelectionChange"));
            preparingBatchConsent=saved.getBoolean("preparingBatchConsent");
        }
        visited=saved!=null && catalog.state(key)!=null;
        Appearance.systemBars(this,false);
        FrameLayout root=new ExplorerViewport();
        root.setBackgroundColor(ink(R.color.pb_background));
        ViewCompat.setOnApplyWindowInsetsListener(root,(v,insets)->{
            Insets safe=insets.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.displayCutout());
            int bottom=Math.max(safe.bottom,insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
            if(v.getPaddingLeft()!=safe.left || v.getPaddingTop()!=safe.top || v.getPaddingRight()!=safe.right || v.getPaddingBottom()!=bottom)
                v.setPadding(safe.left,safe.top,safe.right,bottom);
            return WindowInsetsCompat.CONSUMED;
        });
        GlassPane.Scene scene=new GlassPane.Scene(this);
        root.addView(scene,-1,-1);
        navigation=new ExplorerChrome(this,this::goBack,this::selectMode,this::sortMenu,this::refreshScan,
                this::setTraversal,()->saveCover(null),this::jumpTo,this::showDisplayOptions,
                this::startSearch,this::searchChanged,this::finishSearch,this::startSelection,this::exitSelection);
        messages=new LinearLayout(this);messages.setOrientation(LinearLayout.VERTICAL);
        LinearLayout notice=new LinearLayout(this);
        notice.setOrientation(LinearLayout.VERTICAL);
        notice.setPadding(space(13),space(11),space(13),space(11));
        notice.setBackground(GlassPane.panel(notice,14));
        CompactShadow.lift(notice,14);
        notice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        noticeTitle=text(16,R.color.pb_text);
        noticeTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        noticeTitle.setText(AppLanguage.text(R.string.pb_explorer_no_images));
        notice.addView(noticeTitle);
        TextView noticeDetail=text(13,R.color.pb_secondary);
        noticeDetail.setSingleLine(false);
        noticeDetail.setText(AppLanguage.text(R.string.pb_explorer_scan_empty_explanation));
        noticeDetail.setPadding(0,space(4),0,0);
        notice.addView(noticeDetail);
        LinearLayout.LayoutParams noticeSpace=new LinearLayout.LayoutParams(-1,-2);
        noticeSpace.setMargins(space(12),space(2),space(12),space(10));
        messages.addView(notice,noticeSpace);
        noPictures=notice;
        retry=new Button(this,null,android.R.attr.borderlessButtonStyle);
        retry.setAllCaps(false);
        retry.setTextColor(ink(R.color.pb_accent));
        retry.setMinHeight(dp(48));
        retry.setBackground(new RippleDrawable(ColorStateList.valueOf(ink(R.color.pb_ripple)),GlassPane.panel(retry,14),null));
        CompactShadow.lift(retry,14);
        retry.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        BrowseVisual.icon(retry,R.drawable.ic_explorer_refresh);
        retry.setOnClickListener(v->{
            if(!readFailed || !active || loading)return;
            files.removeCallbacks(read);
            // MediaStore pages are read directly. A failed album count otherwise leaves
            // the old "incomplete" status masking empty searches even after a successful retry.
            Catalog.State state=catalog.state(key);
            if(MediaAlbumSource.isMedia(key) && state!=null && !state.scanning && !state.complete)
                catalog.refresh(key);
            readDirectory();
        });
        LinearLayout.LayoutParams retrySpace=new LinearLayout.LayoutParams(-2,-2);
        retrySpace.gravity=Gravity.CENTER_HORIZONTAL;
        retrySpace.setMargins(space(12),space(2),space(12),space(8));
        messages.addView(retry,retrySpace);
        empty=text(15,R.color.pb_secondary);empty.setGravity(Gravity.CENTER);empty.setSingleLine(false);
        empty.setPadding(space(24),space(8),space(24),space(8));
        FrameLayout emptyArea=new FrameLayout(this);
        emptyArea.addView(empty,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
        messages.addView(emptyArea,new LinearLayout.LayoutParams(-1,0,1));
        files=new MediaRecyclerView(this,()->{motion++;pendingAnchor=false;});
        files.setClipToPadding(false);files.setItemAnimator(null);
        layout=new MediaGridLayoutManager(this,columns());files.setLayoutManager(layout);
        files.addItemDecoration(thumbnailEdges);
        files.addItemDecoration(listSpacing);
        adapter=new ExplorerRows(this,key,presentation,catalog,()->{
            Catalog.State state=catalog.state(key);
            return state==null?0:state.generation;
        },listMode,pickingCover,this::enter,this::toggleRange,
                entry->selection.contains(selectionKey(entry.id,entry.directory)));
        adapter.bindTimeline(layout);
        new GridPinch(files,layout,adapter::pinchKey,columns->{
            motion++;
            pendingAnchor=false;
            display.setThumbnailColumns(columns);
            thumbnailColumns=columns;
            layout.setSpanCount(columns);
            updateItemSpacing();
        });
        syncDisplay();
        files.setAdapter(adapter);
        files.addOnScrollListener(new RecyclerView.OnScrollListener(){
            @Override public void onScrollStateChanged(RecyclerView r,int state){if(state==RecyclerView.SCROLL_STATE_DRAGGING){motion++;pendingAnchor=false;}}
            @Override public void onScrolled(RecyclerView r,int dx,int dy){
                // Keyboard and accessibility jumps can change the viewport without entering DRAGGING.
                if(!pendingAnchor || dx!=0 || dy!=0){motion++;pendingAnchor=false;}
            }
        });
        FrameLayout albumContent=new FrameLayout(this);
        albumContent.addView(files,-1,-1);
        albumContent.addView(messages,-1,-1);
        scene.addView(albumContent,-1,-1);
        // The glass samples the sibling Scene, so neither the toolbar nor its shadow is captured.
        navigation.backdrop(scene);
        root.addView(navigation,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
        root.addView(navigation.scanStatus);
        addDeleteFeedback(root,scene);
        setContentView(root);
        if(searching)navigation.openSearch(searchHint(),searchQuery,false);
        if(saved!=null && mayRestoreSelection())
            pendingSelection=ExplorerSelectionState.read(saved,key,folder().id,searchQuery,recursiveListing(),includeVideos);
        newWindow();chrome();
        if(fromShelf){
            navigation.albumContent(albumContent);
            if(saved==null)navigation.enterAlbum(AlbumEntry.takeActions(getIntent()));
        }
        Bundle draft=saved==null?null:saved.getBundle(DISPLAY_DRAFT);
        if(draft!=null)root.post(()->showDisplayOptions(draft));
    }
    private void newWindow(){
        request++;loading=false;readAgain=false;restoreSequence++;
        deletedFromWindow.clear();
        adapter.showDeletion(mutation.deleting(),deletedFromWindow);
        files.setPreserveFocusAfterLayout(true);
        files.removeCallbacks(read);readPosted=false;resolved=false;readFailed=false;emptyScanRevision=Long.MIN_VALUE;
        cancelDirectoryRead();
        loader.getQueue().clear();if(rows!=null)rows.close();
        String scope=folder().id;BrowseOrder selected=order;boolean reverse=descending,flat=recursiveListing();
        boolean videos=!pickingCover && includeVideos;
        String query=searchQuery;
        int version=request;
        rows=new PageWindow((offset,limit,signal)->{
            try{return page(scope,flat,videos,selected,reverse,offset,limit,query,signal);}
            catch(java.io.UncheckedIOException failure){
                // A media permission change can first be detected while paging a visible directory.
                runOnUiThread(()->{if(active && !obsolete(version,signal))showReadFailure();});
                throw failure;
            }
        },adapter::pageChanged);
        pendingAnchor=true;adapter.window(rows,traversing);
        adapter.scrollDates(traversing?order:null);
    }
    private void cancelDirectoryRead(){
        if(directoryQuery!=null){directoryQuery.cancel();directoryQuery=null;}
    }
    private boolean obsolete(int version,CancellationSignal signal){
        return version!=request || (signal!=null && signal.isCanceled());
    }
    private boolean localCoverWithoutQuery(String query){
        return pickingCover && query.isEmpty() && !MediaAlbumSource.isMedia(key);
    }
    private List<Entry> page(String scope,boolean flat,boolean videos,BrowseOrder selected,boolean reverse,
                             int offset,int limit,String query,CancellationSignal signal){
        return localCoverWithoutQuery(query)?catalog.browsePhotos(key,scope,false,selected,reverse,offset,limit,signal)
                :catalog.explorerPage(key,scope,flat,videos,selected,reverse,offset,limit,query,signal);
    }
    private int count(String scope,boolean flat,boolean videos,String query,CancellationSignal signal){
        return localCoverWithoutQuery(query)?catalog.browsePhotoCount(key,scope,false,signal)
                :catalog.explorerCount(key,scope,flat,videos,query,signal);
    }
    private int position(String scope,boolean flat,boolean videos,BrowseOrder selected,boolean reverse,
                         String anchor,boolean folder,String query,CancellationSignal signal){
        return localCoverWithoutQuery(query)?(folder?-1:catalog.browsePhotoPosition(key,scope,false,selected,reverse,anchor,signal))
                :catalog.explorerPosition(key,scope,flat,videos,selected,reverse,anchor,folder,query,signal);
    }
    private boolean syncDisplay(){
        boolean videos=display.includeVideos();
        boolean rangeChanged=videos!=includeVideos && !pickingCover && (traversing || MediaAlbumSource.isMedia(key));
        includeVideos=videos;
        if(rangeChanged){clearSelection();clearSearch();}
        int columns=display.thumbnailColumns();
        if(columns!=thumbnailColumns){
            thumbnailColumns=columns;
            if(!listMode){anchor().offset=0;layout.setSpanCount(columns());}
        }
        ThumbnailRatio ratio=display.thumbnailRatio();
        if(ratio!=thumbnailRatio){
            thumbnailRatio=ratio;
            if(!listMode)anchor().offset=0;
        }
        DisplayDensity density=display.density();
        if(density!=displayDensity){
            displayDensity=density;
            if(listMode)anchor().offset=0;
        }
        ThumbnailSpacing spacing=display.thumbnailSpacing();
        if(spacing!=thumbnailSpacing){
            thumbnailSpacing=spacing;
            if(!listMode)anchor().offset=0;
        }
        updateItemSpacing();
        adapter.displayOptions(display,density,ratio,spacing);
        return rangeChanged;
    }

    private void updateItemSpacing(){
        thumbnailEdges.configure(files,listMode?null:thumbnailSpacing);
        listSpacing.configure(files,uiSpacing,listMode?displayDensity:null);
    }
    private static String normalizeQuery(String value){
        return value==null || value.codePoints().allMatch(c->Character.isWhitespace(c) || Character.isSpaceChar(c))?"":value;
    }
    private String searchHint(){
        if(pickingCover)return AppLanguage.text(R.string.pb_explorer_search_covers);
        if(MediaAlbumSource.isMedia(key))return AppLanguage.text(R.string.pb_explorer_search_album);
        return traversing?AppLanguage.text(R.string.pb_explorer_search_subtree):AppLanguage.text(R.string.pb_explorer_search_folder);
    }
    private void startSearch(){
        if(searching)return;
        remember();
        searchAnchor=new Anchor(anchor());
        searching=true;
        navigation.openSearch(searchHint(),"",true);
        chrome();
    }
    private void searchChanged(String value){
        String query=normalizeQuery(value);
        if(!searching || query.equals(searchQuery) || isDestroyed() || isFinishing())return;
        searchQuery=query;
        searchAnchor=query.isEmpty()?new Anchor(folder().anchor(recursiveListing())):new Anchor();
        locationChanged();
    }
    private boolean clearSearch(){
        if(!searching)return false;
        searching=false;searchQuery="";searchAnchor=new Anchor();
        navigation.closeSearch();
        return true;
    }
    private void finishSearch(){if(clearSearch())locationChanged();}

    private static String selectionKey(String id,boolean directory){return (directory?"folder:":"file:")+id;}

    private boolean mayRestoreSelection(){
        if(pickingCover || !mutationsAvailable() || preparingBatchConsent)return false;
        if(!MediaAlbumSource.isMedia(key))return App.get(this).sources().canShowImport(key);
        // A partial grant may have switched files even with the same permission tier.
        Sources sources=App.get(this).sources();
        return sources.libraryAccess()==Sources.LibraryAccess.FULL
                && (!includeVideos || sources.videoAccess()==Sources.LibraryAccess.FULL);
    }

    private void startSelection(){
        if(pickingCover || rows.size()==0 || selection.active())return;
        restoreLocated=null;
        pendingSelection=null;
        selection.start();
        adapter.selectionChanged(true);
        selectionChrome();
    }

    private void toggleRange(List<Entry> entries){
        if(pickingCover || !mutationsAvailable() || preparingBatchConsent)return;
        restoreLocated=null;
        for(Entry item:entries)if(deletionTargets(item))return;
        pendingSelection=null;
        for(Entry entry:entries){
            String selectedKey=selectionKey(entry.id,entry.directory);
            selection.toggle(selectedKey);
            if(selection.contains(selectedKey))selectedEntries.put(selectedKey,entry);
            else selectedEntries.remove(selectedKey);
        }
        adapter.selectionChanged(true);
        selectionChrome();
    }

    private void clearSelection(){
        restoreLocated=null;
        pendingSelection=null;
        if(!selection.active())return;
        preparingBatchConsent=false;
        selection.clear();
        selectedEntries.clear();
        adapter.selectionChanged(false);
    }

    private void exitSelection(){
        clearSelection();
        selectionChrome();
        if(searching)searchChanged(navigation.query());
    }

    private ExplorerDisplayOptions.Session displaySession;

    private void showDisplayOptions(){showDisplayOptions(null);}

    private void showDisplayOptions(Bundle draft){
        if(isFinishing() || isDestroyed() || displaySession!=null && displaySession.dialog().isShowing())return;
        displaySession=ExplorerDisplayOptions.edit(this,traversing,traversing || MediaAlbumSource.isMedia(key),()->{
            if(isDestroyed() || isFinishing())return;
            remember();
            applyViewMode(prefs.explorerGrid().equals("list"));
            if(syncDisplay()){locationChanged();return;}
            chrome();
            if(rows.size()>0)restoreAfterLayout(anchor().position,anchor().offset);
        },null,draft);
        var dialog=displaySession.dialog();
        dialog.setOnDismissListener(closed->{
            if(displaySession!=null && displaySession.dialog()==dialog)displaySession=null;
        });
    }
    @Override protected void onStart(){
        super.onStart();if(rows==null)return;
        if(!checkAlbumAccess(catalog,key))return;
        checkOnResume=false;
        active=true;catalog.listen(changed);
        adapter.resumeFolderPreviews();
        if(syncDisplay())newWindow();
        rows.resumeReads();
        boolean media=key.startsWith("media.");
        if(media)refreshSelectionAccess();
        if(media || catalog.state(key)==null || !visited || catalog.needsIndexReview(key)){catalog.enter(key);visited=true;}
        boolean preferredList=prefs.explorerGrid().equals("list");
        if(!applyViewMode(preferredList))adapter.notifyDataSetChanged();
        chrome();readDirectory();
    }

    private void refreshSelectionAccess(){
        Sources sources=App.get(this).sources();
        Entry candidate=locatedSelection;
        locatedSelection=restoreLocated=null;
        if(selection.refreshMediaAccess(sources.libraryAccess(),sources.videoAccess(),includeVideos)){
            boolean returning=candidate!=null && selectionMatches(List.of(candidate));
            clearSelection();
            if(returning && (candidate.isVideo()?sources.videoAccess():sources.libraryAccess())!=Sources.LibraryAccess.NONE)
                restoreLocated=candidate;
        }
    }

    private boolean visited,checkOnResume,writable;
    @Override protected void onResume(){
        super.onResume();
        if(rows!=null && !isFinishing()){
            if(checkOnResume && !checkAlbumAccess(catalog,key))return;
            boolean allowed=MediaAlbumSource.isMedia(key) || App.get(this).sources().canWriteImport(key);
            if(writable!=allowed){writable=allowed;selectionChrome();}
        }
        if(mutation!=null && !isFinishing()){
            showPendingDelete();
            mutation.receiver(this::mutationFinished);
        }
    }
    @Override protected void onPause(){
        checkOnResume=true;
        if(sortDialog!=null){sortDialog.dismiss();sortDialog=null;}
        if(mutation!=null)mutation.receiver(null);
        super.onPause();
    }
    @Override public Object onRetainNonConfigurationInstance(){return mutation;}

    @Override protected void onStop(){
        if(fromShelf && navigation!=null && !returningHome)navigation.settleAlbum();
        if(rows!=null){
            remember();pendingAnchor=true;active=false;request++;restoreSequence++;loading=false;readAgain=false;
            cancelDirectoryRead();adapter.cancelTouches();rows.pauseReads();
            adapter.pauseFolderPreviews();
            files.setPreserveFocusAfterLayout(true);
            loader.getQueue().clear();catalog.unlisten(changed);files.removeCallbacks(read);readPosted=false;
            if(key.startsWith("media.")){newWindow();chrome();}
        }
        super.onStop();
    }
    @Override protected void onDestroy(){
        if(fileActions!=null)fileActions.close();
        if(displaySession!=null)displaySession.dialog().dismiss();
        if(deleteFeedback!=null)deleteFeedback.removeCallbacks(hideDeleteFeedback);
        if(adapter!=null)adapter.closeFolderPreviews();
        cancelDirectoryRead();if(rows!=null)rows.close();loader.shutdownNow();super.onDestroy();
    }
    private void remember(){
        if(pendingAnchor || rows==null || files.hasPendingAdapterUpdates())return;
        int i=layout.findFirstVisibleItemPosition();if(i<0)return;View v=layout.findViewByPosition(i);
        PhotoTimeline days=adapter.timeline();
        Anchor anchor=anchor();anchor.position=days.media(i);anchor.offset=v==null?0:layout.getDecoratedTop(v)-files.getPaddingTop();
        anchor.header=days.header(i) || (i==0 && days.headers()==0);
        Entry item=rows.peek(anchor.position);anchor.item=item==null?null:item.id;anchor.folder=item!=null && item.directory;
    }
    @Override protected void onSaveInstanceState(Bundle out){
        if(rows!=null)remember();ArrayList<Bundle> state=new ArrayList<>();for(Folder f:trail)state.add(f.save());
        if(displaySession!=null){
            Bundle draft=displaySession.saveIfOpen();
            if(draft!=null)out.putBundle(DISPLAY_DRAFT,draft);
        }
        if(selection.active() && mayRestoreSelection())
            ExplorerSelectionState.save(out,key,folder().id,searchQuery,recursiveListing(),includeVideos,selectedEntries.values());
        out.putString("pendingId",pendingId);out.putString("pendingName",pendingName);
        out.putStringArrayList("pendingBatchIds",pendingBatchIds);
        if(pendingChange!=null)out.putBundle("pendingSelectionChange",pendingChange.save());
        out.putBoolean("preparingBatchConsent",preparingBatchConsent);
        out.putParcelableArrayList("trail",state);out.putBoolean("traversing",traversing);
        out.putBoolean("enteredInTraversal",enteredInTraversal);
        out.putString(SelectionLocation.TARGET,locationTarget);
        out.putInt("locationDepth",locationDepth);
        out.putBoolean("searching",searching);
        if(searching){
            String input=normalizeQuery(navigation.query());
            out.putString("searchQuery",input);
            if(input.equals(searchQuery))out.putBundle("searchAnchor",searchAnchor.save());
        }
        super.onSaveInstanceState(out);
    }
    private void catalogChanged(){
        Catalog.State state=catalog.state(key);if(!active || state==null || state.revision==lastRevision)return;
        lastRevision=state.revision;chrome();
        // Capture-time enrichment no longer changes the set of indexed folder photos.
        if(!state.capturePending || !readingCaptureTimes)adapter.refreshFolderPreviews();
        readingCaptureTimes=state.capturePending;
        boolean updating=state.scanning || state.capturePending;
        boolean firstRows=state.scanning && rows.size()==0 && searchQuery.isEmpty();
        if(!updating || firstRows){
            files.removeCallbacks(read);readPosted=false;readDirectory();
        }else scheduleLiveRead();
    }
    private void scheduleLiveRead(){
        if(readPosted)return;
        readPosted=true;
        long remaining=LIVE_READ_INTERVAL_MS-(SystemClock.uptimeMillis()-lastReadStarted);
        files.postDelayed(read,Math.max(0,remaining));
    }
    private void readDirectory(){
        readPosted=false;if(!active)return;
        // Publish an in-flight read even if the same folder received another scan batch.
        // Coalesce those notifications into one follow-up rather than starving a slow source.
        if(loading){readAgain=true;return;}loading=true;
        if(readFailed)updateRetry();
        lastReadStarted=SystemClock.uptimeMillis();
        remember();Anchor saved=anchor();int version=request,gesture=motion,position=saved.position,offset=saved.offset;
        boolean idle=files.idleForRestore();
        String anchor=saved.item,scope=folder().id;boolean anchorIsDir=saved.folder;
        boolean flat=recursiveListing(),videos=!pickingCover && includeVideos;
        String query=searchQuery;
        CancellationSignal signal=new CancellationSignal();
        directoryQuery=signal;
        BrowseOrder selected=order;boolean reverse=descending;
        boolean grouped=traversing && prefs.customTimeline();
        boolean freshStart=!grouped && !resolved && anchor==null && position==0;
        String target=locationTarget;
        Entry returning=restoreLocated;
        boolean findPath=target!=null && locationDepth==0;
        boolean targetVideo=getIntent().getBooleanExtra(SelectionLocation.VIDEO,false);
        Catalog.State scan=catalog.state(key);
        ExplorerSelectionState checkpoint=pendingSelection!=null && scan!=null && !scan.scanning
                && mayRestoreSelection()?pendingSelection:null;
        boolean checkEmpty=scan!=null && scan.complete && traversing && query.isEmpty();
        loader.getQueue().clear();
        loader.execute(()->{
            if(obsolete(version,signal))return;
            try{
                if(findPath){
                    List<Entry> folders=catalog.containingFolders(key,target,targetVideo,signal);
                    runOnUiThread(()->{
                        if(!active || obsolete(version,signal))return;
                        if(folders==null){locationMissing();return;}
                        // Rebuild the page window in the resolved scope, including future pages.
                        for(Entry part:folders)trail.add(new Folder(part.id,part.name));
                        locationDepth=trail.size();
                        folder().directory.item=target;
                        folder().directory.header=false;
                        newWindow();chrome();readDirectory();
                    });
                    return;
                }
                // A short first page already establishes the exact count in the same SQLite snapshot.
                List<Entry> entries=freshStart?page(scope,flat,videos,selected,reverse,0,PageWindow.BLOCK,query,signal)
                        :Collections.emptyList();
                if(obsolete(version,signal))return;
                PhotoTimeline days=grouped?catalog.timeline(key,scope,videos,selected,reverse,query,signal):PhotoTimeline.NONE;
                int total=grouped?days.count
                        :freshStart && entries.size()<PageWindow.BLOCK?entries.size():count(scope,flat,videos,query,signal);
                if(obsolete(version,signal))return;
                int restore=Math.max(0,Math.min(Math.max(0,total-1),position));
                int first=restore/PageWindow.BLOCK*PageWindow.BLOCK;
                if(!freshStart && total>0)entries=page(scope,flat,videos,selected,reverse,first,PageWindow.BLOCK,query,signal);
                if(obsolete(version,signal))return;
                if(anchor!=null && total>0){
                    int found=-1;
                    for(int i=0;i<entries.size() && first+i<total;i++){
                        Entry entry=entries.get(i);
                        if(anchorIsDir==entry.directory && anchor.equals(entry.id)){
                            found=first+i;break;
                        }
                    }
                    if(found>=0)restore=found;
                    else {
                        // A scroll anchor usually stays in its last window, even as scan batches arrive.
                        found=position(scope,flat,videos,selected,reverse,anchor,anchorIsDir,query,signal);
                        if(obsolete(version,signal))return;
                        if(found>=0){
                            restore=Math.min(total-1,found);
                            first=restore/PageWindow.BLOCK*PageWindow.BLOCK;
                            entries=page(scope,flat,videos,selected,reverse,first,PageWindow.BLOCK,query,signal);
                            if(obsolete(version,signal))return;
                        }
                    }
                }
                int restoredPosition=restore,pageStart=first;
                List<Entry> loadedEntries=entries;
                Entry rechecked=SelectionLocation.revalidate(returning,loadedEntries,()->{
                    if(total==0 || obsolete(version,signal))return null;
                    int place=position(scope,flat,videos,selected,reverse,returning.id,false,query,signal);
                    if(place<0 || place>=total || obsolete(version,signal))return null;
                    List<Entry> one=page(scope,flat,videos,selected,reverse,place,1,query,signal);
                    return one.isEmpty()?null:one.get(0);
                });
                List<Entry> restored=checkpoint==null?List.of():checkpoint.resolve((id,folder)->{
                    if(obsolete(version,signal))return null;
                    for(Entry item:loadedEntries)if(item.directory==folder && id.equals(item.id))return item;
                    int place=position(scope,flat,videos,selected,reverse,id,folder,query,signal);
                    if(place<0 || place>=total || obsolete(version,signal))return null;
                    List<Entry> one=page(scope,flat,videos,selected,reverse,place,1,query,signal);
                    return one.isEmpty()?null:one.get(0);
                });
                boolean noImages=checkEmpty && total==0;
                runOnUiThread(()->{
                    if(!active || obsolete(version,signal))return;
                    if(target!=null){
                        int offsetInPage=restoredPosition-pageStart;
                        Entry match=offsetInPage>=0 && offsetInPage<loadedEntries.size()?loadedEntries.get(offsetInPage):null;
                        // A concurrent rescan or permission change may have shifted the row.
                        // Never present the clamped fallback index as the requested photo.
                        if(match==null || !target.equals(match.id)
                                || !(targetVideo?match.isVideo():match.isImage())){
                            if(readAgain){finishRead();return;}
                            locationMissing();return;
                        }
                        locationTarget=null;
                        locationHighlight=target;
                    }
                    readFailed=false;emptyScanRevision=noImages?scan.revision:Long.MIN_VALUE;
                    resolved=true;boolean unchanged=adapter.replace(total,pageStart,loadedEntries,days);
                    if(returning!=null && returning==restoreLocated){
                        restoreLocated=null;
                        if(rechecked!=null && !selection.active())toggleRange(List.of(rechecked));
                    }
                    if(checkpoint!=null && checkpoint==pendingSelection && scan==catalog.state(key)){
                        pendingSelection=null;
                        if(!selection.active() && !restored.isEmpty() && mayRestoreSelection()){
                            for(Entry item:restored){
                                String identity=selectionKey(item.id,item.directory);
                                selection.toggle(identity);
                                selectedEntries.put(identity,item);
                            }
                            adapter.selectionChanged(true);
                        }
                    }
                    if(total==0 && (scan==null || !scan.scanning))clearSelection();
                    rows.resumeReads();
                    deletedFromWindow.clear();
                    adapter.showDeletion(mutation.deleting(),deletedFromWindow);
                    chrome();
                    if((!unchanged || pendingAnchor) && total>0 && idle && motion==gesture
                            && files.idleForRestore())
                        restoreAfterLayout(restoredPosition,offset);
                    finishRead();
                });
            }catch(android.os.OperationCanceledException cancelled){
                runOnUiThread(()->{if(active && !obsolete(version,signal)){
                    finishRead();updateRetry();
                }});
            }catch(RuntimeException err){
                if(obsolete(version,signal))return;
                Diagnostics.log(Diagnostics.Event.DIRECTORY_FAILED,err);
                runOnUiThread(()->{if(active && !obsolete(version,signal)){
                    showReadFailure();
                }});
            }
        });
    }
    private void locationMissing(){
        Toast.makeText(this,R.string.pb_source_photo_changed,Toast.LENGTH_SHORT).show();
        finish();
    }
    private void showReadFailure(){
        readFailed=true;
        rows.resumeReads();
        if(MediaAlbumSource.isMedia(key)){
            clearSelection();
            cancelDirectoryRead();
            remember();pendingAnchor=true;restoreSequence++;
            files.setPreserveFocusAfterLayout(true);
            adapter.replace(0,0,Collections.emptyList(),PhotoTimeline.NONE);
        }
        finishRead();
        chrome();
    }
    private void finishRead(){
        loading=false;directoryQuery=null;
        if(readAgain){
            readAgain=false;files.removeCallbacks(read);readPosted=false;
            Catalog.State state=catalog.state(key);
            if(state!=null && (state.scanning || state.capturePending) && rows.size()>0)scheduleLiveRead();
            else{readPosted=true;files.postOnAnimation(read);}
        }
    }
    private void restoreAfterLayout(int pos,int offset){
        pendingAnchor=true;
        int sequence=++restoreSequence;
        Anchor anchor=anchor();anchor.position=pos;anchor.offset=offset;
        // Recovering an old input focus in this layout can scroll away from the saved file.
        files.setPreserveFocusAfterLayout(false);
        layout.scrollToPositionWithOffset(adapter.timeline().row(pos,anchor.header),offset);
        files.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
            @Override public boolean onPreDraw(){
                if(files.getViewTreeObserver().isAlive())files.getViewTreeObserver().removeOnPreDrawListener(this);
                if(active && sequence==restoreSequence){
                    pendingAnchor=false;files.setPreserveFocusAfterLayout(true);
                    if(locationHighlight!=null){
                        String target=locationHighlight;
                        locationHighlight=null;
                        int row=adapter.timeline().row(pos,false);
                        View tile=layout.findViewByPosition(row);
                        if(tile!=null && files.getChildViewHolder(tile) instanceof ExplorerRows.Holder holder)
                            holder.highlightLocation(files,target);
                    }
                }
                return true;
            }
        });
    }
    private void enter(Entry e){
        if(deletionTargets(e))return;
        if(pickingCover){if(e.isImage())saveCover(e.id);return;}
        if(e.directory){
            remember();clearSearch();trail.add(new Folder(e.id,e.name));locationChanged();return;
        }
        if(e.isVideo()){startActivity(VideoActivity.openIntent(this,key,e));return;}
        if(e.isImage()){
            Intent request=new Intent(this,GalleryActivity.class).putExtra("key",key)
                    .putExtra("label",presentation.title(key,null,trail.get(0).name)).putExtra("openId",e.id)
                    .putExtra("fromExplorer",true).putExtra(AlbumPresentation.SORT,order.name())
                    .putExtra(AlbumPresentation.DESC,descending);
            PhotoSearch filter=PhotoSearch.parse(searchQuery);
            if(filter!=null && filter.sized())request.putExtra(Catalog.HOME_SEARCH,searchQuery);
            if(showScopes()){
                request.putExtra(AlbumPresentation.SCOPE,folder().id);
                request.putExtra(AlbumPresentation.DIRECT,!traversing);
            }
            startActivity(request);
        }else fileDetails(e);
    }
    private void setTraversal(boolean next){
        if(!showScopes() || traversing==next)return;
        // Only an explicit transition from folders to traversal has a folder page to return to.
        enteredInTraversal=false;
        remember();clearSearch();traversing=next;locationChanged();
    }
    private void jumpTo(int target){
        if(target<0 || target>=trail.size())return;
        if(target==trail.size()-1){setTraversal(false);return;}
        remember();clearSearch();trail.subList(target+1,trail.size()).clear();
        locationDepth=Math.min(locationDepth,trail.size());
        locationChanged();
    }
    private void locationChanged(){
        locationTarget=locationHighlight=null;
        clearSelection();newWindow();chrome();readDirectory();
    }
    private void refreshScan(){
        Catalog.State state=catalog.state(key);
        if(state!=null && state.scanning)catalog.cancel(key);else catalog.refreshOriginals(key);
    }
    private void sortMenu(){
        if(sortDialog!=null && sortDialog.isShowing())return;
        boolean grouped=traversing && prefs.customTimeline();
        ArrayList<BrowseOrder> choices=new ArrayList<>(Arrays.asList(BrowseOrder.TAKEN,BrowseOrder.NAME,BrowseOrder.MODIFIED));
        if(MediaAlbumSource.isMedia(key))choices.add(BrowseOrder.ADDED);
        if(key.startsWith("smb."))choices.addAll(Arrays.asList(BrowseOrder.CREATED,BrowseOrder.ACCESSED,BrowseOrder.CHANGED));
        choices.add(BrowseOrder.SIZE);
        choices.add(BrowseOrder.DEFAULT);
        List<String> labels=new ArrayList<>();
        for(BrowseOrder choice:choices)labels.add(choice==BrowseOrder.SIZE && !recursiveListing() && !MediaAlbumSource.isMedia(key)
                ?AppLanguage.text(R.string.pb_explorer_sort_tree_size):choice.label());
        sortDialog=SortDialog.showInline(this,AppLanguage.text(R.string.pb_sort_title),labels,choices,choices.indexOf(order),descending,
                traversing?prefs:null,false,(index,reverse)->{
            remember();
            if(traversing && !grouped && prefs.customTimeline())anchor().header=true;
            order=choices.get(index);descending=reverse;presentation.sort(key,order,descending);
            locationChanged();
        });
    }
    private void saveCover(String id){
        presentation.setCover(key,coverFolder,id);setResult(RESULT_OK);finish();
    }

    private boolean mutationsAvailable(){
        return pendingId==null && pendingBatchIds==null && pendingChange==null && !mutation.busy();
    }

    private List<SelectionBar.Action> itemActions(Entry entry){
        ArrayList<SelectionBar.Action> actions=new ArrayList<>();
        boolean custom=!MediaAlbumSource.isMedia(key);
        if(mutationsAvailable()){
            if(writable && (entry.directory || entry.isImage() || custom || android.os.Build.VERSION.SDK_INT>=30))
                actions.add(new SelectionBar.Action(R.drawable.ic_visual_delete,R.string.pb_action_delete,()->deleteOne(entry)));
            if(entry.directory && !recursiveListing()){
                actions.add(new SelectionBar.Action(R.drawable.ic_display_caption,R.string.pb_action_edit_title,
                        ()->AlbumPresentation.edit(this,AppLanguage.text(R.string.pb_explorer_edit_folder_title),
                                presentation.title(key,entry.id,""),false,value->{
                                    presentation.setTitle(key,entry.id,value);adapter.notifyDataSetChanged();
                                })));
                actions.add(new SelectionBar.Action(R.drawable.ic_home_photos,R.string.pb_action_change_cover,
                        ()->startActivity(new Intent(this,ExplorerActivity.class).putExtra("key",key)
                                .putExtra("label",presentation.title(key,entry.id,entry.name))
                                .putExtra(AlbumPresentation.PICK_COVER,true).putExtra(AlbumPresentation.COVER_FOLDER,entry.id))));
            }
            if(writable && (entry.directory || custom || entry.isImage() || entry.isVideo())){
                int label=entry.directory?R.string.pb_explorer_rename_folder:R.string.pb_explorer_rename_file;
                actions.add(new SelectionBar.Action(R.drawable.ic_visual_rename,label,
                        ()->AlbumPresentation.edit(this,AppLanguage.text(label),entry.name,true,
                                value->{if(!entry.name.equals(value) && mutationsAvailable())mutation.submit(key,entry,value,false);})));
            }
        }
        if(entry.isVideo())actions.add(new SelectionBar.Action(R.drawable.ic_reader_play,
                R.string.pb_explorer_play_video,()->enter(entry)));
        actions.add(new SelectionBar.Action(R.drawable.ic_selection_info,R.string.pb_explorer_file_details,()->fileDetails(entry)));
        return actions;
    }

    private void deleteOne(Entry entry){
        if(!mutationsAvailable() || deletionTargets(entry))return;
        if(!entry.directory && MediaAlbumSource.isMedia(key) && android.os.Build.VERSION.SDK_INT>=29)
            mutation.prepareDelete(key,entry);
        else showDeleteConfirmation(entry);
        selectionChrome();
    }

    private List<SelectionBar.Action> selectedActions(){
        ArrayList<SelectionBar.Action> actions=new ArrayList<>();
        if(!selection.active() || !mutationsAvailable())return actions;
        List<Entry> entries=List.copyOf(selectedEntries.values());
        if(!entries.isEmpty()){
            if(entries.size()==1)actions.addAll(itemActions(entries.get(0)));
            else if(writable && (showScopes() || android.os.Build.VERSION.SDK_INT>=30))
                actions.add(new SelectionBar.Action(R.drawable.ic_visual_delete,R.string.pb_action_delete,()->deleteSelection(entries)));
            if(writable)actions.addAll(entries.size()==1?Math.min(1,actions.size()):0,
                    fileActions.actions(key,entries,()->selectionMatches(entries),this::beginSelectionChange));
            FavoriteSelection.add(actions,this,prefs,key,entries,()->selectionMatches(entries),this::exitSelection);
            SelectionPhotos.add(actions,this,key,entries,()->selectionMatches(entries));
            SelectionLocation.add(actions,this,key,entries,()->selectionMatches(entries),()->locatedSelection=entries.get(0));
            if(SelectionPlayback.canQueue(entries))actions.add(new SelectionBar.Action(R.drawable.ic_selection_queue,
                    R.string.pb_playlist_add,()->{
                        if(selectionMatches(entries)){
                            PlaylistActions.add(this,key,entries,()->selectionMatches(entries),this::exitSelection);
                        }
                    }));
        }
        return actions;
    }

    private boolean selectionMatches(List<Entry> entries){
        return mutationsAvailable() && selection.active() && entries.size()==selection.count()
                && entries.stream().allMatch(entry->selection.contains(selectionKey(entry.id,entry.directory)));
    }

    private void deleteSelection(List<Entry> entries){
        if(!selectionMatches(entries))return;
        if(MediaAlbumSource.isMedia(key)){
            preparingBatchConsent=true;
            mutation.prepareBatchMediaDelete(key,entries);
            selectionChrome();
            return;
        }
        int namesShown=Math.min(5,entries.size());
        String[] names=new String[namesShown];
        for(int i=0;i<namesShown;i++){
            Entry entry=entries.get(i);
            names[i]=entry.relativeFolder==null || entry.relativeFolder.isEmpty()?entry.name:entry.relativeFolder+"/"+entry.name;
        }
        String summary=TextUtils.join("\n",names)+(entries.size()>namesShown?"\n…":"");
        AlbumPresentation.show(this,Appearance.dialog(this)
                .setTitle(AppLanguage.text(R.string.pb_selection_delete_title,entries.size()))
                .setMessage(AppLanguage.text(R.string.pb_selection_delete_body,summary))
                .setNegativeButton(AppLanguage.text(R.string.pb_action_cancel),null)
                .setPositiveButton(AppLanguage.text(R.string.pb_action_confirm_delete),(dialog,which)->{
                    if(!selectionMatches(entries))return;
                    mutation.submitBatchDelete(key,entries);
                    showDeleteFeedback(AppLanguage.text(R.string.pb_selection_deleting),true);
                    selectionChrome();
                }));
    }

    private void beginSelectionChange(ExplorerMutation.Change change){
        if(!selectionMatches(change.entries()))return;
        preparingBatchConsent=MediaAlbumSource.isMedia(key) && change.kind()!=ExplorerMutation.Batch.COPY;
        mutation.submitChange(change,false);
        showDeleteFeedback(AppLanguage.text(change.kind().progress),true);
        selectionChrome();
    }

    private boolean deletionTargets(Entry entry){
        return ExplorerRows.sameEntry(entry,mutation.deleting()) || ExplorerRows.containsEntry(deletedFromWindow,entry);
    }

    private void showDeleteConfirmation(Entry entry){
        BrowseVisual.Diagram target=new BrowseVisual.Diagram(this)
                .row(R.drawable.ic_visual_delete,0,AppLanguage.text(entry.directory?R.string.pb_explorer_delete_folder_body
                        :R.string.pb_explorer_delete_file_body,entry.name));
        String relativeParent=deleteParent(entry);
        boolean hasParent=relativeParent!=null && !relativeParent.isEmpty();
        if(hasParent)target.row(R.drawable.ic_home_folder,0,AppLanguage.text(R.string.pb_visual_parent_path,relativeParent));
        target.row(ExplorerRows.kindIcon(entry),hasParent?1:0,entry.name);
        if(entry.directory)target.row(R.drawable.ic_visual_branch,hasParent?2:1,AppLanguage.text(R.string.pb_visual_delete_children));
        AlbumPresentation.show(this,Appearance.dialog(this)
                .setTitle(AppLanguage.text(entry.directory?R.string.pb_explorer_delete_folder_title:entry.isImage()?R.string.pb_explorer_delete_image_title:entry.isVideo()?R.string.pb_explorer_delete_video_title:R.string.pb_explorer_delete_file_title))
                .setView(target.scroll())
                .setNegativeButton(AppLanguage.text(R.string.pb_action_cancel),null).setPositiveButton(AppLanguage.text(R.string.pb_action_confirm_delete),(d,w)->{
                    if(!mutationsAvailable() || deletionTargets(entry))return;
                    if(!entry.directory && MediaAlbumSource.isMedia(key) && android.os.Build.VERSION.SDK_INT<29
                            && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            !=android.content.pm.PackageManager.PERMISSION_GRANTED){
                        pendingId=entry.id;pendingName=null;
                        requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE},DELETE_PERMISSION);
                    }else{
                        mutation.submit(key,entry,null,false);
                        // A confirmed local delete is non-modal. Only its target is disabled.
                        // Leaving the grid in selection mode would route every sibling tap
                        // to toggleRange(), which rejects edits while the mutation runs.
                        if(mutation.deleting()!=null)clearSelection();
                        showPendingDelete();
                    }
                    selectionChrome();
                }));
    }

    private String deleteParent(Entry entry){
        if(MediaAlbumSource.isMedia(key))return entry.relativeFolder;
        // Recursive results carry a path relative to the active traversal, or null if unresolved.
        if(recursiveListing() && entry.relativeFolder==null)return null;
        java.util.StringJoiner path=new java.util.StringJoiner("/");
        for(int i=1;i<trail.size();i++)path.add(trail.get(i).name);
        if(recursiveListing() && !entry.relativeFolder.isEmpty())path.add(entry.relativeFolder);
        return path.length()==0?AppLanguage.text(R.string.pb_visual_album_root):path.toString();
    }

    private void fileDetails(Entry entry){
        StringBuilder details=new StringBuilder();
        appendDetail(details,AppLanguage.text(R.string.pb_file_name_header),entry.name);
        appendDetail(details,AppLanguage.text(R.string.pb_explorer_file_type),ExplorerRows.kind(entry));
        appendDetail(details,AppLanguage.text(R.string.pb_file_extension),ExplorerRows.extension(entry));
        appendDetail(details,AppLanguage.text(R.string.pb_explorer_file_format),entry.mime);
        if(entry.size>=0)appendDetail(details,entry.directory?AppLanguage.text(R.string.pb_explorer_indexed_size):AppLanguage.text(R.string.pb_file_size_header),Formatter.formatFileSize(this,entry.size));
        if(entry.relativeFolder!=null && !entry.relativeFolder.isEmpty())
            appendDetail(details,AppLanguage.text(R.string.pb_explorer_relative_folder),entry.relativeFolder);
        java.text.DateFormat time=DisplayDates.dateTime(java.text.DateFormat.MEDIUM);
        appendDate(details,time,AppLanguage.text(R.string.pb_file_modified_time),entry.modified);
        appendDate(details,time,AppLanguage.text(R.string.pb_file_taken_time),entry.taken);
        appendDate(details,time,AppLanguage.text(R.string.pb_file_created_time),entry.created);
        appendDate(details,time,AppLanguage.text(R.string.pb_file_accessed_time),entry.accessed);
        appendDate(details,time,AppLanguage.text(R.string.pb_explorer_status_changed),entry.changed);
        AlbumPresentation.show(this,Appearance.dialog(this).setTitle(AppLanguage.text(R.string.pb_explorer_file_details))
                .setMessage(details.toString()).setPositiveButton(AppLanguage.text(R.string.pb_action_close),null));
    }
    private static void appendDate(StringBuilder details,java.text.DateFormat format,String name,long time){
        if(time>0)appendDetail(details,name,format.format(new Date(time)));
    }
    private static void appendDetail(StringBuilder details,String name,String value){
        if(TextUtils.isEmpty(value))return;
        if(details.length()>0)details.append('\n');
        details.append(AppLanguage.text(R.string.pb_explorer_detail_line,name,value));
    }

    private void addDeleteFeedback(FrameLayout root,GlassPane.Scene scene){
        deleteFeedback=new GlassPane(this,14,GlassPane.Layer.MEDIA_CHROME);
        deleteFeedback.setOrientation(LinearLayout.HORIZONTAL);
        deleteFeedback.setGravity(Gravity.CENTER_VERTICAL);
        deleteFeedback.setPaddingRelative(space(14),space(8),space(14),space(8));
        deleteFeedback.setElevation(dp(2));
        deleteFeedback.backdrop(scene);
        deleteFeedback.setVisibility(View.GONE);
        deleteProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleSmall);
        deleteProgress.setId(R.id.pb_explorer_delete_progress);
        deleteProgress.setIndeterminateTintList(ColorStateList.valueOf(ink(R.color.pb_accent)));
        deleteProgress.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        deleteProgress.setVisibility(View.GONE);
        LinearLayout.LayoutParams spinner=new LinearLayout.LayoutParams(dp(18),dp(18));
        spinner.setMarginEnd(space(8));
        deleteFeedback.addView(deleteProgress,spinner);
        deleteMessage=text(14,R.color.pb_text);
        deleteMessage.setId(R.id.pb_explorer_delete_feedback);
        deleteMessage.setSingleLine(false);
        deleteMessage.setMaxLines(2);
        deleteMessage.setMaxWidth(dp(360));
        deleteMessage.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        deleteFeedback.addView(deleteMessage,-2,-2);
        FrameLayout.LayoutParams position=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        position.setMargins(space(12),0,space(12),space(12));
        root.addView(deleteFeedback,position);
    }

    private void showPendingDelete(){
        Entry target=mutation.deleting();
        adapter.showDeletion(target,deletedFromWindow);
        if(target!=null)showDeleteFeedback(target,true);
    }

    private void showDeleteFeedback(Entry entry,boolean underway){
        String name=presentation.title(key,entry.id,entry.name);
        showDeleteFeedback(AppLanguage.text(underway?R.string.pb_explorer_deleting_item:R.string.pb_explorer_deleted_item,name),underway);
    }

    private void showDeleteFeedback(String message,boolean underway){
        deleteFeedback.removeCallbacks(hideDeleteFeedback);
        deleteProgress.setVisibility(underway?View.VISIBLE:View.GONE);
        deleteFeedback.setVisibility(View.VISIBLE);
        deleteMessage.setText(message);
        if(!underway)deleteFeedback.postDelayed(hideDeleteFeedback,DELETE_FEEDBACK_MS);
    }

    private void deleteCommitted(Entry entry){
        showDeleteFeedback(entry,false);
        entriesCommitted(List.of(entry));
    }

    private void entriesCommitted(List<Entry> entries){
        remember();
        deletedFromWindow.addAll(entries);
        for(Entry entry:entries)forgetSelectedEntry(entry.id,entry.directory);
        adapter.showDeletion(null,deletedFromWindow);
        for(Entry entry:entries)if(entry.directory)
            for(int depth=1;depth<trail.size();depth++)if(entry.id.equals(trail.get(depth).id)){
                jumpTo(depth-1);
                return;
            }
        // A query started before the commit could put the deleted entry back on screen.
        cancelDirectoryRead();
        rows.pauseReads();
        files.removeCallbacks(read);
        readPosted=false;loading=false;readAgain=false;
        Catalog.State state=catalog.state(key);
        if(state!=null){lastRevision=state.revision;readingCaptureTimes=state.capturePending;}
        adapter.refreshFolderPreviews();
        chrome();
        readDirectory();
    }

    private void forgetSelectedEntry(String id,boolean directory){
        String selectedKey=selectionKey(id,directory);
        selectedEntries.remove(selectedKey);
        selection.remove(selectedKey);
    }

    private void mutationFinished(ExplorerMutation.Result result){
        if(isDestroyed() || isFinishing())return;
        if(result.batch()!=null){
            batchFinished(result.batch());
            return;
        }
        if(result.deleted()!=null){
            deleteCommitted(result.deleted());
            return;
        }
        adapter.showDeletion(null,deletedFromWindow);
        if(deleteProgress.getVisibility()==View.VISIBLE && result.error()!=null){
            showDeleteFeedback(AppLanguage.error(result.error(),R.string.pb_error_file_operation),false);
            selectionChrome();
            readDirectory();
            return;
        }
        if(result.unconfirmedDelete()!=null){
            selectionChrome();
            showDeleteConfirmation(result.unconfirmedDelete());
            return;
        }
        if(result.consent()!=null){
            pendingId=result.id();pendingName=result.name();
            selectionChrome();
            try{startIntentSenderForResult(result.consent(),WRITE_PHOTO,null,0,0,0);return;}
            catch(IntentSender.SendIntentException failure){
                pendingId=null;pendingName=null;
                Toast.makeText(this,AppLanguage.text(R.string.pb_error_open_system_permission),Toast.LENGTH_LONG).show();
            }
        }else if(result.error()!=null){
            Toast.makeText(this,AppLanguage.error(result.error(),R.string.pb_error_file_operation),Toast.LENGTH_LONG).show();
        }
        else{
            if(result.name()==null && selection.remove(selectionKey(result.id(),false))){
                selectedEntries.remove(selectionKey(result.id(),false));
                adapter.selectionChanged(selection.active());
            }
            Toast.makeText(this,result.name()==null?AppLanguage.text(R.string.pb_notice_file_deleted):AppLanguage.text(R.string.pb_notice_file_renamed),Toast.LENGTH_SHORT).show();
        }
        selectionChrome();
        readDirectory();
    }

    private void batchFinished(ExplorerMutation.BatchResult result){
        boolean showConsent=preparingBatchConsent;
        preparingBatchConsent=false;
        if(result.consent()!=null){
            if(!showConsent){
                selectionChrome();
                return;
            }
            int request=DELETE_SELECTION;
            pendingChange=result.pendingChange();
            if(pendingChange==null){
                pendingBatchIds=new ArrayList<>();
                for(Entry entry:result.attempted())pendingBatchIds.add(entry.id);
            }else request=CHANGE_SELECTION;
            try{
                startIntentSenderForResult(result.consent(),request,null,0,0,0);
                return;
            }catch(IntentSender.SendIntentException failure){
                pendingBatchIds=null;
                pendingChange=null;
                showDeleteFeedback(AppLanguage.text(R.string.pb_error_open_system_permission),false);
                selectionChrome();
                return;
            }
        }
        int completed=result.completed().size();
        int attempted=result.attempted().size();
        boolean all=completed==attempted && result.error()==null;
        String message=result.message();
        if(result.error()!=null){
            String error=AppLanguage.error(result.error(),R.string.pb_error_file_operation);
            AlbumPresentation.show(this,Appearance.dialog(this)
                    .setTitle(message)
                    .setMessage(result.failure()==null || result.failure().name.isEmpty()?error:result.failure().name+"\n"+error)
                    .setPositiveButton(AppLanguage.text(R.string.pb_action_close),null));
        }
        if(completed>0 && result.kind()!=ExplorerMutation.Batch.COPY)entriesCommitted(result.completed());
        else{
            for(Entry entry:result.completed())forgetSelectedEntry(entry.id,entry.directory);
            readDirectory();
        }
        if(all || selection.count()==0)clearSelection();
        adapter.selectionChanged(selection.active());
        selectionChrome();
        showDeleteFeedback(message,false);
    }

    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==CHANGE_SELECTION && pendingChange!=null){
            ExplorerMutation.Change change=pendingChange;
            pendingChange=null;
            if(result==RESULT_OK){
                mutation.submitChange(change,true);
                showDeleteFeedback(AppLanguage.text(change.kind().progress),true);
            }else{
                showDeleteFeedback(AppLanguage.text(R.string.pb_selection_operation_cancelled),false);
            }
            selectionChrome();
            return;
        }
        if(request==DELETE_SELECTION && pendingBatchIds!=null){
            ArrayList<String> ids=pendingBatchIds;
            pendingBatchIds=null;
            if(result==RESULT_OK){
                List<Entry> entries=new ArrayList<>();
                for(String id:ids){
                    Entry entry=selectedEntries.get(selectionKey(id,false));
                    entries.add(entry==null?new Entry(id,"","",false,-1,-1):entry);
                }
                mutation.finishBatchMediaDelete(key,entries);
                showDeleteFeedback(AppLanguage.text(R.string.pb_selection_deleting),true);
            }else{
                showDeleteFeedback(AppLanguage.text(R.string.pb_notice_delete_cancelled),false);
                readDirectory();
            }
            selectionChrome();
            return;
        }
        if(request!=WRITE_PHOTO || pendingId==null)return;
        String id=pendingId,name=pendingName;pendingId=null;pendingName=null;
        if(result==RESULT_OK)mutation.submit(key,new Entry(id,"","",false,-1,-1),name,true);
        else if(name==null)Toast.makeText(this,AppLanguage.text(R.string.pb_notice_delete_cancelled),Toast.LENGTH_SHORT).show();
        selectionChrome();
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(request,permissions,grants);
        if(request!=DELETE_PERMISSION || pendingId==null)return;
        String id=pendingId;pendingId=null;
        if(grants.length>0 && grants[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)
            mutation.submit(key,new Entry(id,"","",false,-1,-1),null,false);
        else Toast.makeText(this,AppLanguage.text(R.string.pb_notice_delete_permission_denied),Toast.LENGTH_SHORT).show();
        selectionChrome();
    }
    @Override public void onBackPressed(){goBack();}
    private void goBack(){
        if(returningHome)return;
        if(selection.active()){exitSelection();return;}
        if(searching){finishSearch();return;}
        if(traversing && !enteredInTraversal){setTraversal(false);return;}
        if(trail.size()<=Math.max(1,locationDepth)){
            if(fromShelf){returningHome=true;navigation.leaveAlbum(this::finish);}
            else finish();
            return;
        }
        jumpTo(trail.size()-2);
    }

    @Override public void finish(){
        super.finish();
        if(fromShelf)AlbumEntry.legacyWindowMotion(this);
    }
    private int columns(){return listMode?1:thumbnailColumns;}
    private void updateFilePadding(int top){
        int side=listMode?space(10):0,bottom=space(7);
        if(!listMode){
            int seam=thumbnailSpacing.pixels(this,uiSpacing);
            bottom=Math.max(0,thumbnailSpacing.edgePixels(this,uiSpacing)-(seam-seam/2));
        }
        if(files.getPaddingLeft()!=side || files.getPaddingTop()!=top || files.getPaddingBottom()!=bottom)
            files.setPadding(side,top,side,bottom);
    }
    private void selectMode(boolean nextList){
        if(nextList==listMode)return;
        remember();
        prefs.setExplorerGrid(nextList?"list":"grid");
        applyViewMode(nextList);
        chrome();
        if(rows.size()>0)restoreAfterLayout(anchor().position,anchor().offset);
    }

    private boolean applyViewMode(boolean nextList){
        if(nextList==listMode)return false;
        listMode=nextList;
        anchor().offset=0;
        layout.setSpanCount(columns());adapter.listMode(listMode);
        updateItemSpacing();
        updateFilePadding(files.getPaddingTop());
        return true;
    }
    private void selectionChrome(){
        navigation.selectionActions(selectedActions());
        navigation.selection(selection.active(),selection.count(),!pickingCover && rows!=null && rows.size()>0);
        setWindowBackPriority(selection.active() || searching?BackPriority.OVERLAY:
                fromShelf || traversing || trail.size()>1?BackPriority.PAGE:BackPriority.NONE);
    }

    private void chrome(){
        List<String> crumbs=new ArrayList<>(trail.size());
        for(Folder f:trail)crumbs.add(presentation.title(key,f.id,f.name));
        selectionChrome();
        int n=rows==null?0:rows.size();Catalog.State s=catalog.state(key);
        boolean scanning=s!=null&&s.scanning;
        String message=s==null?AppLanguage.text(R.string.pb_explorer_reading):s.status();
        boolean showNotice=!readFailed && resolved && s!=null && s.complete && emptyScanRevision==s.revision;
        boolean mediaOnly=recursiveListing() || MediaAlbumSource.isMedia(key);
        boolean filtering=!searchQuery.isEmpty();
        int countRes=filtering?R.plurals.pb_explorer_result_count:!mediaOnly?R.plurals.pb_explorer_item_count
                :!pickingCover && includeVideos?R.plurals.pb_explorer_media_count:R.plurals.pb_explorer_image_count;
        String count=!readFailed && (resolved || n>0)?AppLanguage.quantity(countRes,n,n):"";
        int scanLabel=BrowseVisual.scanLabel(s);
        navigation.render(new ExplorerChrome.Model(crumbs,listMode,order.label(),descending,scanning,showScopes(),traversing,
                folder().id==null,pickingCover,count,includeVideos,n>0 && !readFailed?scanLabel:0,BrowseVisual.scanIcon(s)));
        noticeTitle.setText(includeVideos?AppLanguage.text(R.string.pb_explorer_no_media):AppLanguage.text(R.string.pb_explorer_no_images));
        noPictures.setVisibility(showNotice?View.VISIBLE:View.GONE);
        updateRetry();
        boolean incomplete=s!=null && !s.complete;
        boolean actualEmpty=!showNotice && !readFailed && !filtering && !incomplete && !scanning && resolved;
        emptyFolderSurface(n==0 && actualEmpty);
        String incompleteMessage=incomplete && s.capturePending?AppLanguage.text(scanLabel):message;
        empty.setText(incomplete?incompleteMessage:filtering?(resolved?AppLanguage.text(R.string.pb_explorer_no_results):AppLanguage.text(R.string.pb_explorer_searching))
                :!resolved?AppLanguage.text(R.string.pb_explorer_loading):AppLanguage.text(R.string.pb_explorer_empty_folder));
        BrowseVisual.icon(empty,incomplete?BrowseVisual.scanIcon(s):filtering?R.drawable.ic_search:actualEmpty?R.drawable.ic_home_folder:0);
        BrowseVisual.icon(noticeTitle,R.drawable.ic_home_photos);
        empty.setVisibility(n==0 && !showNotice && !readFailed?View.VISIBLE:View.GONE);
        messages.setVisibility(n==0 || showNotice || readFailed?View.VISIBLE:View.GONE);
        files.setVisibility(n==0?View.GONE:View.VISIBLE);
        files.setContentDescription(listMode?AppLanguage.text(R.string.pb_explorer_list_description):AppLanguage.text(R.string.pb_explorer_grid_description));
    }
    private void emptyFolderSurface(boolean show){
        if(show==(empty.getBackground()!=null))return;
        if(show){
            empty.setBackground(GlassPane.panel(empty,12));
            CompactShadow.lift(empty,12);
        }else{
            empty.setBackground(null);
            empty.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            empty.setElevation(0);
        }
    }
    private void updateRetry(){
        retry.setVisibility(readFailed?View.VISIBLE:View.GONE);
        retry.setEnabled(readFailed && !loading);
        if(readFailed)retry.setText(loading?AppLanguage.text(R.string.pb_explorer_retrying):AppLanguage.text(R.string.pb_explorer_retry));
    }
    private TextView text(int sp,int color){TextView t=new TextView(this);t.setTextSize(sp);t.setTextColor(ink(color));
        t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.END);return t;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private int space(int n){return uiSpacing.px(this,n);}
}
