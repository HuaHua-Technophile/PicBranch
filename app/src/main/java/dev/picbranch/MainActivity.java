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
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.source.Sources;
import dev.picbranch.ui.GalleryActivity;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends BranchActivity {
    private static final int PICK_TREE = 71;
    private static final int LIBRARY_ACCESS = 72;
    private static final int DELETE_ALBUM = 73;
    private boolean askingForPhotos;
    private boolean albumDeletePending;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private LibraryShelf shelf;
    private Sources sources;
    private AlertDialog connectionDialog;
    private EditText[] connectionFields;
    private AlertDialog appearanceDialog;
    private ExplorerDisplayOptions.Session appearanceFeedSession;
    private AlertDialog addDialog;
    private SegmentedChoice scopeModes,albumModes;
    private ImageButton searchButton,albumSort,displayMode,addConnection,albumMore;
    private PopupMenu albumOverflow;
    private int availableHeaderSlots=Integer.MAX_VALUE;
    private TopSearch topSearch;
    private boolean searching;
    private boolean homeGrid;
    private HeaderActionMotion headerMotion;
    private LibraryFrame frame;
    private HomeNavigation navigation;
    private HistoryPane history;
    private int tab=HomeNavigation.SYSTEM;
    private int returnTab=HomeNavigation.SYSTEM;
    private SettingsPanel settings;
    private View activePage;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        albumDeletePending=state!=null && state.getBoolean("library.deletePending");
        Appearance.systemBars(this, false);
        App app = App.get(this);
        sources = app.sources();
        frame=new LibraryFrame(this,getString(R.string.pb_app_name),this::swipeTab);

        ImageButton byAlbum=iconButton(R.drawable.ic_home_folder,getString(R.string.pb_home_by_album),()->{});
        byAlbum.setId(R.id.pb_home_scope_albums);
        ImageButton allPhotos=iconButton(R.drawable.ic_explorer_traversal,getString(R.string.pb_home_all_photos),()->{});
        allPhotos.setId(R.id.pb_home_scope_all_photos);
        scopeModes=new SegmentedChoice(this,mode->shelf.traversal(mode==1),byAlbum,allPhotos);
        frame.header.addView(scopeModes,iconLayout(2));

        ImageButton albumMode=iconButton(R.drawable.ic_home_grid,getString(R.string.pb_home_thumbnails),()->{});
        albumMode.setId(R.id.pb_home_view_toggle);
        ImageButton locationMode=iconButton(R.drawable.ic_home_list,getString(R.string.pb_home_album_list),()->{});
        locationMode.setId(R.id.pb_home_view_list);
        albumModes=new SegmentedChoice(this,mode->shelf.mode(mode==0?"albums":"directories"),albumMode,locationMode);
        frame.header.addView(albumModes,iconLayout(2));
        albumSort=iconButton(R.drawable.ic_home_sort,getString(R.string.pb_home_sort),()->shelf.showSort());
        styleIcon(albumSort,false,R.color.pb_text);
        frame.header.addView(albumSort,iconLayout());
        displayMode=iconButton(R.drawable.ic_home_display,getString(R.string.pb_settings_display_action),this::showShelfOptions);
        styleIcon(displayMode,false,R.color.pb_text);
        frame.header.addView(displayMode,iconLayout());
        addConnection=iconButton(R.drawable.ic_home_add,getString(R.string.pb_home_add_source),this::showAddConnections);
        styleIcon(addConnection,false,R.color.pb_accent);
        frame.header.addView(addConnection,iconLayout());
        albumMore=iconButton(R.drawable.ic_explorer_more,getString(R.string.pb_action_more),this::showAlbumOverflow);
        albumMore.setId(R.id.pb_home_toolbar_more);
        frame.header.addView(albumMore,iconLayout());

        shelf=new LibraryShelf(this,io,state);frame.content.addView(shelf,-1,-1);
        history=new HistoryPane(this,io,state==null?null:state.getBundle("home.history"));frame.content.addView(history,-1,-1);
        View[] historyActions=history.headerActions();
        for(View action:historyActions)
            frame.header.addView(action,iconLayout(action instanceof SegmentedChoice group?group.getChildCount():1));
        headerMotion=new HeaderActionMotion(frame.header,new View[]{scopeModes,albumModes,albumSort,displayMode,albumMore},
                addConnection,historyActions,this::availableAlbumAction);
        searchButton=iconButton(R.drawable.ic_search,getString(R.string.pb_action_search),()->openSearch("",true));
        styleIcon(searchButton,false,R.color.pb_text);
        frame.header.addView(searchButton,iconLayout());
        topSearch=new TopSearch(this,this::filterPage,this::closeSearch);
        frame.header.addView(topSearch,new LinearLayout.LayoutParams(0,dp(48),1));
        topSearch.setVisibility(View.GONE);
        frame.onHeaderSlots(this::headerSlotsChanged);
        settings=new SettingsPanel(this,state==null?null:state.getBundle("home.settings"),shelf::presentationChanged);
        frame.content.addView(settings,-1,-1);
        navigation=new HomeNavigation(this);frame.addDock(navigation);
        RecyclerView.OnScrollListener scroll=new RecyclerView.OnScrollListener(){
            @Override public void onScrolled(RecyclerView view,int dx,int dy){if(!searching)navigation.scroll(view,dy);}
        };
        shelf.listen(scroll);history.listen(scroll);
        settings.setOnScrollChangeListener((v,x,y,oldX,oldY)->{
            if(!searching && tab==HomeNavigation.SETTINGS && !settings.restoringScroll())navigation.scroll(settings,y-oldY);
        });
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
    private void panelInsets(){
        int top=frame.topInset();
        int bottom=frame.bottomInset(navigation);
        shelf.insets(top,bottom);history.insets(top,bottom);settings.insets(top,bottom);
    }
    private void swipeTab(int step){
        int next=HomeNavigation.adjacent(tab,step);
        if(next!=tab)selectTab(next);
    }
    void selectTab(int value){
        if(activePage!=null && tab==value){navigation.reveal();return;}
        if(searching)closeSearch();
        if(albumOverflow!=null)albumOverflow.dismiss();
        int previous=tab;
        boolean animate=activePage!=null && frame.isAttachedToWindow() && ValueAnimator.areAnimatorsEnabled();
        int direction=value>previous?1:-1;
        if(frame.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL)direction=-direction;
        if(value==HomeNavigation.SETTINGS && previous!=value && frame.isAttachedToWindow())returnTab=previous;
        tab=value;
        boolean albums=value==HomeNavigation.SYSTEM || value==HomeNavigation.CUSTOM;
        if(albums)shelf.select(value==HomeNavigation.SYSTEM);
        activePage=albums?shelf:value==HomeNavigation.HISTORY?history:settings;
        for(View page:new View[]{shelf,history,settings}){
            page.animate().cancel();
            page.setAlpha(1);page.setTranslationX(0);
            page.setVisibility(page==activePage?View.VISIBLE:View.GONE);
        }
        shelf.pageVisible(albums);
        frame.contentFullWidth(albums&&homeGrid);
        headerMotion.select(value,direction,animate);
        updateHeaderTitle();
        updateBack();
        navigation.select(value);navigation.reveal();
        if(value==HomeNavigation.HISTORY && history.isAttachedToWindow())history.reload();
        if(animate){
            activePage.setTranslationX(direction*dp(14));
            activePage.setAlpha(.68f);
            activePage.animate().translationX(0).alpha(1).setDuration(230)
                    .setUpdateListener(animation->{frame.header.invalidate();navigation.invalidate();}).start();
        }
    }
    @Override public void onBackPressed(){
        if(searching)closeSearch();
        else if(tab==HomeNavigation.SETTINGS)selectTab(returnTab);
        else super.onBackPressed();
    }
    private void openSearch(String input,boolean focus){
        if(albumOverflow!=null)albumOverflow.dismiss();
        searching=true;
        headerMotion.searching(true);
        frame.searching(true);
        searchButton.setVisibility(View.GONE);
        navigation.reveal();
        updateBack();
        String hint=switch(tab){
            case HomeNavigation.SYSTEM -> getString(shelf.traversal()?R.string.pb_home_search_photos:R.string.pb_home_search_system);
            case HomeNavigation.CUSTOM -> getString(shelf.traversal()?R.string.pb_home_search_photos:R.string.pb_home_search_custom);
            case HomeNavigation.HISTORY -> getString(R.string.pb_home_search_history);
            default -> getString(R.string.pb_home_search_settings);
        };
        topSearch.open(hint,input,focus);
    }
    private void closeSearch(){
        if(!searching)return;
        boolean restoreFocus=topSearch.hasFocus() && !topSearch.isInTouchMode();
        topSearch.close();
        // Restore the current page before changing the selected tab.
        filterPage("");
        searching=false;
        frame.searching(false);
        headerMotion.searching(false);
        searchButton.setVisibility(View.VISIBLE);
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
        setWindowBackPriority(searching?BackPriority.OVERLAY:tab==HomeNavigation.SETTINGS?BackPriority.PAGE:BackPriority.NONE);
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
        shelf.permissionsChanged();
    }

    @Override protected void onResume() {
        super.onResume();
        shelf.resume();
        navigation.refreshLabels();
        navigation.reveal();
        if(tab==HomeNavigation.HISTORY)history.reload();
    }
    @Override protected void onPause() { shelf.pause(); super.onPause(); }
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
        out.putInt("home.settingsReturn",returnTab);
        out.putBundle("home.history",history.save());
        if(searching)out.putString("home.search",topSearch.query());
        Bundle settingsState=new Bundle();
        settings.save(settingsState);
        out.putBundle("home.settings",settingsState);
        out.putBoolean("library.request",askingForPhotos);
        out.putBoolean("library.deletePending",albumDeletePending);
        out.putBoolean("appearance.open",appearanceDialog!=null && appearanceDialog.isShowing());
        if(appearanceFeedSession!=null)out.putBundle("appearance.feedDraft",appearanceFeedSession.saveIfOpen());
        out.putBoolean("connections.open", addDialog != null && addDialog.isShowing());
        if (connectionFields != null) {
            String[] values = new String[connectionFields.length];
            for (int i = 0; i < values.length; i++) values[i] = connectionFields[i].getText().toString();
            out.putStringArray("smb.form", values);
        }
    }
    @Override protected void onDestroy() {
        if(headerMotion!=null)headerMotion.cancel();
        if(albumOverflow!=null)albumOverflow.dismiss();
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
        row.setContentDescription(name + "，" + hint);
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
        settings.activityResult(request,result,data);
        if(request==DELETE_ALBUM){
            albumDeletePending=false;
            if(result==RESULT_OK){sources.invalidateSystemAlbums();shelf.permissionsChanged();}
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
        ScrollView scroll = new ScrollView(this); scroll.addView(fields);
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
                dialog.dismiss();
                save(() -> {
                    try { return sources.addSmb(hostname, selectedPort, shareName, directory, smbDomain, account, pass); }
                    finally { Arrays.fill(pass, '\0'); }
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
                runOnUiThread(() -> Toast.makeText(this, getString(R.string.pb_home_save_error), Toast.LENGTH_LONG).show());
            }
        });
    }

    void openAlbum(String key,String label){
        startActivity(new Intent(this,ExplorerActivity.class).putExtra("key",key).putExtra("label",label));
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

    void showHomeScope(boolean traversal){
        scopeModes.select(traversal?1:0,scopeModes.isShown());
        String label=getString(traversal?R.string.pb_settings_details:R.string.pb_home_album_list);
        albumModes.option(1).setContentDescription(label);
        albumModes.option(1).setTooltipText(label);
    }

    private void showAlbumOverflow(){
        if(albumOverflow!=null)return;
        var menu=new PopupMenu(this,albumMore,Gravity.END);
        menu.getMenu().add(R.string.pb_home_sort).setOnMenuItemClickListener(item->{shelf.showSort();return true;});
        menu.getMenu().add(R.string.pb_settings_display_action).setOnMenuItemClickListener(item->{showShelfOptions();return true;});
        if(tab==HomeNavigation.CUSTOM && !availableAlbumAction(addConnection))
            menu.getMenu().add(R.string.pb_home_add_source).setOnMenuItemClickListener(item->{showAddConnections();return true;});
        albumOverflow=menu;
        menu.setOnDismissListener(closed->albumOverflow=null);
        menu.show();
    }

    private boolean availableAlbumAction(View action){
        boolean compact=availableHeaderSlots<(tab==HomeNavigation.CUSTOM?8:7);
        if(action==albumMore)return compact;
        if(action==albumSort || action==displayMode)return !compact;
        if(action==addConnection)return availableHeaderSlots>=7;
        return true;
    }

    private void headerSlotsChanged(int slots){
        if(availableHeaderSlots==slots)return;
        availableHeaderSlots=slots;
        if(albumOverflow!=null)albumOverflow.dismiss();
        headerMotion.select(tab,1,false);
        updateHeaderTitle();
    }

    private void updateHeaderTitle(){
        String title=getString(tab==HomeNavigation.SETTINGS?R.string.pb_home_settings:
                tab==HomeNavigation.HISTORY?R.string.pb_home_history:R.string.pb_app_name);
        frame.title(title,headerActionSlots(),tab==HomeNavigation.SYSTEM || tab==HomeNavigation.CUSTOM);
    }

    private int headerActionSlots(){
        return switch(tab){
            case HomeNavigation.SYSTEM -> availableAlbumAction(albumMore)?6:7;
            case HomeNavigation.CUSTOM -> availableAlbumAction(albumMore)?6+(availableAlbumAction(addConnection)?1:0):8;
            case HomeNavigation.HISTORY -> 4;
            default -> 1;
        };
    }
    void styleIcon(ImageButton button,boolean selected,int ink) {
        ChromeIconButton.applyStyle(button,selected,ink);
    }
}
