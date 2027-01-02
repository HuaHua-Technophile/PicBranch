package dev.picbranch.ui;

import dev.picbranch.Diagnostics;

import static dev.picbranch.AppLanguage.quantity;
import static dev.picbranch.AppLanguage.text;

import dev.picbranch.EffectText;

import dev.picbranch.BranchActivity;
import dev.picbranch.GlassPane;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.view.ViewCompat;
import androidx.core.graphics.Insets;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestManager;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import dev.picbranch.App;
import dev.picbranch.Appearance;
import dev.picbranch.Catalog;
import dev.picbranch.ChromeIconButton;
import dev.picbranch.CompactShadow;
import dev.picbranch.AlbumPresentation;
import dev.picbranch.ListRowThumbnail;
import dev.picbranch.MediaGridLayoutManager;
import dev.picbranch.MediaRecyclerView;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.PhotoSearch;
import dev.picbranch.R;
import dev.picbranch.Prefs;
import dev.picbranch.SettingsActivity;
import dev.picbranch.SettingsSwitch;
import dev.picbranch.SelectionPlayback;
import dev.picbranch.UiSpacing;
import dev.picbranch.ReadingProgress;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.render.RenderSettings;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.ui.ReaderLocator.Anchor;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class GalleryActivity extends BranchActivity {
    private String key, sourceName, currentId, controlSource;
    private BrowseOrder browseOrder;
    private String browseParent,readerSearch;
    private boolean browseDescending,browseDirect,ordered,sizedSearch;
    private long scopeRevision=Long.MIN_VALUE;
    private Catalog catalog;
    private Catalog.State state;
    private PageWindow rows;
    private List<SelectionPlayback.Track> queuedPhotos;
    private boolean openingPlaylist;
    private volatile List<Entry> queueRows=List.of();
    private long queueRevision;
    private RequestManager images;
    private final Runnable changes = this::update;
    private final ExecutorService lookups = Executors.newSingleThreadExecutor();
    // A provider may ignore cancellation until its next read returns. Keep navigation independent.
    private final ExecutorService exifReads = Executors.newSingleThreadExecutor();
    private ReaderLocator locator;
    private GridLayoutManager layout;
    private RecyclerView grid;
    private ViewPager2 pager;
    private ReaderPageTransition pageTurn;
    private Runnable queuedStep;
    private GridAdapter tiles;
    private ViewerAdapter pages;
    private ViewerAdapter continuousPages;
    private RecyclerView stream;
    private int streamIndex,streamOffset;
    private int detachedIndex;
    private boolean attachingReader;
    private boolean streamPinned;
    private String flow="pages";
    private ReaderOptions readerOptions;
    private RenderOptions renderOptions;
    private ReadingProgress marks;
    private ReaderPlayback playback;
    private int shuffleWarmIndex=-1;
    private ImageLoad shuffleWarmLoad;
    private Target<Drawable> shuffleWarmTarget;
    private String decodeKey,recordedId;
    private String appliedTransition;
    private Boolean keptAwake;
    private int recordedPosition=-1,recordedTotal;
    private boolean moving,foreground;
    private boolean recordPosted;
    private final android.graphics.Rect visiblePhoto=new android.graphics.Rect();
    private final Runnable recordOnFrame=()->{
        recordPosted=false;
        recordVisible();
    };
    private volatile ReaderPath pathRequest;
    private ReaderPath.Resolved resolvedPath;
    private ReaderCaptionView caption;
    private ProgressBar slideProgress;
    private ReaderImageFeedback imageFeedback;
    private FrameLayout imageFeedbackArea;
    private boolean imageFeedbackPosted,openLookupFailed,restoreLookupFailed;
    private final Runnable imageFeedbackOnFrame=()->{
        imageFeedbackPosted=false;
        syncImageFeedback();
    };
    private AlertDialog readerDialog,menuDialog,deleteDialog;
    private TextView menuColorMode;
    private String windowColorPhotoId;
    private String pendingDeleteKey,pendingDeleteId;
    private boolean deleting;
    private boolean reopenReader;
    private ReaderSettings.Panel readerPanel=ReaderSettings.Panel.NAVIGATION;
    private boolean qualityPanel;
    private boolean mediaPaused;
    private static final int DELETE_SYSTEM=713, DELETE_PERMISSION=714;
    private static final class Session {
        final android.util.LruCache<String,Integer> angles=new android.util.LruCache<>(128);
        final RandomReading random=new RandomReading();
        final dev.picbranch.ReaderFiles files=new dev.picbranch.ReaderFiles();
        final PendingDelete deletion=new PendingDelete();
    }
    private Session session;
    private boolean resumeSlideshow;
    private TextView title, subhead, empty, pageCount;
    private Button action;
    private Button layoutChoice;
    private LinearLayout gridHeading;
    private ReaderHeader readerHeader;
    private GlassPane navigation;
    private View navigationShadow;
    private ReaderFilmstrip film;
    private LinearLayout timeline;
    private PlaybackSeekBar seek;
    private boolean listMode, toolsVisible;
    private boolean reopenAdjustment;
    private AlertDialog adjustmentDialog;
    private boolean updateAfterGesture;
    private Boolean lastHidden;
    private Prefs prefs;
    private UiSpacing uiSpacing;
    private OriginalSize dimensions;
    private android.util.LruCache<String,Integer> sessionAngles;
    private android.graphics.ColorFilter adjustment;
    private String appliedOrientation, fitMode;
    private String requestedId;
    private long lastOpenLookup=-1;
    private int requestedPosition=-1;
    private ProgressBar progress;
    private GlassPane topChrome;
    private LinearLayout header;
    private ReaderPageControls controls;
    private FrameLayout root, gridPane;
    private Insets controlsInsets = Insets.NONE;
    private Boolean appliedViewerStyle;
    private FrameLayout panel;
    private boolean viewer, destroyed;
    private boolean fromExplorer;
    private Anchor waiting;
    private Anchor returnedPhoto;
    private String zoomId;
    private float[] savedZoom;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Diagnostics.log(Diagnostics.Event.READER);
        uiSpacing=UiSpacing.get(this);
        key = getIntent().getStringExtra("key");
        fromExplorer = getIntent().getBooleanExtra("fromExplorer", false);
        if (key == null || key.isEmpty()) { finish(); return; }
        catalog = App.get(this).catalog();
        if(SelectionPlayback.requested(getIntent())){
            queuedPhotos=SelectionPlayback.opened(getIntent(),saved);
            openingPlaylist=saved==null;
            if(queuedPhotos.isEmpty() || queuedPhotos.stream().anyMatch(track->!track.entry().isImage())){
                leaveExplorerReader(text(R.string.pb_selection_queue_empty));
                return;
            }
        }else if(!checkAlbumAccess(catalog,key))return;
        browseOrder=BrowseOrder.read(getIntent().getStringExtra(AlbumPresentation.SORT));
        browseDescending=getIntent().getBooleanExtra(AlbumPresentation.DESC,false);
        browseParent=getIntent().getStringExtra(AlbumPresentation.SCOPE);
        readerSearch=getIntent().getStringExtra(Catalog.HOME_SEARCH);
        PhotoSearch filter=PhotoSearch.parse(readerSearch);
        sizedSearch=filter!=null && filter.sized();
        if(!sizedSearch && !Catalog.homeFeed(key))readerSearch=null;
        browseDirect=!key.startsWith("media.") && getIntent().getBooleanExtra(AlbumPresentation.DIRECT,false);
        ordered=readerSearch!=null || Catalog.homeFeed(key) || browseOrder!=BrowseOrder.DEFAULT || browseDescending || browseParent!=null || browseDirect
                || key.startsWith("media.") && getIntent().hasExtra(AlbumPresentation.SORT);
        prefs=new Prefs(this);
        readerOptions=ReaderOptions.forGallery(this,key,saved);
        renderOptions=new RenderOptions(this);
        decodeKey=renderOptions.decodeKey();
        marks=new ReadingProgress(this);
        flow=readerOptions.flow();
        dimensions=new OriginalSize(this,catalog);
        Object retained=getLastNonConfigurationInstance();
        session=retained instanceof Session?(Session)retained:new Session();
        if(saved!=null && retained==null)session.random.restore(saved.getStringArrayList("randomIds"),saved.getInt("randomCursor",-1));
        sessionAngles=session.angles;
        playback=new ReaderPlayback(this,key,catalog,readerOptions,new ReaderPlayback.Host() {
            public int index(){return readerIndex();}
            public int count(){return rows.count;}
            public Entry selected(){return rows.peek(readerIndex());}
            public Entry at(int position){return rows.peek(position);}
            public boolean viewing(){return viewer && !destroyed;}
            public int position(String id)throws IOException{return restorePosition(id);}
            public boolean ordered(){return ordered;}
            public boolean queueOrder(){return queuedPhotos!=null;}
            public void jump(int index,int direction){go(index,direction);}
            public Catalog.AlbumTarget adjacentAlbum(int direction){
                if(readerSearch!=null)return null;
                return catalog.adjacentSystemAlbum(key,direction,ordered?browseOrder:null,browseDescending);
            }
            public void openAlbum(Catalog.AlbumTarget album){
                Intent next=new Intent(GalleryActivity.this,GalleryActivity.class).putExtra("key",album.key)
                    .putExtra("label",album.label).putExtra("openId",album.id)
                    .putExtra("fromExplorer",fromExplorer);
                if(ordered)next.putExtra(AlbumPresentation.SORT,browseOrder.name()).putExtra(AlbumPresentation.DESC,browseDescending);
                startActivity(next);
                finish();
            }
            public void playbackUi(boolean running,int value){
                if(slideProgress==null)return;
                slideProgress.setVisibility(running && viewer && readerOptions.flag("slideProgress",true)?View.VISIBLE:View.GONE);
                slideProgress.setProgress(value);
                positionBottomOverlays();
            }
        },lookups,session.random);
        listMode="list".equals(prefs.grid());
        fitMode=prefs.fit(); adjustment=prefs.colorFilter();
        toolsVisible=saved!=null && saved.getBoolean("toolsVisible");
        reopenAdjustment=saved!=null && saved.getBoolean("adjustmentOpen");
        if(saved!=null){
            streamOffset=saved.getInt("streamOffset");streamIndex=saved.getInt("viewIndex");detachedIndex=streamIndex;
            if(retained!=null || !saved.getBoolean("deleteInFlight")){
                pendingDeleteKey=saved.getString("deleteKey");pendingDeleteId=saved.getString("deleteId");
            }
            resumeSlideshow=saved.getBoolean("sliding");
            reopenReader=saved.getBoolean("readerDialog");
            qualityPanel=saved.getBoolean("qualityPanel");
            for(ReaderSettings.Panel panel:ReaderSettings.Panel.values()){
                if(panel.name().equals(saved.getString("readerPanel")))readerPanel=panel;
            }
        }else resumeSlideshow=queuedPhotos!=null;
        appliedOrientation=saved==null?null:saved.getString("orientationPref");
        requestedId=saved==null?getIntent().getStringExtra("openId"):saved.getString("pendingOpen");
        if (saved!=null && saved.getString("angleId")!=null)
            sessionAngles.put(saved.getString("angleId"),saved.getInt("angle"));
        sourceName = getIntent().getStringExtra("label");
        if (sourceName == null) {
            sourceName = text(R.string.pb_reader_gallery);
            lookups.execute(() -> {
                String label = App.get(this).sources().label(key);
                runOnUiThread(() -> { if (!destroyed) { sourceName = label; refreshChrome(); } });
            });
        }
        PhotoRequests.install(this);
        images = Glide.with(this);
        rows=new PageWindow(this::readPhotos,
                this::pageLoaded,this::scheduleImageFeedback);
        locator=new ReaderLocator(lookups,this::runOnUiThread,this::restorePosition);
        waiting = saved == null ? null : new Anchor(saved);
        viewer = waiting != null && waiting.viewer;
        if (saved != null) { zoomId = saved.getString("zoomId"); savedZoom = saved.getFloatArray("zoom"); }
        build();
        session.files.attach(this,this::stableSelection,this::renamed);
        if(queuedPhotos!=null)refreshQueue();
        else{
            catalog.listen(changes);
            if(key.startsWith("media."))catalog.refresh(key);
            else if (catalog.state(key) == null || saved == null && !fromExplorer) catalog.enter(key);
            update();
        }
    }

    private List<Entry> readPhotos(int offset,int limit,android.os.CancellationSignal signal){
        if(queuedPhotos!=null){
            List<Entry> available=queueRows;
            return offset>=available.size()?List.of():available.subList(offset,Math.min(offset+limit,available.size()));
        }
        return catalog.readerPage(key,browseParent,browseDirect,ordered?browseOrder:null,browseDescending,
                offset,limit,readerSearch,signal);
    }

    private PhotoRequests.Photo photoRequest(Entry entry){
        HomePhotoId item=queuedPhotos==null?null:HomePhotoId.unpack(entry.id);
        if(item==null)return new PhotoRequests.Photo(key,entry,state.generation);
        Catalog.State media=catalog.state(item.source());
        return new PhotoRequests.Photo(item.source(),entry.withIdentity(item.id()),media==null?state.generation:media.generation);
    }

    // Save identity before dropping any row that a changed permission might hide.
    // Queue and album refreshes must invalidate all three reader adapters together.
    private void resetReaderForAccessCheck(){
        if(waiting==null && requestedId==null && rows.count>0){
            waiting=capture();
            saveCurrentZoom();
        }
        playback.selectionStarted();
        playback.orderChanged();
        clearShuffleWarm();
        recordedId=null;
        rows.invalidate();
        rows.count=0;
        state=null;
        scopeRevision=Long.MIN_VALUE;
        lastOpenLookup=Long.MIN_VALUE;
        tiles.notifyDataSetChanged();
        pages.notifyDataSetChanged();
        continuousPages.notifyDataSetChanged();
        film.refresh();
    }

    private void refreshQueue(){
        long request=++queueRevision;
        List<SelectionPlayback.Track> snapshot=queuedPhotos;
        if(rows.count>0){
            resetReaderForAccessCheck();
            queueRows=List.of();
            refreshChrome();
        }
        lookups.execute(()->{
            List<Entry> photos=SelectionPlayback.readable(getApplicationContext(),snapshot)
                    .stream().map(track->track.entry().withIdentity(track.packedId()))
                    .collect(java.util.stream.Collectors.toList());
            runOnUiThread(()->{
                if(destroyed || isFinishing() || request!=queueRevision)return;
                if(photos.isEmpty()){
                    leaveExplorerReader(text(R.string.pb_reader_no_viewable_photos));
                    return;
                }
                queueRows=List.copyOf(photos);
                if(requestedId!=null && restoreQueuedPosition(requestedId)<0){
                    if(openingPlaylist){
                        leaveExplorerReader(text(R.string.pb_playlist_unavailable));
                        return;
                    }
                    requestedId=photos.get(0).id;
                }
                openingPlaylist=false;
                applyUpdate(SelectionPlayback.photoState(photos.size(),request),photos.size());
            });
        });
    }

    private int dp(float value) { return Math.round(getResources().getDisplayMetrics().density * value); }
    private int space(int value){return uiSpacing.px(this,value);}

    @Override public Object onRetainNonConfigurationInstance() { return session; }

    @Override protected void onResume() {
        super.onResume();
        if (prefs==null || rows==null) return;
        if(mediaPaused && queuedPhotos==null && !checkAlbumAccess(catalog,key))return;
        controlSource=null;
        foreground=true;playback.foreground(true);
        session.deletion.attach(result->{
            deleting=false;
            if(!Catalog.homeFeed(key) && !result.source().equals(key))return;
            if(result.error()!=null){
                finishDelete(dev.picbranch.AppLanguage.error(result.error(),R.string.pb_reader_delete_failed));
                return;
            }
            if(result.consent()==null){
                if(result.unconfirmed()!=null)showDeleteConfirmation(result.source(),result.unconfirmed());
                else {
                    SelectionPlayback.deleted(result.source(),result.id());
                    finishDelete(text(R.string.pb_reader_deleted));
                    reloadQueue();
                }
                return;
            }
            pendingDeleteKey=result.source();pendingDeleteId=result.id();
            try{startIntentSenderForResult(result.consent(),DELETE_SYSTEM,null,0,0,0);}
            catch(android.content.IntentSender.SendIntentException ex){finishDelete(text(R.string.pb_reader_delete_confirmation_failed));}
        });
        if(mediaPaused && queuedPhotos!=null){
            mediaPaused=false;
            refreshQueue();
        }else if(mediaPaused && (key.startsWith("media.") || Catalog.homeFeed(key))){
            mediaPaused=false;
            resetReaderForAccessCheck();
            if(Catalog.CUSTOM_FEED.equals(key))update();else catalog.refresh(key);
        }
        String desired=prefs.orientation();
        if (!desired.equals(appliedOrientation)) {
            appliedOrientation=desired;
            int orientation=desired.equals("portrait")?ActivityInfo.SCREEN_ORIENTATION_PORTRAIT:
                desired.equals("landscape")?ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE:ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
            if (getRequestedOrientation()!=orientation) setRequestedOrientation(orientation);
        }
        applyPreferences();
    }
    @Override protected void onStop(){
        if(exifDialog!=null && !exifDialog.awaitingConsent())exifDialog.dismiss();
        super.onStop();
    }
    @Override protected void onPause() {
        foreground=false;
        if(queuedPhotos!=null)queueRevision++;
        clearShuffleWarm();
        cancelTurn();
        if(seek!=null)seek.interruptDrag();
        if(session!=null)session.deletion.detach();
        if(playback!=null)playback.foreground(false);
        mediaPaused=true;
        super.onPause();
    }
    @Override public void onWindowFocusChanged(boolean focus) {super.onWindowFocusChanged(focus);if(playback!=null)playback.focus(focus);}

    private void applyPreferences() {
        cancelTurn();
        playback.updateMode();
        if(!readerOptions.random())clearShuffleWarm();
        boolean nextList="list".equals(prefs.grid());
        if (nextList!=listMode) {
            Anchor anchor=waiting==null?capture():waiting;
            listMode=nextList;
            layout.setSpanCount(columns());
            tiles.notifyDataSetChanged();
            // The returned photo can be outside the shorter list's first viewport. If its
            // identity still matches this window, anchor the very first layout to it.
            Entry known=rows.peek(anchor.gridIndex);
            if(anchor==returnedPhoto && waiting==null && known!=null && known.id.equals(anchor.gridId))
                layout.scrollToPositionWithOffset(anchor.gridIndex,anchor.offset);
            else if(rows.count>0)resolve(anchor);
        }
        fitMode=prefs.fit();
        adjustment=prefs.colorFilter();
        String nextFlow=readerOptions.flow();
        if(!nextFlow.equals(flow)){
            int index=readerIndex();saveCurrentZoom();flow=nextFlow;streamOffset=0;
            ((LinearLayoutManager)stream.getLayoutManager()).setOrientation(flow.equals("horizontal")?RecyclerView.HORIZONTAL:RecyclerView.VERTICAL);
            setReaderPosition(index,0,0);
        }
        updateTransition();
        String nextKey=renderOptions.decodeKey();
        if(!nextKey.equals(decodeKey)){
            clearShuffleWarm();
            decodeKey=nextKey;root.post(()->{
                if(destroyed)return;
                tiles.notifyDataSetChanged();film.refresh();
                if(pager.getAdapter()!=null)pages.notifyDataSetChanged();
                if(stream.getAdapter()!=null)continuousPages.notifyDataSetChanged();
            });
        }
        applyToPages();
        refreshChrome();
        scheduleVisibleRecord();
    }

    private boolean continuous(){return !"pages".equals(flow);}
    private int readerIndex(){return continuous()?streamIndex:pager.getAdapter()==null?detachedIndex:pager.getCurrentItem();}
    private RecyclerView readerList(){return continuous()?stream:(RecyclerView)pager.getChildAt(0);}
    private void setReaderPosition(int index,int direction,int offset) {
        cancelTurn();
        if(rows.count==0)return;
        index=Math.max(0,Math.min(rows.count-1,index));
        if(continuous()){
            streamPinned=true;streamIndex=index;streamOffset=offset;
            ((LinearLayoutManager)stream.getLayoutManager()).scrollToPositionWithOffset(index,offset);
        } else {
            detachedIndex=index;
            if(pager.getAdapter()==null)return;
            String effect=ValueAnimator.areAnimatorsEnabled()?readerOptions.transition():"none";
            boolean animate=direction!=0 && index!=pager.getCurrentItem() && !"none".equals(effect);
            // Only an ordinary neighbouring step can use ViewPager2's physical scroll.
            boolean nativeStep=animate && (queuedPhotos!=null || !readerOptions.random()) && index==pager.getCurrentItem()+direction;
            if(animate && !nativeStep && pager.isShown() && pager.getWidth()>0
                    && pager.getScrollState()==ViewPager2.SCROLL_STATE_IDLE){
                FullHolder previous=currentHolder();
                if(previous!=null && previous.image.getDrawable()!=null)
                    pageTurn.begin(previous,previous.image,direction,effect);
            }
            pager.setCurrentItem(index,nativeStep);
        }
    }
    private void mountReader(boolean displayPage) {
        if(attachingReader)return;
        boolean paged=displayPage && !continuous(), longForm=displayPage && continuous();
        if((pager.getAdapter()!=null)==paged && (stream.getAdapter()!=null)==longForm)return;
        RecyclerView inner=(RecyclerView)pager.getChildAt(0);
        if(inner.isComputingLayout() || stream.isComputingLayout()){
            root.post(()->{if(!destroyed)refreshChrome();});return;
        }
        attachingReader=true;
        try {
            if(!paged && pager.getAdapter()!=null){
                cancelTurn();
                detachedIndex=pager.getCurrentItem();pager.setAdapter(null);inner.getRecycledViewPool().clear();
            }
            if(!longForm && stream.getAdapter()!=null){
                stream.setAdapter(null);stream.getRecycledViewPool().clear();
            }
            if(paged && pager.getAdapter()==null){
                int selected=detachedIndex;pager.setAdapter(pages);setReaderPosition(selected,0,0);
            }
            if(longForm && stream.getAdapter()==null){
                stream.setAdapter(continuousPages);setReaderPosition(streamIndex,0,streamOffset);
            }
        } finally {attachingReader=false;}
    }
    private void updateTransition() {
        String transition=ValueAnimator.areAnimatorsEnabled()?readerOptions.transition():"none";
        boolean nativeSwipe=(queuedPhotos!=null || !readerOptions.random() && readerOptions.boundary().equals("none"))
                && !transition.equals("none");
        if(pager.isUserInputEnabled()!=nativeSwipe)pager.setUserInputEnabled(nativeSwipe);
        if(transition.equals(appliedTransition))return;
        appliedTransition=transition;
        RecyclerView attached=(RecyclerView)pager.getChildAt(0);
        for(int i=0;i<attached.getChildCount();i++)resetInactiveTransform(attached.getChildAt(i));
        switch(transition){
            case "fade" -> pager.setPageTransformer((page,offset)->{
                page.setAlpha(1-Math.min(1,Math.abs(offset)));
                page.setTranslationX(-offset*page.getWidth());
            });
            case "flip" -> pager.setPageTransformer((page,offset)->page.setRotationY(-85*offset));
            default -> pager.setPageTransformer(null);
        }
    }

    private void resetInactiveTransform(View page) {
        if(!"fade".equals(appliedTransition)){
            page.setAlpha(1);
            page.setTranslationX(0);
        }
        if(!"flip".equals(appliedTransition))page.setRotationY(0);
    }

    private int columns() {
        if (listMode) return 1;
        return Math.max(1,Math.min(16,(grid.getWidth()-grid.getPaddingLeft()-grid.getPaddingRight())/dp(108)));
    }

    private TextView label(float sp, int colorResource) {
        return configureLabel(new TextView(this),sp,colorResource);
    }

    private TextView glassLabel(float sp,int colorResource){
        EffectText view=new EffectText(this);
        configureLabel(view,sp,colorResource);
        view.setEffectSurface(EffectText.Surface.GLASS);
        return view;
    }

    private TextView configureLabel(TextView t,float sp,int colorResource){
        t.setTextSize(sp);
        t.setTextColor(ink(colorResource));
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setSingleLine();
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    private Button button(String label, Runnable click) {
        Button b = new Button(this, null, android.R.attr.borderlessButtonStyle);
        b.setAllCaps(false);
        b.setText(label);
        b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},
            new int[]{ink(R.color.pb_secondary),ink(R.color.pb_accent)}));
        b.setMinWidth(dp(48)); b.setMinimumWidth(dp(48));
        b.setMinimumHeight(dp(48)); b.setMinHeight(dp(48));
        b.setPadding(space(10),0,space(10),0);
        b.setOnClickListener(v -> click.run());
        return b;
    }

    private void build() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(),false);
        if (android.os.Build.VERSION.SDK_INT>=28) {
            WindowManager.LayoutParams attrs=getWindow().getAttributes();
            attrs.layoutInDisplayCutoutMode=android.os.Build.VERSION.SDK_INT>=30
                    ?WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    :WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(attrs);
        }
        root = new FrameLayout(this);
        root.setBackgroundColor(ink(R.color.pb_background));
        ViewCompat.setOnApplyWindowInsetsListener(root,(v,i) -> {
            controlsInsets=i.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.displayCutout());
            positionChrome();
            return i;
        });
        GlassPane.Scene scene=new GlassPane.Scene(this);
        panel=scene;
        root.addView(panel,-1,-1);
        gridPane = new FrameLayout(this);
        panel.addView(gridPane,-1,-1);
        topChrome = new GlassPane(this,16,GlassPane.Layer.MEDIA_CHROME);
        topChrome.backdrop(scene);
        topChrome.setOrientation(LinearLayout.VERTICAL);
        topChrome.setClickable(true);
        topChrome.setElevation(dp(2));
        header = new LinearLayout(this);
        header.setPadding(space(4),space(3),space(6),space(3));
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBaselineAligned(false);
        // Same back affordance as the explorer, settings and viewer chrome: a tinted vector, not a
        // font glyph, so the optical size and the ripple match every other 48dp toolbar control.
        ChromeIconButton back = new ChromeIconButton(this,R.drawable.ic_explorer_back,
                text(R.string.pb_action_back),this::onBackPressed);
        header.addView(back, dp(48), dp(48));
        gridHeading = new LinearLayout(this);
        gridHeading.setOrientation(LinearLayout.VERTICAL);
        gridHeading.setGravity(Gravity.CENTER_VERTICAL);
        title = glassLabel(21,R.color.pb_text);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        subhead = glassLabel(12,R.color.pb_text);
        gridHeading.addView(title); gridHeading.addView(subhead);
        header.addView(gridHeading, new LinearLayout.LayoutParams(0, -2, 1));
        action = button(text(R.string.pb_reader_refresh), () -> {
            if(queuedPhotos!=null)refreshQueue();
            else if(state!=null && state.scanning)catalog.cancel(key);
            else catalog.refreshOriginals(key);
        });
        layoutChoice=button(text(R.string.pb_settings_list),this::changeLayout);
        header.addView(layoutChoice);
        readerHeader=new ReaderHeader(this,this::stableId,this::showPhotoExif);
        header.addView(readerHeader,new LinearLayout.LayoutParams(0,-2,1));
        header.addView(action);
        topChrome.addView(header, -1, -2);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true);
        progress.setIndeterminateTintList(ColorStateList.valueOf(ink(R.color.pb_accent)));
        topChrome.addView(progress, -1, dp(3));
        grid = new MediaRecyclerView(this,this::abandonRestore);
        grid.setContentDescription(text(R.string.pb_reader_photo_grid));
        grid.setPadding(space(3),space(2),space(3),space(4));
        grid.setClipToPadding(false);
        grid.setItemAnimator(null);
        layout = new MediaGridLayoutManager(this, listMode?1:3);
        grid.setLayoutManager(layout);
        tiles = new GridAdapter();
        grid.setAdapter(tiles);
        grid.addOnLayoutChangeListener((v,l,t,r,b,oldL,oldT,oldR,oldB) -> {
            int columns = columns();
            if (columns != layout.getSpanCount()) {
                grid.post(() -> { if (!destroyed && columns()!=layout.getSpanCount()) layout.setSpanCount(columns()); });
            }
        });
        grid.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrollStateChanged(RecyclerView r, int s) {
                if (s == RecyclerView.SCROLL_STATE_DRAGGING) abandonRestore();
            }
        });
        gridPane.addView(grid);
        empty = label(16, R.color.pb_secondary);
        empty.setPadding(space(24),0,space(24),0);
        empty.setSingleLine(false);
        empty.setGravity(Gravity.CENTER);
        panel.addView(empty);

        pager = new ViewPager2(this);
        pager.setBackgroundColor(ink(R.color.pb_viewer));
        ((RecyclerView)pager.getChildAt(0)).setItemAnimator(null);
        pages = new ViewerAdapter(false);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override public void onPageSelected(int index) {
                if(continuous() || attachingReader || !viewer || pager.getAdapter()==null || index!=pager.getCurrentItem())return;
                detachedIndex=index;
                Entry entry = rows.peek(index);
                currentId = entry == null ? null : entry.id;
                refreshChrome();
                if (viewer) pager.post(()->{ if(!destroyed) applyToPages(); });
            }
            @Override public void onPageScrollStateChanged(int s) {
                if(!continuous()){
                    if(s==ViewPager2.SCROLL_STATE_DRAGGING){abandonRestore();playback.selectionStarted();}
                    updateReaderMotion(s!=ViewPager2.SCROLL_STATE_IDLE);
                    scheduleImageFeedback();
                    if(s==ViewPager2.SCROLL_STATE_IDLE)scheduleVisibleRecord();
                }
            }
            @Override public void onPageScrolled(int position,float offset,int pixels) {
                if(!continuous() && pixels==0 && position==pager.getCurrentItem())scheduleVisibleRecord();
            }
        });
        pageTurn=new ReaderPageTransition(pager,ink(R.color.pb_viewer),images,()->{
            recordVisible();
            scheduleVisibleRecord();
            scheduleImageFeedback();
        });
        panel.addView(pageTurn);
        stream=new RecyclerView(this);
        stream.setContentDescription(text(R.string.pb_reader_continuous_a11y));
        stream.setBackgroundColor(ink(R.color.pb_viewer));
        stream.setItemAnimator(null);
        stream.setLayoutManager(new LinearLayoutManager(this,flow.equals("horizontal")?RecyclerView.HORIZONTAL:RecyclerView.VERTICAL,false));
        continuousPages=new ViewerAdapter(true);
        stream.addOnScrollListener(new RecyclerView.OnScrollListener(){
            public void onScrollStateChanged(RecyclerView r,int state){
                if(!continuous() || !viewer)return;
                updateReaderMotion(state!=RecyclerView.SCROLL_STATE_IDLE);
                scheduleImageFeedback();
                if(state==RecyclerView.SCROLL_STATE_DRAGGING){
                    streamPinned=false;abandonRestore();playback.selectionStarted();
                }
                if(state==RecyclerView.SCROLL_STATE_IDLE){updateStreamPosition();scheduleVisibleRecord();}
            }
            public void onScrolled(RecyclerView r,int dx,int dy){
                if((dx!=0 || dy!=0) && !moving)streamPinned=false;
                if(continuous() && viewer && !moving){
                    updateStreamPosition();
                    if(r.getScrollState()==RecyclerView.SCROLL_STATE_IDLE)scheduleVisibleRecord();
                }
            }
        });
        panel.addView(stream);
        Button retryPhoto=button(text(R.string.pb_reader_retry_photo),this::retryCurrentPhoto);
        retryPhoto.setTextColor(ink(R.color.pb_on_accent));
        GradientDrawable retryFill=new GradientDrawable();
        retryFill.setCornerRadius(dp(10));
        retryFill.setColor(ink(R.color.pb_accent));
        retryPhoto.setBackground(feedback(R.color.pb_on_accent,retryFill));
        imageFeedback=new ReaderImageFeedback(this,retryPhoto);
        imageFeedbackArea=new FrameLayout(this);
        imageFeedbackArea.setClipChildren(false);
        imageFeedbackArea.setElevation(dp(4));
        imageFeedbackArea.addView(imageFeedback,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
        caption=new ReaderCaptionView(this);
        root.addView(caption,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM|Gravity.START));
        slideProgress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        slideProgress.setContentDescription(text(R.string.pb_reader_slideshow_progress));
        slideProgress.setIndeterminate(false);slideProgress.setMax(1000);slideProgress.setVisibility(View.GONE);
        slideProgress.setProgressTintList(ColorStateList.valueOf(ink(R.color.pb_accent)));
        panel.addView(slideProgress,new FrameLayout.LayoutParams(-1,dp(4),Gravity.BOTTOM));
        navigationShadow=new View(this);
        navigationShadow.setId(R.id.pb_reader_bottom_shadow);
        navigationShadow.setVisibility(View.GONE);
        navigationShadow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        navigationShadow.setBackground(CompactShadow.edge(true));
        root.addView(navigationShadow,new FrameLayout.LayoutParams(-1,dp(CompactShadow.EDGE_DP),Gravity.BOTTOM));
        navigation = new GlassPane(this,0);
        navigation.backdrop(scene);
        navigation.setOrientation(LinearLayout.VERTICAL);
        navigation.setClickable(true);
        film=new ReaderFilmstrip(this,rows,images,this::photoRequest,playback::direct);
        navigation.addView(film,-1,dp(63));
        seek=new PlaybackSeekBar(this);
        seek.setContentDescription(text(R.string.pb_reader_photo_progress));
        seek.bind(()->{cancelTurn();playback.selectionStarted();scheduleImageFeedback();},
                value->pageCount.setText(text(R.string.pb_reader_page_counter,value+1,rows.count)),
                playback::direct,this::refreshChrome);
        timeline=new LinearLayout(this);
        timeline.setGravity(Gravity.CENTER_VERTICAL);
        timeline.addView(seek,new LinearLayout.LayoutParams(0,dp(48),1));
        pageCount=glassLabel(13,R.color.pb_on_viewer);
        pageCount.setPaddingRelative(0,0,dp(16),0);
        timeline.addView(pageCount);
        navigation.addView(timeline,-1,-2);
        controls=new ReaderPageControls(this);
        controls.bind(this::stableId,()->fileAction(true),()->confirmDelete(stableId()),
                this::toggleMark,()->fileAction(false),this::adjustments,this::changeLayout);
        navigation.addView(controls, -1, -2);
        root.addView(topChrome,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
        root.addView(navigation,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        root.addView(imageFeedbackArea,new FrameLayout.LayoutParams(-1,-1));
        topChrome.addOnLayoutChangeListener((v,l,t,r,b,oldL,oldT,oldR,oldB)->{positionGrid();positionBottomOverlays();});
        navigation.addOnLayoutChangeListener((v,l,t,r,b,oldL,oldT,oldR,oldB)->positionBottomOverlays());
        root.addOnLayoutChangeListener((v,l,t,r,b,oldL,oldT,oldR,oldB)->{
            if(b-t!=oldB-oldT)positionBottomOverlays();
            if(viewer && (b-t>r-l)!=(oldB-oldT>oldR-oldL) && readerOptions.landscapeTurn()!=0)
                root.post(()->{if(!destroyed)applyToPages();});
        });
        setContentView(root);
        refreshChrome();
    }

    // Image coordinates are independent of system-bar visibility and chrome height.
    // The grid and interactive overlays alone reserve space for system controls.
    private void positionChrome() {
        Insets i=controlsInsets;
        int gutter=space(UiSpacing.TOOLBAR_GUTTER_DP);
        margins(topChrome,i.left+gutter,i.top+space(4),i.right+gutter,0);
        navigation.setPadding(i.left,0,i.right,i.bottom);
        positionBottomOverlays();
        positionGrid();
    }
    private void positionBottomOverlays() {
        if(navigation==null || slideProgress==null)return;
        Insets i=controlsInsets;
        boolean barVisible=navigation.getVisibility()==View.VISIBLE;
        int bottom=barVisible?Math.max(i.bottom,navigation.getHeight()):i.bottom;
        int progressHeight=slideProgress.getVisibility()==View.VISIBLE?dp(4):0;
        // This bar is flush with the bottom of the window. Cast onto the image above it.
        navigationShadow.setVisibility(barVisible && navigation.getHeight()>0?View.VISIBLE:View.GONE);
        navigationShadow.setTranslationY(-bottom-progressHeight);
        margins(slideProgress,i.left,0,i.right,bottom);
        margins(caption,i.left,0,i.right,bottom+progressHeight);
        int top=topChrome.getVisibility()==View.VISIBLE?Math.max(i.top,topChrome.getBottom()):i.top;
        if(root.getHeight()-top-bottom<dp(56)){top=i.top;bottom=i.bottom;}
        margins(imageFeedbackArea,i.left,top,i.right,bottom);
    }
    private void positionGrid() {
        if(gridPane.getVisibility()!=View.VISIBLE)return;
        margins(gridPane,controlsInsets.left,0,controlsInsets.right,controlsInsets.bottom);
        int top=controlsInsets.top+space(4)+Math.max(dp(58),topChrome.getHeight())+space(2);
        if(grid.getPaddingTop()!=top)grid.setPaddingRelative(space(3),top,space(3),space(4));
    }
    private static void margins(View view,int left,int top,int right,int bottom) {
        FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)view.getLayoutParams();
        if(p.leftMargin==left && p.topMargin==top && p.rightMargin==right && p.bottomMargin==bottom)return;
        p.setMargins(left,top,right,bottom);
        view.setLayoutParams(p);
    }

    private void abandonRestore() {
        locator.cancelRestore();waiting=null;returnedPhoto=null;restoring=false;restoreLookupFailed=false;
    }
    private void cancelTurn(){
        queuedStep=null;
        if(pageTurn!=null && pageTurn.active()){
            pageTurn.finish();
            scheduleVisibleRecord();
            scheduleImageFeedback();
        }
    }
    private void move(int step){move(step,readerOptions.random());}
    private void move(int step,boolean random){
        if(pageTurn.active()){queuedStep=()->move(step,random);return;}
        playback.step(step,false,random);
    }
    private void go(int index,int direction) {
        if (index<0 || index>=rows.count) return;
        abandonRestore();moving=true;
        try {setReaderPosition(index,direction,0);} finally {moving=false;}
        refreshChrome();
    }

    private void toggleTools() {
        toolsVisible=!toolsVisible;
        if(toolsVisible && (resolvedPath==null || resolvedPath.caption()==null))pathRequest=null;
        refreshChrome();
        applyToPages();
    }
    private void adjustments() {
        if (adjustmentDialog!=null || !viewer) return;
        playback.stop();
        adjustmentDialog=RenderSettings.showReaderAdjustments(this,renderOptions,this::applyPreferences,
                ()->adjustmentDialog=null,()->angle(stableId()),this::rotate);
        updateEffectPreview();
    }
    private void updateEffectPreview(){
        if(!showing(adjustmentDialog))return;
        FullHolder holder=currentHolder();
        if(holder!=null && holder.fullReady && holder.id!=null && holder.id.equals(stableId()))
            RenderSettings.showPreview(adjustmentDialog,holder.image.getDrawable());
    }
    private void changeLayout() {
        if (!viewer) { prefs.setGrid(listMode?"grid":"list"); applyPreferences(); return; }
        if(showing(menuDialog))return;
        Entry menuPhoto=stableSelection();
        String menuId=menuPhoto==null?null:menuPhoto.id;
        boolean playing=playback.playing(),home=Catalog.homeFeed(key);
        String title=text(R.string.pb_reader_tools_title);
        var items=new java.util.ArrayList<>(List.of(
                readerAction(R.drawable.ic_settings_touch,ReaderSettings.Panel.NAVIGATION),
                readerAction(R.drawable.ic_display_caption,ReaderSettings.Panel.SCREEN),
                readerAction(R.drawable.ic_display_video,ReaderSettings.Panel.SLIDESHOW),
                new AlbumPresentation.VisualAction(R.drawable.ic_settings_quality,text(R.string.pb_settings_quality_and_background),
                        ()->showReaderSettings(null)),
                new AlbumPresentation.VisualAction(R.drawable.ic_home_settings,text(R.string.pb_reader_app_settings),
                        ()->startActivity(new Intent(this,SettingsActivity.class))),
                new AlbumPresentation.VisualAction(playing?R.drawable.ic_reader_pause:R.drawable.ic_reader_play,
                        text(playing?R.string.pb_reader_pause_slideshow:R.string.pb_reader_play_slideshow),
                        ()->{playback.toggle();refreshChrome();})
        ));
        if(menuPhoto!=null && menuPhoto.isImage())items.add(0,new AlbumPresentation.VisualAction(
                R.drawable.ic_selection_edit,text(R.string.ed_edit),()->editPhoto(menuId)));
        if(home)items.add(new AlbumPresentation.VisualAction(R.drawable.ic_explorer_folder,
                text(R.string.pb_home_open_album),()->openSourceAlbum(menuId)));
        menuDialog=AlbumPresentation.actions(this,title,items,readerToolsTitle(title));
        updateColorModeLabel();
        menuDialog.setOnDismissListener(dialog->{
            if(menuDialog==dialog){menuDialog=null;menuColorMode=null;}
        });
    }
    private View readerToolsTitle(String title){
        LinearLayout content=new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPaddingRelative(space(24),space(15),space(24),space(7));
        TextView heading=glassLabel(20,R.color.pb_text);
        heading.setSingleLine(false);
        heading.setText(title);
        heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        ViewCompat.setAccessibilityHeading(heading,true);
        content.addView(heading,-1,-2);
        menuColorMode=glassLabel(13,R.color.pb_secondary);
        menuColorMode.setSingleLine(false);
        menuColorMode.setId(R.id.pb_visual_color_request);
        menuColorMode.setPadding(0,space(3),0,0);
        content.addView(menuColorMode,-1,-2);
        if(queuedPhotos==null){
            var shuffle=SettingsSwitch.row(this,text(R.string.pb_settings_shuffle_pages),0);
            shuffle.setChecked(readerOptions.random());
            shuffle.setOnCheckedChangeListener((button,enabled)->setShuffle(enabled));
            content.addView(shuffle,-1,-2);
        }
        return content;
    }
    private void setShuffle(boolean enabled){
        readerOptions.put("random",enabled);
        applyPreferences();
        playback.refreshTimer();
    }
    private void updateColorModeLabel(){
        if(menuColorMode==null)return;
        Entry photo=stableSelection();
        FullHolder holder=photo==null?null:currentHolder();
        int label=R.string.pb_visual_color_unconfirmed;
        if(holder!=null && holder.image.getDrawable()!=null && photo.id.equals(windowColorPhotoId)){
            label=switch(getWindow().getColorMode()){
                case ActivityInfo.COLOR_MODE_HDR -> R.string.pb_visual_color_hdr;
                case ActivityInfo.COLOR_MODE_WIDE_COLOR_GAMUT -> R.string.pb_visual_color_wide;
                default -> R.string.pb_visual_color_default;
            };
        }
        String value=text(R.string.pb_visual_color_request,text(label));
        if(!value.contentEquals(menuColorMode.getText()))menuColorMode.setText(value);
    }
    private AlbumPresentation.VisualAction readerAction(int icon,ReaderSettings.Panel panel){
        return new AlbumPresentation.VisualAction(icon,text(panel.titleId()),()->showReaderSettings(panel));
    }
    private void showReaderSettings(ReaderSettings.Panel panel){
        if(showing(readerDialog))return;
        qualityPanel=panel==null;
        if(qualityPanel){
            readerDialog=RenderSettings.showQuality(this,renderOptions,this::applyPreferences);
        }else{
            readerPanel=panel;
            readerDialog=ReaderSettings.show(this,readerOptions,()->{applyPreferences();playback.refreshTimer();},panel);
        }
    }
    private static boolean showing(AlertDialog dialog){return dialog!=null && dialog.isShowing();}
    private int angle(String id) {
        if (id==null) return 0;
        HomePhotoId photo=Catalog.homeFeed(key)?HomePhotoId.unpack(id):null;
        if(photo!=null && prefs.rememberRotation())return prefs.rotation(photo.source(),photo.id());
        if (prefs.rememberRotation()) return prefs.rotation(key,id);
        Integer local=sessionAngles.get(id); return local==null?0:local;
    }
    private void rotate(int delta) {
        Entry e=stableSelection();
        if(e==null)return;
        int next=delta==0?0:ReaderTransform.rotate(angle(e.id),delta,renderOptions.flipX(),renderOptions.flipY());
        sessionAngles.put(e.id,next);
        if(prefs.rememberRotation()){
            HomePhotoId photo=Catalog.homeFeed(key)?HomePhotoId.unpack(e.id):null;
            if(photo!=null)prefs.setRotation(photo.source(),photo.id(),next);
            else prefs.setRotation(key,e.id,next);
        }
        applyToPages();
    }
    private void applyToPages() {
        if (pager==null) return;
        RecyclerView inner=readerList();
        if(inner==null)return;
        for (int i=0;i<inner.getChildCount();i++) {
            RecyclerView.ViewHolder holder=inner.getChildViewHolder(inner.getChildAt(i));
            if (holder instanceof FullHolder) stylePage((FullHolder)holder);
        }
    }

    private void updateReaderMotion(boolean scrolling) {
        RecyclerView list=readerList();
        for(int i=0;i<list.getChildCount();i++){
            if(list.getChildViewHolder(list.getChildAt(i)) instanceof FullHolder holder)
                holder.image.readerMotion(scrolling);
        }
    }
    private void updateStreamPosition() {
        if(!viewer || !continuous() || moving || streamPinned || rows.count==0)return;
        LinearLayoutManager lm=(LinearLayoutManager)stream.getLayoutManager();
        int index=lm.findFirstVisibleItemPosition();
        if(index<0 || index>=rows.count)return;
        boolean horizontal=flow.equals("horizontal");
        if(!(horizontal?stream.canScrollHorizontally(1):stream.canScrollVertically(1)) &&
            (horizontal?stream.canScrollHorizontally(-1):stream.canScrollVertically(-1))) {
            int last=lm.findLastVisibleItemPosition(); if(last>=index)index=last;
        }
        View v=lm.findViewByPosition(index);
        streamOffset=v==null?0:horizontal?lm.getDecoratedLeft(v):lm.getDecoratedTop(v);
        if(streamIndex!=index) {
            streamIndex=index;Entry e=rows.peek(index);currentId=e==null?null:e.id;
            refreshChrome();stream.post(()->{if(!destroyed)applyToPages();});
        }
    }
    private void scheduleVisibleRecord() {
        if(recordPosted || !foreground || !viewer || destroyed)return;
        recordPosted=true;
        root.postOnAnimation(recordOnFrame);
    }

    private void recordVisible() {
        if(!foreground || destroyed || !viewer || moving || pageTurn.active() || seek.dragging() || requestedId!=null || waiting!=null || rows.count==0)return;
        int index=readerIndex();Entry e=rows.peek(index);
        RecyclerView list=readerList();
        // The pager can report a snapped page before its internal RecyclerView dispatches idle.
        int scrollState=continuous()?list.getScrollState():pager.getScrollState();
        if(e==null || !list.isShown() || scrollState!=RecyclerView.SCROLL_STATE_IDLE)return;
        RecyclerView.ViewHolder holder=list.findViewHolderForAdapterPosition(index);
        if(!(holder instanceof FullHolder))return;
        FullHolder h=(FullHolder)holder;
        if(!e.id.equals(h.id) || readerTouched(list) || h.image.getDrawable()==null
                || !h.image.getGlobalVisibleRect(visiblePhoto))return;
        boolean newPhoto=!e.id.equals(recordedId);
        currentId=e.id;playback.selected(e,newPhoto);
        if(resumeSlideshow){resumeSlideshow=false;if(!playback.playing())playback.toggle();}
        if(!e.id.equals(recordedId)||recordedPosition!=index||recordedTotal!=rows.count){
            recordedId=e.id;recordedPosition=index;recordedTotal=rows.count;
            if(queuedPhotos==null)marks.record(key,e.id,index,rows.count,browseParent,browseDirect);
            if(newPhoto){
                HomePhotoId photo=Catalog.homeFeed(key)?HomePhotoId.unpack(e.id):null;
                if(photo!=null)App.get(this).history().record(photo.source(),e.parentName==null?sourceName:e.parentName,
                        e.withIdentity(photo.id()),state==null?0:state.generation);
                else App.get(this).history().record(key,sourceName,e,state==null?0:state.generation);
            }
        }
        int color=h.image.recommendedWindowMode();
        if(getWindow().getColorMode()!=color)getWindow().setColorMode(color);
        windowColorPhotoId=e.id;
        updateColorModeLabel();
        updateCaption();
        if(h.fullReady)warmShuffleNext(true);
        // Commit the visible ID to the shuffle history before consuming another draw.
        if(queuedStep!=null){
            var step=queuedStep;
            queuedStep=null;
            step.run();
        }
    }

    private void warmShuffleNext(boolean settled){
        if(!foreground || destroyed || !viewer || state==null || waiting!=null || requestedId!=null)return;
        int index=playback.nextToWarm();
        if(settled && index!=shuffleWarmIndex)clearShuffleWarm();
        if(!settled && index!=shuffleWarmIndex)return;
        shuffleWarmIndex=index;
        if(index<0)return;
        Entry entry=rows.get(index);
        int width=panel.getWidth(),height=panel.getHeight();
        if(entry==null || width<=0 || height<=0)return;
        PhotoRequests.Photo photo=photoRequest(entry);
        int[] size=PhotoRequests.displaySize(width,height,Runtime.getRuntime().maxMemory());
        ImageLoad requested=new ImageLoad(photo,size[0],size[1],decodeKey);
        if(requested.equals(shuffleWarmLoad))return;
        clearShuffleWarm();
        shuffleWarmIndex=index;
        shuffleWarmLoad=requested;
        shuffleWarmTarget=PhotoRequests.preloadFull(images,photo,this,size);
    }

    @Override public boolean onKeyDown(int code,KeyEvent event){
        if(viewer && playback!=null && (code==KeyEvent.KEYCODE_PAGE_DOWN || code==KeyEvent.KEYCODE_PAGE_UP)){
            int step=code==KeyEvent.KEYCODE_PAGE_DOWN?1:-1;
            if(pageTurn.active() || playback.canStep(step))move(step);
            return true;
        }
        return super.onKeyDown(code,event);
    }

    private String stableId(){
        Entry entry=stableSelection();
        return entry==null?null:entry.id;
    }

    private HomePhotoId identity(String id){
        if(id==null)return null;
        return Catalog.homeFeed(key)?HomePhotoId.unpack(id):new HomePhotoId(key,id);
    }

    private void toggleMark(){
        HomePhotoId item=identity(stableId());
        if(item==null || fileBusy())return;
        boolean value=!prefs.marked(item.source(),item.id());
        prefs.mark(item.source(),item.id(),value);
        controls.marked(value);
        if(!value && queuedPhotos==null && (Catalog.FAVORITES.equals(key)
                || Catalog.CUSTOM_FEED.equals(key) && item.source().startsWith("media."))){
            // This action removes the current row. Stay at its ordinal, or the previous
            // photo at the end, instead of reporting the removed ID as inaccessible.
            waiting=new Anchor(true,null,readerIndex(),0,null,readerIndex());
            catalog.favoritesChanged();
        }
    }

    private boolean canChangeFile(String source){
        return !(source.startsWith("local.") || source.startsWith("smb."))
                || App.get(this).sources().canWriteImport(source);
    }

    private boolean fileBusy(){
        return deleting || session.deletion.busy() || pendingDeleteId!=null || session.files.busy();
    }

    private void fileAction(boolean send){
        if(fileBusy())return;
        playback.stop();
        if(send)session.files.send(key);
        else session.files.rename(key);
    }

    private void reloadQueue(){
        if(queuedPhotos==null)return;
        queuedPhotos=SelectionPlayback.opened(getIntent());
        refreshQueue();
    }

    private void renamed(String oldId,String newId){
        if(newId==null){
            if(queuedPhotos==null)update();
            return;
        }
        HomePhotoId old=identity(oldId), item=identity(newId);
        if(old==null || item==null || !old.source().equals(item.source()))return;
        if(oldId.equals(currentId))currentId=newId;
        if(waiting!=null && oldId.equals(waiting.viewId)){
            Anchor anchor=waiting;
            resolve(new Anchor(anchor.viewer,anchor.gridId,anchor.gridIndex,anchor.offset,newId,anchor.viewIndex));
        }
        if(queuedPhotos!=null)reloadQueue();
        else{
            // Multi-source feeds need a new scan to include an updated path after rename.
            if(Catalog.homeFeed(key) && !oldId.equals(newId))catalog.refresh(key);
            update();
        }
        refreshChrome();
    }

    private void clearShuffleWarm(){
        if(shuffleWarmTarget!=null)images.clear(shuffleWarmTarget);
        shuffleWarmTarget=null;
        shuffleWarmLoad=null;
        shuffleWarmIndex=-1;
    }
    // Only resolve paths for visible information. A stale lookup cannot overwrite a newer page,
    // including a rename of the same ID or a return to an earlier page while its query is pending.
    private ReaderPath.Resolved displayPath(Entry entry){
        if(state==null)return null;
        HomePhotoId item=identity(entry.id);
        if(item==null)return null;
        boolean media=item.source().startsWith("media.");
        boolean queue=queuedPhotos!=null && !media;
        String album=media || queue?null:Catalog.homeFeed(key)?entry.parentName:sourceName;
        ReaderPath request=new ReaderPath(entry.id,state.generation,entry.name,album);
        if(request.equals(pathRequest))return resolvedPath;
        pathRequest=request;
        resolvedPath=null;
        lookups.execute(()->{
            if(pathRequest!=request)return;
            ReaderPath.Resolved result;
            try{
                String relative=catalog.displayPath(item.source(),item.id());
                var sources=App.get(this).sources();
                // Preserve caption templates based on the album alias. Only the header
                // uses the storage location. Opaque document IDs must never be displayed.
                String label=queue?sources.label(item.source()):album;
                String location=media || sources.hasPathIds(item.source())?sources.location(item.source()):label;
                result=request.resolve(relative,label,location,media);
            }catch(RuntimeException unavailable){result=null;}
            ReaderPath.Resolved path=result;
            runOnUiThread(()->{
                if(destroyed || pathRequest!=request)return;
                resolvedPath=path;
                if(!viewer || state==null || waiting!=null || state.generation!=request.generation())return;
                int index=readerIndex();
                Entry current=rows.peek(index);
                if(current==null || !current.id.equals(request.id()))return;
                if(readerHeader.getVisibility()==View.VISIBLE)updateHeader(current,index);
                else updateCaption();
            });
        });
        return null;
    }

    private void updateHeader(Entry selected,int index){
        if(selected==null){
            readerHeader.show(null,sourceName,"",false);
            return;
        }
        String fallback=Catalog.homeFeed(key) && selected.parentName!=null?selected.parentName:sourceName;
        ReaderPath.Resolved path=displayPath(selected);
        String folder=path==null || path.folder()==null?fallback:path.folder();
        if(!readerOptions.seek())folder=text(R.string.pb_reader_status_summary,
                text(R.string.pb_reader_page_counter,index+1,rows.count),folder);
        readerHeader.show(selected.id,selected.name,folder,selected.isImage());
    }

    private void updateCaption() {
        if(caption==null || !viewer || waiting!=null || toolsVisible || !readerOptions.caption() || state==null){
            if(caption!=null)caption.setVisibility(View.GONE);
            return;
        }
        if(pageTurn.active())return;
        int index=readerIndex();Entry e=rows.peek(index);
        if(e==null){caption.setVisibility(View.GONE);return;}
        String format=readerOptions.template();
        ReaderPath.Resolved resolved=format.contains("${pathname}")?displayPath(e):null;
        String path=resolved==null?null:resolved.caption();
        RecyclerView.ViewHolder holder=readerList().findViewHolderForAdapterPosition(index);
        FullHolder h=holder instanceof FullHolder?(FullHolder)holder:null;
        int w=h!=null && e.id.equals(h.id)?h.pixelW:0, height=h!=null&&e.id.equals(h.id)?h.pixelH:0;
        caption.show(ReaderCaption.content(format,readerOptions.separator(),e.parentName==null?sourceName:e.parentName,
            e.name,path,index+1,rows.count,w,height,e.size));
    }
    private Entry stableSelection(){
        if(!viewer || waiting!=null || requestedId!=null || moving || pageTurn.active())return null;
        int scrollState=continuous()?stream.getScrollState():pager.getScrollState();
        if(scrollState!=RecyclerView.SCROLL_STATE_IDLE)return null;
        Entry entry=rows.peek(readerIndex());
        FullHolder holder=currentHolder();
        return entry!=null && holder!=null && entry.id.equals(holder.id)?entry:null;
    }

    private PhotoExifDialog exifDialog;

    private void showPhotoExif(){
        Entry photo=stableSelection();
        if(photo==null || !photo.isImage() || fileBusy())return;
        HomePhotoId item=queuedPhotos==null?identity(photo.id):HomePhotoId.unpack(photo.id);
        if(item==null)return;
        playback.stop();
        if(exifDialog!=null)return;
        exifDialog=new PhotoExifDialog(this,item,photo.name,exifReads,
                ()->!fileBusy() && photo.id.equals(stableId()),()->exifDialog=null);
    }

    private void editPhoto(String expectedId){
        Entry photo=stableSelection();
        HomePhotoId item=photo==null?null:identity(photo.id);
        if(fileBusy() || item==null || !photo.isImage() || !photo.id.equals(expectedId)){
            android.widget.Toast.makeText(this,text(R.string.pb_reader_select_photo_again),android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        playback.stop();
        startActivity(new Intent(this,EditorActivity.class).putExtra("key",item.source()).putExtra("id",item.id()));
    }

    private void confirmDelete(String expectedId) {
        if(fileBusy()
                || deleteDialog!=null && deleteDialog.isShowing())return;
        Entry e=stableSelection();
        if(e==null || !e.id.equals(expectedId)){
            android.widget.Toast.makeText(this,text(R.string.pb_reader_select_photo_again),android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        HomePhotoId item=identity(e.id);
        if(item==null || Catalog.homeFeed(item.source()))return;
        playback.stop();
        Entry target=e.withIdentity(item.id());
        if(item.source().startsWith("media.") && android.os.Build.VERSION.SDK_INT>=29){
            deleting=true;
            session.deletion.prepare(catalog,item.source(),target);
        }else showDeleteConfirmation(item.source(),target);
    }

    private void openSourceAlbum(String expectedId){
        Entry entry=stableSelection();
        HomePhotoId photo=entry!=null && entry.id.equals(expectedId)?HomePhotoId.unpack(expectedId):null;
        if(photo==null){
            android.widget.Toast.makeText(this,text(R.string.pb_reader_select_photo_again),android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(new Intent(this,GalleryActivity.class).putExtra("key",photo.source()).putExtra("openId",photo.id())
                .putExtra("label",entry.parentName).putExtra("fromExplorer",true));
    }
    private void showDeleteConfirmation(String source,Entry entry){
        String warning=text(R.string.pb_reader_delete_message,entry.name);
        AlertDialog dialog=Appearance.dialog(this).setTitle(text(R.string.pb_reader_delete_title))
            .setIcon(themedDeleteIcon())
            .setMessage(deleteMessage(warning,entry.relativeFolder))
            .setNegativeButton(text(R.string.pb_action_cancel),null).setPositiveButton(text(R.string.pb_reader_delete),(d,i)->{
                pendingDeleteKey=source;pendingDeleteId=entry.id;
                if(!source.startsWith("media.")){
                    deleting=true;
                    session.deletion.deleteIndexed(catalog,source,entry);
                }else if(android.os.Build.VERSION.SDK_INT<29 &&
                    checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
                    requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE},DELETE_PERMISSION);
                }else deleteTarget(false);
            }).show();
        deleteDialog=dialog;
        Appearance.styleDialog(this,dialog);
        if(TextUtils.isEmpty(entry.relativeFolder))lookups.execute(()->{
            String path;
            try{path=catalog.displayPath(source,entry.id);}
            catch(RuntimeException unavailable){return;}
            String suffix="/"+entry.name;
            if(!path.endsWith(suffix) || path.length()<=suffix.length())return;
            String parent=path.substring(0,path.length()-suffix.length());
            runOnUiThread(()->{
                if(!destroyed && deleteDialog==dialog && dialog.isShowing())
                    dialog.setMessage(deleteMessage(warning,parent));
            });
        });
    }
    private String deleteMessage(String warning,String folder){
        if(TextUtils.isEmpty(folder))return warning;
        return warning+"\n\n"+text(R.string.pb_visual_parent_path,folder);
    }
    private Drawable themedDeleteIcon(){
        Drawable icon=getDrawable(R.drawable.ic_visual_delete).mutate();
        icon.setTint(ink(R.color.pb_text));
        return icon;
    }
    private void deleteTarget(boolean finishSystem) {
        if(deleting || pendingDeleteId==null || pendingDeleteKey==null || !Catalog.homeFeed(key) && !key.equals(pendingDeleteKey))return;
        deleting=true;
        session.deletion.start(catalog,pendingDeleteKey,pendingDeleteId,finishSystem);
    }
    private void finishDelete(String message){
        pendingDeleteKey=null;pendingDeleteId=null;deleting=false;
        android.widget.Toast.makeText(this,message,android.widget.Toast.LENGTH_SHORT).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(request==PhotoExifDialog.WRITE_REQUEST){
            if(exifDialog!=null)exifDialog.consentResult(result==RESULT_OK);
            return;
        }
        if(session!=null && session.files.result(request,result))return;
        if(request==DELETE_SYSTEM){if(result==RESULT_OK)deleteTarget(true);else finishDelete(text(R.string.pb_reader_delete_cancelled));}
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(request,permissions,grants);
        if(request==PhotoExifDialog.LOCATION){
            if(exifDialog!=null)exifDialog.locationResult(grants.length>0 &&
                    grants[0]==android.content.pm.PackageManager.PERMISSION_GRANTED);
            return;
        }
        if(request==PhotoExifDialog.LEGACY_WRITE){
            if(exifDialog!=null)exifDialog.consentResult(grants.length>0 &&
                    grants[0]==android.content.pm.PackageManager.PERMISSION_GRANTED);
            return;
        }
        if(session!=null && session.files.permissions(request,grants))return;
        if(request==DELETE_PERMISSION){if(grants.length>0 && grants[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)deleteTarget(false);else finishDelete(text(R.string.pb_reader_delete_permission_denied));}
    }
    private void stylePage(FullHolder h) {
        if (h.id==null) return;
        int degrees=angle(h.id);
        Drawable drawable=h.image.getDrawable();
        if(drawable!=null){
            int turn=ReaderTransform.automaticTurn(readerOptions.landscapeTurn(),root.getWidth(),root.getHeight(),
                    drawable.getIntrinsicWidth(),drawable.getIntrinsicHeight());
            if(turn!=0)degrees=ReaderTransform.rotate(degrees,turn,renderOptions.flipX(),renderOptions.flipY());
        }
        h.image.render(fitMode,degrees,adjustment);
        h.image.applyOptions(renderOptions);
        if(drawable!=null && h.fullReady && h.id.equals(zoomId)){
            h.image.restore(savedZoom);
            zoomId=null;
            savedZoom=null;
        }
        h.resizeStreamPage(drawable,degrees);
        h.image.onPageSwipe(h.longPage||pager.isUserInputEnabled()?null:dir->move(dir));
        boolean captionSize=readerOptions.caption() && !toolsVisible &&
            (readerOptions.template().contains("${width}") || readerOptions.template().contains("${height}"));
        if (!captionSize || state==null || !viewer || h.entry==null ||
                h.getBindingAdapterPosition()!=readerIndex() || h.longPage!=continuous()) return;
        PhotoRequests.Photo photo=photoRequest(h.entry);
        String version=photo.signature+" "+decodeKey;
        if (version.equals(h.measured) || version.equals(h.measuring) || h.failedAt==state.revision) return;
        h.measuring=version;
        Object request=new Object(); h.request=request;
        long revision=state.revision;
        Entry original=photo.id.equals(h.entry.id)?h.entry:h.entry.withIdentity(photo.id);
        dimensions.read(photo.key,original,photo.generation,(w,height,verified) -> {
            if (destroyed || h.request!=request) return;
            h.measuring=null;
            if(w<0) return;
            if (verified) h.measured=version;
            else h.failedAt=revision;
            if (w>0 && height>0) {h.pixelW=w;h.pixelH=height;updateCaption();}
        });
    }

    private void update() {
        if (destroyed || session.files.writing()) return;
        Catalog.State latest = catalog.state(key);
        if(latest==null)return;
        if(readerSearch!=null || !key.startsWith("media.")){
            if(scopeRevision==latest.revision)return;
            scopeRevision=latest.revision;
            lookups.execute(()->{
                Catalog.State current=catalog.state(key);
                if(current==null || current.revision!=latest.revision)return;
                int count;
                try{count=catalog.readerCount(key,browseParent,browseDirect,readerSearch);}
                catch(RuntimeException unavailable){count=0;}
                int visible=count;
                runOnUiThread(()->{if(!destroyed && scopeRevision==latest.revision)applyUpdate(latest,visible);});
            });
        }else applyUpdate(latest,latest.count);
    }
    private int restoreQueuedPosition(String id){
        List<Entry> available=queueRows;
        for(int i=0;i<available.size();i++)if(available.get(i).id.equals(id))return i;
        return -1;
    }

    private int restorePosition(String id)throws IOException{
        if(queuedPhotos!=null)return restoreQueuedPosition(id);
        try{return catalog.readerPosition(key,browseParent,browseDirect,ordered?browseOrder:null,browseDescending,id,readerSearch);}
        catch(java.io.UncheckedIOException unavailable){throw unavailable.getCause();}
    }
    private boolean pendingResults(Catalog.State latest){
        return latest.scanning || sizedSearch && latest.capturePending;
    }
    private void applyUpdate(Catalog.State latest,int count){
        if(session.files.writing() && queuedPhotos==null){
            scopeRevision=Long.MIN_VALUE;
            return;
        }
        if (state != null && state.revision == latest.revision &&
            state.generation == latest.generation && state.count == latest.count &&
            state.scanning == latest.scanning && state.statusId == latest.statusId) return;
        int oldCount = rows.count;
        boolean filteredRoot=!ordered && !key.startsWith("media.") &&
                (count!=latest.count || state!=null && oldCount!=state.count);
        boolean reordered = state != null && (filteredRoot || (state.scanning && !latest.scanning) ||
            ordered && browseOrder==BrowseOrder.TAKEN && state.capturePending && !latest.capturePending ||
            state.count > latest.count || state.generation != latest.generation || ordered && oldCount!=count);
        if(reordered && viewer && readerTouched(readerList())) {
            scopeRevision=Long.MIN_VALUE;updateAfterGesture=true;return;
        }
        updateAfterGesture=false;
        Anchor anchor = waiting;
        if (reordered) {
            cancelTurn();
            if (anchor == null) anchor = capture();
            saveCurrentZoom();
        }
        state = latest;
        rows.count = count;
        if (reordered) {
            clearShuffleWarm();
            playback.orderChanged();
            rows.invalidate();
            tiles.notifyDataSetChanged(); pages.notifyDataSetChanged(); continuousPages.notifyDataSetChanged(); film.refresh();
        } else if (count > oldCount) {
            tiles.notifyItemRangeInserted(oldCount,count-oldCount);
            pages.notifyItemRangeInserted(oldCount,count-oldCount);
            continuousPages.notifyItemRangeInserted(oldCount,count-oldCount);
            film.rowsInserted(oldCount,count-oldCount);
        }
        if (anchor != null && rows.count > 0) {
            if (reordered || waiting != anchor || !restoring) resolve(anchor);
        } else if (rows.count == 0 && !pendingResults(latest)) {
            if(mediaCatalogueUnavailable()){
                waiting=anchor;
                restoring=false;
                locator.cancelRestore();
                refreshChrome();
                return;
            }
            if(fromExplorer){
                leaveExplorerReader(text(R.string.pb_reader_no_viewable_photos));
                return;
            }
            viewer = false; currentId = null;waiting=null;restoring=false;
        }
        refreshChrome();
        findRequested();
    }

    /** An opaque deep link can arrive before its directory has been scanned. Only open an exact match. */
    private void findRequested() {
        if (requestedId==null || state==null || locator.opening() || lastOpenLookup==state.revision
                || rows.count==0 && (pendingResults(state) || mediaCatalogueUnavailable())) return;
        final String id=requestedId; final long revision=state.revision;
        lastOpenLookup=revision; requestedPosition=-1;
        openLookupFailed=false;
        scheduleImageFeedback();
        locator.open(id,result->{
            if(!id.equals(requestedId) || state==null)return;
            if(state.revision!=revision){findRequested();return;}
            if(!result.available()){
                openLookupFailed=true;
                scheduleImageFeedback();
            }else if(result.photo()>=0 && result.photo()<rows.count){
                requestedPosition=result.photo();
                openRequestedRow();
            }else if(!pendingResults(state)){
                requestedId=null;
                if(fromExplorer)leaveExplorerReader(text(R.string.pb_reader_photo_inaccessible));
                else{
                    android.widget.Toast.makeText(this,text(R.string.pb_reader_photo_missing),android.widget.Toast.LENGTH_SHORT).show();
                    refreshChrome();
                }
            }
        });
    }

    private void openRequestedRow() {
        if (requestedId==null || requestedPosition<0 || state==null || lastOpenLookup!=state.revision) return;
        Entry row=rows.get(requestedPosition);
        if(row==null)return; // Wait for the page load or its existing failure callback.
        if(catalog.sameHomePhoto(key,requestedId,row.id)){
            showPage(requestedPosition);
            return;
        }
        // A reordered source may never publish another revision. Discard old ordinals
        // and allow one fresh lookup per Retry rather than repeatedly opening a stale page.
        rows.invalidate();
        requestedPosition=-1;
        openLookupFailed=true;
        scheduleImageFeedback();
    }

    private void refreshChrome() {
        if (pager == null || controls == null) return;
        int n = rows.count;
        boolean displayPage = viewer && n > 0;
        boolean opening = !displayPage && (requestedId!=null || viewer && (state==null || pendingResults(state))
                || mediaCatalogueUnavailable());
        boolean reading = displayPage || opening;
        mountReader(displayPage);
        if(displayPage && reopenReader){reopenReader=false;root.post(()->{if(!destroyed && viewer)showReaderSettings(qualityPanel?null:readerPanel);});}
        if (displayPage && reopenAdjustment) {
            root.post(()->{ if(reopenAdjustment && !destroyed && !isFinishing() && viewer) {
                reopenAdjustment=false; adjustments();
            }});
        }
        if (appliedViewerStyle == null || appliedViewerStyle != reading) {
            appliedViewerStyle = reading;
            int paper=ink(reading ? R.color.pb_viewer : R.color.pb_background);
            root.setBackgroundColor(paper);
            Appearance.systemBars(this, reading);
            if(reading){
                getWindow().setStatusBarColor(Color.TRANSPARENT);
                getWindow().setNavigationBarColor(Color.TRANSPARENT);
            }else{
                if(playback.playing())playback.stop();
                windowColorPhotoId=null;
                if(getWindow().getColorMode()!=android.content.pm.ActivityInfo.COLOR_MODE_DEFAULT)
                    getWindow().setColorMode(android.content.pm.ActivityInfo.COLOR_MODE_DEFAULT);
            }
        }
        setWindowBackPriority(displayPage?BackPriority.PAGE:BackPriority.NONE);
        gridPane.setVisibility(reading ? View.GONE : View.VISIBLE);
        if(!reading)positionGrid();
        boolean waitingForPhoto=waiting!=null && waiting.viewer;
        int pageVisibility=waitingForPhoto?View.INVISIBLE:View.VISIBLE;
        if(!displayPage || waitingForPhoto)cancelTurn();
        pageTurn.setVisibility(displayPage&&!continuous()?pageVisibility:View.GONE);
        stream.setVisibility(displayPage&&continuous()?pageVisibility:View.GONE);
        boolean keep=displayPage && readerOptions.keepScreenOn();
        if(keptAwake==null || keptAwake!=keep){
            keptAwake=keep;
            if(keep)getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        boolean hidden=opening || displayPage && !toolsVisible;
        if (lastHidden==null || lastHidden!=hidden) {
            lastHidden=hidden;
            WindowInsetsControllerCompat bars=WindowCompat.getInsetsController(getWindow(),root);
            bars.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            if (hidden) bars.hide(WindowInsetsCompat.Type.systemBars()); else bars.show(WindowInsetsCompat.Type.systemBars());
            root.requestApplyInsets();
        }
        topChrome.setLayer(displayPage?GlassPane.Layer.READER_CHROME:GlassPane.Layer.MEDIA_CHROME);
        topChrome.setVisibility(hidden?View.GONE:View.VISIBLE);
        action.setVisibility(displayPage?View.GONE:View.VISIBLE);
        gridHeading.setVisibility(displayPage?View.GONE:View.VISIBLE);
        layoutChoice.setVisibility(displayPage?View.GONE:View.VISIBLE);
        readerHeader.setVisibility(displayPage && !hidden?View.VISIBLE:View.GONE);
        layoutChoice.setText(listMode?text(R.string.pb_settings_grid):text(R.string.pb_settings_list));
        layoutChoice.setContentDescription(listMode?text(R.string.pb_reader_switch_grid):text(R.string.pb_reader_switch_list));
        boolean showFilm=displayPage && !waitingForPhoto && (hidden?readerOptions.immersiveFilm():readerOptions.film());
        navigation.setVisibility(showFilm || displayPage&&!hidden&&!waitingForPhoto?View.VISIBLE:View.GONE);
        controls.setVisibility(hidden?View.GONE:View.VISIBLE);
        positionBottomOverlays();
        grid.setContentDescription(listMode?text(R.string.pb_reader_photo_list):text(R.string.pb_reader_photo_grid));
        timeline.setVisibility(!hidden && readerOptions.seek()?View.VISIBLE:View.GONE);
        empty.setVisibility(n == 0 || opening ? View.VISIBLE : View.GONE);
        boolean scanning = state != null && state.scanning;
        progress.setVisibility(hidden?View.GONE:scanning?View.VISIBLE:View.INVISIBLE);
        String status = state == null ? text(R.string.pb_reader_reading_index) : state.status();
        int index = readerIndex();
        film.display(showFilm,index);
        Entry selected = displayPage && !waitingForPhoto ? rows.peek(index) : null;
        if(displayPage && !hidden)updateHeader(selected,index);
        updateEffectPreview();
        if(!displayPage){
            title.setText(sourceName);
            subhead.setText(text(R.string.pb_reader_status_summary,quantity(R.plurals.pb_reader_photo_count,n,n),status));
        }
        empty.setText(opening ? text(R.string.pb_reader_photo_opening) : scanning ? text(R.string.pb_reader_finding_photos) : text(R.string.pb_reader_no_indexed_photos,status));
        action.setText(scanning ? text(R.string.pb_action_cancel) : text(R.string.pb_reader_refresh));
        action.setContentDescription(scanning ? text(R.string.pb_reader_cancel_scan) : text(R.string.pb_reader_refresh_folder));
        if (!seek.dragging()) {
            seek.setMax(Math.max(0,n-1)); seek.setProgress(index);
            pageCount.setText(n == 0 ? "" : text(R.string.pb_reader_page_counter,index+1,n));
        }
        HomePhotoId item=identity(selected==null?null:selected.id);
        if(item==null){
            controlSource=null;
            controls.writable(false);
        }else if(!item.source().equals(controlSource)){
            controlSource=item.source();
            controls.writable(canChangeFile(controlSource));
        }
        controls.marked(item!=null && prefs.marked(item.source(),item.id()));
        updateCaption();
        updateColorModeLabel();
        scheduleImageFeedback();
        if(displayPage)scheduleVisibleRecord();
    }

    private void scheduleImageFeedback(){
        if(imageFeedback==null || imageFeedbackPosted || destroyed)return;
        imageFeedbackPosted=true;
        root.postOnAnimation(imageFeedbackOnFrame);
    }

    private FullHolder currentHolder(){
        if(!viewer || rows.count==0)return null;
        return readerList().findViewHolderForAdapterPosition(readerIndex()) instanceof FullHolder holder?holder:null;
    }

    private static boolean readerTouched(RecyclerView list){
        for(int i=0;i<list.getChildCount();i++){
            if(list.getChildViewHolder(list.getChildAt(i)) instanceof FullHolder holder && holder.image.isTracking())return true;
        }
        return false;
    }

    private void syncImageFeedback(){
        if(destroyed)return;
        if(mediaCatalogueUnavailable()){
            empty.setVisibility(View.GONE);
            imageFeedback.display(-1,requestedId!=null?requestedId:waiting!=null?waiting.viewId:null,
                    ReaderImageFeedback.State.FAILED);
            return;
        }
        if(requestedId!=null){
            boolean failed=openLookupFailed || rows.failed(requestedPosition);
            empty.setVisibility(failed?View.GONE:View.VISIBLE);
            imageFeedback.display(requestedPosition,requestedId,
                    failed?ReaderImageFeedback.State.FAILED:ReaderImageFeedback.State.HIDDEN);
            return;
        }
        if(waiting!=null && waiting.viewer && rows.count>0){
            imageFeedback.display(waiting.viewIndex,waiting.viewId,
                    restoreLookupFailed?ReaderImageFeedback.State.FAILED:ReaderImageFeedback.State.LOADING);
            return;
        }
        if(!viewer || rows.count==0){
            imageFeedback.display(-1,null,ReaderImageFeedback.State.HIDDEN);
            return;
        }
        int index=readerIndex();
        FullHolder photo=currentHolder();
        boolean failed=rows.failed(index) || photo!=null && photo.imageFailed;
        boolean settled=!seek.dragging() && (continuous()?stream.getScrollState():pager.getScrollState())==RecyclerView.SCROLL_STATE_IDLE
                && !readerTouched(readerList());
        if(!settled){imageFeedback.display(index,null,ReaderImageFeedback.State.HIDDEN);return;}
        if(failed && playback.playing())playback.stop();
        boolean hasPicture=photo!=null && photo.image.getDrawable()!=null;
        if(failed){cancelTurn();playback.photoFailed();}
        else if(hasPicture && pageTurn.active())pageTurn.play();
        imageFeedback.display(index,photo==null?null:photo.id,failed?ReaderImageFeedback.State.FAILED
                :hasPicture?ReaderImageFeedback.State.HIDDEN:ReaderImageFeedback.State.LOADING);
    }

    private boolean mediaCatalogueUnavailable(){
        return (key.startsWith("media.") || Catalog.homeFeed(key)) && state!=null && rows.count==0 && !state.scanning && !state.complete;
    }

    private void retryCurrentPhoto(){
        if(mediaCatalogueUnavailable()){
            state=null;
            refreshChrome();
            catalog.refresh(key);
        }else if(requestedId!=null){
            if(openLookupFailed){lastOpenLookup=-1;findRequested();}
            else rows.retry(requestedPosition);
        }else if(waiting!=null && restoreLookupFailed){
            resolve(waiting);
        }else if(viewer && waiting==null){
            int index=readerIndex();
            if(rows.failed(index))rows.retry(index);
            else{
                FullHolder holder=currentHolder();
                if(holder!=null && holder.imageFailed)(holder.longPage?continuousPages:pages).retry(holder);
            }
        }
        scheduleImageFeedback();
    }

    private void pageLoaded(int first, int size) {
        if (destroyed) return;
        tiles.notifyItemRangeChanged(first, size);
        pages.notifyItemRangeChanged(first, size);
        continuousPages.notifyItemRangeChanged(first,size);
        film.rowsLoaded(first,size);
        if(requestedId!=null && requestedPosition>=first && requestedPosition<first+size) openRequestedRow();
        int i = readerIndex();
        if (viewer && first <= i && i < first + size) {
            Entry entry = rows.peek(i);
            if (entry != null) currentId = entry.id;
            refreshChrome();
        }
        if(shuffleWarmIndex>=first && shuffleWarmIndex<first+size)warmShuffleNext(false);
    }

    private void showPage(int index) {
        if (index < 0 || index >= rows.count) return;
        requestedId=null;
        toolsVisible=false;
        abandonRestore(); viewer = true;
        playback.selectionStarted();
        Entry e = rows.get(index);
        currentId = e == null ? null : e.id;
        moving=true;
        try{setReaderPosition(index,0,0);}finally{moving=false;}
        refreshChrome();
    }

    @Override public void onBackPressed() {
        if(fromExplorer){finish();return;}
        if (viewer && rows != null) {
            int index = readerIndex();
            Entry selected=rows.peek(index);
            abandonRestore(); viewer = false;
            toolsVisible=false;
            playback.stop();
            clearShuffleWarm();
            getWindow().setColorMode(android.content.pm.ActivityInfo.COLOR_MODE_DEFAULT);
            // A list can display fewer entries than the corresponding grid. Keep the
            // returned photo as anchor until a user scroll selects another area.
            returnedPhoto=new Anchor(false,selected==null?currentId:selected.id,index,0,null,0);
            refreshChrome();
            int first = layout.findFirstCompletelyVisibleItemPosition();
            int last = layout.findLastCompletelyVisibleItemPosition();
            if (index < first || index > last) layout.scrollToPositionWithOffset(index,0);
        } else super.onBackPressed();
    }

    private void leaveExplorerReader(String message) {
        if(!isFinishing() && !destroyed){
            android.widget.Toast.makeText(this,message,android.widget.Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private Anchor capture() {
        if(!viewer && returnedPhoto!=null)return returnedPhoto;
        int i = Math.max(0, layout.findFirstVisibleItemPosition());
        View v = layout.findViewByPosition(i);
        Entry tile = rows.peek(i);
        return new Anchor(viewer, tile == null ? null : tile.id, i, v == null ? 0 : layout.getDecoratedTop(v) - grid.getPaddingTop(),
            currentId, readerIndex());
    }
    private boolean restoring;
    private void resolve(Anchor anchor) {
        waiting = anchor;
        restoring = true;
        restoreLookupFailed=false;
        scheduleImageFeedback();
        locator.restore(anchor,!(anchor.viewer && fromExplorer),result->finishRestore(anchor,result));
    }

    private void finishRestore(Anchor anchor,ReaderLocator.Result result){
        if(waiting!=anchor)return;
        if(!result.available()){
            if(anchor.viewer){restoreLookupFailed=true;scheduleImageFeedback();}
            else{restoring=false;waiting=null;}
            return;
        }
        if(rows.count==0)return;
        restoring=false;
        waiting=null;
        layout.scrollToPositionWithOffset(clampIndex(result.grid(),anchor.gridIndex),anchor.offset);
        if(!anchor.viewer)return;
        int photo=result.photo();
        if(fromExplorer && anchor.viewId!=null && photo<0){
            if(queuedPhotos==null){
                if(state!=null && pendingResults(state))waiting=anchor;
                else leaveExplorerReader(text(R.string.pb_reader_photo_inaccessible));
                return;
            }
        }
        if(key.startsWith("media.") && anchor.viewId!=null && photo<0){
            viewer=false;currentId=null;toolsVisible=false;refreshChrome();return;
        }
        viewer=true;
        refreshChrome();
        setReaderPosition(clampIndex(photo,anchor.viewIndex),0,continuous()?streamOffset:0);
        refreshChrome();
    }
    private int clampIndex(int found, int fallback) {
        return Math.max(0, Math.min(rows.count - 1, found < 0 ? fallback : found));
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        SelectionPlayback.save(getIntent(),out);
        if(readerOptions!=null)readerOptions.saveShuffle(out);
        if (rows == null) return;
        (waiting!=null?waiting:capture()).save(out);
        out.putBoolean("toolsVisible",toolsVisible);
        out.putInt("streamOffset",streamOffset);
        out.putBoolean("readerDialog",reopenReader || showing(readerDialog));
        out.putString("readerPanel",readerPanel.name());
        out.putBoolean("qualityPanel",qualityPanel);
        out.putString("deleteKey",pendingDeleteKey);out.putString("deleteId",pendingDeleteId);
        out.putBoolean("deleteInFlight",session.deletion.busy());
        out.putBoolean("sliding",resumeSlideshow || playback.playing());
        RandomReading.History history=session.random.snapshot();
        out.putStringArrayList("randomIds",history.ids);out.putInt("randomCursor",history.cursor);
        out.putBoolean("adjustmentOpen",adjustmentDialog!=null || reopenAdjustment);
        out.putString("orientationPref",appliedOrientation);
        out.putString("pendingOpen",requestedId);
        if (currentId!=null && !prefs.rememberRotation()) {
            out.putString("angleId",currentId); out.putInt("angle",angle(currentId));
        }
        saveCurrentZoom();
        out.putString("zoomId", zoomId); out.putFloatArray("zoom", savedZoom);
    }
    private void saveCurrentZoom() {
        if (!viewer) return;
        RecyclerView inner = readerList();
        RecyclerView.ViewHolder holder = inner.findViewHolderForAdapterPosition(readerIndex());
        if (!(holder instanceof FullHolder)) return;
        FullHolder full = (FullHolder)holder;
        if (full.id == null || (waiting != null && waiting.viewId != null && !full.id.equals(waiting.viewId))) return;
        if(!full.fullReady && full.id.equals(zoomId))return;
        zoomId = full.id;
        savedZoom = full.image.snapshot();
    }
    @Override protected void onDestroy() {
        destroyed = true;
        if(exifDialog!=null)exifDialog.dismiss();
        cancelTurn();
        if(locator!=null)locator.close();
        if(root!=null)root.removeCallbacks(recordOnFrame);
        if(root!=null)root.removeCallbacks(imageFeedbackOnFrame);
        if(session!=null)session.files.detach(this);
        clearShuffleWarm();
        if(playback!=null)playback.close();
        for(AlertDialog dialog:new AlertDialog[]{readerDialog,menuDialog,deleteDialog})if(dialog!=null)dialog.dismiss();
        if(adjustmentDialog!=null) adjustmentDialog.dismiss();
        if (catalog != null) catalog.unlisten(changes);
        if (rows != null) rows.close();
        if (dimensions!=null) dimensions.close();
        exifReads.shutdownNow();
        lookups.shutdownNow();
        super.onDestroy();
    }

    private static final class Square extends FrameLayout {
        Square(Context c) { super(c); }
        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthSpec), MeasureSpec.EXACTLY));
        }
    }
    private final class TileHolder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView name, meta;
        TileHolder(ViewGroup cell,boolean list) {
            super(cell);
            image = new ImageView(GalleryActivity.this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            name = label(list?16:12, R.color.pb_text);
            if (list) {
                LinearLayout row=(LinearLayout)cell;
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setLayoutParams(new RecyclerView.LayoutParams(-1,-2));
                row.setBackgroundColor(ink(R.color.pb_surface));
                ListRowThumbnail thumbnail=new ListRowThumbnail(GalleryActivity.this,0);
                thumbnail.addView(image,-1,-1);
                thumbnail.fitRow(row,76);
                LinearLayout lines=new LinearLayout(GalleryActivity.this);
                lines.setOrientation(LinearLayout.VERTICAL);
                lines.setPaddingRelative(space(14),space(5),space(10),space(5));
                lines.addView(name); meta=label(12,R.color.pb_secondary);
                lines.addView(meta);
                row.addView(lines,new LinearLayout.LayoutParams(0,-2,1));
            } else {
                cell.setPadding(space(2),space(2),space(2),space(2));
                image.setBackgroundColor(ink(R.color.pb_placeholder));
                name.setBackgroundColor(ink(R.color.pb_surface));
                name.setPadding(space(7),space(3),space(5),space(3));
                meta=null; cell.addView(image,-1,-1);
                cell.addView(name, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
            }
            cell.setForeground(feedback(R.color.pb_accent, null));
            cell.setOnClickListener(v -> {
                int position=getBindingAdapterPosition();
                if(position<0 || position>=rows.count)return;
                if(readerOptions.clearSessionShuffle()){
                    playback.updateMode();
                    updateTransition();
                }
                showPage(position);
            });
            cell.setFocusable(true);
        }
    }
    private final class GridAdapter extends RecyclerView.Adapter<TileHolder> {
        @Override public int getItemCount() { return rows.count; }
        @Override public int getItemViewType(int position) { return listMode?1:0; }
        @Override public TileHolder onCreateViewHolder(ViewGroup parent, int type) {
            return new TileHolder(type==1?new LinearLayout(GalleryActivity.this):new Square(GalleryActivity.this),type==1);
        }
        @Override public void onBindViewHolder(TileHolder h, int position) {
            Entry e = rows.get(position);
            if (e == null) {
                images.clear(h.image); h.image.setImageDrawable(null); h.name.setText("");
                if(h.meta!=null) h.meta.setText("");
                h.itemView.setContentDescription(text(R.string.pb_reader_load_photo));
            } else {
                h.name.setText(e.name);
                if(h.meta!=null) {
                    String parent=e.parentName==null || e.parentName.isEmpty()?sourceName:e.parentName;
                    h.meta.setText(e.size<0?parent:text(R.string.pb_reader_status_summary,parent,
                            android.text.format.Formatter.formatShortFileSize(GalleryActivity.this,e.size)));
                }
                h.itemView.setContentDescription(text(R.string.pb_reader_open_photo,e.name));
                if(h.meta==null)PhotoRequests.thumbnail(images,photoRequest(e)).into(h.image);
                else if(queuedPhotos!=null)PhotoRequests.listThumbnail(images,photoRequest(e)).into(h.image);
                else AlbumCover.showList(GalleryActivity.this,h.image,key,e,state.generation);
            }
        }
        @Override public void onViewRecycled(TileHolder h) { images.clear(h.image); }
    }

    private final class FullHolder extends RecyclerView.ViewHolder {
        final ZoomImage image;
        final boolean longPage;
        int pixelW,pixelH;
        String id,measuring,measured;
        Object request;
        long failedAt=-1;
        ImageLoad imageLoad;
        boolean imageFailed,fullReady;
        Entry entry;
        FullHolder(FrameLayout frame,boolean longPage) {
            super(frame);
            this.longPage=longPage;
            frame.setLayoutParams(new ViewGroup.LayoutParams(-1,-1));
            if(!longPage)frame.setCameraDistance(dp(6500));
            image = new ZoomImage(GalleryActivity.this);
            image.onDrawableChanged(GalleryActivity.this::scheduleImageFeedback);
            Runnable toggleForCurrentPage=()->{
                if(viewer && continuous()==longPage && getBindingAdapterPosition()>=0
                        && getBindingAdapterPosition()==readerIndex())toggleTools();
            };
            image.onAccessibleClick(toggleForCurrentPage);
            image.setOnLongClickListener(v->{toggleForCurrentPage.run();return true;});
            image.onTouchStarted(()->{
                if(!longPage){
                    String pressedId=id;
                    image.onDetailsSwipe(fullReady && !imageFailed && pressedId!=null && pressedId.equals(stableId())
                            ?()->openDetails(pressedId):null);
                }
                if(viewer && continuous()==longPage && getBindingAdapterPosition()>=0){
                    playback.selectionStarted();scheduleImageFeedback();
                }
            });
            image.onReleased(()->{
                if(updateAfterGesture)root.post(GalleryActivity.this::update);
                scheduleVisibleRecord();
                scheduleImageFeedback();
            });
            image.onGesture((x,y,twice)->{
                if (!viewer || continuous()!=longPage || getBindingAdapterPosition()<0) return;
                if(longPage)streamIndex=getBindingAdapterPosition();
                if(getBindingAdapterPosition()!=readerIndex())return;
                String layoutKey=twice?readerOptions.twice():readerOptions.single();
                var action=ReaderTapLayout.resolve(layoutKey,x,y);
                switch(action){
                    case INFO -> showPhotoExif();
                    case FAVORITE -> toggleMark();
                    case SEND -> fileAction(true);
                    case RENAME, DELETE -> {
                        if(destroyed || isFinishing() || !image.hasWindowFocus() || imageFailed
                                || id==null || !id.equals(stableId()) || fileBusy())return;
                        HomePhotoId target=identity(id);
                        if(target==null)return;
                        if(!canChangeFile(target.source())){
                            android.widget.Toast.makeText(GalleryActivity.this,text(R.string.pb_source_folder_readonly),
                                    android.widget.Toast.LENGTH_SHORT).show();
                        }else if(action==ReaderTapLayout.Action.DELETE)confirmDelete(id);
                        else fileAction(false);
                    }
                    case LEFT -> rotate(-90);
                    case RIGHT -> rotate(90);
                    case EFFECTS -> adjustments();
                    case SLIDESHOW -> {playback.toggle();refreshChrome();}
                    case BACK -> onBackPressed();
                    case PREVIOUS, NEXT -> move(action==ReaderTapLayout.Action.PREVIOUS?-1:1,
                            !ReaderTapLayout.isGrid(layoutKey) && readerOptions.random());
                    case RANDOM_PREVIOUS -> move(-1,true);
                    case RANDOM_NEXT -> move(1,true);
                    case ZOOM -> image.zoomAt(x,y);
                    case TOOLS -> toggleTools();
                    case NONE -> {}
                }
            });
            image.onTapPolicy((x,y)->ReaderTapLayout.immediate(readerOptions.single(),readerOptions.twice(),x,y));
            image.deferDoubleTap((x,y)->ReaderTapLayout.resolve(readerOptions.twice(),x,y).deferDouble());
            frame.addView(image, -1, -1);
        }

        private void openDetails(String pressedId){
            if(!destroyed && !isFinishing() && !continuous() && fullReady && !imageFailed
                    && pressedId.equals(id) && currentHolder()==this && image.hasWindowFocus())showPhotoExif();
        }
        void resizeStreamPage(Drawable d,int degrees) {
            if(!longPage)return;
            boolean horizontal="horizontal".equals(flow);
            float ratio=d==null || d.getIntrinsicHeight()<=0?1.3f:d.getIntrinsicWidth()/(float)d.getIntrinsicHeight();
            if(degrees%180!=0)ratio=1/ratio;
            int w=Math.max(dp(100),panel.getWidth()), h=Math.max(dp(100),panel.getHeight());
            int width=horizontal?Math.max(dp(60),Math.min(3*w,Math.round(h*ratio))):-1;
            int height=horizontal?-1:Math.max(dp(60),Math.min(3*h,Math.round(w/Math.max(.01f,ratio))));
            ViewGroup.LayoutParams lp=itemView.getLayoutParams();
            if(lp==null)itemView.setLayoutParams(new RecyclerView.LayoutParams(width,height));
            else if(lp.width!=width || lp.height!=height){
                // RecyclerView stores its owning ViewHolder in this exact LayoutParams instance.
                // Mutate the dimensions without replacing its internal attachment metadata.
                lp.width=width;lp.height=height;itemView.requestLayout();
            }
        }
    }
    private RippleDrawable feedback(int tint, Drawable surface) {
        int color = ink(tint);
        int overlay = Color.argb(48, Color.red(color), Color.green(color), Color.blue(color));
        return new RippleDrawable(ColorStateList.valueOf(overlay), surface,
            surface == null ? new ColorDrawable(color) : null);
    }

    private record ImageLoad(PhotoRequests.Photo photo,int width,int height,String decodeKey){}

    private final class ViewerAdapter extends RecyclerView.Adapter<FullHolder> {
        private final boolean longPage;
        ViewerAdapter(boolean longPage){this.longPage=longPage;}
        @Override public int getItemCount() { return rows.count; }
        @Override public FullHolder onCreateViewHolder(ViewGroup parent, int type) {
            return new FullHolder(new FrameLayout(GalleryActivity.this),longPage);
        }
        @Override public void onBindViewHolder(FullHolder h, int position) {
            Entry e = rows.get(position);
            h.entry=e;
            if (e == null) {
                h.image.resetTouchRecognition();
                images.clear(h.image); h.image.setImageDrawable(null); h.id = null;
                h.resizeStreamPage(null,0);
                h.request=null; h.measuring=null; h.measured=null; h.failedAt=-1;
                h.imageLoad=null; h.imageFailed=false;
                scheduleImageFeedback();
                return;
            }
            boolean replacement=!e.id.equals(h.id);
            if (replacement) {
                h.image.resetTouchRecognition();
                images.clear(h.image);
                h.image.setImageDrawable(null);
                h.request=null; h.measuring=null; h.measured=null; h.failedAt=-1;h.pixelW=0;h.pixelH=0;
                h.imageLoad=null; h.imageFailed=false;
            }
            h.id=e.id;
            if(replacement)h.image.restore(null);
            stylePage(h);
            h.image.setContentDescription(e.name);
            load(h,e,false);
        }

        void retry(FullHolder holder){
            if(holder.entry!=null)load(holder,holder.entry,true);
        }

        private void load(FullHolder h,Entry e,boolean retry){
            int width = panel.getWidth(), height = panel.getHeight();
            if (width <= 0 || height <= 0) {
                h.image.post(() -> {
                    if (!destroyed && e.id.equals(h.id) && h.getBindingAdapterPosition() >= 0)
                        (longPage?continuousPages:pages).notifyItemChanged(h.getBindingAdapterPosition());
                });
                return;
            }
            PhotoRequests.Photo photo=photoRequest(e);
            int[] size=PhotoRequests.displaySize(width,height,Runtime.getRuntime().maxMemory());
            ImageLoad request=new ImageLoad(photo,size[0],size[1],decodeKey);
            if(!retry && request.equals(h.imageLoad))return;
            if(retry)images.clear(h.image);
            h.imageLoad=request;
            h.imageFailed=false;
            h.fullReady=false;
            scheduleImageFeedback();
            PhotoRequests.full(images, photo, h.image, width, height,
                new RequestListener<Drawable>() {
                    @Override public boolean onLoadFailed(GlideException err, Object model, Target<Drawable> target, boolean first) {
                        if(h.imageLoad==request){
                            Diagnostics.log(Diagnostics.Event.IMAGE_FAILED);
                            h.imageFailed=true;
                            scheduleImageFeedback();
                        }
                        return false;
                    }
                    @Override public boolean onResourceReady(Drawable d, Object model, Target<Drawable> target, DataSource src, boolean first) {
                        if(h.imageLoad==request){
                            h.imageFailed=false;
                            h.fullReady=true;
                            h.image.post(()->{if(!destroyed && h.imageLoad==request){
                                stylePage(h);updateEffectPreview();scheduleVisibleRecord();
                            }});
                            scheduleImageFeedback();
                        }
                        return false;
                    }
                });
        }
        @Override public void onViewAttachedToWindow(FullHolder h) {
            // A cached holder may have missed global display changes while detached.
            stylePage(h);
            if(!longPage)resetInactiveTransform(h.itemView);
            int scrollState=longPage?stream.getScrollState():pager.getScrollState();
            h.image.readerMotion(scrollState!=RecyclerView.SCROLL_STATE_IDLE);
            scheduleVisibleRecord();
            scheduleImageFeedback();
        }
        @Override public void onViewRecycled(FullHolder h) {
            h.image.resetTouchRecognition();
            images.clear(h.image);h.image.setImageDrawable(null); h.id=null; h.entry=null; h.request=null; h.measuring=null; h.measured=null; h.failedAt=-1;
            h.imageLoad=null; h.imageFailed=false;
            scheduleImageFeedback();
        }
    }
}
