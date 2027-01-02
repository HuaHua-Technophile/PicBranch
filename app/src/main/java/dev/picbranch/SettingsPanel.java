package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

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
import android.os.SystemClock;
import android.provider.MediaStore;
import android.text.TextUtils;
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
import androidx.core.view.OneShotPreDrawListener;
import dev.picbranch.render.RenderChoices;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.SettingsSearchCatalog.Entry;
import dev.picbranch.SettingsSearchCatalog.Panel;
import dev.picbranch.ui.ReaderOptions;
import dev.picbranch.ui.ReaderSettings;
import dev.picbranch.ui.ReaderTapLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

final class SettingsPanel extends ScrollView {
    private static final int MATCH=ViewGroup.LayoutParams.MATCH_PARENT, WRAP=ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int CARD_GAP_DP=3;
    private static final int INLINE_CARD_VERTICAL_INSET_DP=4;
    /** Side gutter of a standalone settings card row; switches and their captions share it. */
    private static final float ROW_SIDE_INSET_DP=12f;
    private static final long CHOICE_MOTION_TIMEOUT_MS=1800;
    private record Setting(View view,FrameLayout slot,String title,String keywords,CharSequence description,
                           Supplier<String> collapsedValue,boolean resultNeedsTitle) {}
    private record Match(int score,Runnable add) {}
    private record ChoiceMotion(int group,int from,int to,long chosenAt) {}
    // Keep the first visible row aligned when a spacing change remeasures the content.
    // The pixel offset alone remains usable for saved states without a row anchor.
    private record ScrollPosition(int pixels,int row,int offset) {
        static final ScrollPosition TOP=new ScrollPosition(0,-1,0);

        static ScrollPosition read(Bundle state,String key){
            return state==null?TOP:new ScrollPosition(state.getInt(key),state.getInt(key+"Row",-1),
                    state.getInt(key+"Offset"));
        }

        void save(Bundle state,String key){
            state.putInt(key,pixels);
            state.putInt(key+"Row",row);
            state.putInt(key+"Offset",offset);
        }
    }
    private static final class Section {
        final TextView heading;
        final List<Setting> rows=new ArrayList<>();
        Section(TextView heading){this.heading=heading;}
    }
    private final BranchActivity host;
    private final UiSpacing spacing;
    private final Prefs prefs;
    private final ReaderOptions readerOptions;
    private final ExplorerDisplay explorerDisplay;
    private final RenderOptions renderOptions;
    private final SettingsSearchState searchState;
    private final SettingsSearchCatalog searchCatalog=new SettingsSearchCatalog();
    private final LinearLayout body,searchResults;
    private final View textEffectCard;
    private final SettingsDestinations destinations;
    private final String restoredDestination;
    private final Bundle restoredExplorerDraft;
    private final ScrollPosition restoredScroll;
    private boolean pendingRestore;
    private boolean restoringScroll;
    private final ChoiceMotion restoredChoiceMotion;
    private ChoiceMotion choiceMotion;
    private boolean choiceRebuildRequested;
    private final List<Section> sections=new ArrayList<>();
    private final List<FrameLayout> panelRows=new ArrayList<>();
    private final List<Runnable> searchUpdates=new ArrayList<>();
    private final List<Runnable> inlineUpdates=new ArrayList<>();
    private final SharedPreferences.OnSharedPreferenceChangeListener displayChanged=(prefs,key)->refreshInlineChoices();
    private final TextView noMatches;
    private SearchQuery query=new SearchQuery("");
    private Section currentSection;
    private ScrollPosition beforeSearch;
    private ScrollPosition restoredSearchScroll;
    private ScrollPosition queryScroll;
    private static final String SINGLE_TAP_CHOICE="singleTap";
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
    private TextView singleTapValue;
    private static final int FONT_FILE=131;
    private static final int BACKGROUND_PHOTO=132;
    private static final int BACKGROUND_TITLE=R.string.pb_settings_custom_background;
    private static final int FONT_TITLE=R.string.pb_settings_app_font;
    private static final String[] FONT_CODES={"system","serif","monospace","custom"};
    private static final int[] FONT_NAMES={R.string.pb_settings_font_system,R.string.pb_settings_font_serif,R.string.pb_settings_font_monospace,R.string.pb_settings_font_imported};
    private static final int[] FONT_ICONS={R.drawable.ic_font_system,R.drawable.ic_font_serif,R.drawable.ic_font_monospace,R.drawable.ic_settings_font_file};
    private static final int RESET_APP=R.string.pb_settings_reset_app;
    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener fontChanged=(p,k)->refreshFont();
    private void refreshFont(){
        refreshFontChoices();
        UiFonts.refresh(host.getWindow());
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        // A restored row offset must be measured in the selected typeface, not the system fallback.
        if(pendingRestore)UiFonts.refresh(host.getWindow());
        host.getSharedPreferences("interface-font",Context.MODE_PRIVATE).registerOnSharedPreferenceChangeListener(fontChanged);
        prefs.listen(displayChanged);
        explorerDisplay.listen(displayChanged);
        searchState.listen(displayChanged);
        TextEffect.listen(host,displayChanged);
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
        TextEffect.unlisten(host,displayChanged);
        if(activeDialog!=null)activeDialog.dismiss();
        super.onDetachedFromWindow();
    }

    SettingsPanel(BranchActivity host,Bundle state,Runnable homeChanged) {
        super(host);
        this.host=host;
        spacing=UiSpacing.get(host);
        prefs=new Prefs(host);
        readerOptions=new ReaderOptions(host);
        explorerDisplay=new ExplorerDisplay(host);
        renderOptions=new RenderOptions(host);
        destinations=new SettingsDestinations(host,prefs,renderOptions,homeChanged,this::refreshInlineChoices,this::updateAdjustmentsSummary);
        searchState=new SettingsSearchState(host);
        background=App.get(host).homeBackground();
        restoredScroll=ScrollPosition.read(state,"scroll");
        restoredChoiceMotion=state!=null && state.containsKey("choiceMotionGroup")?
                new ChoiceMotion(state.getInt("choiceMotionGroup"),state.getInt("choiceMotionFrom"),
                        state.getInt("choiceMotionTo"),0):null;
        restoredDestination=state==null?null:state.getString("destination");
        restoredExplorerDraft=state==null?null:state.getBundle("explorerDraft");
        if(state!=null && state.containsKey("filteredScroll"))restoredSearchScroll=ScrollPosition.read(state,"filteredScroll");
        pendingRestore=state!=null;
        setClipToPadding(false);
        body=column(host);
        body.setPadding(space(6),0,space(6),space(8));
        addView(body);
        searchResults=column(host);
        searchResults.setVisibility(GONE);
        body.addView(searchResults,MATCH,WRAP);
        String restore=state==null ? null : state.getString("choice");
        section(text(R.string.pb_settings_theme_and_background),R.drawable.ic_settings_appearance);
        addThemeModes();
        addThemeColors();
        addBackground();
        section(text(R.string.pb_settings_browsing),R.drawable.ic_home_grid);
        browsingCard(Panel.HOME,R.id.pb_home_browsing,restore,text(R.string.pb_settings_home_view),Prefs.HOME,
                new String[]{text(R.string.pb_settings_album_thumbnails),text(R.string.pb_settings_album_list)},prefs::home,value->{
            if(!value.equals(prefs.home())){prefs.setHome(value);homeChanged.run();}
        },prefs::homeColumns,prefs::homeDensity,text(R.string.pb_settings_alias_folder_index));
        browsingCard(Panel.EXPLORER,R.id.pb_explorer_browsing,restore,text(R.string.pb_settings_explorer_view),Prefs.GRID,
                new String[]{text(R.string.pb_settings_thumbnail_grid),text(R.string.pb_settings_file_list)},prefs::explorerGrid,
                prefs::setExplorerGrid,explorerDisplay::thumbnailColumns,explorerDisplay::density);
        section(text(R.string.pb_settings_viewer),R.drawable.ic_home_photos);
        panel(Panel.READER,restore);
        inlineStrip(text(R.string.pb_settings_orientation),new String[]{"auto","landscape","portrait"},new String[]{text(R.string.pb_settings_orientation_auto),text(R.string.pb_settings_landscape),text(R.string.pb_settings_portrait)},
                prefs::orientation,prefs::setOrientation,
                new int[]{R.drawable.ic_orientation_follow,R.drawable.ic_orientation_landscape,R.drawable.ic_orientation_portrait},
                text(R.string.pb_settings_follow_system),text(R.string.pb_settings_alias_portrait),text(R.string.pb_settings_alias_landscape));
        addSingleTapShortcut(restore);
        Switch shuffle=switchView(host,text(R.string.pb_settings_shuffle_pages),readerOptions.random());
        rowBackground(shuffle);
        body.addView(shuffle);
        // Search already exposes the reader switch, including its retired aliases.
        panelRows.add(settingSlot(shuffle));
        shuffle.setOnCheckedChangeListener((v,checked)->{
            if(checked!=readerOptions.random())readerOptions.put("random",checked);
        });
        inlineUpdates.add(()->shuffle.setChecked(readerOptions.random()));
        toggle(text(R.string.pb_settings_remember_rotation),prefs.rememberRotation(),prefs::setRememberRotation);
        adjustmentsValue=subtitle("");
        LinearLayout line=summaryRow(panelTitle(Panel.ADJUSTMENTS),adjustmentsValue);
        inlineUpdates.add(this::updateAdjustmentsSummary);
        updateAdjustmentsSummary();
        line.setOnClickListener(v->openPanel(Panel.ADJUSTMENTS));
        panelRows.add(settingSlot(line));
        if(Panel.ADJUSTMENTS.name().equals(restore))reopen=line;
        panel(Panel.RENDER,restore);
        section(text(R.string.pb_settings_interface_and_performance),R.drawable.ic_settings_performance);
        addFontChoices();
        addFontSizeSlider();
        UiSpacing[] spacings=UiSpacing.values();
        interfaceChoice(R.string.pb_settings_interface_spacing,spacings,UiSpacing::label,()->UiSpacing.get(host),
                option->UiSpacing.set(host,option),index->InterfaceChoicePreview.spacing(host,spacings[index]),
                text(R.string.pb_settings_alias_page_margins),text(R.string.pb_settings_alias_global_margins),text(R.string.pb_settings_alias_density),text(R.string.pb_settings_alias_padding),text(R.string.pb_settings_alias_comfortable),text(R.string.pb_settings_alias_wide_spacing));
        Switch favorites=toggle(text(R.string.pb_include_favorites),prefs.includeFavorites(),
                prefs::setIncludeFavorites,text(R.string.pb_favorites));
        inlineUpdates.add(()->favorites.setChecked(prefs.includeFavorites()));
        Switch dockLabels=toggle(text(R.string.pb_settings_home_navigation_labels),prefs.homeNavigationLabels(),
                prefs::setHomeNavigationLabels,text(R.string.pb_settings_alias_home_navigation_labels));
        inlineUpdates.add(()->dockLabels.setChecked(prefs.homeNavigationLabels()));
        Switch privacy=toggle(text(Build.VERSION.SDK_INT>=33?R.string.hide_recents:R.string.hide_recents_legacy),
                prefs.hideRecents(),prefs::hideRecents,text(R.string.recents_alias));
        inlineUpdates.add(()->privacy.setChecked(prefs.hideRecents()));
        LinearLayout threads=SettingsSlider.row(host,text(R.string.pb_settings_scan_threads),1,4,prefs.scanThreads(),prefs::setScanThreads);
        rowBackground(threads);
        body.addView(threads);
        inlineUpdates.add(()->SettingsSlider.sync(threads,prefs.scanThreads()));
        searchable(threads,text(R.string.pb_settings_scan_threads),
                text(R.string.pb_settings_alias_worker_threads),text(R.string.pb_settings_alias_scan_concurrency));
        textEffectCard=addTextEffect();
        TextView authorTitle=label(host,text(R.string.pb_feedback),16,R.color.pb_text);
        SettingsIcons.action(authorTitle,R.drawable.ic_feedback);
        LinearLayout author=row(authorTitle);
        author.addView(panelChevron());
        searchable(author,text(R.string.pb_feedback),"PicBranch");
        author.setOnClickListener(v->showFeedback());
        TextView resetTitle=label(host,text(RESET_APP),16,R.color.pb_text);
        SettingsIcons.action(resetTitle,R.drawable.ic_explorer_refresh);
        LinearLayout reset=row(resetTitle);
        ((LinearLayout.LayoutParams)reset.getLayoutParams()).topMargin=space(8);
        reset.addView(panelChevron());
        searchable(reset,text(RESET_APP),SettingsDefaults.label(),text(R.string.pb_settings_alias_restore_settings),text(R.string.pb_settings_alias_reset_short),text(R.string.pb_settings_alias_global_settings));
        reset.setOnClickListener(v->confirmReset());
        currentSection=new Section(null);
        sections.add(currentSection);
        addAppLanguage();
        noMatches=label(host,text(R.string.pb_settings_no_matches),14,R.color.pb_secondary);
        noMatches.setPadding(space(12),space(8),space(12),space(8));
        noMatches.setBackground(GlassPane.panel(noMatches,12));
        CompactShadow.lift(noMatches,12);
        noMatches.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        noMatches.setVisibility(GONE);
        body.addView(noMatches,MATCH,WRAP);
    }

    void search(String text){
        SearchQuery next=new SearchQuery(text);
        if(query.sameAs(next))return;
        if(query.isEmpty())beforeSearch=pendingRestore?restoredScroll:queryScroll==null?scrollPosition(body):queryScroll;
        query=next;
        boolean found=showSearchResults(next);
        for(Section section:sections){
            if(section.heading!=null)section.heading.setVisibility(next.isEmpty()?VISIBLE:GONE);
            for(Setting row:section.rows)row.slot().setVisibility(next.isEmpty()?VISIBLE:GONE);
        }
        for(FrameLayout panelRow:panelRows)panelRow.setVisibility(next.isEmpty()?VISIBLE:GONE);
        noMatches.setVisibility(found || next.isEmpty()?GONE:VISIBLE);
        ScrollPosition filteredScroll=pendingRestore && restoredSearchScroll!=null?restoredSearchScroll:ScrollPosition.TOP;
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
            String group=section.heading==null?"":section.heading.getText().toString();
            for(Setting row:section.rows){
                int score=SettingsSearchCatalog.score(ranked,row.title(),row.keywords(),group);
                // An existing query may use the previous language's caption after a locale change.
                if(score<0 && restoringChangedSetting(row))score=0;
                if(score>=0)matches.add(new Match(score,()->addPrimaryResult(row,group)));
            }
        }
        for(Entry entry:searchCatalog.all()){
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
        if(setting.collapsedValue()!=null && !restoringChangedSetting(setting)){
            String detail=group+" · "+setting.collapsedValue().get();
            LinearLayout title=column(host);
            title.addView(label(host,setting.title(),16,R.color.pb_text),MATCH,WRAP);
            title.addView(subtitle(detail),MATCH,WRAP);
            LinearLayout line=row(searchResults,title);
            line.addView(panelChevron());
            line.setContentDescription(text(R.string.pb_settings_control_desc,setting.title(),detail));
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
            compactChoiceHeading(DisplayChoiceRow.heading(block,setting.title()));
        }
        mountPrimaryResult(setting,group,block);
    }

    private boolean restoringChangedSetting(Setting setting){
        return pendingRestore && restoredChoiceMotion!=null
                && setting.title().equals(text(restoredChoiceMotion.group()));
    }

    private void mountPrimaryResult(Setting setting,String group,LinearLayout block){
        setting.slot().removeView(setting.view());
        block.addView(setting.view(),MATCH,WRAP);
        TextView path=subtitle(text(RESET_APP).equals(setting.title())?text(R.string.pb_settings_alias_global_settings):group);
        int side=setting.resultNeedsTitle()?0:space(12);
        path.setPaddingRelative(side,0,side,space(7));
        block.addView(path,MATCH,WRAP);
        if(setting.view() instanceof Switch){
            setting.view().setContentDescription(text(R.string.pb_settings_control_desc,setting.title(),group));
            path.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
    }

    private void addDestinationResult(Entry entry){
        RenderChoices choice=entry.directChoice();
        if(choice!=null){
            addChoiceResult(entry,choice);
            return;
        }
        boolean shade=entry.titleId()==R.string.pb_settings_thumbnail_shade;
        boolean dependsOnOverlay=shade && entry.panel()==Panel.EXPLORER;
        SettingsSearchState.Toggle binding=searchState.toggle(entry);
        if(binding!=null || dependsOnOverlay){
            LinearLayout block=searchCard(true);
            android.widget.CompoundButton toggle;
            if(shade){
                toggle=DisplayFieldOptions.shadeCheck(host,false);
                toggle.setPaddingRelative(space(12),0,space(12),0);
            }else toggle=switchView(host,entry.title(),binding.read().getAsBoolean());
            toggle.setOnCheckedChangeListener((view,checked)->{
                var current=searchState.toggle(entry);
                if(current!=null && checked!=current.read().getAsBoolean())current.write().accept(checked);
            });
            block.addView(toggle,MATCH,WRAP);
            TextView path=subtitle("");
            path.setPadding(space(12),0,space(12),space(7));
            path.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            block.addView(path,MATCH,WRAP);
            searchUpdates.add(()->{
                // A display dialog can move the caption above or below the photo while search stays open.
                var current=dependsOnOverlay?searchState.toggle(entry):binding;
                block.setVisibility(current==null?GONE:VISIBLE);
                if(current==null)return;
                String subtitle=resultPath(entry);
                path.setText(subtitle);
                toggle.setContentDescription(text(R.string.pb_settings_control_desc,entry.title(),subtitle));
                toggle.setChecked(current.read().getAsBoolean());
            });
            if(!dependsOnOverlay)return;
            addLinkedResult(entry,toggle);
            return;
        }
        addLinkedResult(entry,null);
    }

    private void addLinkedResult(Entry entry,View alternate){
        TextView path=subtitle("");
        LinearLayout text=column(host);
        TextView title=entry.panelLink()?panelTitle(entry.panel()):label(host,entry.title(),16,R.color.pb_text);
        text.addView(title,MATCH,WRAP);
        text.addView(path,MATCH,WRAP);
        LinearLayout line=row(searchResults,text);
        line.addView(panelChevron());
        line.setOnClickListener(view->openSearchResult(entry,line,null,alternate));
        searchUpdates.add(()->{
            String subtitle=resultPath(entry);
            if(alternate!=null){
                line.setVisibility(explorerDisplay.thumbnailOverlay()?GONE:VISIBLE);
                if(line.getVisibility()==GONE)return;
            }
            SettingsSearchState.Detail detail=searchState.describe(entry,resultGrid(entry));
            if(!detail.value().isEmpty())subtitle+=" · "+detail.value();
            path.setText(subtitle);
            line.setContentDescription(text(R.string.pb_settings_control_desc,entry.title(),subtitle));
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
        if(surface)cardSurface(block);
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(MATCH,WRAP);
        layout.bottomMargin=space(CARD_GAP_DP);
        searchResults.addView(block,layout);
        return block;
    }

    private TextView subtitle(String text){return label(host,text,13,R.color.pb_secondary);}

    private void updateSearchResults(){for(Runnable update:searchUpdates)update.run();}

    private String resultPath(Entry entry){
        String path=entry.panelLink()?entry.panel().section():entry.panel().title();
        if(entry.group()!=null && !entry.group().isEmpty() && !entry.title().equals(entry.group()))path+=" › "+entry.group();
        if(entry.panel()==Panel.HOME || entry.panel()==Panel.EXPLORER){
            path+=(entry.group()==null || entry.group().isEmpty()?" › ":" · ")+(resultGrid(entry)?text(R.string.pb_settings_thumbnails):text(R.string.pb_settings_details));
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
        openSearchResult(entry,returnFocus,draft,null);
    }

    private void openSearchResult(Entry entry,View returnFocus,Bundle draft,View alternate){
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
        openChoice=entry.panel().name();
        openDestination=entry.key();
        AlertDialog dialog=destinations.open(entry.panel(),grid,draft);
        activeDialog=dialog;
        dialog.setOnDismissListener(closed->{
            onPanelDismissed(dialog);
            updateSingleTapSummary();
            updateSearchResults();
            restoreResultFocus(alternate!=null && alternate.isShown()?alternate:returnFocus);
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

    private ScrollPosition scrollPosition(LinearLayout rows){
        int pixels=getScrollY();
        int edge=pixels-contentOrigin(rows);
        for(int i=0;i<rows.getChildCount();i++){
            View row=rows.getChildAt(i);
            if(row.getVisibility()==VISIBLE && row.getBottom()>edge)
                return new ScrollPosition(pixels,i,edge-row.getTop());
        }
        return new ScrollPosition(pixels,-1,0);
    }

    private int contentOrigin(LinearLayout rows){
        return body.getTop()+(rows==body?0:rows.getTop())-getPaddingTop();
    }

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        super.onLayout(changed,left,top,right,bottom);
        boolean firstLayout=pendingRestore;
        if(!firstLayout && queryScroll==null)return;
        pendingRestore=false;
        ScrollPosition restore=queryScroll==null?restoredScroll:queryScroll;
        queryScroll=null;
        LinearLayout rows=query.isEmpty()?body:searchResults;
        View row=rows.getChildAt(restore.row());
        int pixels=row!=null && row.getVisibility()==VISIBLE && row.getHeight()>0?
                contentOrigin(rows)+row.getTop()+Math.min(restore.offset(),row.getHeight()-1):restore.pixels();
        restoringScroll=true;
        scrollTo(0,pixels);
        restoringScroll=false;
        if(firstLayout && restoredDestination!=null){
            Entry entry=searchCatalog.byKey(restoredDestination);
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
        ScrollPosition position=!query.isEmpty()?beforeSearch:queryScroll!=null?queryScroll:
                pendingRestore?restoredScroll:scrollPosition(body);
        position.save(out,"scroll");
        if(!query.isEmpty())(queryScroll==null?scrollPosition(searchResults):queryScroll).save(out,"filteredScroll");
        // The platform can apply a language preference without recreating this activity.
        if(choiceMotion!=null && SystemClock.elapsedRealtime()-choiceMotion.chosenAt()<=CHOICE_MOTION_TIMEOUT_MS){
            out.putInt("choiceMotionGroup",choiceMotion.group());
            out.putInt("choiceMotionFrom",choiceMotion.from());
            out.putInt("choiceMotionTo",choiceMotion.to());
        }
    }
    void dispose(){
        fontIo.shutdown();
        if(activeDialog!=null)activeDialog.dismiss();
    }

    private int ink(int color){return Appearance.color(host,color);}
    private void updateSingleTapSummary(){
        String value=ReaderTapLayout.of(readerOptions.single()).label();
        if(!value.contentEquals(singleTapValue.getText()))singleTapValue.setText(value);
    }

    private static final FeedbackSession feedback = new FeedbackSession();

    private void showFeedback(){
        openChoice=null;openDestination=null;
        AlertDialog.Builder builder=Appearance.dialog(host).setTitle(text(R.string.pb_feedback));
        LinearLayout body=column(builder.getContext());
        body.setPaddingRelative(space(22),space(8),space(22),space(8));
        body.addView(label(host,text(R.string.pb_fb_notice),14,R.color.pb_secondary),MATCH,WRAP);
        EditText input=new EditText(builder.getContext());
        input.setId(android.R.id.edit);
        input.setHint(text(R.string.pb_fb_hint));
        input.setTextColor(Appearance.color(host,R.color.pb_text));
        input.setHintTextColor(Appearance.color(host,R.color.pb_secondary));
        input.setMinLines(4);input.setMaxLines(8);
        input.setGravity(Gravity.TOP|Gravity.START);
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        // Preserve pasted drafts. LengthFilter would silently truncate supplementary characters.
        body.addView(input,MATCH,WRAP);
        android.widget.CheckBox attach=new android.widget.CheckBox(builder.getContext());
        attach.setText(text(R.string.pb_fb_attach));
        attach.setTextColor(Appearance.color(host,R.color.pb_text));
        attach.setMinHeight(dp(host,48));
        body.addView(attach,MATCH,WRAP);
        TextView preview=label(host,"",13,R.color.pb_secondary);
        preview.setTypeface(Typeface.MONOSPACE);
        preview.setTextDirection(View.TEXT_DIRECTION_LTR);
        preview.setVisibility(View.GONE);
        TextView state=label(host,"",14,R.color.pb_secondary);
        state.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(state,MATCH,WRAP);
        body.addView(preview,MATCH,WRAP);
        ScrollView scroll=new ScrollView(builder.getContext());
        scroll.addView(body,MATCH,WRAP);
        AlertDialog dialog=builder.setView(scroll).setNegativeButton(text(R.string.pb_fb_close),null)
                .setPositiveButton(text(R.string.pb_fb_send),null).create();
        activeDialog=dialog;
        dialog.show();
        Appearance.styleSettingsDialog(host,dialog);
        Button send=dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        class Draft {
            String events="",content="";
            void update(){
                String value=input.getText().toString();
                boolean include=attach.isChecked();
                content=AuthorFeedback.compose(value,include,events,Build.VERSION.SDK_INT);
                preview.setVisibility(include?View.VISIBLE:View.GONE);
                if(include){
                    preview.setText(events.isEmpty()?text(R.string.pb_fb_empty):
                            content.isEmpty()?text(R.string.pb_fb_space):
                            content.substring(AuthorFeedback.normalize(value).length()).trim());
                }
                send.setEnabled(!feedback.pending() && AuthorFeedback.canSend(content));
                String measured=include && !content.isEmpty()?content:value;
                state.setText(AuthorFeedback.tooManyLinks(measured)?text(R.string.pb_fb_links):
                        text(R.string.pb_reader_page_counter,AuthorFeedback.length(measured),AuthorFeedback.LIMIT));
            }
        }
        Draft draft=new Draft();
        send.setEnabled(false);
        attach.setOnCheckedChangeListener((button,checked)->{
            draft.events=checked?Diagnostics.snapshot():"";
            draft.update();
        });
        input.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence value,int start,int count,int after){}
            public void onTextChanged(CharSequence value,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable value){
                draft.update();
            }
        });
        boolean[] submittedHere={false};
        FeedbackSession.Listener listener=result->{
            if(!dialog.isShowing() || host.isDestroyed() || host.isFinishing())return false;
            attach.setEnabled(!feedback.pending());
            if(!feedback.pending() && !submittedHere[0] && (input.length()>0 || attach.isChecked())){
                input.setEnabled(true);
                draft.update();
                return false;
            }
            if(result==R.string.pb_fb_sent && submittedHere[0]){
                dialog.dismiss();
                Toast.makeText(host,text(result),Toast.LENGTH_LONG).show();
            }else{
                if(!feedback.pending())submittedHere[0]=false;
                input.setEnabled(!feedback.pending());
                send.setEnabled(!feedback.pending() && AuthorFeedback.canSend(draft.content));
                state.setText(text(result));
            }
            return true;
        };
        dialog.setOnDismissListener(current->{
            feedback.detach(listener);
            if(activeDialog==dialog)activeDialog=null;
        });
        feedback.attach(listener);
        android.content.Context app=host.getApplicationContext();
        android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());
        send.setOnClickListener(v->{
            if(feedback.pending())return;
            submittedHere[0]=true;
            if(!feedback.submit(draft.content,
                content->AuthorFeedback.send(app,content),
                task->new Thread(task,"PicBranch-feedback").start(),main::post))submittedHere[0]=false;
        });
    }

    private void confirmReset(){
        openChoice=null;openDestination=null;
        AlertDialog.Builder builder=Appearance.dialog(host).setTitle(text(RESET_APP));
        LinearLayout summary=column(builder.getContext());
        summary.setPaddingRelative(space(24),space(4),space(24),space(16));
        resetGroup(summary,R.string.pb_visual_reset_group,R.drawable.ic_explorer_refresh,
                text(R.string.pb_settings_reset_app_explanation)+" "+text(R.string.pb_visual_reset_home_sort));
        resetGroup(summary,R.string.pb_visual_keep_group,R.drawable.ic_visual_keep,
                text(R.string.pb_settings_reset_retained)+" "+text(R.string.pb_visual_keep_home_photo_sort));
        ScrollView scroll=new ScrollView(builder.getContext());
        scroll.addView(summary,MATCH,WRAP);
        AlertDialog dialog=builder.setView(scroll)
                .setNegativeButton(text(R.string.pb_action_cancel),null).setPositiveButton(SettingsDefaults.label(),(current,button)->{
                    SettingsDefaults.resetAll(host,background);
                    boolean changed=AppLanguage.set(host,"");
                    if(!changed || android.os.Build.VERSION.SDK_INT<33)host.recreate();
                }).create();
        activeDialog=dialog;
        dialog.setOnDismissListener(current->{if(activeDialog==dialog)activeDialog=null;});
        dialog.show();
        Appearance.styleSettingsDialog(host,dialog);
    }

    private static void resetGroup(LinearLayout summary,int title,int icon,String detail){
        DisplayChoiceRow.panelHeading(summary,text(title),icon);
        summary.addView(label(summary.getContext(),detail,15,R.color.pb_text),MATCH,WRAP);
    }
    private void addBackground() {
        LinearLayout card=inlineCard(INLINE_CARD_VERTICAL_INSET_DP);
        LinearLayout heading=new LinearLayout(host);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(heading,MATCH,WRAP);
        LinearLayout title=column(host);
        heading.addView(title,new LinearLayout.LayoutParams(0,WRAP,1));
        DisplayChoiceRow.heading(title,text(BACKGROUND_TITLE),R.drawable.ic_home_photos)
                .setPaddingRelative(0,0,space(8),0);
        backgroundPick=inlineAction(heading,text(R.string.pb_settings_choose_image),this::chooseBackground);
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
        backgroundReset=inlineAction(card,SettingsDefaults.label(),background::reset);
        ((LinearLayout.LayoutParams)backgroundReset.getLayoutParams()).gravity=Gravity.END;
        backgroundReset.setVisibility(GONE);
        searchable(card,text(BACKGROUND_TITLE),text(R.string.pb_settings_alias_home_background),text(R.string.pb_settings_alias_wallpaper),text(R.string.pb_settings_choose_image),text(R.string.pb_settings_replace_image));
    }

    private void addThemeColors(){
        int titleId=R.string.pb_settings_accent_color;
        String title=text(titleId);
        LinearLayout card=inlineCard(INLINE_CARD_VERTICAL_INSET_DP);
        compactChoiceHeading(DisplayChoiceRow.heading(card,title));
        List<String> values=Arrays.asList(Appearance.ACCENTS);
        Supplier<String> selected=()->Appearance.accent(host);
        String[] names=Appearance.accentNames();
        RadioGroup options=InlineChoice.addPalette(card,names,values.indexOf(selected.get()),
                i->accentDot(Appearance.ACCENTS[i]));
        bindInlineChoices(options,title,values,names,selected,code->{
            Appearance.accent(host,code);
            rebuildForChoice();
        },titleId);
        searchable(card,title,()->names[Math.max(0,values.indexOf(selected.get()))],names);
    }

    private Drawable accentDot(String code){
        GradientDrawable dot=new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(Appearance.accentColor(host,code));
        int size=dp(host,20);
        dot.setSize(size,size);
        return dot;
    }

    private void refreshBackground() {
        boolean custom = background.hasImage();
        boolean busy = background.busy();
        backgroundPreview.setVisibility(custom ? VISIBLE : GONE);
        background.show(backgroundPreview);
        backgroundPick.setText(busy ? text(R.string.pb_settings_processing) : custom ? text(R.string.pb_settings_replace_image) : text(R.string.pb_settings_choose_image));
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
        chooseDocument("image/*",BACKGROUND_PHOTO,text(R.string.pb_settings_image_picker_unavailable));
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
        if(panel.name().equals(restore))reopen=line;
        return line;
    }

    private TextView panelTitle(Panel panel){
        TextView title=label(host,panel.title(),16,R.color.pb_text);
        SettingsIcons.action(title,SettingsDestinations.icon(panel));
        return title;
    }

    private TextView panelChevron(){
        // Same affordance as DialogChoice: one vector, one size, one tint rule.
        TextView arrow=label(host,"",20,R.color.pb_secondary);
        SettingsIcons.trailing(arrow,R.drawable.ic_chevron_right);
        arrow.setPaddingRelative(space(8),0,0,0);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return arrow;
    }

    private LinearLayout summaryRow(TextView title,TextView summary){
        LinearLayout labels=column(host);
        labels.addView(title,MATCH,WRAP);
        summary.setPaddingRelative(title.getCompoundPaddingStart(),0,0,0);
        labels.addView(summary,MATCH,WRAP);
        LinearLayout line=row(body,labels);
        line.addView(panelChevron());
        return line;
    }

    private void openPanel(Panel panel){
        openPanel(panel,null);
    }

    private void openPanel(Panel panel,Bundle draft){
        openChoice=panel.name();openDestination=null;
        AlertDialog dialog=destinations.open(panel,null,draft);
        activeDialog=dialog;
        dialog.setOnDismissListener(closed->onPanelDismissed(dialog));
    }

    private void onPanelDismissed(AlertDialog dialog){
        destinations.dismissed(dialog);
        if(activeDialog==dialog){activeDialog=null;openChoice=null;openDestination=null;}
    }

    private void updateAdjustmentsSummary(){
        String summary=renderOptions.hasAdjustments()?text(R.string.pb_settings_adjusted):text(R.string.pb_settings_unadjusted);
        if(!summary.contentEquals(adjustmentsValue.getText()))adjustmentsValue.setText(summary);
    }

    private View addTextEffect(){
        LinearLayout card=inlineCard(0);
        TextEffectSettings editor=new TextEffectSettings(card);
        inlineUpdates.add(editor::refresh);
        searchable(card,text(R.string.pb_settings_global_text_effect),
                text(R.string.pb_settings_alias_global_text_effect),text(R.string.pb_settings_global_text_effect_mode),
                text(R.string.pb_settings_thumbnail_text_effect),text(R.string.pb_settings_alias_thumbnail_text_effect),
                text(R.string.pb_settings_thumbnail_text_strength),text(R.string.pb_settings_alias_thumbnail_text_strength),
                String.join(" ",TextEffectSettings.modeLabels()),String.join(" ",TextEffectSettings.levelLabels()));
        return card;
    }

    void revealTextEffect(){
        OneShotPreDrawListener.add(this,()->{
            if(textEffectCard.getParent() instanceof FrameLayout slot && slot.getParent()==body)
                scrollTo(0,contentOrigin(body)+slot.getTop());
        });
    }
    private void addAppLanguage(){
        String title=text(R.string.pb_language_title);
        String[] labels=AppLanguage.AUTONYMS.clone();
        labels[0]=text(R.string.pb_language_system);
        LinearLayout card=inlineCard(INLINE_CARD_VERTICAL_INSET_DP);
        card.setPaddingRelative(space(8),card.getPaddingTop(),space(8),card.getPaddingBottom());
        ((LinearLayout.LayoutParams)card.getLayoutParams()).topMargin=space(8);
        List<String> codes=Arrays.asList(AppLanguage.TAGS);
        Supplier<String> selected=()->AppLanguage.selectedOption(host);
        RadioGroup options=InlineChoice.addCompactGrid(card,title,labels,codes.indexOf(selected.get()));
        TextView heading=(TextView)card.getChildAt(0);
        compactChoiceHeading(heading);
        SettingsIcons.action(heading,R.drawable.ic_settings_language);
        bindInlineChoices(options,title,codes,labels,selected,value->{
            if(AppLanguage.set(host,value) && Build.VERSION.SDK_INT<33)rebuildForChoice();
        },R.string.pb_language_title);
        searchable(card,title,choiceKeywords(labels,new String[]{text(R.string.pb_language_aliases),
                text(R.string.pb_settings_follow_system)}));
    }

    private void addThemeModes(){
        int titleId=R.string.pb_settings_theme;
        Supplier<String> current=()->Appearance.mode(host);
        int[] icons={R.drawable.ic_theme_system,R.drawable.ic_theme_light,R.drawable.ic_theme_dark,R.drawable.ic_theme_black};
        inlineStrip(text(titleId),Appearance.MODES,Appearance.modeNames(),current,value->{
            Appearance.mode(host,value);
            rebuildForChoice();
        },icons,titleId,text(R.string.pb_settings_system_accent),text(R.string.pb_settings_alias_pure_black));
    }

    private void addFontChoices(){
        fontOptions=inlineCard(INLINE_CARD_VERTICAL_INSET_DP);
        refreshFontChoices();
        searchable(fontOptions,text(FONT_TITLE),text(R.string.pb_settings_import_font),text(R.string.pb_settings_import_font_action),
                text(R.string.pb_settings_font_system),text(R.string.pb_settings_follow_system),text(R.string.pb_settings_font_serif),
                text(R.string.pb_settings_font_monospace),text(R.string.pb_settings_font_import_success),"TTF","OTF","TTC");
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
        String[] labels=Arrays.stream(FONT_NAMES,0,count).mapToObj(id->text(id)).toArray(String[]::new);
        Button importFont=inlineAction(text(R.string.pb_settings_import_font_action),
                ()->chooseDocument("*/*",FONT_FILE,text(R.string.pb_settings_file_picker_unavailable)));
        importFont.setId(R.id.pb_settings_import_font_action);
        importFont.setTextSize(13);
        importFont.setSingleLine(true);
        importFont.setEllipsize(TextUtils.TruncateAt.END);
        importFont.setMinimumWidth(dp(host,48));
        importFont.setMinWidth(dp(host,48));
        importFont.setPadding(space(6),space(3),space(6),space(3));
        importFont.setContentDescription(text(R.string.pb_settings_import_font));
        importFont.setTooltipText(text(R.string.pb_settings_import_font_formats));
        SettingsIcons.compactCenteredAction(importFont,R.drawable.ic_settings_font_file);
        fontChoices=InlineChoice.addHorizontal(fontOptions,text(FONT_TITLE),labels,selected,importFont);
        for(int i=0;i<count;i++){
            String code=FONT_CODES[i];
            TextView option=(TextView)fontChoices.getChildAt(i);
            SettingsIcons.compactCenteredAction(option,FONT_ICONS[i]);
            String description=i==0?text(R.string.pb_settings_follow_system):i==3?text(R.string.pb_settings_font_import_success):labels[i];
            option.setContentDescription(text(R.string.pb_settings_control_desc,text(FONT_TITLE),description));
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
                        Toast.makeText(host,text(R.string.pb_settings_font_import_failed),Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void section(String name,int icon) {
        EffectText v=new EffectText(host);
        v.setText(name);
        v.setTextSize(14);
        v.setTextColor(ink(R.color.pb_secondary));
        v.setEffectSurface(EffectText.Surface.WALLPAPER);
        v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        // The shared header inset already separates the first section from the toolbar.
        v.setPaddingRelative(space(10),sections.isEmpty()?0:space(12),0,space(3));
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
        inlineStrip(title,codes,names,get,set,icons,0,aliases);
    }

    private void inlineStrip(String title,String[] codes,String[] names,Supplier<String> get,
                             Consumer<String> set,int[] icons,int rebuildingGroup,String... aliases){
        IntFunction<Drawable> previews=icons==null?null:i->{
            Drawable icon=host.getDrawable(icons[i]).mutate();
            icon.setTint(ink(R.color.pb_text));
            return icon;
        };
        inlineIllustratedStrip(title,codes,names,get,set,previews,rebuildingGroup,aliases);
    }

    private void inlineIllustratedStrip(String title,String[] codes,String[] names,Supplier<String> get,
                                       Consumer<String> set,IntFunction<Drawable> previews,int rebuildingGroup,String... aliases){
        LinearLayout card=inlineCard(INLINE_CARD_VERTICAL_INSET_DP);
        List<String> values=Arrays.asList(codes);
        RadioGroup options=InlineChoice.addHorizontal(card,title,names,values.indexOf(get.get()),previews,null);
        bindInlineChoices(options,title,values,names,get,set,rebuildingGroup);
        searchable(card,title,choiceKeywords(names,aliases));
    }

    private void addFontSizeSlider(){
        InterfaceFontSize[] sizes=InterfaceFontSize.values();
        String title=text(R.string.pb_settings_app_font_size);
        String[] labels=Arrays.stream(sizes).map(size->size.measurement(host)).toArray(String[]::new);
        LinearLayout row=SettingsSlider.row(host,title,1,sizes.length,InterfaceFontSize.get(host).ordinal()+1,
                level->labels[level-1],null,level->InterfaceFontSize.set(host,sizes[level-1]));
        SettingsSlider.onSettled(row,this::rebuildForChoice);
        rowBackground(row);
        body.addView(row);
        inlineUpdates.add(()->SettingsSlider.sync(row,InterfaceFontSize.get(host).ordinal()+1));
        searchable(row,title,text(R.string.pb_settings_alias_global_font_size),text(R.string.pb_settings_alias_app_font_size),
                text(R.string.pb_settings_alias_text_size),text(R.string.pb_settings_size_small),
                text(R.string.pb_settings_size_medium),text(R.string.pb_settings_size_large));
    }

    private <E extends Enum<E>> void interfaceChoice(int title,E[] values,Function<E,String> label,
                                                    Supplier<E> current,Consumer<E> save,
                                                    IntFunction<Drawable> previews,String... aliases){
        List<String> codes=Arrays.asList(Arrays.stream(values).map(Enum::name).toArray(String[]::new));
        String[] names=Arrays.stream(values).map(label).toArray(String[]::new);
        String heading=text(title);
        LinearLayout card=inlineCard(INLINE_CARD_VERTICAL_INSET_DP);
        // Keep the setting name anchored when long translations scroll to the selected option.
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        TextView labelView=DisplayChoiceRow.heading(card,heading);
        labelView.setSingleLine(true);
        labelView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        labelView.setPaddingRelative(0,0,space(8),0);
        labelView.setMaxWidth(Math.round(getResources().getDisplayMetrics().widthPixels*.42f));
        LinearLayout choices=column(host);
        card.addView(choices,new LinearLayout.LayoutParams(0,-2,1));
        RadioGroup options=InlineChoice.addHorizontal(choices,null,names,codes.indexOf(current.get().name()),previews,null);
        bindInlineChoices(options,heading,codes,names,()->current.get().name(),code->{
            E before=current.get();
            E next=Enum.valueOf(before.getDeclaringClass(),code);
            save.accept(next);
            rebuildForChoice();
        },title);
        searchable(card,heading,choiceKeywords(names,aliases));
    }

    private void bindInlineChoices(RadioGroup options,String title,List<String> values,String[] names,
                                   Supplier<String> get,Consumer<String> set){
        bindInlineChoices(options,title,values,names,get,set,0);
    }

    private void bindInlineChoices(RadioGroup options,String title,List<String> values,String[] names,
                                   Supplier<String> get,Consumer<String> set,int rebuildingGroup){
        for(int i=0;i<names.length;i++){
            View option=options.getChildAt(i);
            option.setContentDescription(text(R.string.pb_settings_control_desc,title,names[i]));
            int index=i;
            String code=values.get(i);
            option.setOnClickListener(v->{
                int previous=values.indexOf(get.get());
                if(previous==index)return;
                if(rebuildingGroup!=0 && previous>=0)
                    choiceMotion=new ChoiceMotion(rebuildingGroup,previous,index,SystemClock.elapsedRealtime());
                set.accept(code);
            });
        }
        inlineUpdates.add(()->{
            int index=values.indexOf(get.get());
            if(index>=0)options.check(options.getChildAt(index).getId());
        });
        if(restoredChoiceMotion!=null && rebuildingGroup==restoredChoiceMotion.group()
                && options instanceof AnimatedRadioGroup animated){
            OneShotPreDrawListener.add(this,()->{
                View target=options.getChildAt(restoredChoiceMotion.to());
                if(target!=null && target.isShown() && target.getId()==options.getCheckedRadioButtonId())
                    animated.replaySelectionFrom(restoredChoiceMotion.from());
            });
        }
    }

    private void rebuildForChoice(){
        if(choiceRebuildRequested || host.isFinishing() || host.isDestroyed())return;
        choiceRebuildRequested=true;
        host.recreate();
    }

    private static String[] choiceKeywords(String[] names,String[] aliases){
        String[] keywords=Arrays.copyOf(names,names.length+aliases.length);
        System.arraycopy(aliases,0,keywords,names.length,aliases.length);
        return keywords;
    }

    private LinearLayout inlineCard(int topInsetDp){
        LinearLayout card=column(host);
        card.setPadding(space(12),space(topInsetDp),space(12),space(INLINE_CARD_VERTICAL_INSET_DP));
        cardSurface(card);
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(MATCH,WRAP);
        layout.bottomMargin=space(CARD_GAP_DP);
        body.addView(card,layout);
        return card;
    }

    private void compactChoiceHeading(TextView heading){
        heading.setPaddingRelative(heading.getPaddingStart(),0,heading.getPaddingEnd(),space(3));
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

    private void addSingleTapShortcut(String restore){
        TextView title=label(host,text(R.string.pb_settings_single_tap_regions),16,R.color.pb_text);
        SettingsIcons.action(title,R.drawable.ic_settings_touch);
        singleTapValue=subtitle("");
        LinearLayout line=summaryRow(title,singleTapValue);
        updateSingleTapSummary();
        inlineUpdates.add(this::updateSingleTapSummary);
        line.setOnClickListener(v->showChoice(SINGLE_TAP_CHOICE,
                ReaderSettings.singleTapChoice(host,readerOptions,this::updateSingleTapSummary)));
        panelRows.add(settingSlot(line));
        if(SINGLE_TAP_CHOICE.equals(restore))reopen=line;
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
        line.setMinimumHeight(dp(host,48));
        if(surface)rowBackground(line);
        else rowFeedback(host,line);
        line.setFocusable(true);
        line.addView(title,new LinearLayout.LayoutParams(0,WRAP,1f));
        target.addView(line);
        return line;
    }
    private Switch toggle(String title,boolean initial,Consumer<Boolean> change,String... aliases) {
        Switch control=switchView(host,title,initial);
        rowBackground(control);
        body.addView(control);
        control.setOnCheckedChangeListener((v,checked) -> change.accept(checked));
        searchable(control,title,aliases);
        return control;
    }
    private static Switch switchView(Context c,String name,boolean checked) {
        Switch control=SettingsSwitch.row(c,name,0,ROW_SIDE_INSET_DP);
        control.setChecked(checked);
        return control;
    }
    private static LinearLayout column(Context c) {
        LinearLayout l=new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private void rowBackground(View v) {
        cardSurface(v);
        rowFeedback(host,v);
        LinearLayout.LayoutParams layout=new LinearLayout.LayoutParams(MATCH,WRAP);
        layout.bottomMargin=space(CARD_GAP_DP);
        v.setLayoutParams(layout);
    }
    private void cardSurface(View view){
        view.setBackground(GlassPane.panel(view,12));
        CompactShadow.lift(view,12);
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
