package dev.picbranch;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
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
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private LibraryShelf shelf;
    private Sources sources;
    private AlertDialog connectionDialog;
    private EditText[] connectionFields;
    private AlertDialog appearanceDialog;
    private AlertDialog addDialog;
    private ImageButton albumMode, locationMode;
    private ImageButton searchButton;
    private TopSearch topSearch;
    private boolean searching;
    private HeaderActionMotion headerMotion;
    private LibraryFrame frame;
    private HomeNavigation navigation;
    private HistoryPane history;
    private int tab=HomeNavigation.SYSTEM;
    private int returnTab=HomeNavigation.SYSTEM;
    private SettingsPanel settings;
    private View activePage;
    private PageBack pageBack;

    @android.annotation.TargetApi(33)
    private static final class PageBack {
        private final android.window.OnBackInvokedDispatcher dispatcher;
        private final android.window.OnBackInvokedCallback callback;
        private int priority=-1;
        PageBack(MainActivity activity){
            dispatcher=activity.getOnBackInvokedDispatcher();
            callback=activity::onBackPressed;
        }
        void update(boolean searching,boolean settings){
            int next=searching?android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY:
                    settings?android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT:-1;
            if(priority==next)return;
            if(priority>=0)dispatcher.unregisterOnBackInvokedCallback(callback);
            priority=next;
            if(searching)dispatcher.registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY,callback);
            else if(settings)dispatcher.registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,callback);
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Appearance.systemBars(this, false);
        App app = App.get(this);
        sources = app.sources();
        frame=new LibraryFrame(this,"图枝",this::swipeTab);

        albumMode = iconButton(R.drawable.ic_home_grid, "缩略图画册", () -> shelf.mode("albums"));
        locationMode = iconButton(R.drawable.ic_home_list, "位置索引", () -> shelf.mode("directories"));
        frame.header.addView(albumMode,iconLayout());
        frame.header.addView(locationMode,iconLayout());
        ImageButton albumSort=iconButton(R.drawable.ic_home_sort,"首页排序",()->shelf.showSort());
        styleIcon(albumSort,false,R.color.pb_text);
        frame.header.addView(albumSort,iconLayout());
        ImageButton displayMode=iconButton(R.drawable.ic_home_display,"首页显示",this::showShelfOptions);
        styleIcon(displayMode,false,R.color.pb_text);
        frame.header.addView(displayMode,iconLayout());
        ImageButton addConnection=iconButton(R.drawable.ic_home_add,"添加连接",this::showAddConnections);
        styleIcon(addConnection,false,R.color.pb_accent);
        frame.header.addView(addConnection,iconLayout());

        shelf=new LibraryShelf(this,io,state);frame.content.addView(shelf,-1,-1);
        history=new HistoryPane(this,io);frame.content.addView(history,-1,-1);
        View[] historyActions=history.headerActions();
        for(View action:historyActions)frame.header.addView(action,iconLayout());
        headerMotion=new HeaderActionMotion(frame.header,new View[]{albumMode,locationMode,albumSort,displayMode},
                addConnection,historyActions);
        searchButton=iconButton(R.drawable.ic_search,"搜索",()->openSearch("",true));
        styleIcon(searchButton,false,R.color.pb_text);
        frame.header.addView(searchButton,iconLayout());
        topSearch=new TopSearch(this,this::filterPage,this::closeSearch);
        frame.header.addView(topSearch,new LinearLayout.LayoutParams(0,dp(48),1));
        topSearch.setVisibility(View.GONE);
        settings=new SettingsPanel(this,state==null?null:state.getBundle("home.settings"),shelf::presentationChanged);
        frame.content.addView(settings,-1,-1);
        navigation=new HomeNavigation(this);frame.addDock(navigation);
        if(Build.VERSION.SDK_INT>=33)pageBack=new PageBack(this);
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
        if(state!=null && state.getBoolean("appearance.open"))showShelfOptions();
        if (state != null && state.containsKey("smb.form")) smbDialog(state.getStringArray("smb.form"));
        if (state != null && state.getBoolean("connections.open")) showAddConnections();
        askingForPhotos=state!=null && state.getBoolean("library.request");
        if(savedLibraryPromptNeeded())frame.post(()->requestLibraryAccess(false));
    }
    private void panelInsets(){
        int top=frame.topInset();
        int bottom=Math.max(dp(76),navigation.getHeight()+dp(13));
        shelf.insets(top,bottom);history.insets(top,bottom);settings.insets(top,bottom);
    }
    private void swipeTab(int step){
        int next=HomeNavigation.adjacent(tab,step);
        if(next!=tab)selectTab(next);
    }
    void selectTab(int value){
        if(activePage!=null && tab==value){navigation.reveal();return;}
        if(searching)closeSearch();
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
        headerMotion.select(value,direction,animate);
        frame.title(value==HomeNavigation.SETTINGS?"设置":value==HomeNavigation.HISTORY?"看图历史":"图枝",
                value==HomeNavigation.SYSTEM?5:value==HomeNavigation.CUSTOM?6:value==HomeNavigation.HISTORY?4:1);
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
        searching=true;
        headerMotion.searching(true);
        frame.searching(true);
        searchButton.setVisibility(View.GONE);
        navigation.reveal();
        updateBack();
        String hint=switch(tab){
            case HomeNavigation.SYSTEM -> "搜索系统相册";
            case HomeNavigation.CUSTOM -> "搜索自定义相册";
            case HomeNavigation.HISTORY -> "搜索看图历史";
            default -> "搜索设置";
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
        if(pageBack!=null)pageBack.update(searching,tab==HomeNavigation.SETTINGS);
    }
    private boolean savedLibraryPromptNeeded() {
        return !askingForPhotos && sources.libraryAccess()==Sources.LibraryAccess.NONE &&
                !getSharedPreferences("launcher",MODE_PRIVATE).getBoolean("libraryPrompted",false);
    }
    void requestLibraryAccess() {
        requestLibraryAccess(sources.showSystemVideos());
    }
    private void requestLibraryAccess(boolean videos) {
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
        super.onResume();shelf.resume();navigation.reveal();
        if(tab==HomeNavigation.HISTORY)history.reload();
    }
    @Override protected void onPause() { shelf.pause(); super.onPause(); }
    private void showShelfOptions(){
        appearanceDialog=HomeDisplayOptions.show(this,new Prefs(this),shelf::presentationChanged);
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        shelf.save(out);
        out.putInt("home.tab",tab);
        out.putInt("home.settingsReturn",returnTab);
        if(searching)out.putString("home.search",topSearch.query());
        Bundle settingsState=new Bundle();
        settings.save(settingsState);
        out.putBundle("home.settings",settingsState);
        out.putBoolean("library.request",askingForPhotos);
        out.putBoolean("appearance.open",appearanceDialog!=null && appearanceDialog.isShowing());
        out.putBoolean("connections.open", addDialog != null && addDialog.isShowing());
        if (connectionFields != null) {
            String[] values = new String[connectionFields.length];
            for (int i = 0; i < values.length; i++) values[i] = connectionFields[i].getText().toString();
            out.putStringArray("smb.form", values);
        }
    }
    @Override protected void onDestroy() {
        if(headerMotion!=null)headerMotion.cancel();
        if(pageBack!=null)pageBack.update(false,false);
        if(appearanceDialog!=null)appearanceDialog.dismiss();
        if (connectionDialog != null) connectionDialog.dismiss();
        if (addDialog != null) addDialog.dismiss();
        if(history!=null)history.dispose();
        if(settings!=null)settings.dispose();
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
            Toast.makeText(this, "此设备无法打开系统文件选择器", Toast.LENGTH_LONG).show();
        }
    }

    void showAddConnections() {
        LinearLayout choices = column();
        choices.setPadding(dp(16), dp(4), dp(16), dp(8));
        AlertDialog dialog = Appearance.dialog(this).setTitle("添加连接")
                .setView(choices).setNegativeButton("取消", null).create();
        addDialog = dialog;
        dialog.setOnDismissListener(d -> addDialog = null);
        addConnectionRow(choices, dialog, R.drawable.ic_home_folder,
                "选择本地文件夹", "浏览设备上的图片目录", this::chooseLocal);
        addConnectionRow(choices, dialog, R.drawable.ic_home_network,
                "连接 SMB 共享", "访问电脑或 NAS 上的共享目录", () -> smbDialog(null));
        dialog.show();
        Appearance.styleDialog(this,dialog);
    }

    private void addConnectionRow(LinearLayout choices, AlertDialog dialog, int icon,
                                  String name, String hint, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPaddingRelative(dp(10), dp(8), dp(10), dp(8));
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
        copy.setMarginStart(dp(12));
        row.addView(labels, copy);
        choices.addView(row, margins(5, 3));
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request,result,data);
        settings.activityResult(request,result,data);
        if(request==DELETE_ALBUM && result==RESULT_OK){
            sources.invalidateSystemAlbums();shelf.permissionsChanged();
        }
        if (request == PICK_TREE && result == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            int granted=data.getFlags();
            save(() -> sources.addLocal(uri,granted));
        }
    }

    void confirmSystemAlbumDelete(android.content.IntentSender request){
        try{startIntentSenderForResult(request,DELETE_ALBUM,null,0,0,0);}
        catch(android.content.IntentSender.SendIntentException failure){
            Toast.makeText(this,"无法打开系统删除确认",Toast.LENGTH_LONG).show();
        }
    }

    private void smbDialog(String[] previous) {
        LinearLayout fields = column();
        fields.setPadding(dp(24), dp(4), dp(24), dp(8));
        EditText host = field(fields, "服务器地址", "主机名或 IP", 1);
        EditText share = field(fields, "共享名称", "例如 Photos", 1);
        EditText path = field(fields, "起始目录（可选）", "共享内的相对路径", 1);
        EditText user = field(fields, "用户名", "匿名访问可留空", 1);
        EditText password = field(fields, "密码", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setSaveEnabled(false);
        EditText domain = field(fields, "域（可选）", "", 1);
        EditText port = field(fields, "端口", "445", InputType.TYPE_CLASS_NUMBER);
        // Only non-secret values participate in Activity state restoration.
        connectionFields = new EditText[]{host, share, path, user, domain, port};
        if (previous != null && previous.length == connectionFields.length) {
            for (int i = 0; i < previous.length; i++) connectionFields[i].setText(previous[i]);
        }
        ScrollView scroll = new ScrollView(this); scroll.addView(fields);
        AlertDialog dialog = Appearance.dialog(this).setTitle("连接 SMB 共享").setView(scroll)
                .setNegativeButton("取消", null).setPositiveButton("打开目录", null).create();
        connectionDialog = dialog;
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.setOnDismissListener(d -> { connectionDialog = null; connectionFields = null; });
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String hostname = value(host), shareName = value(share);
                if (hostname.isEmpty()) { host.setError("请输入服务器地址"); return; }
                if (shareName.isEmpty()) { share.setError("请输入共享名称"); return; }
                int number;
                try { number = value(port).isEmpty() ? 445 : Integer.parseInt(value(port)); }
                catch (NumberFormatException e) { number = 0; }
                if (number < 1 || number > 65535) { port.setError("端口范围为 1–65535"); return; }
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
                runOnUiThread(() -> Toast.makeText(this, "无法保存位置，请检查输入或重新授权", Toast.LENGTH_LONG).show());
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
    private LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout.LayoutParams margins(int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(top), 0, dp(bottom)); return p;
    }
    private TextView text(String s, int size, int color) {
        TextView view = new TextView(this); view.setText(s); view.setTextSize(size); view.setTextColor(ink(color)); return view;
    }
    ImageButton iconButton(int icon, String name, Runnable click) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(icon);
        button.setScaleType(ImageView.ScaleType.CENTER);
        button.setPadding(0, 0, 0, 0);
        button.setContentDescription(name);
        button.setTooltipText(name);
        button.setFocusable(true);
        button.setOnClickListener(v->{if(v.isEnabled() && v.isClickable())click.run();});
        return button;
    }
    private LinearLayout.LayoutParams iconLayout() {
        return new LinearLayout.LayoutParams(dp(48), dp(48));
    }
    void showHomeMode(boolean grid) {
        selectMode(albumMode, grid);
        selectMode(locationMode, !grid);
    }
    private void selectMode(ImageButton button, boolean selected) {
        button.setSelected(selected);
        styleIcon(button,selected,selected?R.color.pb_accent:R.color.pb_text);
    }
    void styleIcon(ImageButton button,boolean selected,int ink) {
        button.setImageTintList(ColorStateList.valueOf(ink(ink)));
        GradientDrawable mask=new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(10));
        GradientDrawable fill=selected?GlassPane.surface(this,10,GlassPane.Layer.SELECTED):null;
        RippleDrawable ripple=new RippleDrawable(ColorStateList.valueOf(ink(R.color.pb_ripple)),fill,mask);
        button.setBackground(new InsetDrawable(ripple,dp(7)));
    }
}
