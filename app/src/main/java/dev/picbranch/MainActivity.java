package dev.picbranch;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.source.Sources;
import dev.picbranch.ui.GalleryActivity;
import java.io.IOException;
import dev.picbranch.source.MediaAlbumSource;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends BranchActivity {
    private static final int PICK_TREE = 71;
    private static final int LIBRARY_ACCESS = 72;
    private static final int DELETE_ALBUM = 73;
    private static final int CHANGE_HOME_SELECTION = 74;
    private final BrowseSelection selection=new BrowseSelection();
    private Runnable afterLocation;
    private boolean askingForPhotos;
    private boolean albumDeletePending;
    private static final class HomePhotoDeletion {
        final ExplorerMutation mutation;
        String source;
        ExplorerMutation.Change pending;
        boolean awaitingConsent;
        int progress=R.string.pb_selection_deleting;
        HomePhotoDeletion(MainActivity host){mutation=new ExplorerMutation(host);}
    }
    private HomePhotoDeletion homePhotoDeletion;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private LibraryShelf shelf;
    private Sources sources;
    private AlertDialog connectionDialog;
    private EditText[] connectionFields;
    private boolean smbVerifying;
    private AlertDialog appearanceDialog;
    private ExplorerDisplayOptions.Session appearanceFeedSession;
    private AlertDialog addDialog;
    private SegmentedChoice scopeModes,albumModes;
    private ImageButton albumSort;
    private ImageButton searchButton;
    private ChromeIconButton multiSelect;
    private TopSearch topSearch;
    private SelectionBar selectionBar;
    private boolean searching;
    private boolean homeGrid;
    private HeaderActionMotion headerMotion;
    private AlbumToolbarMotion.Actions albumActions;
    private LibraryFrame frame;
    private HomeNavigation navigation;
    private HistoryPane history;
    private PlaylistPane playlists;
    private int tab=HomeNavigation.SYSTEM;
    private int returnTab=HomeNavigation.SYSTEM;
    private SettingsPanel settings;
    private Bundle pendingSettings;
    private View activePage;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        albumDeletePending=state!=null && state.getBoolean("library.deletePending");
        homePhotoDeletion=getLastNonConfigurationInstance() instanceof HomePhotoDeletion prior?prior:new HomePhotoDeletion(this);
        if(state!=null && homePhotoDeletion.pending==null)
            homePhotoDeletion.pending=ExplorerMutation.Change.restore(state.getBundle("library.pendingFileChange"));
        Appearance.systemBars(this, false);
        App app = App.get(this);
        sources = app.sources();
        frame=new LibraryFrame(this,getString(R.string.pb_app_name),this::swipeTab);

        ImageButton allPhotos=iconButton(R.drawable.ic_explorer_traversal,getString(R.string.pb_home_all_photos),()->{});
        allPhotos.setId(R.id.pb_home_scope_all_photos);
        ImageButton byAlbum=iconButton(R.drawable.ic_home_folder,getString(R.string.pb_home_by_album),()->{});
        byAlbum.setId(R.id.pb_home_scope_albums);
        scopeModes=new SegmentedChoice(this,mode->shelf.traversal(mode==0),allPhotos,byAlbum);
        scopeModes.singleRow();
        frame.actions.addView(scopeModes,iconLayout(2));

        ImageButton albumMode=iconButton(R.drawable.ic_home_grid,getString(R.string.pb_home_thumbnails),()->{});
        albumMode.setId(R.id.pb_home_view_toggle);
        ImageButton locationMode=iconButton(R.drawable.ic_home_list,getString(R.string.pb_home_album_list),()->{});
        locationMode.setId(R.id.pb_home_view_list);
        albumModes=new SegmentedChoice(this,mode->shelf.mode(mode==0?"albums":"directories"),albumMode,locationMode);
        albumModes.singleRow();
        frame.actions.addView(albumModes,iconLayout(2));
        albumSort=iconButton(R.drawable.ic_home_sort,getString(R.string.pb_home_sort),()->shelf.showSort());
        albumSort.setId(R.id.pb_home_sort);
        styleIcon(albumSort,false,R.color.pb_text);
        frame.actions.addView(albumSort,iconLayout());
        ImageButton displayMode=iconButton(R.drawable.ic_home_display,getString(R.string.pb_settings_display_action),this::showShelfOptions);
        displayMode.setId(R.id.pb_home_display);
        styleIcon(displayMode,false,R.color.pb_text);
        frame.actions.addView(displayMode,iconLayout());
        ImageButton addConnection=iconButton(R.drawable.ic_home_add,getString(R.string.pb_home_add_source),this::showAddConnections);
        styleIcon(addConnection,false,R.color.pb_accent);
        frame.actions.addView(addConnection,iconLayout());
        shelf=new LibraryShelf(this,io,state);frame.content.addView(shelf,-1,-1);
        history=new HistoryPane(this,io,state==null?null:state.getBundle("home.history"));frame.content.addView(history,-1,-1);
        playlists=new PlaylistPane(this,state==null?0:state.getLong("home.playlist"),this::updateBack);
        frame.content.addView(playlists,-1,-1);
        ChromeIconButton createPlaylist=new ChromeIconButton(this,R.drawable.ic_home_add,
                getString(R.string.pb_playlist_create),playlists::create);
        createPlaylist.setId(R.id.pb_playlist_create);
        createPlaylist.style(false,R.color.pb_accent);
        frame.actions.addView(createPlaylist,iconLayout());
        View[] historyActions=history.headerActions();
        for(View action:historyActions)
            frame.actions.addView(action,iconLayout(action instanceof SegmentedChoice group?group.getChildCount():1));
        searchButton=iconButton(R.drawable.ic_search,getString(R.string.pb_action_search),()->openSearch("",true));
        searchButton.setId(R.id.pb_toolbar_search);
        styleIcon(searchButton,false,R.color.pb_text);
        topSearch=new TopSearch(this,this::filterPage,this::closeSearch);
        frame.actions.addView(topSearch,new LinearLayout.LayoutParams(0,dp(48),1));
        topSearch.setVisibility(View.GONE);
        selectionBar=new SelectionBar(this,this::endSelection);
        frame.actions.addView(selectionBar,new LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.WRAP_CONTENT,1));
        selectionBar.setVisibility(View.GONE);
        multiSelect=new ChromeIconButton(this,R.drawable.ic_multiselect,getString(R.string.pb_action_multiselect),this::startSelection);
        multiSelect.setId(R.id.pb_selection_start);
        // Search remains the trailing action on both sides of the album transition.
        frame.actions.addView(multiSelect,iconLayout());
        frame.actions.addView(searchButton,iconLayout());
        albumActions=new AlbumToolbarMotion.Actions(scopeModes,albumModes,albumSort,displayMode,multiSelect,addConnection);
        headerMotion=new HeaderActionMotion(frame.actions,new View[]{scopeModes,albumModes,albumSort,displayMode},
                addConnection,multiSelect,historyActions,searchButton,createPlaylist);
        pendingSettings=state==null?null:state.getBundle("home.settings");
        navigation=new HomeNavigation(this);frame.addDock(navigation);
        RecyclerView.OnScrollListener scroll=new RecyclerView.OnScrollListener(){
            @Override public void onScrollStateChanged(RecyclerView view,int state){
                if(settings!=null)return;
                if(state==RecyclerView.SCROLL_STATE_IDLE)scrolling.remove(view);
                else scrolling.add(view);
                scheduleSettings();
            }
            @Override public void onScrolled(RecyclerView view,int dx,int dy){if(!searching && !selection.active())navigation.scroll(view,dy);}
        };
        shelf.listen(scroll);history.listen(scroll);
        frame.header.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(b-t!=ob-ot)panelInsets();
        });
        navigation.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->panelInsets());
        int restored=state==null?HomeNavigation.SYSTEM:state.getInt("home.tab",HomeNavigation.SYSTEM);
        if(state!=null)returnTab=state.getInt("home.settingsReturn",HomeNavigation.SYSTEM);
        panelInsets();
        selectTab(restored);
        setContentView(frame);
        if(state!=null && state.containsKey("home.search"))openSearch(state.getString("home.search",""),false);
        if(state!=null && state.getBoolean("appearance.open"))showShelfOptions(state.getBundle("appearance.feedDraft"));
        if (state != null && state.containsKey("smb.form")) smbDialog(state.getStringArray("smb.form"));
        if (state != null && state.getBoolean("connections.open")) showAddConnections();
        askingForPhotos=state!=null && state.getBoolean("library.request");
        if(savedLibraryPromptNeeded())frame.post(()->requestLibraryAccess(false));
    }
    // Avoid constructing every settings row and attaching its listeners to the album launch.
    private SettingsPanel settingsPage(){
        if(settings!=null)return settings;
        settings=new SettingsPanel(this,pendingSettings,shelf::presentationChanged);
        pendingSettings=null;
        settings.setVisibility(View.GONE);
        frame.content.addView(settings,-1,-1);
        settings.insets(frame.topInset(),frame.bottomInset(navigation));
        settings.setOnScrollChangeListener((v,x,y,oldX,oldY)->{
            if(!searching && tab==HomeNavigation.SETTINGS && !settings.restoringScroll())navigation.scroll(settings,y-oldY);
        });
        return settings;
    }

    private void panelInsets(){
        int top=frame.topInset();
        int bottom=frame.bottomInset(navigation);
        shelf.insets(top,bottom);history.insets(top,bottom);playlists.setPadding(0,top,0,bottom);
        if(settings!=null)settings.insets(top,bottom);
    }
    private void swipeTab(int step){
        int next=HomeNavigation.adjacent(tab,step);
        if(next!=tab)selectTab(next);
    }
    void selectTab(int value){
        if(activePage!=null && tab==value){navigation.reveal();return;}
        boolean leavingSelection=selection.active();
        endSelection();
        if(searching)closeSearch();
        int previous=tab;
        boolean animate=activePage!=null && frame.isAttachedToWindow() && ValueAnimator.areAnimatorsEnabled();
        int direction=value>previous?1:-1;
        if(frame.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL)direction=-direction;
        if(value==HomeNavigation.SETTINGS && previous!=value && frame.isAttachedToWindow())returnTab=previous;
        tab=value;
        boolean albums=value==HomeNavigation.SYSTEM || value==HomeNavigation.CUSTOM;
        if(albums)shelf.select(value==HomeNavigation.SYSTEM);
        if(previous==HomeNavigation.PLAYLISTS)playlists.suspend();
        activePage=albums?shelf:value==HomeNavigation.HISTORY?history:
                value==HomeNavigation.PLAYLISTS?playlists:settingsPage();
        for(View page:new View[]{shelf,history,playlists,settings}){
            if(page==null)continue;
            page.animate().cancel();
            page.setAlpha(1);page.setTranslationX(0);
            page.setVisibility(page==activePage?View.VISIBLE:View.GONE);
        }
        shelf.pageVisible(albums);
        frame.contentFullWidth(albums&&homeGrid);
        headerMotion.select(value,direction,animate && !leavingSelection);
        updateHeaderTitle();
        updateBack();
        navigation.select(value);navigation.reveal();
        if(value==HomeNavigation.PLAYLISTS && resumed)playlists.reload();
        if(value==HomeNavigation.HISTORY && history.isAttachedToWindow())history.reload();
        if(animate){
            activePage.setTranslationX(direction*dp(14));
            activePage.setAlpha(.68f);
            activePage.animate().translationX(0).alpha(1).setDuration(230)
                    .setUpdateListener(animation->{frame.header.invalidate();navigation.invalidate();}).start();
        }
    }
    @Override public void onBackPressed(){
        if(selection.active())endSelection();
        else if(searching)closeSearch();
        else if(tab==HomeNavigation.CUSTOM && shelf.favoritesOpen())shelf.setFavorites(false);
        else if(tab==HomeNavigation.PLAYLISTS && playlists.current()!=0)playlists.back();
        else if(tab==HomeNavigation.SETTINGS)selectTab(returnTab);
        else super.onBackPressed();
    }
    private void openSearch(String input,boolean focus){
        searching=true;
        headerMotion.mode(HeaderActionMotion.Mode.SEARCH);
        frame.contextual(true);
        navigation.reveal();
        updateBack();
        String hint=switch(tab){
            case HomeNavigation.SYSTEM -> getString(shelf.traversal()?R.string.pb_home_search_photos:R.string.pb_home_search_system);
            case HomeNavigation.CUSTOM -> getString(shelf.traversal()?R.string.pb_home_search_photos:R.string.pb_home_search_custom);
            case HomeNavigation.HISTORY -> getString(R.string.pb_home_search_history);
            default -> getString(R.string.pb_home_search_settings);
        };
        topSearch.enableDates((tab==HomeNavigation.SYSTEM || tab==HomeNavigation.CUSTOM) && shelf.traversal());
        topSearch.open(hint,input,focus);
    }
    void closeSearch(){
        if(!searching)return;
        boolean restoreFocus=topSearch.hasFocus() && !topSearch.isInTouchMode();
        topSearch.close();
        // Restore the current page before changing the selected tab.
        filterPage("");
        searching=false;
        frame.contextual(false);
        headerMotion.mode(HeaderActionMotion.Mode.BROWSE);
        if(restoreFocus)searchButton.requestFocus();
        updateBack();
    }
    private void filterPage(String query){
        if(!searching)return;
        if(tab==HomeNavigation.HISTORY)history.search(query);
        else if(tab==HomeNavigation.SETTINGS)settings.search(query);
        else shelf.search(query);
    }
    private void updateBack(){
        setWindowBackPriority(searching || selection.active()?BackPriority.OVERLAY:
                tab==HomeNavigation.PLAYLISTS && playlists.current()!=0 || tab==HomeNavigation.SETTINGS || tab==HomeNavigation.CUSTOM && shelf.favoritesOpen()?BackPriority.PAGE:BackPriority.NONE);
    }

    private void startSelection(){
        selection.start();
        updateSelection();
    }

    void toggleSelection(String key){
        selection.toggle(key);
        updateSelection();
    }

    boolean canSelectPhotos(){
        return shelf.traversal() && !homePhotoDeletion.mutation.busy() && homePhotoDeletion.pending==null;
    }

    void togglePhotos(List<Entry> entries){
        for(Entry item:entries)selection.toggle(item.id);
        updateSelection();
    }

    boolean selectionContains(String key){return selection.contains(key);}
    void afterLocation(Runnable recheck){afterLocation=recheck;}
    boolean canRestoreLocatedPhoto(){return !selection.active() && canSelectPhotos();}
    boolean selectionMatches(Set<String> keys){return selection.active() && selection.snapshot().equals(keys);}

    void importsRemoved(java.util.Set<String> removed){
        if(tab==HomeNavigation.CUSTOM && selection.removeImports(removed)){
            if(selection.count()==0)endSelection();else updateSelection();
        }
    }

    void finishFavorites(){
        endSelection();
        shelf.favoritesChanged();
    }

    void endSelection(){
        if(!selection.active())return;
        homePhotoDeletion.awaitingConsent=false;
        selection.clear();
        updateSelection();
    }

    void updateSelection(){
        boolean active=selection.active();
        if(active!=(selectionBar.getVisibility()==View.VISIBLE))frame.transitionSelection(active);
        shelf.selectionChanged(active);
        if(active){
            if(shelf.traversal() && (homePhotoDeletion.mutation.busy() || homePhotoDeletion.pending!=null)){
                selectionBar.showStatus(getString(homePhotoDeletion.progress));
                selectionBar.showActions(List.of());
            }else{
                selectionBar.showCount(selection.count());
                List<SelectionBar.Action> actions=new ArrayList<>(shelf.selectionActions(selection.snapshot()));
                selectionBar.showActions(actions);
            }
        }
        if(active==(selectionBar.getVisibility()==View.VISIBLE))return;
        boolean moveFocus=!frame.isInTouchMode() && (active?multiSelect.hasFocus():selectionBar.hasFocus());
        selectionBar.setVisibility(active?View.VISIBLE:View.GONE);
        if(searching){
            if(active)topSearch.close();
            else{
                topSearch.setVisibility(View.VISIBLE);
                filterPage(topSearch.query());
            }
        }
        frame.contextual(searching || active);
        headerMotion.mode(active?HeaderActionMotion.Mode.SELECTION:
                searching?HeaderActionMotion.Mode.SEARCH:HeaderActionMotion.Mode.BROWSE);
        if(moveFocus){
            if(active)selectionBar.findViewById(R.id.pb_selection_exit).requestFocus();
            else multiSelect.requestFocus();
        }
        navigation.reveal();
        updateBack();
    }
    private boolean savedLibraryPromptNeeded() {
        return !askingForPhotos && sources.libraryAccess()==Sources.LibraryAccess.NONE &&
                !getSharedPreferences("launcher",MODE_PRIVATE).getBoolean("libraryPrompted",false);
    }
    void requestLibraryAccess() {
        requestLibraryAccess(sources.showSystemVideos());
    }
    void requestLibraryAccess(boolean videos) {
        if(isFinishing() || isDestroyed() || askingForPhotos) return;
        boolean requestingMissingVideo=videos && Build.VERSION.SDK_INT>=33
                && sources.videoAccess()==Sources.LibraryAccess.NONE;
        String[] permissions=Sources.libraryPermissions(videos);
        String permission=requestingMissingVideo?android.Manifest.permission.READ_MEDIA_VIDEO:permissions[0];
        String denials=requestingMissingVideo?"videoDenials":"denials";
        if((requestingMissingVideo || sources.libraryAccess()==Sources.LibraryAccess.NONE) &&
                getSharedPreferences("launcher",MODE_PRIVATE).getInt(denials,0)>=2 &&
                !shouldShowRequestPermissionRationale(permission)){
            startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package",getPackageName(),null)));return;
        }
        askingForPhotos=true;
        getSharedPreferences("launcher",MODE_PRIVATE).edit().putBoolean("libraryPrompted",true).apply();
        requestPermissions(permissions, LIBRARY_ACCESS);
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(request,permissions,results);
        if(request!=LIBRARY_ACCESS)return;
        askingForPhotos=false;
        android.content.SharedPreferences store=getSharedPreferences("launcher",MODE_PRIVATE);
        android.content.SharedPreferences.Editor result=store.edit().putInt("denials",sources.libraryAccess()==Sources.LibraryAccess.NONE
                ?store.getInt("denials",0)+1:0);
        if(Arrays.asList(permissions).contains(android.Manifest.permission.READ_MEDIA_VIDEO))
            result.putInt("videoDenials",sources.videoAccess()==Sources.LibraryAccess.NONE?store.getInt("videoDenials",0)+1:0);
        result.apply();
        refreshSelectionAccess();
        shelf.permissionsChanged();
    }

    private void refreshSelectionAccess() {
        // Keep the baseline current on every tab. Imported albums have independent grants.
        boolean favorites=tab==HomeNavigation.CUSTOM && shelf.hasFavoriteMedia();
        boolean videos=favorites || tab==HomeNavigation.SYSTEM && !shelf.traversal() && sources.showSystemVideos();
        boolean invalidated=selection.refreshMediaAccess(sources.libraryAccess(),sources.videoAccess(),videos);
        Runnable recheck=afterLocation;
        afterLocation=null;
        if((tab==HomeNavigation.SYSTEM || favorites) && invalidated){
            endSelection();
            if(recheck!=null && sources.libraryAccess()!=Sources.LibraryAccess.NONE)recheck.run();
        }
    }

    // Never inflate the settings controls in the middle of a swipe or after a pause.
    private boolean resumed,touching;
    private final java.util.Set<RecyclerView> scrolling=new java.util.HashSet<>();
    private boolean readyToWarm(){
        return settings==null && resumed && !touching && scrolling.isEmpty() &&
                !searching && !selection.active() && !isFinishing() && !isDestroyed();
    }
    private final android.os.MessageQueue.IdleHandler warmIdle=()->{
        if(readyToWarm() && hasWindowFocus() && frame.isAttachedToWindow())settingsPage();
        return false;
    };
    private final Runnable warmSettings=()->{
        if(readyToWarm() && !getSystemService(android.app.ActivityManager.class).isLowRamDevice())
            android.os.Looper.myQueue().addIdleHandler(warmIdle);
    };
    private void scheduleSettings(){
        if(frame==null)return;
        frame.removeCallbacks(warmSettings);
        android.os.Looper.myQueue().removeIdleHandler(warmIdle);
        if(readyToWarm())frame.postDelayed(warmSettings,650);
    }
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent event){
        if(settings==null){
            int action=event.getActionMasked();
            if(action==android.view.MotionEvent.ACTION_DOWN || action==android.view.MotionEvent.ACTION_CANCEL
                    || action==android.view.MotionEvent.ACTION_UP){
                touching=action==android.view.MotionEvent.ACTION_DOWN;
                scheduleSettings();
            }
        }
        return super.dispatchTouchEvent(event);
    }

    @Override protected void onResume() {
        super.onResume();
        refreshSelectionAccess();
        shelf.resume();
        if(selection.active() && tab==HomeNavigation.CUSTOM && shelf.traversal())updateSelection();
        resumed=true;
        scheduleSettings();
        homePhotoDeletion.mutation.receiver(this::homePhotoDeleteFinished);
        navigation.refreshLabels();
        navigation.reveal();
        if(tab==HomeNavigation.HISTORY)history.reload();
        if(tab==HomeNavigation.PLAYLISTS)playlists.reload();
    }
    @Override protected void onPause() {
        homePhotoDeletion.mutation.receiver(null);
        resumed=touching=false;
        scrolling.clear();
        scheduleSettings();
        playlists.suspend();
        shelf.pause();
        super.onPause();
    }
    @Override public Object onRetainNonConfigurationInstance(){return homePhotoDeletion;}

    void deleteImportedPhotos(String source,List<Entry> entries){
        changeHomePhotos(new ExplorerMutation.Change(ExplorerMutation.Batch.DELETE,source,entries,null,List.of()));
    }

    void changeHomePhotos(ExplorerMutation.Change change){
        if(homePhotoDeletion.mutation.busy() || homePhotoDeletion.pending!=null)return;
        homePhotoDeletion.source=change.source();
        homePhotoDeletion.progress=change.kind().progress;
        homePhotoDeletion.awaitingConsent=MediaAlbumSource.isMedia(change.source())
                && change.kind()!=ExplorerMutation.Batch.COPY;
        homePhotoDeletion.mutation.submitChange(change,false);
        updateSelection();
    }

    private void homePhotoDeleteFinished(ExplorerMutation.Result operation){
        ExplorerMutation.BatchResult result=operation.batch();
        String source=homePhotoDeletion.source;
        homePhotoDeletion.source=null;
        if(result==null || source==null || isFinishing() || isDestroyed())return;
        boolean openConsent=homePhotoDeletion.awaitingConsent;
        homePhotoDeletion.awaitingConsent=false;
        if(result.pendingChange()!=null){
            if(openConsent){
                homePhotoDeletion.pending=result.pendingChange();
                try{startIntentSenderForResult(result.consent(),CHANGE_HOME_SELECTION,null,0,0,0);}
                catch(android.content.IntentSender.SendIntentException failure){
                    homePhotoDeletion.pending=null;
                    Toast.makeText(this,getString(R.string.pb_error_open_system_permission),Toast.LENGTH_LONG).show();
                }
            }
            updateSelection();
            return;
        }
        for(Entry entry:result.completed())selection.remove(new HomePhotoId(source,entry.id).packed());
        if(shelf.traversal() && selection.active()){
            if(selection.count()==0 || result.completed().size()==result.attempted().size() && result.error()==null)endSelection();
            else updateSelection();
        }
        AlertDialog.Builder builder=Appearance.dialog(this).setTitle(result.message())
                .setPositiveButton(getString(R.string.pb_action_close),null);
        if(result.error()!=null){
            String failure=AppLanguage.error(result.error(),R.string.pb_error_file_operation);
            builder.setMessage(result.failure()==null?failure:result.failure().name+"\n"+failure);
        }
        AlbumPresentation.show(this,builder);
    }
    private void showShelfOptions(){showShelfOptions(null);}

    private void showShelfOptions(Bundle draft){
        if(shelf.traversal()){
            appearanceFeedSession=ExplorerDisplayOptions.editHomeFeed(this,tab==HomeNavigation.SYSTEM,shelf::presentationChanged,draft);
            appearanceDialog=appearanceFeedSession.dialog();
        }else{
            appearanceFeedSession=null;
            appearanceDialog=HomeDisplayOptions.show(this,new Prefs(this),tab==HomeNavigation.CUSTOM,shelf::presentationChanged);
        }
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        shelf.save(out);
        out.putInt("home.tab",tab);
        out.putLong("home.playlist",playlists.current());
        out.putInt("home.settingsReturn",returnTab);
        out.putBundle("home.history",history.save());
        if(searching)out.putString("home.search",topSearch.query());
        if(settings!=null){
            Bundle settingsState=new Bundle();
            settings.save(settingsState);
            out.putBundle("home.settings",settingsState);
        }else if(pendingSettings!=null)out.putBundle("home.settings",pendingSettings);
        out.putBoolean("library.request",askingForPhotos);
        out.putBoolean("library.deletePending",albumDeletePending);
        if(homePhotoDeletion.pending!=null)out.putBundle("library.pendingFileChange",homePhotoDeletion.pending.save());
        out.putBoolean("appearance.open",appearanceDialog!=null && appearanceDialog.isShowing());
        if(appearanceFeedSession!=null)out.putBundle("appearance.feedDraft",appearanceFeedSession.saveIfOpen());
        out.putBoolean("connections.open", addDialog != null && addDialog.isShowing());
        if (connectionFields != null && !smbVerifying) {
            String[] values = new String[connectionFields.length];
            for (int i = 0; i < values.length; i++) values[i] = connectionFields[i].getText().toString();
            out.putStringArray("smb.form", values);
        }
    }
    @Override protected void onDestroy() {
        if(headerMotion!=null)headerMotion.cancel();
        if(appearanceDialog!=null)appearanceDialog.dismiss();
        if (connectionDialog != null) connectionDialog.dismiss();
        if (addDialog != null) addDialog.dismiss();
        if(history!=null)history.dispose();
        if(settings!=null)settings.dispose();
        if(shelf!=null)shelf.close();
        io.shutdown();
        super.onDestroy();
    }

    private void chooseLocal() {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION |
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(pick, PICK_TREE);
        } catch (ActivityNotFoundException unavailable) {
            Toast.makeText(this, getString(R.string.pb_home_no_picker), Toast.LENGTH_LONG).show();
        }
    }

    void showAddConnections() {
        LinearLayout choices = column();
        choices.setPadding(space(16),space(4),space(16),space(8));
        AlertDialog dialog = Appearance.dialog(this).setTitle(getString(R.string.pb_home_add_source))
                .setView(choices).setNegativeButton(getString(R.string.pb_action_cancel), null).create();
        addDialog = dialog;
        dialog.setOnDismissListener(d -> addDialog = null);
        addConnectionRow(choices, dialog, R.drawable.ic_home_folder,
                getString(R.string.pb_home_pick_folder), getString(R.string.pb_home_pick_folder_hint), this::chooseLocal);
        addConnectionRow(choices, dialog, R.drawable.ic_home_network,
                getString(R.string.pb_home_connect_smb), getString(R.string.pb_home_connect_smb_hint), () -> smbDialog(null));
        dialog.show();
        Appearance.styleDialog(this,dialog);
    }

    private void addConnectionRow(LinearLayout choices, AlertDialog dialog, int icon,
                                  String name, String hint, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPaddingRelative(space(10),space(8),space(10),space(8));
        row.setMinimumHeight(dp(62));
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(ink(R.color.pb_ripple)),
                GlassPane.surface(this,14,GlassPane.Layer.CONTROL),null));
        row.setFocusable(true);
        row.setContentDescription(name + AppLanguage.text(R.string.pb_explorer_accessibility_separator) + hint);
        row.setOnClickListener(v -> { dialog.dismiss(); action.run(); });
        ImageView glyph = new ImageView(this);
        glyph.setImageResource(icon);
        glyph.setScaleType(ImageView.ScaleType.CENTER);
        glyph.setImageTintList(ColorStateList.valueOf(ink(R.color.pb_accent)));
        glyph.setBackground(GlassPane.surface(this,12,GlassPane.Layer.SELECTED));
        row.addView(glyph, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout labels = column();
        labels.setImportantForAccessibility(LinearLayout.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        TextView title = text(name, 16, R.color.pb_text);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        labels.addView(title);
        labels.addView(text(hint, 13, R.color.pb_secondary));
        LinearLayout.LayoutParams copy = new LinearLayout.LayoutParams(0, -2, 1);
        copy.setMarginStart(space(12));
        row.addView(labels, copy);
        choices.addView(row, margins(5, 3));
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request,result,data);
        if(settings!=null || pendingSettings!=null)settingsPage().activityResult(request,result,data);
        if(request==DELETE_ALBUM && albumDeletePending){
            albumDeletePending=false;
            if(result==RESULT_OK){endSelection();sources.invalidateSystemAlbums();}
            shelf.systemDeleteFinished(result==RESULT_OK);
        }
        if(request==CHANGE_HOME_SELECTION && homePhotoDeletion.pending!=null){
            ExplorerMutation.Change change=homePhotoDeletion.pending;
            homePhotoDeletion.pending=null;
            if(result==RESULT_OK){
                homePhotoDeletion.source=change.source();
                homePhotoDeletion.progress=change.kind().progress;
                homePhotoDeletion.mutation.submitChange(change,true);
            }else Toast.makeText(this,getString(R.string.pb_selection_operation_cancelled),Toast.LENGTH_SHORT).show();
            updateSelection();
        }
        if (request == PICK_TREE && result == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            int granted=data.getFlags();
            save(() -> sources.addLocal(uri,granted));
        }
    }

    boolean albumDeletePending(){return albumDeletePending;}
    void confirmSystemAlbumDelete(android.content.IntentSender request){
        if(albumDeletePending)return;
        albumDeletePending=true;
        try{startIntentSenderForResult(request,DELETE_ALBUM,null,0,0,0);}
        catch(android.content.IntentSender.SendIntentException failure){
            albumDeletePending=false;
            Toast.makeText(this,getString(R.string.pb_error_open_system_permission),Toast.LENGTH_LONG).show();
        }
    }

    private void smbDialog(String[] previous) {
        LinearLayout fields = column();
        fields.setPadding(space(24),space(4),space(24),space(8));
        TextView addressExample=BrowseVisual.label(this,13);
        BrowseVisual.icon(addressExample,R.drawable.ic_home_network);
        addressExample.setPaddingRelative(0,space(3),0,space(8));
        fields.addView(addressExample,-1,-2);
        EditText host = field(fields, getString(R.string.pb_home_smb_host), getString(R.string.pb_home_smb_host_hint), 1);
        EditText share = field(fields, getString(R.string.pb_home_smb_share), getString(R.string.pb_home_smb_share_hint), 1);
        EditText path = field(fields, getString(R.string.pb_home_smb_start_folder), getString(R.string.pb_home_smb_relative_path), 1);
        EditText user = field(fields, getString(R.string.pb_home_smb_user), getString(R.string.pb_home_smb_anonymous), 1);
        EditText password = field(fields, getString(R.string.pb_home_smb_password), "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setSaveEnabled(false);
        EditText domain = field(fields, getString(R.string.pb_home_smb_domain), "", 1);
        EditText port = field(fields, getString(R.string.pb_home_smb_port), "445", InputType.TYPE_CLASS_NUMBER);
        // Only non-secret values participate in Activity state restoration.
        connectionFields = new EditText[]{host, share, path, user, domain, port};
        if (previous != null && previous.length == connectionFields.length) {
            for (int i = 0; i < previous.length; i++) connectionFields[i].setText(previous[i]);
        }
        Runnable updateExample=()->addressExample.setText(getString(value(path).isEmpty()
                ?R.string.pb_visual_smb_example_share:R.string.pb_visual_smb_example_path));
        path.addTextChangedListener(new android.text.TextWatcher(){
            @Override public void beforeTextChanged(CharSequence input,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence input,int start,int before,int count){updateExample.run();}
            @Override public void afterTextChanged(android.text.Editable input){}
        });
        updateExample.run();
        TextView verifying=BrowseVisual.label(this,13);
        verifying.setId(R.id.pb_visual_smb_status);
        verifying.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        verifying.setVisibility(View.GONE);
        fields.addView(verifying,0,new LinearLayout.LayoutParams(-1,-2));
        ScrollView scroll = new ScrollView(this); scroll.addView(fields);
        Runnable showStatus=()->{
            if(ValueAnimator.areAnimatorsEnabled())scroll.smoothScrollTo(0,0);
            else scroll.scrollTo(0,0);
        };
        AlertDialog dialog = Appearance.dialog(this).setTitle(getString(R.string.pb_home_connect_smb)).setView(scroll)
                .setNegativeButton(getString(R.string.pb_action_cancel), null).setPositiveButton(getString(R.string.pb_home_smb_open), null).create();
        connectionDialog = dialog;
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.setOnDismissListener(d -> { connectionDialog = null; connectionFields = null; });
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String hostname = value(host), shareName = value(share);
                if (hostname.isEmpty()) { host.setError(getString(R.string.pb_home_smb_require_host)); return; }
                if (shareName.isEmpty()) { share.setError(getString(R.string.pb_home_smb_require_share)); return; }
                int number;
                try { number = value(port).isEmpty() ? 445 : Integer.parseInt(value(port)); }
                catch (NumberFormatException e) { number = 0; }
                if (number < 1 || number > 65535) { port.setError(getString(R.string.pb_home_smb_port_range)); return; }
                int selectedPort = number;
                char[] pass = new char[password.length()];
                password.getText().getChars(0, pass.length, pass, 0);
                String directory = value(path), account = value(user), smbDomain = value(domain);
                password.setText("");
                smbVerifying=true;
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
                dialog.setCancelable(false);
                View keyboardOwner=dialog.getCurrentFocus();
                if(keyboardOwner!=null){
                    androidx.core.view.WindowCompat.getInsetsController(dialog.getWindow(),keyboardOwner)
                            .hide(androidx.core.view.WindowInsetsCompat.Type.ime());
                    keyboardOwner.clearFocus();
                }
                for(int i=0;i<fields.getChildCount();i++)fields.getChildAt(i).setEnabled(false);
                addressExample.setVisibility(View.GONE);
                verifying.setEnabled(true);
                verifying.setText(getString(R.string.pb_visual_smb_verifying));
                BrowseVisual.icon(verifying,R.drawable.ic_explorer_refresh);
                verifying.setVisibility(View.VISIBLE);
                showStatus.run();
                io.execute(()->{
                    try{
                        String key=sources.addVerifiedSmb(hostname,selectedPort,shareName,directory,smbDomain,account,pass);
                        String label=sources.label(key);
                        runOnUiThread(()->{
                            if(isFinishing() || isDestroyed() || connectionDialog!=dialog)return;
                            smbVerifying=false;
                            dialog.dismiss();
                            selectTab(HomeNavigation.CUSTOM);
                            openAlbum(key,label);
                        });
                    }catch(IOException | RuntimeException failure){
                        runOnUiThread(()->{
                            if(isFinishing() || isDestroyed() || connectionDialog!=dialog)return;
                            smbVerifying=false;
                            for(int i=0;i<fields.getChildCount();i++)fields.getChildAt(i).setEnabled(true);
                            dialog.setCancelable(true);
                            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
                            addressExample.setVisibility(View.VISIBLE);
                            verifying.setText(AppLanguage.error(failure,R.string.pb_home_save_error));
                            BrowseVisual.icon(verifying,R.drawable.ic_visual_alert);
                            showStatus.run();
                        });
                    }finally{Arrays.fill(pass,'\0');}
                });
            });
        });
        dialog.show();
        Appearance.styleDialog(this,dialog);
    }

    private interface Save { String run() throws IOException; }
    private void save(Save task) {
        io.execute(() -> {
            try {
                String key = task.run(), label = sources.label(key);
                runOnUiThread(() -> {
                    if(!isFinishing() && !isDestroyed()){selectTab(HomeNavigation.CUSTOM);openAlbum(key,label);}
                });
            } catch (IOException | RuntimeException e) {
                runOnUiThread(() -> {
                    if(!isFinishing() && !isDestroyed())
                        Toast.makeText(this,AppLanguage.error(e,R.string.pb_home_save_error),Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    void openAlbum(String key,String label){
        endSelection();
        Intent intent=new Intent(this,ExplorerActivity.class).putExtra("key",key).putExtra("label",label);
        AlbumEntry.launch(this,intent,frame.actions,searchButton,albumActions,frame.branding(),!MediaAlbumSource.isMedia(key));
    }
    void gallery(String key, String label,String imageId) {
        ReadingProgress.Mark mark=new ReadingProgress(this).get(key);
        if(imageId==null) {
            if(mark!=null) imageId=mark.id;
        }
        if(imageId==null){openAlbum(key,label);return;}
        AlbumPresentation presentation=new AlbumPresentation(this);
        boolean resume=mark!=null && imageId.equals(mark.id);
        startActivity(new Intent(this,GalleryActivity.class).putExtra("key",key).putExtra("label",label)
                .putExtra("fromExplorer",true).putExtra("openId",imageId)
                .putExtra(AlbumPresentation.SORT,presentation.order(key).name())
                .putExtra(AlbumPresentation.SCOPE,resume?mark.folder:null)
                .putExtra(AlbumPresentation.DIRECT,resume && mark.direct)
                .putExtra(AlbumPresentation.DESC,presentation.descending(key)));
    }
    private EditText field(LinearLayout panel, String label, String hint, int input) {
        panel.addView(text(label, 14, R.color.pb_text), margins(10, 0));
        EditText edit = new EditText(this);
        edit.setTextColor(ink(R.color.pb_text));
        edit.setHintTextColor(ink(R.color.pb_secondary));
        edit.setSingleLine(true); edit.setInputType(input); edit.setHint(hint); edit.setContentDescription(label);
        panel.addView(edit); return edit;
    }
    private static String value(EditText field) { return field.getText().toString().trim(); }
    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private int space(int n){return UiSpacing.pxFor(this,n);}
    private LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout.LayoutParams margins(int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0,space(top),0,space(bottom)); return p;
    }
    private TextView text(String s, int size, int color) {
        TextView view = new TextView(this); view.setText(s); view.setTextSize(size); view.setTextColor(ink(color)); return view;
    }
    ImageButton iconButton(int icon, String name, Runnable click) {
        return new ChromeIconButton(this,icon,name,click);
    }
    private LinearLayout.LayoutParams iconLayout() {
        return iconLayout(1);
    }
    private LinearLayout.LayoutParams iconLayout(int slots) {
        int size=dp(ChromeIconButton.TARGET_DP);
        return new LinearLayout.LayoutParams(slots*size,size);
    }
    void showHomeMode(boolean grid) {
        homeGrid=grid;
        frame.contentFullWidth(grid&&(tab==HomeNavigation.SYSTEM || tab==HomeNavigation.CUSTOM));
        albumModes.select(grid?0:1,albumModes.isShown());
    }

    void showHomeSort(String label,boolean descending){
        ImageButton sort=albumSort;
        int icon=descending?R.drawable.ic_home_sort:R.drawable.ic_sort_ascending;
        Object shown=sort.getTag(R.id.pb_visual_sort_icon);
        if(!(shown instanceof Integer resource) || resource!=icon){
            sort.setImageResource(icon);
            sort.setTag(R.id.pb_visual_sort_icon,icon);
        }
        String description=getString(R.string.pb_explorer_sort_description,label,
                getString(descending?R.string.pb_sort_descending:R.string.pb_sort_ascending));
        sort.setContentDescription(description);
        sort.setTooltipText(description);
    }

    void showHomeScope(boolean traversal){
        scopeModes.select(traversal?0:1,scopeModes.isShown());
        String label=getString(traversal?R.string.pb_settings_details:R.string.pb_home_album_list);
        albumModes.option(1).setContentDescription(label);
        albumModes.option(1).setTooltipText(label);
    }

    boolean playlistsActive(){return resumed && tab==HomeNavigation.PLAYLISTS && !isFinishing() && !isDestroyed();}

    void favoritesNavigationChanged(){updateHeaderTitle();updateBack();}

    private void updateHeaderTitle(){
        String title=getString(tab==HomeNavigation.SETTINGS?R.string.pb_home_settings:
                tab==HomeNavigation.HISTORY?R.string.pb_home_history:
                tab==HomeNavigation.PLAYLISTS?R.string.pb_playlist_title:
                tab==HomeNavigation.CUSTOM && shelf.favoritesOpen()?R.string.pb_favorites:R.string.pb_app_name);
        frame.title(title,tab==HomeNavigation.SYSTEM || tab==HomeNavigation.CUSTOM);
    }
    void styleIcon(ImageButton button,boolean selected,int ink) {
        ChromeIconButton.applyStyle(button,selected,ink);
    }
}
