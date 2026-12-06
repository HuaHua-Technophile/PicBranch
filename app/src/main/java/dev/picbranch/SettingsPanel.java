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
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import dev.picbranch.render.RenderChoices;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.SettingsSearchCatalog.Entry;
import dev.picbranch.SettingsSearchCatalog.Mode;
import dev.picbranch.SettingsSearchCatalog.Panel;
import dev.picbranch.ui.ReaderOptions;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

final class SettingsPanel extends ScrollView {
    private static final int MATCH=ViewGroup.LayoutParams.MATCH_PARENT, WRAP=ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int INLINE_CARD_VERTICAL_INSET_DP=8;
    private record Setting(View view,FrameLayout slot,String title,String keywords,CharSequence description,
                           Supplier<String> collapsedValue,boolean resultNeedsTitle) {}
    private record Match(int score,Runnable add) {}
    private static final class Section {
        final TextView heading;
        final List<Setting> rows=new ArrayList<>();
        Section(TextView heading){this.heading=heading;}
    }
    private final BranchActivity host;
    private final UiSpacing spacing;
    private final Prefs prefs;
    private final ExplorerDisplay explorerDisplay;
    private final RenderOptions renderOptions;
    private final SettingsSearchState searchState;
    private final LinearLayout body,searchResults;
    private final SettingsDestinations destinations;
    private final String restoredDestination;
    private final Bundle restoredExplorerDraft;
    private final int restoredScroll;
    private boolean pendingRestore;
    private boolean restoringScroll;
    private final List<Section> sections=new ArrayList<>();
    private final List<FrameLayout> panelRows=new ArrayList<>();
    private final List<Runnable> searchUpdates=new ArrayList<>();
    private final List<Runnable> inlineUpdates=new ArrayList<>();
    private final SharedPreferences.OnSharedPreferenceChangeListener displayChanged=(prefs,key)->refreshInlineChoices();
    private final TextView noMatches;
    private SearchQuery query=new SearchQuery("");
    private Section currentSection;
    private int beforeSearch;
    private Integer restoredSearchScroll;
    private Integer queryScroll;
    private String openChoice;
    private String openDestination;
    private View reopen;
    private AlertDialog activeDialog;
    private TextView adjustmentsValue;
    private final HomeBackground background;
    private ImageView backgroundPreview;
    private Button backgroundPick,backgroundReset;
    private final Runnable backgroundChanged = this::refreshBackground;
    private final java.util.concurrent.ExecutorService fontIo=java.util.concurrent.Executors.newSingleThreadExecutor();
    private LinearLayout fontOptions;
    private RadioGroup fontChoices;
    private Switch tapShortcut;
    private boolean syncingShortcut;
    private static final int FONT_FILE=131;
    private static final int BACKGROUND_PHOTO=132;
    private static final String BACKGROUND_TITLE="自定义背景";
    private static final String FONT_TITLE="软件字体";
    private static final String[] FONT_CODES={"system","serif","monospace","custom"};
    private static final String[] FONT_NAMES={"系统","衬线","等宽","已导入"};
    private static final String RESET_APP="恢复应用默认值";
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener fontChanged=(p,k)->refreshFont();
    private void refreshFont(){
        refreshFontChoices();
        UiFonts.refresh(host.getWindow());
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        host.getSharedPreferences("interface-font",Context.MODE_PRIVATE).registerOnSharedPreferenceChangeListener(fontChanged);
        prefs.listen(displayChanged);
        explorerDisplay.listen(displayChanged);
        searchState.listen(displayChanged);
        refreshInlineChoices();
        refreshFontChoices();
        background.listen(backgroundChanged);
        refreshBackground();
    }
    @Override protected void onDetachedFromWindow(){
        background.unlisten(backgroundChanged);
        host.getSharedPreferences("interface-font",Context.MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(fontChanged);
        prefs.unlisten(displayChanged);
        explorerDisplay.unlisten(displayChanged);
        searchState.unlisten(displayChanged);
        if(activeDialog!=null)activeDialog.dismiss();
        super.onDetachedFromWindow();
    }

    SettingsPanel(BranchActivity host,Bundle state,Runnable homeChanged) {
        super(host);
        this.host=host;
        spacing=UiSpacing.get(host);
        prefs=new Prefs(host);
        explorerDisplay=new ExplorerDisplay(host);
        renderOptions=new RenderOptions(host);
        destinations=new SettingsDestinations(host,prefs,renderOptions,homeChanged,this::syncShortcut,this::updateAdjustmentsSummary);
        searchState=new SettingsSearchState(host);
        background=App.get(host).homeBackground();
        restoredScroll=state==null?0:state.getInt("scroll");
        restoredDestination=state==null?null:state.getString("destination");
        restoredExplorerDraft=state==null?null:state.getBundle("explorerDraft");
        if(state!=null && state.containsKey("filteredScroll"))restoredSearchScroll=state.getInt("filteredScroll");
        pendingRestore=state!=null;
        setClipToPadding(false);
        body=column(host);
        body.setPadding(space(6),0,space(6),space(24));
        addView(body);
        searchResults=column(host);
        searchResults.setVisibility(GONE);
        body.addView(searchResults,MATCH,WRAP);
        String restore=state==null ? null : state.getString("choice");
        section("主题与背景",R.drawable.ic_settings_appearance);
        addThemeModes();
        addThemeColors();
        addBackground();
        section("浏览",R.drawable.ic_home_grid);
        browsingCard(Panel.HOME,R.id.pb_home_browsing,restore,"首页视图",Prefs.HOME,
                new String[]{"缩略图画册","相册列表"},prefs::home,value->{
            if(!value.equals(prefs.home())){prefs.setHome(value);homeChanged.run();}
        },prefs::homeColumns,prefs::homeDensity,"位置索引");
        browsingCard(Panel.EXPLORER,R.id.pb_explorer_browsing,restore,"资源管理器视图",Prefs.GRID,
                new String[]{"缩略图网格","文件列表"},prefs::explorerGrid,
                prefs::setExplorerGrid,explorerDisplay::thumbnailColumns,explorerDisplay::density);
        section("看图",R.drawable.ic_home_photos);
        panel(Panel.READER,restore);
        defaultZoom(restore);
        inlineStrip("屏幕方向",new String[]{"auto","landscape","portrait"},new String[]{"跟随","横屏","竖屏"},
                prefs::orientation,prefs::setOrientation,
                new int[]{R.drawable.ic_orientation_follow,R.drawable.ic_orientation_landscape,R.drawable.ic_orientation_portrait},
                "跟随系统","固定竖屏","固定横屏");
        ReaderOptions navigation=new ReaderOptions(host);
        tapShortcut=toggle("点按两侧翻页","sides".equals(navigation.single()),v->{
            if(syncingShortcut)return;
            prefs.setTapTurn(v);navigation.put("single",v?"sides":"tools");
        });
        toggle("记住图片旋转",prefs.rememberRotation(),prefs::setRememberRotation);
        String adjustments=Panel.ADJUSTMENTS.title();
        LinearLayout line=row(panelTitle(Panel.ADJUSTMENTS));
        adjustmentsValue=label(host,"",14,R.color.pb_secondary);
        line.addView(adjustmentsValue);
        line.addView(panelChevron());
        inlineUpdates.add(this::updateAdjustmentsSummary);
        updateAdjustmentsSummary();
        line.setOnClickListener(v->openPanel(Panel.ADJUSTMENTS));
        panelRows.add(settingSlot(line));
        if(adjustments.equals(restore))reopen=line;
        panel(Panel.RENDER,restore);
        section("界面与性能",R.drawable.ic_settings_performance);
        addFontChoices();
        interfaceChoice("软件字号",InterfaceFontSize.values(),size->size.label,()->InterfaceFontSize.get(host),
                size->InterfaceFontSize.set(host,size),"全局字号","应用字号","文字大小");
        interfaceChoice("界面间距",UiSpacing.values(),option->option.label,()->UiSpacing.get(host),
                option->UiSpacing.set(host,option),"页面边距","全局边距","界面密度","留白","舒适","略宽");
        inlineStrip("扫描并发数",new String[]{"1","2","3","4"},new String[]{"1 线程","2 线程","3 线程","4 线程"},
                ()->Integer.toString(prefs.scanThreads()),v->prefs.setScanThreads(Integer.parseInt(v)),null,"工作线程");
        TextView resetTitle=label(host,RESET_APP,16,R.color.pb_text);
        SettingsIcons.action(resetTitle,R.drawable.ic_explorer_refresh);
        LinearLayout reset=row(resetTitle);
        ((LinearLayout.LayoutParams)reset.getLayoutParams()).topMargin=space(12);
        reset.addView(panelChevron());
        searchable(reset,RESET_APP,SettingsDefaults.LABEL,"还原设置","重置","全局设置");
        reset.setOnClickListener(v->confirmReset());
        noMatches=label(host,"未找到匹配的设置",14,R.color.pb_secondary);
        noMatches.setPadding(space(12),space(13),space(12),space(13));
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
        boolean found=showSearchResults(next);
        for(Section section:sections){
            section.heading.setVisibility(next.isEmpty()?VISIBLE:GONE);
            for(Setting row:section.rows)row.slot().setVisibility(next.isEmpty()?VISIBLE:GONE);
        }
        for(FrameLayout panelRow:panelRows)panelRow.setVisibility(next.isEmpty()?VISIBLE:GONE);
        noMatches.setVisibility(found || next.isEmpty()?GONE:VISIBLE);
        int filteredScroll=pendingRestore && restoredSearchScroll!=null?restoredSearchScroll:0;
        queryScroll=query.isEmpty()?beforeSearch:filteredScroll;
        restoredSearchScroll=null;
        requestLayout();
    }

    private boolean showSearchResults(SearchQuery next){
        for(Section section:sections){
            for(Setting row:section.rows){
                if(row.view().getParent()!=row.slot()){
                    if(row.view().getParent() instanceof ViewGroup parent)parent.removeView(row.view());
                    row.slot().addView(row.view(),MATCH,WRAP);
                    row.view().setContentDescription(row.description());
                }
            }
        }
        searchResults.removeAllViews();
        searchUpdates.clear();
        if(next.isEmpty()){
            searchResults.setVisibility(GONE);
            return false;
        }
        List<Match> matches=new ArrayList<>();
        SearchQuery ranked=next.forSettings();
        for(Section section:sections){
            String group=section.heading.getText().toString();
            for(Setting row:section.rows){
                int score=SettingsSearchCatalog.score(ranked,row.title(),row.keywords(),group);
                if(score>=0)matches.add(new Match(score,()->addPrimaryResult(row,group)));
            }
        }
        for(Entry entry:SettingsSearchCatalog.all()){
            if(!searchState.available(entry))continue;
            int score=SettingsSearchCatalog.score(ranked,entry);
            if(score>=0)matches.add(new Match(score,()->addDestinationResult(entry)));
        }
        matches.sort(Comparator.comparingInt(Match::score).reversed());
        searchResults.setVisibility(matches.isEmpty()?GONE:VISIBLE);
        for(Match match:matches)match.add().run();
        updateSearchResults();
        return !matches.isEmpty();
    }

    private void addPrimaryResult(Setting setting,String group){
        if(setting.collapsedValue()!=null){
            String detail=group+" · "+setting.collapsedValue().get();
            LinearLayout title=column(host);
            title.addView(label(host,setting.title(),16,R.color.pb_text),MATCH,WRAP);
            title.addView(subtitle(detail),MATCH,WRAP);
            LinearLayout line=row(searchResults,title);
            line.addView(label(host,"›",20,R.color.pb_secondary));
            line.setContentDescription(setting.title()+"，"+detail);
            LinearLayout controls=searchCard(false);
            controls.setVisibility(GONE);
            line.setOnClickListener(view->{
                mountPrimaryResult(setting,group,controls);
                controls.setVisibility(VISIBLE);
                line.setVisibility(GONE);
                controls.post(()->controls.requestRectangleOnScreen(new android.graphics.Rect(0,0,
                        controls.getWidth(),controls.getHeight()),true));
            });
            return;
        }
        LinearLayout block=searchCard(setting.resultNeedsTitle());
        if(setting.resultNeedsTitle()){
            block.setPaddingRelative(space(12),0,space(12),0);
            DisplayChoiceRow.heading(block,setting.title());
        }
        mountPrimaryResult(setting,group,block);
    }

    private void mountPrimaryResult(Setting setting,String group,LinearLayout block){
        setting.slot().removeView(setting.view());
        block.addView(setting.view(),MATCH,WRAP);
        TextView path=subtitle(RESET_APP.equals(setting.title())?"全局设置":group);
        int side=setting.resultNeedsTitle()?0:space(12);
        path.setPaddingRelative(side,0,side,space(7));
        block.addView(path,MATCH,WRAP);
        if(setting.view() instanceof Switch){
            setting.view().setContentDescription(setting.title()+"，"+group);
            path.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
    }

    private void addDestinationResult(Entry entry){
        RenderChoices choice=entry.directChoice();
        if(choice!=null){
            addChoiceResult(entry,choice);
            return;
        }
        SettingsSearchState.Toggle binding=searchState.toggle(entry);
        TextView path=subtitle("");
        if(binding!=null){
            LinearLayout block=searchCard(true);
            Switch toggle=switchView(host,entry.title(),binding.read().getAsBoolean());
            toggle.setPadding(space(12),0,space(12),0);
            toggle.setOnClickListener(view->binding.write().accept(toggle.isChecked()));
            block.addView(toggle,MATCH,WRAP);
            path.setPadding(space(12),0,space(12),space(7));
            path.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            block.addView(path,MATCH,WRAP);
            searchUpdates.add(()->{
                String subtitle=resultPath(entry);
                path.setText(subtitle);
                toggle.setContentDescription(entry.title()+"，"+subtitle);
                toggle.setChecked(binding.read().getAsBoolean());
            });
            return;
        }
        LinearLayout text=column(host);
        TextView title=entry.panelLink()?panelTitle(entry.panel()):label(host,entry.title(),16,R.color.pb_text);
        text.addView(title,MATCH,WRAP);
        text.addView(path,MATCH,WRAP);
        LinearLayout line=row(searchResults,text);
        line.addView(panelChevron());
        line.setOnClickListener(view->openSearchResult(entry,line,null));
        searchUpdates.add(()->{
            String subtitle=resultPath(entry);
            SettingsSearchState.Detail detail=searchState.describe(entry,resultGrid(entry));
            if(!detail.value().isEmpty())subtitle+=" · "+detail.value();
            path.setText(subtitle);
            line.setContentDescription(entry.title()+"，"+subtitle);
        });
    }

    private void addChoiceResult(Entry entry,RenderChoices choice){
        LinearLayout block=searchCard(true);
        block.setPadding(space(12),0,space(12),space(7));
        RadioGroup options=choice.addTo(block,renderOptions,()->{});
        block.addView(subtitle(resultPath(entry)),MATCH,WRAP);
        searchUpdates.add(()->choice.refresh(options,renderOptions));
    }

    private LinearLayout searchCard(boolean surface){
        LinearLayout block=column(host);
        if(surface)block.setBackground(GlassPane.panel(block,12));
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(MATCH,WRAP);
        layout.bottomMargin=space(4);
        searchResults.addView(block,layout);
        return block;
    }

    private TextView subtitle(String text){return label(host,text,13,R.color.pb_secondary);}

    private void updateSearchResults(){for(Runnable update:searchUpdates)update.run();}

    private String resultPath(Entry entry){
        String path=entry.panelLink()?entry.panel().section():entry.panel().title();
        if(entry.group()!=null && !entry.group().isEmpty() && !entry.title().equals(entry.group()))path+=" › "+entry.group();
        if(entry.panel()==Panel.HOME || entry.panel()==Panel.EXPLORER){
            path+=(entry.group()==null || entry.group().isEmpty()?" › ":" · ")+(resultGrid(entry)?"缩略图":"详细信息");
        }
        return path;
    }

    private boolean resultGrid(Entry entry){
        return switch(SettingsSearchCatalog.modeFor(entry,query)){
            case GRID -> true;
            case LIST -> false;
            case CURRENT -> entry.panel()==Panel.HOME?"albums".equals(prefs.home()):"grid".equals(prefs.explorerGrid());
        };
    }

    private void openSearchResult(Entry entry,View returnFocus,Bundle draft){
        if(host.getCurrentFocus() instanceof EditText input){
            InputMethodManager keyboard=host.getSystemService(InputMethodManager.class);
            if(keyboard!=null)keyboard.hideSoftInputFromWindow(input.getWindowToken(),0);
            input.clearFocus();
        }
        Boolean grid=switch(SettingsSearchCatalog.modeFor(entry,query)){
            case GRID -> Boolean.TRUE;
            case LIST -> Boolean.FALSE;
            case CURRENT -> null;
        };
        openChoice=entry.panel().title();
        openDestination=entry.key();
        AlertDialog dialog=destinations.open(entry.panel(),grid,draft);
        activeDialog=dialog;
        dialog.setOnDismissListener(closed->{
            onPanelDismissed(dialog);
            syncShortcut();
            updateSearchResults();
            restoreResultFocus(returnFocus);
        });
        if(draft==null || !draft.containsKey("scroll")){
            boolean shownGrid=resultGrid(entry);
            SettingsSearchState.Detail detail=searchState.describe(entry,shownGrid);
            SettingsDestination.reveal(dialog,searchState.destination(entry,shownGrid,detail),entry.fallback());
        }
    }

    private void restoreResultFocus(View row){
        if(row==null || !row.isShown())return;
        row.post(()->{
            if(!row.isShown())return;
            AccessibilityManager manager=host.getSystemService(AccessibilityManager.class);
            if(manager!=null && manager.isTouchExplorationEnabled()){
                row.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS,null);
            }else if(!row.isInTouchMode())row.requestFocus();
        });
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
        if(firstLayout && restoredDestination!=null){
            Entry entry=SettingsSearchCatalog.byKey(restoredDestination);
            if(entry!=null)post(()->{
                if(searchResults.isShown() && SettingsSearchCatalog.score(query,entry)>=0)
                    openSearchResult(entry,null,restoredExplorerDraft);
            });
        }else if(firstLayout && reopen!=null)post(()->{
            if(!reopen.isShown())return;
            if(restoredExplorerDraft!=null)openPanel(Panel.EXPLORER,restoredExplorerDraft);
            else reopen.performClick();
        });
    }

    boolean restoringScroll(){return restoringScroll;}

    void save(Bundle out){
        boolean dialogOpen=activeDialog!=null && activeDialog.isShowing();
        out.putString("choice",dialogOpen?openChoice:null);
        out.putString("destination",dialogOpen?openDestination:null);
        if(dialogOpen){
            Bundle draft=destinations.saveDraft(activeDialog);
            if(draft!=null)out.putBundle("explorerDraft",draft);
        }
        out.putInt("scroll",!query.isEmpty()?beforeSearch:queryScroll!=null?queryScroll:
                pendingRestore?restoredScroll:getScrollY());
        if(!query.isEmpty())out.putInt("filteredScroll",queryScroll==null?getScrollY():queryScroll);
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
        openChoice=null;openDestination=null;
        AlertDialog dialog=Appearance.dialog(host).setTitle(RESET_APP)
                .setMessage("将恢复主题、首页显示与排序、资源管理器显示、阅读和画质等全局设置。"
                        +"每册的排序、名称、封面和隐藏状态会保留。已导入的相册、文件、图片旋转和阅读记录也会保留。")
                .setNegativeButton("取消",null).setPositiveButton(SettingsDefaults.LABEL,(current,button)->{
                    SettingsDefaults.resetAll(host,background);
                    host.recreate();
                }).create();
        activeDialog=dialog;
        dialog.setOnDismissListener(current->{if(activeDialog==dialog)activeDialog=null;});
        dialog.show();
        Appearance.styleDialog(host,dialog);
    }
    private void addBackground() {
        LinearLayout card=inlineCard(INLINE_CARD_VERTICAL_INSET_DP);
        LinearLayout heading=new LinearLayout(host);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(heading,MATCH,WRAP);
        LinearLayout title=column(host);
        heading.addView(title,new LinearLayout.LayoutParams(0,WRAP,1));
        DisplayChoiceRow.heading(title,BACKGROUND_TITLE).setPaddingRelative(0,0,space(8),0);
        backgroundPick=inlineAction(heading,"选择图片",this::chooseBackground);
        backgroundPick.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        backgroundPreview=new ImageView(host);
        backgroundPreview.setId(R.id.pb_wallpaper_preview);
        backgroundPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        backgroundPreview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        GradientDrawable previewSurface=Appearance.wash(host);
        previewSurface.setCornerRadius(dp(host,14));
        backgroundPreview.setBackground(previewSurface);
        backgroundPreview.setClipToOutline(true);
        LinearLayout.LayoutParams preview=new LinearLayout.LayoutParams(MATCH,dp(host,122));
        preview.topMargin=space(6);
        preview.bottomMargin=space(6);
        card.addView(backgroundPreview,preview);
        backgroundPreview.setVisibility(GONE);
        backgroundReset=inlineAction(card,SettingsDefaults.LABEL,background::reset);
        ((LinearLayout.LayoutParams)backgroundReset.getLayoutParams()).gravity=Gravity.END;
        backgroundReset.setVisibility(GONE);
        searchable(card,BACKGROUND_TITLE,"首页背景","壁纸","选择图片","更换图片");
    }

    private void addThemeColors(){
        String title="主题色";
        LinearLayout card=inlineCard(INLINE_CARD_VERTICAL_INSET_DP);
        TextView heading=DisplayChoiceRow.heading(card,title);
        heading.setPadding(0,0,0,heading.getPaddingBottom());
        int selected=Arrays.asList(Appearance.ACCENTS).indexOf(Appearance.accent(host));
        RadioGroup options=InlineChoice.addPalette(card,Appearance.ACCENT_NAMES,selected,
                i->accentDot(Appearance.ACCENTS[i]));
        for(int i=0;i<Appearance.ACCENTS.length;i++){
            String code=Appearance.ACCENTS[i];
            View option=options.getChildAt(i);
            option.setContentDescription(title+"，"+Appearance.ACCENT_NAMES[i]);
            option.setOnClickListener(v->{
                if(Appearance.accent(host).equals(code))return;
                Appearance.accent(host,code);
                host.recreate();
            });
        }
        searchable(card,title,()->Appearance.ACCENT_NAMES[Math.max(0,
                Arrays.asList(Appearance.ACCENTS).indexOf(Appearance.accent(host)))],Appearance.ACCENT_NAMES);
    }

    private Drawable accentDot(String code){
        GradientDrawable dot=new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(Appearance.swatch(host,code));
        int size=dp(host,20);
        dot.setSize(size,size);
        return dot;
    }

    private void refreshBackground() {
        boolean custom = background.hasImage();
        boolean busy = background.busy();
        backgroundPreview.setVisibility(custom ? VISIBLE : GONE);
        background.show(backgroundPreview);
        backgroundPick.setText(busy ? "处理中…" : custom ? "更换图片" : "选择图片");
        backgroundPick.setEnabled(!busy);
        backgroundReset.setVisibility(custom ? VISIBLE : GONE);
        backgroundReset.setEnabled(!busy);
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

    private void panel(Panel panel,String restore) {
        panelRows.add(settingSlot(panelLink(body,panel,restore,true)));
    }

    private LinearLayout panelLink(LinearLayout target,Panel panel,String restore,boolean surface){
        LinearLayout line=row(target,panelTitle(panel),surface);
        line.addView(panelChevron());
        line.setOnClickListener(v->openPanel(panel));
        if(panel.title().equals(restore))reopen=line;
        return line;
    }

    private TextView panelTitle(Panel panel){
        TextView title=label(host,panel.title(),16,R.color.pb_text);
        SettingsIcons.action(title,SettingsDestinations.icon(panel));
        return title;
    }

    private TextView panelChevron(){
        TextView arrow=label(host,"›",20,R.color.pb_secondary);
        arrow.setPaddingRelative(space(8),0,0,0);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return arrow;
    }

    private void openPanel(Panel panel){
        openPanel(panel,null);
    }

    private void openPanel(Panel panel,Bundle draft){
        openChoice=panel.title();openDestination=null;
        AlertDialog dialog=destinations.open(panel,null,draft);
        activeDialog=dialog;
        dialog.setOnDismissListener(closed->onPanelDismissed(dialog));
    }

    private void onPanelDismissed(AlertDialog dialog){
        destinations.dismissed(dialog);
        if(activeDialog==dialog){activeDialog=null;openChoice=null;openDestination=null;}
    }

    private void updateAdjustmentsSummary(){
        String summary=renderOptions.hasAdjustments()?"已调整":"原色";
        if(!summary.contentEquals(adjustmentsValue.getText()))adjustmentsValue.setText(summary);
    }
    private void addThemeModes(){
        Supplier<String> current=()->Appearance.mode(host);
        int[] icons={R.drawable.ic_theme_system,R.drawable.ic_theme_light,R.drawable.ic_theme_dark,R.drawable.ic_theme_black};
        inlineStrip("主题",Appearance.MODES,Appearance.MODE_NAMES,current,value->{
            if(!value.equals(current.get())){Appearance.mode(host,value);host.recreate();}
        },icons,"适配系统","纯黑");
    }

    private void addFontChoices(){
        fontOptions=inlineCard(INLINE_CARD_VERTICAL_INSET_DP);
        refreshFontChoices();
        searchable(fontOptions,FONT_TITLE,"导入字体","系统","跟随系统","衬线","等宽","已导入字体","TTF","OTF","TTC");
    }

    private void refreshFontChoices(){
        int count=UiFonts.hasCustom(host)?FONT_CODES.length:FONT_CODES.length-1;
        int index=Arrays.asList(FONT_CODES).subList(0,count).indexOf(UiFonts.choice(host));
        int selected=Math.max(index,0);
        if(fontChoices!=null && fontChoices.getChildCount()==count){
            fontChoices.check(fontChoices.getChildAt(selected).getId());
            return;
        }
        fontOptions.removeAllViews();
        String[] labels=Arrays.copyOf(FONT_NAMES,count);
        Button importFont=inlineAction("导入字体",()->chooseDocument("*/*",FONT_FILE,"此设备无法打开系统文件选择器"));
        importFont.setTextSize(13);
        importFont.setSingleLine(true);
        importFont.setMinWidth(dp(host,48));
        importFont.setPadding(space(6),space(3),space(6),space(3));
        importFont.setTooltipText("导入 TTF、OTF 或 TTC 字体");
        SettingsIcons.action(importFont,R.drawable.ic_settings_font_file);
        fontChoices=InlineChoice.addHorizontal(fontOptions,FONT_TITLE,labels,selected,importFont);
        for(int i=0;i<count;i++){
            String code=FONT_CODES[i];
            View option=fontChoices.getChildAt(i);
            option.setContentDescription(FONT_TITLE+"，"+(i==0?"跟随系统":i==3?"已导入字体":labels[i]));
            option.setOnClickListener(v->{
                if(code.equals(FONT_CODES[0]))UiFonts.reset(host);
                else UiFonts.select(host,code);
            });
        }
    }
    void activityResult(int request,int result,Intent data){
        if(result!=Activity.RESULT_OK || data==null || data.getData()==null)return;
        Uri uri=data.getData();
        if(request==BACKGROUND_PHOTO){
            background.select(uri);
            return;
        }
        if(request!=FONT_FILE)return;
        long revision=UiFonts.beginImport();
        fontIo.execute(()->{
            try {
                UiFonts.importFont(host.getApplicationContext(),uri,revision);
                host.runOnUiThread(()->{if(!host.isDestroyed() && UiFonts.isCurrentImport(revision))refreshFont();});
            }catch(java.io.IOException | RuntimeException failure){
                host.runOnUiThread(()->{
                    if(!host.isDestroyed() && UiFonts.isCurrentImport(revision))
                        Toast.makeText(host,"无法导入字体，请选择不超过 32 MiB 的有效字体",Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void section(String name,int icon) {
        TextView v=label(host,name,14,R.color.pb_secondary);
        v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        v.setPaddingRelative(space(10),space(20),0,space(6));
        SettingsIcons.heading(v,icon);
        body.addView(v,MATCH,WRAP);
        currentSection=new Section(v);
        sections.add(currentSection);
    }
    private void searchable(View row,String title,String... keywords){
        searchable(row,title,null,keywords);
    }

    private void searchable(View row,String title,Supplier<String> collapsedValue,String... keywords){
        currentSection.rows.add(new Setting(row,settingSlot(row),title,String.join(" ",keywords),
                row.getContentDescription(),collapsedValue,false));
    }

    private FrameLayout settingSlot(View row){
        FrameLayout slot=new FrameLayout(host);
        ViewGroup container=(ViewGroup)row.getParent();
        int index=container.indexOfChild(row);
        ViewGroup.LayoutParams layout=row.getLayoutParams();
        container.removeViewAt(index);
        container.addView(slot,index,layout);
        slot.addView(row,MATCH,WRAP);
        return slot;
    }

    private void browsingCard(Panel panel,int id,String restore,String title,String[] codes,String[] names,
                              Supplier<String> get,Consumer<String> set,IntSupplier columns,
                              Supplier<DisplayDensity> density,String... aliases){
        LinearLayout card=inlineCard(0);
        card.setId(id);
        panelLink(card,panel,restore,false);
        int count=columns.getAsInt();
        DisplayDensity style=density.get();
        List<String> values=Arrays.asList(codes);
        RadioGroup options=DisplayChoiceRow.add(card,names,values.indexOf(get.get()),i->i==0
                ?DisplayChoiceRow.columnPreview(host,count):DisplayChoiceRow.densityPreview(host,style),null,true);
        for(int i=0;i<options.getChildCount();i++){
            TextView option=(TextView)options.getChildAt(i);
            option.getLayoutParams().height=MATCH;
            option.setCompoundDrawablePadding(space(2));
            option.setPaddingRelative(space(4),space(3),space(4),space(3));
            setBrowsingPreview(option,option.getCompoundDrawables()[1]);
        }
        watchBrowsingPreview((TextView)options.getChildAt(0),count,columns::getAsInt,value->DisplayChoiceRow.columnPreview(host,value));
        watchBrowsingPreview((TextView)options.getChildAt(1),style,density,value->DisplayChoiceRow.densityPreview(host,value));
        bindInlineChoices(options,title,values,names,get,set);
        currentSection.rows.add(new Setting(options,settingSlot(options),title,
                String.join(" ",choiceKeywords(names,aliases)),null,null,true));
        panelRows.add(settingSlot(card));
    }

    private void setBrowsingPreview(TextView option,Drawable preview){
        int width=dp(host,36);
        int height=Math.round(width*preview.getIntrinsicHeight()/(float)preview.getIntrinsicWidth());
        preview.setBounds(0,0,width,height);
        option.setCompoundDrawables(null,preview,null,null);
    }

    private <T> void watchBrowsingPreview(TextView option,T initial,Supplier<T> read,Function<T,Drawable> render){
        inlineUpdates.add(new Runnable(){
            private T shown=initial;
            @Override public void run(){
                T value=read.get();
                if(Objects.equals(value,shown))return;
                shown=value;
                setBrowsingPreview(option,render.apply(value));
            }
        });
    }

    private void inlineStrip(String title,String[] codes,String[] names,Supplier<String> get,
                             Consumer<String> set,int[] icons,String... aliases){
        LinearLayout card=inlineCard(INLINE_CARD_VERTICAL_INSET_DP);
        List<String> values=Arrays.asList(codes);
        RadioGroup options=InlineChoice.addHorizontal(card,title,names,values.indexOf(get.get()),icons==null?null:i->{
            Drawable icon=host.getDrawable(icons[i]).mutate();
            icon.setTint(ink(R.color.pb_text));
            return icon;
        },null);
        bindInlineChoices(options,title,values,names,get,set);
        searchable(card,title,choiceKeywords(names,aliases));
    }

    private <E extends Enum<E>> void interfaceChoice(String title,E[] values,Function<E,String> label,
                                                    Supplier<E> current,Consumer<E> save,String... aliases){
        String[] codes=Arrays.stream(values).map(Enum::name).toArray(String[]::new);
        String[] names=Arrays.stream(values).map(label).toArray(String[]::new);
        inlineStrip(title,codes,names,()->current.get().name(),code->{
            E before=current.get();
            E next=Enum.valueOf(before.getDeclaringClass(),code);
            if(next!=before){save.accept(next);host.recreate();}
        },null,aliases);
    }

    private void bindInlineChoices(RadioGroup options,String title,List<String> values,String[] names,
                                   Supplier<String> get,Consumer<String> set){
        for(int i=0;i<names.length;i++){
            View option=options.getChildAt(i);
            option.setContentDescription(title+"，"+names[i]);
            String code=values.get(i);
            option.setOnClickListener(v->set.accept(code));
        }
        inlineUpdates.add(()->{
            int index=values.indexOf(get.get());
            if(index>=0)options.check(options.getChildAt(index).getId());
        });
    }

    private static String[] choiceKeywords(String[] names,String[] aliases){
        String[] keywords=Arrays.copyOf(names,names.length+aliases.length);
        System.arraycopy(aliases,0,keywords,names.length,aliases.length);
        return keywords;
    }

    private LinearLayout inlineCard(int topInsetDp){
        LinearLayout card=column(host);
        card.setPadding(space(12),space(topInsetDp),space(12),space(INLINE_CARD_VERTICAL_INSET_DP));
        card.setBackground(GlassPane.panel(card,12));
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(MATCH,WRAP);
        layout.bottomMargin=space(4);
        body.addView(card,layout);
        return card;
    }

    private Button inlineAction(LinearLayout actions,String title,Runnable run){
        Button button=inlineAction(title,run);
        actions.addView(button,WRAP,WRAP);
        return button;
    }

    private Button inlineAction(String title,Runnable run){
        Button button=new Button(host,null,android.R.attr.borderlessButtonStyle);
        button.setAllCaps(false);
        button.setText(title);
        button.setTextColor(ink(R.color.pb_text));
        button.setTextSize(14);
        button.setMinimumHeight(dp(host,48));
        button.setPadding(space(8),space(6),space(8),space(6));
        button.setBackground(GlassPane.surface(host,10,GlassPane.Layer.CONTROL));
        rowFeedback(host,button);
        button.setOnClickListener(v->run.run());
        return button;
    }

    private void refreshInlineChoices(){
        for(Runnable update:inlineUpdates)update.run();
        updateSearchResults();
    }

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
    private void showChoice(String name,AlertDialog dialog){
        openChoice=name;openDestination=null;activeDialog=dialog;
        dialog.setOnDismissListener(closed->{
            if(activeDialog==dialog){openChoice=null;activeDialog=null;}
        });
        DialogChoice.show(host,dialog);
    }
    private LinearLayout row(TextView title){return row(body,title);}

    private LinearLayout row(LinearLayout target,View title) {
        return row(target,title,true);
    }

    private LinearLayout row(LinearLayout target,View title,boolean surface){
        LinearLayout line=new LinearLayout(host);
        line.setGravity(Gravity.CENTER_VERTICAL);
        int side=surface?space(12):0;
        line.setPaddingRelative(side,space(4),side,space(4));
        line.setMinimumHeight(dp(host,48)+space(4));
        if(surface)rowBackground(host,line);
        else rowFeedback(host,line);
        line.setFocusable(true);
        line.addView(title,new LinearLayout.LayoutParams(0,WRAP,1f));
        target.addView(line);
        return line;
    }
    private Switch toggle(String title,boolean initial,Consumer<Boolean> change) {
        Switch control=switchView(host,title,initial);
        rowBackground(host,control);
        control.setPadding(space(12),0,space(12),0);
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
        layout.bottomMargin=UiSpacing.pxFor(c,4);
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

    private int space(int value){return spacing.px(host,value);}
}
