package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.render.RenderSettings;
import dev.picbranch.ui.ReaderOptions;
import dev.picbranch.ui.ReaderSettings;
import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class SettingsActivity extends BranchActivity {
    private static final int MATCH=ViewGroup.LayoutParams.MATCH_PARENT, WRAP=ViewGroup.LayoutParams.WRAP_CONTENT;
    private Prefs prefs;
    private ScrollView scroll;
    private LinearLayout body;
    private String openChoice;
    private View reopen;
    private AlertDialog activeDialog;
    private HomeBackground background;
    private TextView backgroundValue;
    private ImageView backgroundPreview;
    private final Runnable backgroundChanged = this::refreshBackground;
    private final java.util.concurrent.ExecutorService fontIo=java.util.concurrent.Executors.newSingleThreadExecutor();
    private TextView fontValue;
    private Switch tapShortcut;
    private boolean syncingShortcut;
    private static final int FONT_FILE=131;
    private static final int BACKGROUND_PHOTO=132;
    private static final String BACKGROUND_TITLE="自定义背景";
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener fontChanged=(p,k)->{
        if(fontValue!=null){fontLabel();UiFonts.refresh(getWindow());}
    };
    @Override protected void onStart(){
        super.onStart();getSharedPreferences("interface-font",MODE_PRIVATE).registerOnSharedPreferenceChangeListener(fontChanged);
        if(fontValue!=null)fontLabel();
        background.listen(backgroundChanged);
        refreshBackground();
    }
    @Override protected void onStop(){
        background.unlisten(backgroundChanged);
        getSharedPreferences("interface-font",MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(fontChanged);super.onStop();
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs=new Prefs(this);
        background=App.get(this).homeBackground();
        Appearance.systemBars(this,false);
        FrameLayout root=new FrameLayout(this);
        root.setBackgroundColor(ink(R.color.pb_background));
        root.setOnApplyWindowInsetsListener((v,insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets;
        });
        FrameLayout page=new FrameLayout(this) {
            @Override protected void onMeasure(int width,int height) {
                int size=Math.min(MeasureSpec.getSize(width),dp(getContext(),720));
                super.onMeasure(MeasureSpec.makeMeasureSpec(size,MeasureSpec.EXACTLY),height);
            }
        };
        root.addView(page,new FrameLayout.LayoutParams(MATCH,MATCH,Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        GlassPane.Scene scene=new GlassPane.Scene(this);
        page.addView(scene,MATCH,MATCH);
        View wash=new View(this);wash.setBackground(Appearance.wash(this));
        scene.addView(wash,MATCH,dp(this,290));
        GlassPane header=new GlassPane(this,0);
        header.backdrop(scene);
        header.setGravity(Gravity.CENTER_VERTICAL);
        Button back=new Button(this,null,android.R.attr.borderlessButtonStyle);
        back.setText("‹"); back.setTextSize(30); back.setTextColor(ink(R.color.pb_accent));
        back.setContentDescription("返回"); back.setPadding(0,0,0,0);
        back.setOnClickListener(v -> finish());
        header.addView(back,dp(this,52),dp(this,56));
        TextView heading=label(this,"设置",25,R.color.pb_text);
        heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        header.addView(heading);
        scroll=new ScrollView(this);
        scroll.setPadding(0,dp(this,56),0,0);
        scroll.setClipToPadding(false);
        scene.addView(scroll,MATCH,MATCH);
        page.addView(header,new FrameLayout.LayoutParams(MATCH,WRAP,Gravity.TOP));
        header.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(scroll.getPaddingTop()!=b-t)scroll.setPadding(0,b-t,0,0);
        });
        body=column(this);
        body.setPadding(dp(this,18),0,dp(this,18),dp(this,24));
        scroll.addView(body);
        String restore=state==null ? null : state.getString("choice");
        section("主题与背景");
        LinearLayout themeCard=column(this);
        themeCard.setBackground(GlassPane.surface(this,22,.92f));
        themeCard.setPadding(dp(this,4),dp(this,4),dp(this,4),dp(this,4));
        body.addView(themeCard,MATCH,WRAP);
        choice(themeCard,"主题",Appearance.MODES,Appearance.MODE_NAMES,()->Appearance.mode(this),value->{
            if(!Appearance.mode(this).equals(value)){Appearance.mode(this,value);recreate();}
        },restore);
        LinearLayout accentRow=row(themeCard,label(this,"主题色",16,R.color.pb_text));
        int accentIndex=Arrays.asList(Appearance.ACCENTS).indexOf(Appearance.accent(this));
        View sample=new View(this);
        GradientDrawable circle=new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(ink(R.color.pb_accent));
        sample.setBackground(circle);
        LinearLayout.LayoutParams swatch=new LinearLayout.LayoutParams(dp(this,14),dp(this,14));
        swatch.setMarginEnd(dp(this,8));accentRow.addView(sample,swatch);
        accentRow.addView(label(this,Appearance.ACCENT_NAMES[accentIndex],14,R.color.pb_secondary));
        accentRow.setOnClickListener(v->showThemeColors());
        if("主题色".equals(restore))reopen=accentRow;
        LinearLayout backgroundRow=row(themeCard,label(this,BACKGROUND_TITLE,16,R.color.pb_text));
        backgroundValue=label(this,"",14,R.color.pb_secondary);
        backgroundRow.addView(backgroundValue);
        backgroundRow.setOnClickListener(v->showBackground());
        if(BACKGROUND_TITLE.equals(restore))reopen=backgroundRow;
        section("浏览");
        choice("首页视图",Prefs.HOME,new String[]{"缩略图画册","位置索引"},prefs::home,prefs::setHome,restore);
        panel("首页显示",()->HomeDisplayOptions.show(this,prefs,()->{}),restore);
        choice("资源管理器视图",Prefs.GRID,new String[]{"缩略图网格","文件列表"},prefs::grid,prefs::setGrid,restore);
        section("看图");
        panel("阅读与导航",()->ReaderSettings.show(this,new ReaderOptions(this),this::syncShortcut),restore);
        choice("默认缩放",Prefs.FIT,new String[]{"适应图","填满并裁切","拉伸全屏","宽度占满","高度占满"},
                prefs::fit,prefs::setFit,restore);
        choice("屏幕方向",Prefs.ORIENTATION,new String[]{"跟随系统","固定竖屏","固定横屏"},
                prefs::orientation,prefs::setOrientation,restore);
        ReaderOptions navigation=new ReaderOptions(this);
        tapShortcut=toggle("点按两侧翻页","sides".equals(navigation.single()),v->{
            if(syncingShortcut)return;
            prefs.setTapTurn(v);navigation.put("single",v?"sides":"tools");
        });
        toggle("记住图片旋转",prefs.rememberRotation(),prefs::setRememberRotation);
        TextView adjust=label(this,"图像调整",16,R.color.pb_text);
        LinearLayout line=row(adjust);
        TextView value=label(this,"",14,R.color.pb_secondary);
        line.addView(value);
        RenderOptions renderOptions=new RenderOptions(this);
        Runnable update=() -> value.setText(renderOptions.hasAdjustments() ? "已调整" : "原色");
        update.run();
        line.setOnClickListener(v -> {
            openChoice="图像调整";
            activeDialog=showAdjustments(this,prefs,update,() -> { activeDialog=null; openChoice=null; });
        });
        if ("图像调整".equals(restore)) reopen=line;
        panel("画质与背景",()->RenderSettings.show(this,renderOptions,update),restore);
        section("界面与性能");
        fontValue=label(this,"",14,R.color.pb_secondary);
        LinearLayout fonts=row(label(this,"软件字体",16,R.color.pb_text));
        fonts.addView(fontValue);fonts.setOnClickListener(v->chooseFont());fontLabel();
        choice("扫描并发数",new String[]{"1","2","3","4"},new String[]{"1 个工作线程","2 个工作线程","3 个工作线程","4 个工作线程"},
                ()->Integer.toString(prefs.scanThreads()),v->prefs.setScanThreads(Integer.parseInt(v)),restore);
        setContentView(root);
        if (state!=null) {
            int y=state.getInt("scroll");
            scroll.post(() -> {
                scroll.scrollTo(0,y);
                if (reopen!=null) reopen.performClick();
            });
        }
    }
    private void syncShortcut(){
        if(tapShortcut==null)return;
        syncingShortcut=true;
        try{tapShortcut.setChecked("sides".equals(new ReaderOptions(this).single()));}
        finally{syncingShortcut=false;}
    }
    private void showBackground() {
        backgroundPreview = new ImageView(this);
        backgroundPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        backgroundPreview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        GradientDrawable previewSurface = Appearance.wash(this);
        previewSurface.setCornerRadius(dp(this, 14));
        backgroundPreview.setBackground(previewSurface);
        backgroundPreview.setClipToOutline(true);
        LinearLayout preview = column(this);
        preview.setPadding(dp(this, 20), dp(this, 12), dp(this, 20), dp(this, 4));
        preview.addView(backgroundPreview, MATCH, dp(this, 122));
        ScrollView content = new ScrollView(this);
        content.addView(preview);
        AlertDialog dialog = Appearance.dialog(this).setTitle("首页背景").setView(content)
                .setPositiveButton("选择图片", null).setNeutralButton("恢复默认", null)
                .setNegativeButton("完成", null).create();
        openChoice = BACKGROUND_TITLE;
        activeDialog = dialog;
        dialog.setOnDismissListener(d -> {
            if (activeDialog != dialog) return;
            backgroundPreview = null;
            activeDialog = null;
            openChoice = null;
        });
        dialog.show();
        Appearance.styleDialog(this,dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> chooseBackground());
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> background.reset());
        refreshBackground();
    }

    private void showThemeColors(){
        LinearLayout content=column(this);
        content.setPadding(dp(this,18),dp(this,12),dp(this,18),dp(this,6));
        ScrollView viewport=new ScrollView(this);viewport.addView(content);
        AlertDialog dialog=Appearance.dialog(this).setTitle("主题色").setView(viewport)
                .setNegativeButton("取消",null).create();
        openChoice="主题色";activeDialog=dialog;
        dialog.setOnDismissListener(d->{openChoice=null;activeDialog=null;});
        for(int start=0;start<Appearance.ACCENTS.length;start+=3){
            LinearLayout band=new LinearLayout(this);
            content.addView(band,MATCH,WRAP);
            for(int i=start;i<start+3;i++){
                String key=Appearance.ACCENTS[i];
                Button color=new Button(this,null,android.R.attr.borderlessButtonStyle);
                color.setAllCaps(false);color.setText(Appearance.ACCENT_NAMES[i]);color.setTextSize(13);
                color.setTextColor(ink(R.color.pb_text));
                color.setPadding(dp(this,4),dp(this,10),dp(this,4),dp(this,8));
                color.setMinimumHeight(dp(this,64));
                boolean selected=Appearance.accent(this).equals(key);
                color.setSelected(selected);
                GradientDrawable surface=GlassPane.surface(this,13,.25f);
                if(selected)surface.setStroke(dp(this,2),ink(R.color.pb_accent));
                color.setBackground(surface);
                GradientDrawable dot=new GradientDrawable();dot.setShape(GradientDrawable.OVAL);
                dot.setColor(Appearance.swatch(this,key));
                int size=dp(this,22);dot.setBounds(0,0,size,size);
                color.setCompoundDrawables(null,dot,null,null);
                color.setCompoundDrawablePadding(dp(this,5));
                LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,WRAP,1);
                cell.setMargins(dp(this,3),0,dp(this,3),dp(this,6));band.addView(color,cell);
                color.setOnClickListener(v->{
                    dialog.dismiss();
                    if(!selected){Appearance.accent(this,key);recreate();}
                });
            }
        }
        dialog.show();
        Appearance.styleDialog(this,dialog);
    }

    private void refreshBackground() {
        boolean custom = background.hasImage();
        boolean busy = background.busy();
        backgroundValue.setText(busy ? "处理中…" : custom ? "已设置" : "默认");
        if (backgroundPreview == null) return;
        background.show(backgroundPreview);
        Button pick = activeDialog.getButton(AlertDialog.BUTTON_POSITIVE);
        pick.setText(custom ? "更换图片" : "选择图片");
        pick.setEnabled(!busy);
        Button reset = activeDialog.getButton(AlertDialog.BUTTON_NEUTRAL);
        reset.setVisibility(custom ? View.VISIBLE : View.GONE);
        reset.setEnabled(!busy);
    }

    private void chooseBackground() {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                startActivityForResult(new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*"), BACKGROUND_PHOTO);
                return;
            } catch (ActivityNotFoundException unavailable) {
                // Some systems do not provide the photo picker. Use the document picker below.
            }
        }
        try {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(pick, BACKGROUND_PHOTO);
        } catch (ActivityNotFoundException unavailable) {
            Toast.makeText(this, "此设备无法打开系统图片选择器", Toast.LENGTH_LONG).show();
        }
    }

    private void panel(String title,java.util.function.Supplier<AlertDialog> make,String restore) {
        LinearLayout line=row(label(this,title,16,R.color.pb_text));line.addView(label(this,"›",20,R.color.pb_secondary));
        line.setOnClickListener(v->{openChoice=title;activeDialog=make.get();});
        if(title.equals(restore))reopen=line;
    }
    private void fontLabel() {
        String code=UiFonts.choice(this);
        fontValue.setText(code.equals("custom")?"导入字体":code.equals("serif")?"衬线":code.equals("monospace")?"等宽":"跟随系统");
    }
    private void chooseFont(){
        String[] names=UiFonts.hasCustom(this)?new String[]{"跟随系统","衬线","等宽","使用已导入字体","导入 TTF / OTF / TTC…"}:
                new String[]{"跟随系统","衬线","等宽","导入 TTF / OTF / TTC…"};
        String[] values={"system","serif","monospace","custom"};
        activeDialog=Appearance.dialog(this).setTitle("软件字体").setItems(names,(d,i)->{
            if(i==names.length-1){
                Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
                startActivityForResult(pick,FONT_FILE);
            }else{
                UiFonts.select(this,values[i]);fontLabel();UiFonts.refresh(getWindow());
            }
        }).show();Appearance.styleDialog(this,activeDialog);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK || data==null || data.getData()==null)return;
        Uri uri=data.getData();
        if(request==BACKGROUND_PHOTO){
            background.select(uri);
            return;
        }
        if(request!=FONT_FILE)return;
        fontIo.execute(()->{
            try {
                UiFonts.importFont(getApplicationContext(),uri);
                runOnUiThread(()->{if(!isDestroyed()){fontLabel();UiFonts.refresh(getWindow());}});
            }catch(java.io.IOException | RuntimeException failure){
                runOnUiThread(()->Toast.makeText(this,"无法导入字体，请选择不超过 32 MiB 的有效字体",Toast.LENGTH_LONG).show());
            }
        });
    }

    private void section(String name) {
        TextView v=label(this,name,14,R.color.pb_secondary);
        v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        v.setPadding(dp(this,10),dp(this,20),0,dp(this,6));
        body.addView(v,MATCH,WRAP);
    }
    private void choice(String name,String[] codes,String[] names,Supplier<String> get,
                        Consumer<String> set,String restore) {
        choice(body,name,codes,names,get,set,restore);
    }
    private void choice(LinearLayout group,String name,String[] codes,String[] names,Supplier<String> get,
                        Consumer<String> set,String restore) {
        LinearLayout line=row(group,label(this,name,16,R.color.pb_text));
        TextView current=label(this,"",14,R.color.pb_secondary);
        line.addView(current);
        current.setText(names[Arrays.asList(codes).indexOf(get.get())]);
        line.setOnClickListener(v -> {
            openChoice=name;
            AlertDialog dialog=Appearance.dialog(this).setTitle(name)
                    .setSingleChoiceItems(names,Arrays.asList(codes).indexOf(get.get()),(d,i) -> {
                        d.dismiss();
                        set.accept(codes[i]);
                        current.setText(names[i]);
                    }).setNegativeButton("取消",null).create();
            activeDialog=dialog;
            dialog.setOnDismissListener(d -> { openChoice=null; activeDialog=null; });
            dialog.show();
            Appearance.styleDialog(this,dialog);
        });
        if (name.equals(restore)) reopen=line;
    }
    private LinearLayout row(TextView title) {
        return row(body,title);
    }
    private LinearLayout row(LinearLayout group,TextView title) {
        LinearLayout line=new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(dp(this,12),dp(this,4),dp(this,12),dp(this,4));
        line.setMinimumHeight(dp(this,52));
        if(group==body)rowBackground(this,line);
        else rowFeedback(this,line);
        line.setFocusable(true);
        line.addView(title,new LinearLayout.LayoutParams(0,WRAP,1f));
        group.addView(line);
        return line;
    }
    private Switch toggle(String title,boolean initial,Consumer<Boolean> change) {
        Switch control=switchView(this,title,initial);
        rowBackground(this,control);
        control.setPadding(dp(this,12),0,dp(this,12),0);
        body.addView(control);
        control.setOnCheckedChangeListener((v,checked) -> change.accept(checked));
        return control;
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("choice",activeDialog!=null && activeDialog.isShowing()?openChoice:null);
        out.putInt("scroll",scroll.getScrollY());
    }

    @Override protected void onDestroy() {
        fontIo.shutdown();
        if (activeDialog!=null) activeDialog.dismiss();
        super.onDestroy();
    }

    /** Both the viewer and Settings edit the same global colors. Changes take effect immediately. */
    public static AlertDialog showAdjustments(Activity activity,Prefs prefs,Runnable changed,Runnable onDismiss) {
        return RenderSettings.showAdjustments(activity,new RenderOptions(activity),changed,onDismiss);
    }
    private static Switch switchView(Context c,String name,boolean checked) {
        Switch control=new Switch(c);
        control.setText(name); control.setTextSize(16); control.setTextColor(Appearance.color(c,R.color.pb_text));
        control.setMinHeight(dp(c,48)); control.setChecked(checked);
        return control;
    }
    private static LinearLayout column(Context c) {
        LinearLayout l=new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private static void rowBackground(Context c,View v) {
        v.setBackground(GlassPane.surface(c,12,.87f));
        rowFeedback(c,v);
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(MATCH,WRAP);
        layout.bottomMargin=dp(c,4);
        v.setLayoutParams(layout);
    }
    private static void rowFeedback(Context c,View v) {
        TypedValue value=new TypedValue();
        if (c.getTheme().resolveAttribute(android.R.attr.selectableItemBackground,value,true))
            v.setForeground(c.getDrawable(value.resourceId));
    }
    private static TextView label(Context c,String s,int sp,int color) {
        TextView view=new TextView(c); view.setText(s); view.setTextSize(sp); view.setTextColor(Appearance.color(c,color)); return view;
    }
    private static int dp(Context c,int value) {
        return Math.round(value*c.getResources().getDisplayMetrics().density);
    }
}
