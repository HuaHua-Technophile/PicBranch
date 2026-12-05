package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.render.RenderSettings;
import dev.picbranch.ui.ReaderOptions;
import dev.picbranch.ui.ReaderSettings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

final class SettingsPanel extends ScrollView {
    private static final int MATCH=ViewGroup.LayoutParams.MATCH_PARENT, WRAP=ViewGroup.LayoutParams.WRAP_CONTENT;
    private record Setting(View view,String title,String keywords) {}
    private static final class Section {
        final TextView heading;
        final List<Setting> rows=new ArrayList<>();
        View card;
        Section(TextView heading){this.heading=heading;}
    }
    private final BranchActivity host;
    private final Prefs prefs;
    private final ExplorerDisplay explorerDisplay;
    private final LinearLayout body;
    private final int restoredScroll;
    private boolean pendingRestore;
    private boolean restoringScroll;
    private final List<Section> sections=new ArrayList<>();
    private final List<Runnable> inlineUpdates=new ArrayList<>();
    private final SharedPreferences.OnSharedPreferenceChangeListener displayChanged=(prefs,key)->refreshInlineChoices();
    private final TextView noMatches;
    private SearchQuery query=new SearchQuery("");
    private Section currentSection;
    private int beforeSearch;
    private Integer queryScroll;
    private String openChoice;
    private View reopen;
    private AlertDialog activeDialog;
    private final HomeBackground background;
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
    private static final String FONT_TITLE="软件字体";
    private static final String RESET_APP="恢复应用默认值";
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener fontChanged=(p,k)->refreshFont();
    private void refreshFont(){
        if(fontValue!=null){fontLabel();UiFonts.refresh(host.getWindow());}
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        host.getSharedPreferences("interface-font",Context.MODE_PRIVATE).registerOnSharedPreferenceChangeListener(fontChanged);
        prefs.listen(displayChanged);
        explorerDisplay.listen(displayChanged);
        refreshInlineChoices();
        fontLabel();
        background.listen(backgroundChanged);
        refreshBackground();
    }
    @Override protected void onDetachedFromWindow(){
        background.unlisten(backgroundChanged);
        host.getSharedPreferences("interface-font",Context.MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(fontChanged);
        prefs.unlisten(displayChanged);
        explorerDisplay.unlisten(displayChanged);
        if(activeDialog!=null)activeDialog.dismiss();
        super.onDetachedFromWindow();
    }

    SettingsPanel(BranchActivity host,Bundle state,Runnable homeChanged) {
        super(host);
        this.host=host;
        prefs=new Prefs(host);
        explorerDisplay=new ExplorerDisplay(host);
        background=App.get(host).homeBackground();
        restoredScroll=state==null?0:state.getInt("scroll");
        pendingRestore=state!=null;
        setClipToPadding(false);
        body=column(host);
        body.setPadding(dp(host,6),0,dp(host,6),dp(host,24));
        addView(body);
        String restore=state==null ? null : state.getString("choice");
        section("主题与背景");
        LinearLayout themeCard=column(host);
        themeCard.setBackground(GlassPane.panel(themeCard,22));
        themeCard.setPadding(dp(host,4),dp(host,4),dp(host,4),dp(host,4));
        body.addView(themeCard,MATCH,WRAP);
        currentSection.card=themeCard;
        choice(themeCard,"主题",Appearance.MODES,Appearance.MODE_NAMES,()->Appearance.mode(host),value->{
            if(!Appearance.mode(host).equals(value)){Appearance.mode(host,value);host.recreate();}
        },restore,0);
        LinearLayout accentRow=row(themeCard,label(host,"主题色",16,R.color.pb_text));
        int accentIndex=Arrays.asList(Appearance.ACCENTS).indexOf(Appearance.accent(host));
        View sample=new View(host);
        GradientDrawable circle=new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(ink(R.color.pb_accent));
        sample.setBackground(circle);
        LinearLayout.LayoutParams swatch=new LinearLayout.LayoutParams(dp(host,14),dp(host,14));
        swatch.setMarginEnd(dp(host,8));accentRow.addView(sample,swatch);
        accentRow.addView(label(host,Appearance.ACCENT_NAMES[accentIndex],14,R.color.pb_secondary));
        accentRow.setOnClickListener(v->showThemeColors());
        searchable(accentRow,"主题色",Appearance.ACCENT_NAMES);
        if("主题色".equals(restore))reopen=accentRow;
        LinearLayout backgroundRow=row(themeCard,label(host,BACKGROUND_TITLE,16,R.color.pb_text));
        backgroundValue=label(host,"",14,R.color.pb_secondary);
        backgroundRow.addView(backgroundValue);
        backgroundRow.setOnClickListener(v->showBackground());
        searchable(backgroundRow,BACKGROUND_TITLE,"壁纸","更换图片");
        if(BACKGROUND_TITLE.equals(restore))reopen=backgroundRow;
        section("浏览");
        browsingChoice("首页视图",Prefs.HOME,new String[]{"缩略图画册","相册列表"},prefs::home,value->{
            if(!value.equals(prefs.home())){prefs.setHome(value);homeChanged.run();}
        },prefs::homeColumns,prefs::homeDensity,"位置索引");
        panel("首页显示",()->HomeDisplayOptions.show(host,prefs,homeChanged),restore,
                "画册封面","封面显示方式","封面比例",DisplayChoiceRow.GRID_COLUMNS,DisplayChoiceRow.GRID_RATIO,
                DisplayChoiceRow.GRID_SPACING,DisplayFieldOptions.TITLE_LINES_LABEL,"名称行数","留白填充","透明","透出背景",
                "显示密度","字号","阅读进度","显示位置","显示张数");
        browsingChoice("资源管理器视图",Prefs.GRID,new String[]{"缩略图网格","文件列表"},prefs::explorerGrid,
                prefs::setExplorerGrid,explorerDisplay::thumbnailColumns,explorerDisplay::density);
        panel(ExplorerDisplayOptions.TITLE,()->ExplorerDisplayOptions.show(host,null),restore,
                "文件管理","缩略图列数","缩略图比例",DisplayChoiceRow.GRID_COLUMNS,DisplayChoiceRow.GRID_RATIO,
                DisplayChoiceRow.GRID_SPACING,DisplayFieldOptions.TITLE_LINES_LABEL,"名称行数","文字叠在缩略图上",
                "1:1","3:4","2:3","详情列表密度","显示密度","紧凑","宽松","名称字号","详情字号",
                "文件详情","画册显示视频","遍历图片时包含视频");
        section("看图");
        panel("阅读与导航",()->ReaderSettings.show(host,new ReaderOptions(host),this::syncShortcut),restore,
                "胶片带","进度条","分页","阅读排版","横向连续","纵向连续","手势","幻灯片","随机");
        defaultZoom(restore);
        inlineChoice("屏幕方向",Prefs.ORIENTATION,new String[]{"跟随系统","固定竖屏","固定横屏"},
                prefs::orientation,prefs::setOrientation,null);
        ReaderOptions navigation=new ReaderOptions(host);
        tapShortcut=toggle("点按两侧翻页","sides".equals(navigation.single()),v->{
            if(syncingShortcut)return;
            prefs.setTapTurn(v);navigation.put("single",v?"sides":"tools");
        });
        toggle("记住图片旋转",prefs.rememberRotation(),prefs::setRememberRotation);
        TextView adjust=label(host,"图像调整",16,R.color.pb_text);
        LinearLayout line=row(adjust);
        TextView value=label(host,"",14,R.color.pb_secondary);
        line.addView(value);
        RenderOptions renderOptions=new RenderOptions(host);
        Runnable update=() -> value.setText(renderOptions.hasAdjustments() ? "已调整" : "原色");
        update.run();
        line.setOnClickListener(v -> {
            openChoice="图像调整";
            activeDialog=SettingsActivity.showAdjustments(host,prefs,update,() -> { activeDialog=null; openChoice=null; });
        });
        searchable(line,"图像调整","负片","伽玛","亮度","对比","饱和","灰度","色调","旋转");
        if ("图像调整".equals(restore)) reopen=line;
        panel("画质与背景",()->RenderSettings.show(host,renderOptions,update),restore,
                "EXIF","Ultra HDR","解码","采样","Lanczos","广色域","留白");
        section("界面与性能");
        fontValue=label(host,"",14,R.color.pb_secondary);
        LinearLayout fonts=row(label(host,FONT_TITLE,16,R.color.pb_text));
        fonts.addView(fontValue);fonts.setOnClickListener(v->chooseFont());fontLabel();
        searchable(fonts,FONT_TITLE,"导入字体","衬线","等宽","TTF","OTF","TTC");
        if(FONT_TITLE.equals(restore))reopen=fonts;
        choice("扫描并发数",new String[]{"1","2","3","4"},new String[]{"1 个工作线程","2 个工作线程","3 个工作线程","4 个工作线程"},
                ()->Integer.toString(prefs.scanThreads()),v->prefs.setScanThreads(Integer.parseInt(v)),restore,Prefs.DEFAULT_SCAN_THREADS-1);
        section("还原设置");
        LinearLayout reset=row(label(host,RESET_APP,16,R.color.pb_text));
        reset.addView(label(host,"›",20,R.color.pb_secondary));
        searchable(reset,RESET_APP,SettingsDefaults.LABEL,"重置","全局设置");
        reset.setOnClickListener(v->confirmReset());
        noMatches=label(host,"未找到匹配的设置",14,R.color.pb_secondary);
        noMatches.setPadding(dp(host,12),dp(host,13),dp(host,12),dp(host,13));
        noMatches.setBackground(GlassPane.panel(noMatches,12));
        noMatches.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        noMatches.setVisibility(GONE);
        body.addView(noMatches,MATCH,WRAP);
    }

    void search(String text){
        SearchQuery next=new SearchQuery(text);
        if(query.sameAs(next))return;
        if(query.isEmpty())beforeSearch=pendingRestore?restoredScroll:queryScroll==null?getScrollY():queryScroll;
        query=next;
        boolean found=false;
        for(Section section:sections){
            boolean visible=false;
            String group=section.heading.getText().toString();
            for(Setting row:section.rows){
                boolean matches=query.matches(group,row.title(),row.keywords());
                row.view().setVisibility(matches?VISIBLE:GONE);
                visible|=matches;
            }
            section.heading.setVisibility(visible?VISIBLE:GONE);
            if(section.card!=null)section.card.setVisibility(visible?VISIBLE:GONE);
            found|=visible;
        }
        noMatches.setVisibility(found?GONE:VISIBLE);
        queryScroll=query.isEmpty()?beforeSearch:0;
        requestLayout();
    }

    void insets(int top,int bottom){
        if(getPaddingTop()!=top||getPaddingBottom()!=bottom)setPadding(0,top,0,bottom);
    }

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        super.onLayout(changed,left,top,right,bottom);
        boolean firstLayout=pendingRestore;
        if(!firstLayout && queryScroll==null)return;
        pendingRestore=false;
        int restore=queryScroll==null?restoredScroll:queryScroll;
        queryScroll=null;
        restoringScroll=true;
        scrollTo(0,restore);
        restoringScroll=false;
        if(firstLayout && reopen!=null)post(()->{if(reopen.isShown())reopen.performClick();});
    }

    boolean restoringScroll(){return restoringScroll;}

    void save(Bundle out){
        out.putString("choice",activeDialog!=null && activeDialog.isShowing()?openChoice:null);
        out.putInt("scroll",!query.isEmpty()?beforeSearch:queryScroll!=null?queryScroll:
                pendingRestore?restoredScroll:getScrollY());
    }
    void dispose(){
        fontIo.shutdown();
        if(activeDialog!=null)activeDialog.dismiss();
    }

    private int ink(int color){return Appearance.color(host,color);}
    private void syncShortcut(){
        if(tapShortcut==null)return;
        syncingShortcut=true;
        try{tapShortcut.setChecked("sides".equals(new ReaderOptions(host).single()));}
        finally{syncingShortcut=false;}
    }

    private void confirmReset(){
        AlertDialog dialog=Appearance.dialog(host).setTitle(RESET_APP)
                .setMessage("将恢复主题、首页、资源管理器、阅读和画质等全局设置。已导入的相册、文件和阅读记录会保留。")
                .setNegativeButton("取消",null).setPositiveButton(SettingsDefaults.LABEL,(current,button)->{
                    SettingsDefaults.resetAll(host,background);
                    host.recreate();
                }).create();
        activeDialog=dialog;
        dialog.setOnDismissListener(current->{if(activeDialog==dialog)activeDialog=null;});
        dialog.show();
        Appearance.styleDialog(host,dialog);
    }
    private void showBackground() {
        backgroundPreview = new ImageView(host);
        backgroundPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        backgroundPreview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        GradientDrawable previewSurface = Appearance.wash(host);
        previewSurface.setCornerRadius(dp(host, 14));
        backgroundPreview.setBackground(previewSurface);
        backgroundPreview.setClipToOutline(true);
        LinearLayout preview = column(host);
        preview.setPadding(dp(host, 20), dp(host, 12), dp(host, 20), dp(host, 4));
        preview.addView(backgroundPreview, MATCH, dp(host, 122));
        ScrollView content = new ScrollView(host);
        content.addView(preview);
        AlertDialog dialog = Appearance.dialog(host).setTitle("首页背景").setView(content)
                .setPositiveButton("选择图片", null).setNeutralButton(SettingsDefaults.LABEL, null)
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
        Appearance.styleDialog(host,dialog);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> chooseBackground());
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> background.reset());
        refreshBackground();
    }

    private void showThemeColors(){
        LinearLayout content=column(host);
        content.setPadding(dp(host,18),dp(host,12),dp(host,18),dp(host,6));
        ScrollView viewport=new ScrollView(host);viewport.addView(content);
        AlertDialog dialog=Appearance.dialog(host).setTitle("主题色").setView(viewport)
                .setNeutralButton(SettingsDefaults.LABEL,(current,button)->{
                    if(!Appearance.accent(host).equals(Appearance.ACCENTS[0])){
                        Appearance.accent(host,Appearance.ACCENTS[0]);host.recreate();
                    }
                })
                .setNegativeButton("取消",null).create();
        openChoice="主题色";activeDialog=dialog;
        dialog.setOnDismissListener(d->{openChoice=null;activeDialog=null;});
        for(int start=0;start<Appearance.ACCENTS.length;start+=3){
            LinearLayout band=new LinearLayout(host);
            content.addView(band,MATCH,WRAP);
            for(int i=start;i<start+3;i++){
                String key=Appearance.ACCENTS[i];
                Button color=new Button(host,null,android.R.attr.borderlessButtonStyle);
                color.setAllCaps(false);color.setText(Appearance.ACCENT_NAMES[i]);color.setTextSize(13);
                color.setTextColor(ink(R.color.pb_text));
                color.setPadding(dp(host,4),dp(host,10),dp(host,4),dp(host,8));
                color.setMinimumHeight(dp(host,64));
                boolean selected=Appearance.accent(host).equals(key);
                color.setSelected(selected);
                color.setBackground(GlassPane.surface(host,13,selected?GlassPane.Layer.SELECTED:GlassPane.Layer.CONTROL));
                GradientDrawable dot=new GradientDrawable();dot.setShape(GradientDrawable.OVAL);
                dot.setColor(Appearance.swatch(host,key));
                int size=dp(host,22);dot.setBounds(0,0,size,size);
                color.setCompoundDrawables(null,dot,null,null);
                color.setCompoundDrawablePadding(dp(host,5));
                LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,WRAP,1);
                cell.setMargins(dp(host,3),0,dp(host,3),dp(host,6));band.addView(color,cell);
                color.setOnClickListener(v->{
                    dialog.dismiss();
                    if(!selected){Appearance.accent(host,key);host.recreate();}
                });
            }
        }
        dialog.show();
        Appearance.styleDialog(host,dialog);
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
        reset.setEnabled(!busy);
    }

    private void chooseBackground() {
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                host.startActivityForResult(new Intent(MediaStore.ACTION_PICK_IMAGES).setType("image/*"), BACKGROUND_PHOTO);
                return;
            } catch (ActivityNotFoundException | SecurityException unavailable) {
                // Some systems do not provide the photo picker. Use the document picker below.
            }
        }
        chooseDocument("image/*",BACKGROUND_PHOTO,"此设备无法打开系统图片选择器");
    }

    private void chooseDocument(String type,int request,String unavailableMessage){
        Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType(type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            host.startActivityForResult(pick,request);
        } catch (ActivityNotFoundException | SecurityException unavailable) {
            Toast.makeText(host,unavailableMessage,Toast.LENGTH_LONG).show();
        }
    }

    private void panel(String title,Supplier<AlertDialog> make,String restore,String... keywords) {
        LinearLayout line=row(label(host,title,16,R.color.pb_text));line.addView(label(host,"›",20,R.color.pb_secondary));
        line.setOnClickListener(v->{openChoice=title;activeDialog=make.get();});
        searchable(line,title,keywords);
        if(title.equals(restore))reopen=line;
    }
    private void fontLabel() {
        String code=UiFonts.choice(host);
        fontValue.setText(code.equals("custom")?"已导入字体":code.equals("serif")?"衬线":code.equals("monospace")?"等宽":"跟随系统");
    }
    private void chooseFont(){
        String[] names=UiFonts.hasCustom(host)?new String[]{"跟随系统","衬线","等宽","使用已导入字体","导入 TTF / OTF / TTC…"}:
                new String[]{"跟随系统","衬线","等宽","导入 TTF / OTF / TTC…"};
        String[] values={"system","serif","monospace","custom"};
        AlertDialog dialog=Appearance.dialog(host).setTitle(FONT_TITLE).setItems(names,(d,i)->{
            if(i==names.length-1){
                chooseDocument("*/*",FONT_FILE,"此设备无法打开系统文件选择器");
            }else{
                UiFonts.select(host,values[i]);fontLabel();UiFonts.refresh(host.getWindow());
            }
        }).setNeutralButton(SettingsDefaults.LABEL,(current,button)->{
            UiFonts.reset(host);fontLabel();UiFonts.refresh(host.getWindow());
        }).create();
        openChoice=FONT_TITLE;
        activeDialog=dialog;
        dialog.setOnDismissListener(d->{
            if(activeDialog==dialog){activeDialog=null;openChoice=null;}
        });
        dialog.show();
        Appearance.styleDialog(host,dialog);
    }
    void activityResult(int request,int result,Intent data){
        if(result!=Activity.RESULT_OK || data==null || data.getData()==null)return;
        Uri uri=data.getData();
        if(request==BACKGROUND_PHOTO){
            background.select(uri);
            return;
        }
        if(request!=FONT_FILE)return;
        long revision=UiFonts.revision();
        fontIo.execute(()->{
            try {
                UiFonts.importFont(host.getApplicationContext(),uri,revision);
                host.runOnUiThread(()->{if(!host.isDestroyed()){fontLabel();UiFonts.refresh(host.getWindow());}});
            }catch(java.io.IOException | RuntimeException failure){
                host.runOnUiThread(()->Toast.makeText(host,"无法导入字体，请选择不超过 32 MiB 的有效字体",Toast.LENGTH_LONG).show());
            }
        });
    }

    private void section(String name) {
        TextView v=label(host,name,14,R.color.pb_secondary);
        v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        v.setPadding(dp(host,10),dp(host,20),0,dp(host,6));
        body.addView(v,MATCH,WRAP);
        currentSection=new Section(v);
        sections.add(currentSection);
    }
    private void searchable(View row,String title,String... keywords){
        currentSection.rows.add(new Setting(row,title,String.join(" ",keywords)));
    }

    private void browsingChoice(String title,String[] codes,String[] names,Supplier<String> get,Consumer<String> set,
                                IntSupplier columns,Supplier<DisplayDensity> density,String... aliases){
        int count=columns.getAsInt();
        DisplayDensity style=density.get();
        RadioGroup options=inlineChoice(title,codes,names,get,set,i->i==0
                ?DisplayChoiceRow.columnPreview(host,count):DisplayChoiceRow.densityPreview(host,style),aliases);
        watchPreview((TextView)options.getChildAt(0),count,columns::getAsInt,value->DisplayChoiceRow.columnPreview(host,value));
        watchPreview((TextView)options.getChildAt(1),style,density,value->DisplayChoiceRow.densityPreview(host,value));
    }

    private <T> void watchPreview(TextView option,T initial,Supplier<T> read,Function<T,Drawable> render){
        inlineUpdates.add(new Runnable(){
            private T shown=initial;
            @Override public void run(){
                T value=read.get();
                if(Objects.equals(value,shown))return;
                shown=value;
                option.setCompoundDrawablesWithIntrinsicBounds(null,render.apply(value),null,null);
            }
        });
    }

    private RadioGroup inlineChoice(String title,String[] codes,String[] names,Supplier<String> get,
                              Consumer<String> set,IntFunction<Drawable> previews,String... aliases){
        LinearLayout card=column(host);
        card.setPadding(dp(host,12),0,dp(host,12),dp(host,8));
        card.setBackground(GlassPane.panel(card,12));
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(MATCH,WRAP);
        layout.bottomMargin=dp(host,4);
        body.addView(card,layout);
        DisplayChoiceRow.heading(card,title);
        List<String> values=Arrays.asList(codes);
        RadioGroup options=DisplayChoiceRow.add(card,names,values.indexOf(get.get()),previews,null,true);
        for(int i=0;i<names.length;i++){
            View option=options.getChildAt(i);
            option.setContentDescription(title+"，"+names[i]);
            if(previews!=null)option.getLayoutParams().height=MATCH;
            String code=codes[i];
            option.setOnClickListener(v->set.accept(code));
        }
        inlineUpdates.add(()->{
            int index=values.indexOf(get.get());
            if(index>=0)options.check(options.getChildAt(index).getId());
        });
        String[] keywords=Arrays.copyOf(names,names.length+aliases.length);
        System.arraycopy(aliases,0,keywords,names.length,aliases.length);
        searchable(card,title,keywords);
        return options;
    }

    private void refreshInlineChoices(){for(Runnable update:inlineUpdates)update.run();}

    private void defaultZoom(String restore){
        String name=DefaultZoomChoice.TITLE;
        LinearLayout line=row(label(host,name,16,R.color.pb_text));
        searchable(line,name,DefaultZoomChoice.labels());
        TextView current=label(host,DefaultZoomChoice.label(prefs.fit()),14,R.color.pb_secondary);
        line.addView(current);
        line.setOnClickListener(v->showChoice(name,DefaultZoomChoice.create(host,prefs.fit(),value->{
            prefs.setFit(value);
            current.setText(DefaultZoomChoice.label(value));
        })));
        if(name.equals(restore))reopen=line;
    }
    private void choice(String name,String[] codes,String[] names,Supplier<String> get,
                        Consumer<String> set,String restore,int defaultIndex) {
        choice(body,name,codes,names,get,set,restore,defaultIndex);
    }
    private void choice(LinearLayout group,String name,String[] codes,String[] names,Supplier<String> get,
                        Consumer<String> set,String restore,int defaultIndex) {
        LinearLayout line=row(group,label(host,name,16,R.color.pb_text));
        searchable(line,name,names);
        TextView current=label(host,"",14,R.color.pb_secondary);
        line.addView(current);
        current.setText(names[Arrays.asList(codes).indexOf(get.get())]);
        java.util.function.IntConsumer choose=index->{set.accept(codes[index]);current.setText(names[index]);};
        line.setOnClickListener(v->showChoice(name,DialogChoice.create(host,name,names,
                Arrays.asList(codes).indexOf(get.get()),defaultIndex,choose,null)));
        if (name.equals(restore)) reopen=line;
    }

    private void showChoice(String name,AlertDialog dialog){
        openChoice=name;activeDialog=dialog;
        dialog.setOnDismissListener(closed->{
            if(activeDialog==dialog){openChoice=null;activeDialog=null;}
        });
        DialogChoice.show(host,dialog);
    }
    private LinearLayout row(TextView title) {
        return row(body,title);
    }
    private LinearLayout row(LinearLayout group,TextView title) {
        LinearLayout line=new LinearLayout(host);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setPadding(dp(host,12),dp(host,4),dp(host,12),dp(host,4));
        line.setMinimumHeight(dp(host,52));
        if(group==body)rowBackground(host,line);
        else rowFeedback(host,line);
        line.setFocusable(true);
        line.addView(title,new LinearLayout.LayoutParams(0,WRAP,1f));
        group.addView(line);
        return line;
    }
    private Switch toggle(String title,boolean initial,Consumer<Boolean> change) {
        Switch control=switchView(host,title,initial);
        rowBackground(host,control);
        control.setPadding(dp(host,12),0,dp(host,12),0);
        body.addView(control);
        control.setOnCheckedChangeListener((v,checked) -> change.accept(checked));
        searchable(control,title);
        return control;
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
        v.setBackground(GlassPane.panel(v,12));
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
