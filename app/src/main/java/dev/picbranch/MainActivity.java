package dev.picbranch;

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
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.RecyclerView;
import androidx.core.graphics.ColorUtils;
import dev.picbranch.source.Sources;
import dev.picbranch.ui.GalleryActivity;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends BranchActivity {
    private static final int PICK_TREE = 71;
    private static final int LIBRARY_ACCESS = 72;
    private boolean askingForPhotos;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private LibraryShelf shelf;
    private Sources sources;
    private AlertDialog connectionDialog;
    private EditText[] connectionFields;
    private AlertDialog appearanceDialog;
    private AlertDialog addDialog;
    private ImageButton albumMode, locationMode;
    private ImageButton displayMode;
    private GlassPane header;
    private HomeNavigation navigation;
    private HistoryPane history;
    private int tab=HomeNavigation.SYSTEM;
    private HomeBackground background;
    private ImageView backgroundView;
    private final Runnable backgroundChanged = () -> background.show(backgroundView);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Appearance.systemBars(this, false);
        App app = App.get(this);
        sources = app.sources();
        background = app.homeBackground();
        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(ink(R.color.pb_background));
        screen.setOnApplyWindowInsetsListener((v, in) -> {
            v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(),
                    in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom()); return in;
        });
        FrameLayout viewport = new FrameLayout(this);
        screen.addView(viewport, new FrameLayout.LayoutParams(-1, -1));
        GlassPane.Scene scene=new GlassPane.Scene(this);
        viewport.addView(scene,-1,-1);
        View wash = new View(this);
        wash.setBackground(Appearance.wash(this));
        scene.addView(wash, new FrameLayout.LayoutParams(-1, dp(300)));
        backgroundView = new ImageView(this);
        backgroundView.setId(R.id.pb_home_background);
        backgroundView.setImportantForAccessibility(ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO);
        backgroundView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        backgroundView.setAlpha(.30f);
        scene.addView(backgroundView, new FrameLayout.LayoutParams(-1, -1));

        FrameLayout content=cappedFrame();
        content.setPadding(dp(12),0,dp(12),0);
        scene.addView(content,new FrameLayout.LayoutParams(-1,-1,Gravity.TOP|Gravity.CENTER_HORIZONTAL));
        FrameLayout chrome=cappedFrame();
        chrome.setPadding(dp(8),0,dp(8),0);
        viewport.addView(chrome,new FrameLayout.LayoutParams(-1,-1,Gravity.TOP|Gravity.CENTER_HORIZONTAL));

        header = new GlassPane(this,16);
        header.backdrop(scene);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setMinimumHeight(dp(48));
        header.setPadding(dp(9),0,dp(6),0);
        header.setElevation(dp(5));
        boolean showMark = getResources().getConfiguration().screenWidthDp >= 350;
        if (showMark) {
            ImageView mark = new ImageView(this);
            mark.setImageResource(R.drawable.ic_branch);
            header.addView(mark, new LinearLayout.LayoutParams(dp(25), dp(25)));
        }
        TextView title = text("图枝", 20, R.color.pb_text);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams brand = new LinearLayout.LayoutParams(0, -2, 1);
        if (showMark) brand.setMarginStart(dp(6));
        header.addView(title, brand);
        albumMode = iconButton(R.drawable.ic_home_grid, "缩略图画册", () -> shelf.mode("albums"));
        locationMode = iconButton(R.drawable.ic_home_list, "位置索引", () -> shelf.mode("directories"));
        header.addView(albumMode, iconLayout());
        header.addView(locationMode, iconLayout());
        displayMode=iconButton(R.drawable.ic_home_display,"首页显示",this::showShelfOptions);
        styleIcon(displayMode,android.R.color.transparent,R.color.pb_text);
        header.addView(displayMode,iconLayout());
        FrameLayout.LayoutParams top=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);
        top.topMargin=dp(4);chrome.addView(header,top);

        shelf=new LibraryShelf(this,io,state);content.addView(shelf,-1,-1);
        history=new HistoryPane(this,io);content.addView(history,-1,-1);
        navigation=new HomeNavigation(this);navigation.backdrop(scene);
        FrameLayout.LayoutParams bottom=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        bottom.setMargins(dp(4),0,dp(4),dp(8));chrome.addView(navigation,bottom);
        RecyclerView.OnScrollListener scroll=new RecyclerView.OnScrollListener(){
            @Override public void onScrolled(RecyclerView view,int dx,int dy){navigation.scroll(view,dy);}
        };
        shelf.listen(scroll);history.listen(scroll);
        header.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->panelInsets());
        navigation.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->panelInsets());
        int restored=state==null?HomeNavigation.SYSTEM:state.getInt("home.tab",HomeNavigation.SYSTEM);
        selectTab(restored);
        setContentView(screen);
        if(state!=null && state.getBoolean("appearance.open"))showShelfOptions();
        if (state != null && state.containsKey("smb.form")) smbDialog(state.getStringArray("smb.form"));
        if (state != null && state.getBoolean("connections.open")) showAddConnections();
        askingForPhotos=state!=null && state.getBoolean("library.request");
        if(savedLibraryPromptNeeded()) screen.post(this::requestLibraryAccess);
    }
    private FrameLayout cappedFrame(){
        return new FrameLayout(this){
            @Override protected void onMeasure(int width,int height){
                int available=Math.min(MeasureSpec.getSize(width),dp(720));
                super.onMeasure(MeasureSpec.makeMeasureSpec(available,MeasureSpec.EXACTLY),height);
            }
        };
    }
    private void panelInsets(){
        int top=Math.max(dp(54),header.getHeight()+dp(7));
        int bottom=Math.max(dp(76),navigation.getHeight()+dp(13));
        shelf.insets(top,bottom);history.insets(top,bottom);
    }
    void selectTab(int value){
        tab=value;
        boolean recent=value==HomeNavigation.HISTORY;
        if(!recent)shelf.select(value==HomeNavigation.SYSTEM);
        shelf.setVisibility(recent?View.GONE:View.VISIBLE);
        history.setVisibility(recent?View.VISIBLE:View.GONE);
        for(View action:new View[]{albumMode,locationMode,displayMode})action.setVisibility(recent?View.GONE:View.VISIBLE);
        navigation.select(value);navigation.reveal();
        if(recent && history.isAttachedToWindow())history.reload();
    }
    void openSettings(){startActivity(new Intent(this,SettingsActivity.class));}
    private boolean savedLibraryPromptNeeded() {
        return !askingForPhotos && sources.libraryAccess()==Sources.LibraryAccess.NONE &&
                !getSharedPreferences("launcher",MODE_PRIVATE).getBoolean("libraryPrompted",false);
    }
    void requestLibraryAccess() {
        if(isFinishing() || isDestroyed() || askingForPhotos) return;
        if(sources.libraryAccess()==Sources.LibraryAccess.NONE &&
                getSharedPreferences("launcher",MODE_PRIVATE).getInt("denials",0)>=2 &&
                !shouldShowRequestPermissionRationale(Sources.libraryPermissions()[0])){
            startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package",getPackageName(),null)));return;
        }
        askingForPhotos=true;
        getSharedPreferences("launcher",MODE_PRIVATE).edit().putBoolean("libraryPrompted",true).apply();
        requestPermissions(Sources.libraryPermissions(), LIBRARY_ACCESS);
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(request,permissions,results);
        if(request!=LIBRARY_ACCESS)return;
        askingForPhotos=false;
        android.content.SharedPreferences store=getSharedPreferences("launcher",MODE_PRIVATE);
        store.edit().putInt("denials", sources.libraryAccess()==Sources.LibraryAccess.NONE?
                store.getInt("denials",0)+1:0).apply();
        shelf.permissionsChanged();
    }

    @Override protected void onStart() {
        super.onStart();
        background.listen(backgroundChanged);
        backgroundChanged.run();
    }
    @Override protected void onStop() {
        background.unlisten(backgroundChanged);
        super.onStop();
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
        if(appearanceDialog!=null)appearanceDialog.dismiss();
        if (connectionDialog != null) connectionDialog.dismiss();
        if (addDialog != null) addDialog.dismiss();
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
                GlassPane.surface(this,14,.16f),null));
        row.setFocusable(true);
        row.setContentDescription(name + "，" + hint);
        row.setOnClickListener(v -> { dialog.dismiss(); action.run(); });
        ImageView glyph = new ImageView(this);
        glyph.setImageResource(icon);
        glyph.setScaleType(ImageView.ScaleType.CENTER);
        glyph.setImageTintList(ColorStateList.valueOf(ink(R.color.pb_accent)));
        GradientDrawable glyphSurface=surface(R.color.pb_soft,12,false);
        glyphSurface.setColor(ColorUtils.setAlphaComponent(ink(R.color.pb_soft),130));
        glyph.setBackground(glyphSurface);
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
        super.onActivityResult(request, result, data);
        if (request == PICK_TREE && result == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            int granted=data.getFlags();
            save(() -> sources.addLocal(uri,granted));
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
        if(imageId==null) {
            ReadingProgress.Mark mark=new ReadingProgress(this).get(key);
            if(mark!=null) imageId=mark.id;
        }
        if(imageId==null){openAlbum(key,label);return;}
        startActivity(new Intent(this,GalleryActivity.class).putExtra("key",key).putExtra("label",label)
                .putExtra("fromExplorer",true).putExtra("openId",imageId));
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
    private ImageButton iconButton(int icon, String name, Runnable click) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(icon);
        button.setScaleType(ImageView.ScaleType.CENTER);
        button.setPadding(0, 0, 0, 0);
        button.setContentDescription(name);
        button.setTooltipText(name);
        button.setFocusable(true);
        button.setOnClickListener(v -> click.run());
        return button;
    }
    private LinearLayout.LayoutParams iconLayout() {
        return new LinearLayout.LayoutParams(dp(48), dp(48));
    }
    private GradientDrawable surface(int color, int radius, boolean stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(ink(color));
        shape.setCornerRadius(dp(radius));
        if (stroke) shape.setStroke(dp(1), ink(R.color.pb_divider));
        return shape;
    }
    private RippleDrawable feedback(int color, int radius, boolean stroke) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(radius));
        return new RippleDrawable(ColorStateList.valueOf(ink(R.color.pb_ripple)),
                surface(color, radius, stroke), mask);
    }
    void showHomeMode(boolean grid) {
        selectMode(albumMode, grid);
        selectMode(locationMode, !grid);
    }
    private void selectMode(ImageButton button, boolean selected) {
        button.setSelected(selected);
        styleIcon(button, selected ? R.color.pb_soft : android.R.color.transparent,
                selected ? R.color.pb_accent : R.color.pb_secondary);
    }
    private void styleIcon(ImageButton button,int fill,int ink) {
        button.setImageTintList(ColorStateList.valueOf(ink(ink)));
        button.setBackground(new InsetDrawable(feedback(fill, 10, false),dp(7)));
    }
}
