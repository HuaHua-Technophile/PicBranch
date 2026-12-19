package dev.picbranch;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.Switch;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleCallback;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import dev.picbranch.TextEffect.Level;
import dev.picbranch.TextEffect.Mode;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.render.RenderSettings;
import dev.picbranch.ui.ReaderOptions;
import dev.picbranch.ui.ReaderSettings;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class DisplaySettingsIconsDeviceTest {
    private static List<String> gridLabels(){
        return List.of(AppLanguage.text(DisplayChoiceRow.GRID_COLUMNS),AppLanguage.text(DisplayChoiceRow.GRID_RATIO),
                AppLanguage.text(DisplayChoiceRow.GRID_SPACING));
    }
    private static final List<String> LIST=List.of("列表显示密度");
    private static List<String> typographyLabels(){return List.of(DisplayTextSize.NAME.label(),DisplayTextSize.DETAIL.label());}

    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test public void settingsDestinationsUseDistinctIconsInBrowsingAndSearch()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                View root=host.getWindow().getDecorView();
                SettingsPanel settings=(SettingsPanel)find(root,view->view instanceof SettingsPanel);
                int[] resources={R.drawable.ic_settings_home,R.drawable.ic_settings_file_browser,R.drawable.ic_settings_reader,
                        R.drawable.ic_settings_quality,R.drawable.ic_settings_image_adjustments};
                SettingsSearchCatalog.Panel[] destinations={SettingsSearchCatalog.Panel.HOME,SettingsSearchCatalog.Panel.EXPLORER,
                        SettingsSearchCatalog.Panel.READER,SettingsSearchCatalog.Panel.RENDER,SettingsSearchCatalog.Panel.ADJUSTMENTS};
                for(int i=0;i<destinations.length;i++){
                    String title=destinations[i].title();
                    verifyDestinationIcon(root,title,resources[i]);
                    settings.search(title);
                    verifyDestinationIcon(root,title,resources[i]);
                    settings.search("");
                }
                headingIcon(root,AppLanguage.text(R.string.pb_settings_custom_background));
                startIcon((TextView)SettingsDestination.find(root,DefaultZoomChoice.title()),DefaultZoomChoice.title());

                AlertDialog reading=ReaderSettings.show(host,new ReaderOptions(host),()->{});
                try{
                    View settingsRoot=reading.getWindow().getDecorView();
                    for(int title:new int[]{R.string.pb_settings_page_and_display,R.string.pb_settings_touch,
                            R.string.pb_settings_slideshow,R.string.pb_settings_immersive_caption}){
                        headingIcon(settingsRoot,AppLanguage.text(title));
                    }
                }finally{reading.dismiss();}

                AlertDialog rendering=RenderSettings.show(host,new RenderOptions(host),()->{});
                try{
                    View settingsRoot=rendering.getWindow().getDecorView();
                    for(int title:new int[]{R.string.pb_settings_decode_sampling,R.string.pb_settings_initial_zoom,
                            R.string.pb_settings_image_adjustments}){
                        headingIcon(settingsRoot,AppLanguage.text(title));
                    }
                }finally{rendering.dismiss();}
            });
        }
    }

    private static void verifyDestinationIcon(View root,String title,int resource){
        View match=find(root,view->view instanceof TextView text && title.contentEquals(text.getText()));
        assertNotNull(title,match);
        TextView label=(TextView)match;
        Drawable actual=startIcon(label,title);
        Drawable expected=label.getContext().getDrawable(resource).mutate();
        expected.setBounds(actual.getBounds());
        expected.setLayoutDirection(actual.getLayoutDirection());
        expected.setTintList(label.getTextColors());
        Bitmap[] baseline=new Bitmap[1];
        try{
            verifySharedIcon(expected,title,0,null,baseline);
            verifySharedIcon(actual,title,0,baseline,null);
        }finally{recycle(baseline);}
    }

    @Test public void homeAndExplorerKeepSemanticIconsAndPreviewsInBothModes()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            for(boolean grid:new boolean[]{true,false}){
                Bitmap[] icons=checkPanel(screen,true,grid,null);
                try{checkPanel(screen,false,grid,icons);}
                finally{recycle(icons);}
            }
        }
    }

    @Test public void folderMarkerDraftFollowsBothExplorerPreviews()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            ExplorerDisplay.FolderMarker[] saved={null};
            ExplorerDisplayOptions.Session[] session={null};
            screen.onActivity(host->{
                saved[0]=new ExplorerDisplay(host).folderMarker();
                session[0]=ExplorerDisplayOptions.edit(host,true,null,true,null);
            });
            ExplorerDisplay.FolderMarker next=saved[0]==ExplorerDisplay.FolderMarker.ICON
                    ?ExplorerDisplay.FolderMarker.TEXT:ExplorerDisplay.FolderMarker.ICON;
            select(screen,session[0].dialog(),effectOption(R.string.pb_explorer_folder_marker,next.label()));
            assertFolderMarkerPreview(screen,session[0].dialog(),next);
            screen.onActivity(host->{
                Bundle draft=session[0].saveIfOpen();
                session[0].dialog().cancel();
                assertEquals(saved[0],new ExplorerDisplay(host).folderMarker());
                session[0]=ExplorerDisplayOptions.edit(host,true,null,true,draft);
            });
            select(screen,session[0].dialog(),AppLanguage.text(R.string.pb_settings_details));
            assertFolderMarkerPreview(screen,session[0].dialog(),next);
            screen.onActivity(host->{
                session[0].dialog().getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
                assertEquals(saved[0],new ExplorerDisplay(host).folderMarker());
            });
            assertFolderMarkerPreview(screen,session[0].dialog(),ExplorerDisplay.FolderMarker.ICON);
            screen.onActivity(host->session[0].dialog().cancel());
        }
    }

    private static void assertFolderMarkerPreview(ActivityScenario<SettingsActivity> screen,AlertDialog dialog,
                                                  ExplorerDisplay.FolderMarker marker){
        awaitLayout(screen,dialog,"文件夹标记跟随显示选项",root->{
            DisplaySample<?> preview=sample(root);
            if(preview==null)return false;
            ExplorerFolderBadge badge=(ExplorerFolderBadge)find(preview,view->view instanceof ExplorerFolderBadge);
            if(!laidOut(badge))return false;
            assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO,badge.getImportantForAccessibility());
            assertNotNull(badge.getBackground());
            assertTrue(badge.getLeft()<=dp(badge,6) && badge.getTop()<=dp(badge,6));
            Drawable icon=badge.getCompoundDrawablesRelative()[0];
            if(marker==ExplorerDisplay.FolderMarker.TEXT)
                return icon==null && AppLanguage.text(R.string.pb_file_kind_folder).contentEquals(badge.getText());
            return icon!=null && icon.getBounds().width()<=dp(badge,13) && badge.getText().length()==0;
        });
    }

    @Test public void homeAndExplorerPreviewsFollowColumnsAndListDensity()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            for(boolean home:new boolean[]{true,false}){
                AlertDialog[] dialog={null};
                screen.onActivity(host->dialog[0]=home?HomeDisplayOptions.show(host,new Prefs(host),true,()->{},true)
                        :ExplorerDisplayOptions.show(host,true,null,true));
                try{
                    for(int count:new int[]{2,3,4}){
                        select(screen,dialog[0],count+" 列");
                        awaitLayout(screen,dialog[0],count+" 列预览完成布局",root->{
                            DisplaySample<?> sample=sample(root);
                            return laidOut(sample) && visibleTiles(sample)==count;
                        });
                        screen.onActivity(host->{
                            DisplaySample<?> sample=sample(dialog[0].getWindow().getDecorView());
                            assertGridTiles(sample);
                        });
                    }
                    select(screen,dialog[0],"详细信息");
                    int[] previousWidth={0};
                    for(DisplayDensity density:DisplayDensity.values()){
                        select(screen,dialog[0],density.label());
                        awaitLayout(screen,dialog[0],density.label()+"列表预览完成布局",root->{
                            DisplaySample<?> sample=sample(root);
                            return laidOut(sample) && visibleTiles(sample)>=1 && laidOut(photoInFirstTile(sample))
                                    && photoInFirstTile(sample).getWidth()==dp(sample,density.squareDp);
                        });
                        screen.onActivity(host->{
                            DisplaySample<?> sample=sample(dialog[0].getWindow().getDecorView());
                            ViewGroup row=(ViewGroup)sample.getChildAt(0);
                            View photo=photoInFirstTile(sample);
                            int square=dp(sample,density.squareDp);
                            int textHeight=row.getChildAt(1).getHeight();
                            assertTrue("列表密度依次增加固定封面宽度",square>previousWidth[0]);
                            assertEquals("正文高于方形下限时仅增加高度",Math.max(square,textHeight),row.getHeight());
                            assertEquals(0,photo.getTop());
                            assertEquals(row.getHeight(),photo.getHeight());
                            previousWidth[0]=square;
                        });
                    }
                    select(screen,dialog[0],"缩略图");
                    awaitLayout(screen,dialog[0],"切回后保留四列预览",root->{
                        DisplaySample<?> sample=sample(root);
                        return laidOut(sample) && visibleTiles(sample)==4;
                    });
                }finally{screen.onActivity(host->dialog[0].dismiss());}
            }
        }
    }

    @Test public void columnChangesKeepOptionsAbovePreviewAndStationary()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            for(int entry=0;entry<4;entry++){
                int route=entry;
                AlertDialog[] dialog={null};
                screen.onActivity(host->dialog[0]=switch(route){
                    case 0 -> HomeDisplayOptions.show(host,new Prefs(host),true,()->{},true);
                    case 1,2 -> ExplorerDisplayOptions.editHomeFeed(host,route==1,()->{},null).dialog();
                    default -> ExplorerDisplayOptions.show(host,true,null,true);
                });
                try{
                    int[] anchor={-1};
                    for(int count:new int[]{2,3,4,2}){
                        String label=count+" 列";
                        awaitLayout(screen,dialog[0],label,root->laidOut(SettingsDestination.find(root,label)));
                        screen.onActivity(host->SettingsDestination.find(
                                dialog[0].getWindow().getDecorView(),label).performClick());
                        awaitLayout(screen,dialog[0],label,root->laidOut(sample(root)) && visibleTiles(sample(root))==count);
                        screen.onActivity(host->{
                            View root=dialog[0].getWindow().getDecorView();
                            View choice=SettingsDestination.find(root,"2 列");
                            int[] at=new int[2],preview=new int[2];
                            choice.getLocationOnScreen(at);
                            sample(root).getLocationOnScreen(preview);
                            if(anchor[0]<0)anchor[0]=at[1];
                            assertEquals("route "+route+" "+label,anchor[0],at[1]);
                            View fields=fieldList(root);
                            fields.getLocationOnScreen(at);
                            assertTrue(preview[1]>=at[1]+fields.getHeight());
                            View action=dialog[0].getButton(AlertDialog.BUTTON_POSITIVE);
                            action.getLocationOnScreen(at);
                            assertTrue(at[1]>=preview[1]+sample(root).getHeight());
                        });
                    }
                }finally{screen.onActivity(host->dialog[0].dismiss());}
            }
        }
    }

    @Test public void shortDialogsKeepTheirPreviewAndLastEditorReachable()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            for(boolean home:new boolean[]{true,false}){
                AlertDialog[] dialog={null};
                screen.onActivity(host->{
                    dialog[0]=home?HomeDisplayOptions.show(host,new Prefs(host),true,()->{},true)
                            :ExplorerDisplayOptions.show(host,true,null,true);
                    dialog[0].getWindow().setLayout(-1,dp(host.getWindow().getDecorView(),265));
                });
                try{
                    awaitLayout(screen,dialog[0],"矮窗口预览和设置列表可以滚动",root->{
                        DisplayFieldOptions<?> fields=fieldList(root);
                        return laidOut(fields) && fields.getHeight()>=dp(fields,72)
                                && fields.canScrollVertically(1);
                    });
                    screen.onActivity(host->{
                        var fields=fieldList(dialog[0].getWindow().getDecorView());
                        fields.scrollToPosition(fields.getAdapter().getItemCount()-1);
                    });
                    awaitLayout(screen,dialog[0],"可以滚到展示字段下方的预览",root->{
                        var fields=fieldList(root);
                        var layout=(LinearLayoutManager)fields.getLayoutManager();
                        return laidOut(sample(fields)) && layout.findLastVisibleItemPosition()==fields.getAdapter().getItemCount()-1
                                && fields.canScrollVertically(-1);
                    });
                    screen.onActivity(host->dialog[0].getWindow().setLayout(-1,dp(host.getWindow().getDecorView(),640)));
                    awaitLayout(screen,dialog[0],"放大窗口后预览固定在列表外",root->
                            laidOut(sample(root)) && sample(fieldList(root))==null);
                    screen.onActivity(host->dialog[0].getWindow().setLayout(-1,dp(host.getWindow().getDecorView(),265)));
                    awaitLayout(screen,dialog[0],"缩回矮窗口",root->fieldList(root).getHeight()<dp(root,265));
                    screen.onActivity(host->{
                        var fields=fieldList(dialog[0].getWindow().getDecorView());
                        fields.scrollToPosition(fields.getAdapter().getItemCount()-2);
                    });
                    awaitLayout(screen,dialog[0],"末字段仍可编辑",root->{
                        var fields=fieldList(root);
                        return fields.findViewHolderForAdapterPosition(fields.getAdapter().getItemCount()-2)!=null;
                    });
                }finally{screen.onActivity(host->dialog[0].dismiss());}
            }
        }
    }

    @Test public void gridSpacingKeepsThePreviewAndControlsInPlace()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            for(boolean home:new boolean[]{true,false}){
                AlertDialog[] dialog={null};
                screen.onActivity(host->dialog[0]=home?HomeDisplayOptions.show(host,new Prefs(host),true,()->{},true)
                        :ExplorerDisplayOptions.show(host,true,null,true));
                try{
                    for(ThumbnailRatio ratio:new ThumbnailRatio[]{ThumbnailRatio.SQUARE,ThumbnailRatio.PORTRAIT}){
                        int columns=ratio==ThumbnailRatio.SQUARE?4:2;
                        select(screen,dialog[0],ratio.label);
                        select(screen,dialog[0],AppLanguage.text(columns==4?R.string.pb_settings_columns_four:R.string.pb_settings_columns_two));
                        GridPlacement reference=spacingPlacement(screen,dialog[0],ThumbnailSpacing.NONE,ratio,columns);
                        for(ThumbnailSpacing spacing:new ThumbnailSpacing[]{ThumbnailSpacing.STANDARD,
                                ThumbnailSpacing.NARROW,ThumbnailSpacing.EXTRA_NARROW,ThumbnailSpacing.NONE}){
                            String label=(home?"Home":"Explorer")+" "+ratio.label+" "+spacing;
                            assertEquals(label,reference,spacingPlacement(screen,dialog[0],spacing,ratio,columns));
                        }
                    }
                }finally{screen.onActivity(host->dialog[0].dismiss());}
            }
        }
    }

    private record GridPlacement(int width,int height,int left,int top,int controlsTop) {}

    private static GridPlacement spacingPlacement(ActivityScenario<SettingsActivity> screen,AlertDialog dialog,
                                                   ThumbnailSpacing preset,ThumbnailRatio ratio,int columns){
        select(screen,dialog,preset.label());
        GridPlacement[] placed={null};
        awaitLayout(screen,dialog,"Grid spacing measured "+preset,root->{
            DisplaySample<?> preview=sample(root);
            View controls=fieldList(root);
            if(!laidOut(preview) || visibleTiles(preview)!=columns || !laidOut(controls))return false;
            View first=preview.getChildAt(0),second=preview.getChildAt(1);
            boolean rtl=preview.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL;
            int gap=rtl?first.getLeft()-second.getRight():second.getLeft()-first.getRight();
            UiSpacing ui=UiSpacing.get(preview.getContext());
            if(gap!=preset.pixels(preview.getContext(),ui))return false;
            View photo=photoInFirstTile(preview);
            assertEquals(ratio.heightFor(photo.getWidth()),photo.getHeight());
            assertGridTiles(preview);
            for(int i=0;i<columns;i++){
                View tile=preview.getChildAt(i);
                assertTrue(tile.getTop()>=0 && tile.getBottom()<=preview.getHeight());
            }
            int[] at=new int[2],below=new int[2];
            preview.getLocationInWindow(at);
            controls.getLocationInWindow(below);
            placed[0]=new GridPlacement(preview.getWidth(),preview.getHeight(),at[0],at[1],below[1]);
            return true;
        });
        return placed[0];
    }

    @Test public void textEffectIsEditableInSettingsAndInSearch()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
            screen.onActivity(host->{
                host.selectTab(HomeNavigation.SETTINGS);
                View root=host.getWindow().getDecorView();
                TextEffect.save(host,TextEffect.DEFAULT);
                String shadow=effectOption(R.string.pb_settings_global_text_effect_mode,TextEffectSettings.modeLabel(Mode.SHADOW));
                String outline=effectOption(R.string.pb_settings_global_text_effect_mode,TextEffectSettings.modeLabel(Mode.OUTLINE));
                String strength=effectOption(R.string.pb_settings_thumbnail_text_strength,TextEffectSettings.levelLabel(Level.STRONG));
                View source=SettingsDestination.find(root,shadow);
                assertNotNull(source);
                assertTrue(((RadioButton)source).isChecked());
                assertTrue(root.findViewById(R.id.pb_toolbar_search).performClick());
                EditText search=(EditText)find(root,view->view instanceof EditText && view.isShown());
                assertNotNull(search);
                for(String query:List.of(AppLanguage.text(R.string.pb_settings_global_text_effect),
                        AppLanguage.text(R.string.pb_settings_global_text_effect_mode),
                        AppLanguage.text(R.string.pb_settings_thumbnail_text_strength),
                        AppLanguage.text(R.string.pb_settings_thumbnail_text_effect),TextEffectSettings.modeLabel(Mode.OUTLINE))){
                    search.setText(query);
                    assertSame(query,source,SettingsDestination.find(root,shadow));
                    assertTrue(SettingsDestination.find(root,outline).isClickable());
                    assertTrue(SettingsDestination.find(root,strength).isClickable());
                }
                assertTrue(SettingsDestination.find(root,outline).performClick());
                assertTrue(SettingsDestination.find(root,strength).performClick());
                assertEquals(new TextEffect(Mode.OUTLINE,Level.STANDARD,Level.STRONG),TextEffect.current(host));
                host.onBackPressed();
                assertTrue(((RadioButton)SettingsDestination.find(root,strength)).isChecked());
                int threads=new Prefs(host).scanThreads();
                String reset=effectOption(R.string.pb_settings_global_text_effect,SettingsDefaults.label());
                assertTrue(SettingsDestination.find(root,reset).performClick());
                assertEquals(TextEffect.DEFAULT,TextEffect.current(host));
                assertEquals(threads,new Prefs(host).scanThreads());
            });
        }
    }

    @Test public void globalTextEffectUpdatesBothThumbnailPreviewsAndPreservesExplorerDraft()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            for(boolean home:new boolean[]{true,false}){
                AlertDialog[] display={null};
                screen.onActivity(host->{
                    TextEffect.save(host,TextEffect.DEFAULT);
                    display[0]=home?HomeDisplayOptions.show(host,new Prefs(host),true,()->{},true)
                            :ExplorerDisplayOptions.show(host,true,null,true);
                    if(!home)display[0].getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
                });
                try{
                    awaitPreviewShadow(screen,display[0],1.25f);
                    ThumbnailTitle[] attached={null};
                    screen.onActivity(host->attached[0]=previewTitle(display[0].getWindow().getDecorView()));
                    selectTextEffect(screen,Level.FINE);
                    awaitPreviewShadow(screen,display[0],.75f);
                    selectTextEffect(screen,Mode.OUTLINE);
                    assertSelectedTextEffect(screen,Mode.OUTLINE,Level.STANDARD);
                    selectTextEffect(screen,Level.STRONG);
                    awaitPreviewShadow(screen,display[0],0f);
                    selectTextEffect(screen,Mode.SHADOW);
                    assertSelectedTextEffect(screen,Mode.SHADOW,Level.FINE);
                    awaitPreviewShadow(screen,display[0],.75f);
                    screen.onActivity(host->assertSame(attached[0],previewTitle(display[0].getWindow().getDecorView())));
                    if(!home){
                        String overlay=AppLanguage.text(R.string.pb_settings_thumbnail_overlay);
                        String global=AppLanguage.text(R.string.pb_settings_open_global_text_effect);
                        boolean[] defaultBackground={false};
                        screen.onActivity(host->SettingsDestination.reveal(display[0],overlay,null));
                        awaitLayout(screen,display[0],"缩略图叠字开关已布局",
                                root->laidOut(SettingsDestination.find(root,overlay)));
                        screen.onActivity(host->{
                            View root=display[0].getWindow().getDecorView();
                            Switch toggle=(Switch)SettingsDestination.find(root,overlay);
                            assertTrue(toggle.isChecked());
                            toggle.performClick();
                            assertFalse(toggle.isChecked());
                            assertNotNull("叠字关闭仍能打开全局设置",SettingsDestination.find(root,global));
                            assertNull(SettingsDestination.find(root,AppLanguage.text(R.string.pb_settings_global_text_effect_mode)));
                            assertNull(SettingsDestination.find(root,AppLanguage.text(R.string.pb_settings_thumbnail_text_strength)));
                            defaultBackground[0]=!App.get(host).homeBackground().hasImage();
                        });
                        if(defaultBackground[0])awaitPreviewShadow(screen,display[0],0f);
                        verifyTextEffectShortcut(screen,display[0],global,overlay);
                        screen.onActivity(host->display[0].getButton(AlertDialog.BUTTON_NEUTRAL).performClick());
                        awaitPreviewShadow(screen,display[0],.75f);
                        screen.onActivity(host->display[0].getButton(AlertDialog.BUTTON_NEGATIVE).performClick());
                    }
                    screen.onActivity(host->assertEquals(new TextEffect(Mode.SHADOW,Level.FINE,Level.STRONG),
                            TextEffect.current(host)));
                }finally{
                    screen.onActivity(host->display[0].dismiss());
                }
            }
        }
    }

    private static void selectTextEffect(ActivityScenario<SettingsActivity> screen,Mode mode){
        clickTextEffect(screen,effectOption(R.string.pb_settings_global_text_effect_mode,TextEffectSettings.modeLabel(mode)));
    }

    private static void selectTextEffect(ActivityScenario<SettingsActivity> screen,Level level){
        clickTextEffect(screen,effectOption(R.string.pb_settings_thumbnail_text_strength,TextEffectSettings.levelLabel(level)));
    }

    private static void clickTextEffect(ActivityScenario<SettingsActivity> screen,String option){
        screen.onActivity(host->assertTrue(SettingsDestination.find(host.getWindow().getDecorView(),option).performClick()));
    }

    private static void assertSelectedTextEffect(ActivityScenario<SettingsActivity> screen,Mode mode,Level level){
        String modeOption=effectOption(R.string.pb_settings_global_text_effect_mode,TextEffectSettings.modeLabel(mode));
        String levelOption=effectOption(R.string.pb_settings_thumbnail_text_strength,TextEffectSettings.levelLabel(level));
        screen.onActivity(host->{
            View root=host.getWindow().getDecorView();
            View choice=SettingsDestination.find(root,modeOption);
            View strength=SettingsDestination.find(root,levelOption);
            assertTrue(choice instanceof RadioButton checked && checked.isChecked()
                    && choice.getParent() instanceof SegmentedChoice modes && modes.getChildCount()==2
                    && strength instanceof RadioButton checkedLevel && checkedLevel.isChecked()
                    && strength.getParent() instanceof SegmentedChoice levels && levels.getChildCount()==4);
        });
    }

    private static void verifyTextEffectShortcut(ActivityScenario<SettingsActivity> screen,AlertDialog display,String shortcut,String overlay){
        var ins=InstrumentationRegistry.getInstrumentation();
        var opened=new AtomicReference<SettingsActivity>();
        var original=new AtomicReference<SettingsActivity>();
        ActivityLifecycleCallback watch=(page,stage)->{
            if(stage==Stage.RESUMED && page instanceof SettingsActivity settings && settings!=original.get())opened.set(settings);
        };
        ins.runOnMainSync(()->ActivityLifecycleMonitorRegistry.getInstance().addLifecycleCallback(watch));
        try{
            screen.onActivity(host->{
                original.set(host);
                assertTrue(SettingsDestination.find(display.getWindow().getDecorView(),shortcut).performClick());
            });
            long deadline=SystemClock.uptimeMillis()+5000;
            while(opened.get()==null && SystemClock.uptimeMillis()<deadline)SystemClock.sleep(25);
            SettingsActivity settings=opened.get();
            assertNotNull("Shortcut opens the main settings screen",settings);
            ins.waitForIdleSync();
            ins.runOnMainSync(()->{
                View root=settings.getWindow().getDecorView();
                View mode=SettingsDestination.find(root,AppLanguage.text(R.string.pb_settings_global_text_effect_mode));
                LibraryFrame frame=(LibraryFrame)find(root,view->view instanceof LibraryFrame);
                Rect bounds=new Rect(),toolbar=new Rect();
                assertTrue(mode.getGlobalVisibleRect(bounds));
                assertTrue(frame.header.getGlobalVisibleRect(toolbar));
                assertTrue("The shortcut scrolls the inline controls below the toolbar",bounds.top>=toolbar.bottom);
                assertTrue(display.isShowing());
            });
        }finally{
            ins.runOnMainSync(()->{
                ActivityLifecycleMonitorRegistry.getInstance().removeLifecycleCallback(watch);
                if(opened.get()!=null)opened.get().finish();
            });
        }
        screen.onActivity(host->assertFalse("The unsaved overlay choice survives the shortcut",
                ((Switch)SettingsDestination.find(display.getWindow().getDecorView(),overlay)).isChecked()));
    }

    private static void awaitPreviewShadow(ActivityScenario<SettingsActivity> screen,AlertDialog dialog,float radiusDp){
        awaitLayout(screen,dialog,"底部示意预览阴影 "+radiusDp+"dp",root->{
            ThumbnailTitle title=previewTitle(root);
            return laidOut(title)
                    && Math.abs(title.getShadowRadius()-radiusDp*title.getResources().getDisplayMetrics().density)<.05f;
        });
    }

    private static ThumbnailTitle previewTitle(View root){
        View preview=sample(root);
        return preview==null?null:(ThumbnailTitle)find(preview,view->view instanceof ThumbnailTitle);
    }

    private static String effectOption(int groupTitle,String option){
        return AppLanguage.text(R.string.pb_settings_control_desc,AppLanguage.text(groupTitle),option);
    }

    private static DisplayFieldOptions<?> fieldList(View root){
        return (DisplayFieldOptions<?>)find(root,view->view instanceof DisplayFieldOptions<?>);
    }

    private static Bitmap[] checkPanel(ActivityScenario<SettingsActivity> screen,boolean home,boolean grid,Bitmap[] original){
        List<String> modeTitles=grid?gridLabels():LIST;
        AlertDialog[] dialog={null};
        Bitmap[] icons=original==null?new Bitmap[2+modeTitles.size()+typographyLabels().size()]:null;
        screen.onActivity(host->dialog[0]=home?HomeDisplayOptions.show(host,new Prefs(host),true,()->{},grid)
                :ExplorerDisplayOptions.show(host,true,null,grid));
        try{
            String headerTitle=modeTitles.get(0);
            awaitLayout(screen,dialog[0],"设置区和预览已布局 "+headerTitle,
                    root->laidOut(SettingsDestination.find(root,headerTitle)) && laidOut(sample(root)));
            screen.onActivity(host->{
                View root=dialog[0].getWindow().getDecorView();
                RadioButton selected=(RadioButton)SettingsDestination.find(root,grid?"缩略图":"详细信息");
                assertNotNull(selected);
                assertTrue(selected.isChecked());
                assertTrue(selected.getParent() instanceof SegmentedChoice);
                SegmentedChoice modes=(SegmentedChoice)selected.getParent();
                assertEquals(2,modes.getChildCount());
                assertEquals(grid?0:1,modes.selectedIndex());
                DisplaySample<?> sample=sample(root);
                assertTrue(laidOut(sample));
                assertNull("底部预览没有附加背景",sample.getBackground());
                DisplayModePanel panel=(DisplayModePanel)find(root,view->view instanceof DisplayModePanel);
                View header=panel.getChildAt(0);
                assertSame(sample,sample(panel.getChildAt(panel.getChildCount()-1)));
                assertDisplayInsets(host,dialog[0],panel,sample);

                int index=0;
                for(String title:List.of("缩略图","详细信息")){
                    View mode=SettingsDestination.find(header,title);
                    assertTrue(mode instanceof RadioButton && mode.isClickable());
                    assertSame(modes,mode.getParent());
                    Drawable icon=((RadioButton)mode).getCompoundDrawablesRelative()[0];
                    assertNotNull("模式选项保留首侧图标 "+title,icon);
                    verifySharedIcon(icon,title,index++,original,icons);
                }
                for(String title:modeTitles)verifySharedIcon(root,title,index++,original,icons);
                for(String title:typographyLabels())verifySharedIcon(root,title,index++,original,icons);
                headingIcon(root,home?"画册展示字段":"展示字段");
                if(home && grid)headingIcon(root,"封面显示方式");
                if(!home){
                    checkSwitch(root,"画册显示视频");
                    if(grid)checkSwitch(root,"文字叠在缩略图上");
                }
                if(grid){
                    checkIllustratedChoice(root,"2 列");
                    checkIllustratedChoice(root,"1:1");
                    checkIllustratedChoice(root,ThumbnailSpacing.NONE.label());
                    assertNull(SettingsDestination.find(root,LIST.get(0)));
                }else{
                    checkIllustratedChoice(root,DisplayDensity.STANDARD.label());
                    assertNull(SettingsDestination.find(root,gridLabels().get(0)));
                }
            });
            return icons;
        }catch(RuntimeException | Error failure){
            recycle(icons);
            throw failure;
        }finally{screen.onActivity(host->dialog[0].dismiss());}
    }

    private static void select(ActivityScenario<SettingsActivity> screen,AlertDialog dialog,String label){
        screen.onActivity(host->SettingsDestination.reveal(dialog,label,null));
        awaitLayout(screen,dialog,label+"已挂载并布局",root->laidOut(SettingsDestination.find(root,label)));
        screen.onActivity(host->{
            View choice=SettingsDestination.find(dialog.getWindow().getDecorView(),label);
            assertTrue(choice instanceof RadioButton);
            RadioButton option=(RadioButton)choice;
            option.performClick();
            assertTrue(option.isChecked());
        });
    }

    private static DisplaySample<?> sample(View root){
        return (DisplaySample<?>)find(root,view->view instanceof DisplaySample<?>);
    }

    private static void assertDisplayInsets(SettingsActivity host,AlertDialog dialog,DisplayModePanel panel,View preview){
        View decor=dialog.getWindow().getDecorView();
        Rect safe=new Rect();
        host.getWindow().getDecorView().getWindowVisibleDisplayFrame(safe);
        int[] screen=new int[2];
        decor.getLocationOnScreen(screen);
        Rect window=new Rect(screen[0],screen[1],screen[0]+decor.getWidth(),screen[1]+decor.getHeight());
        int minimumVertical=Math.min(dp(decor,16),safe.height()/14);
        assertTrue("The actual window leaves a blank margin above and below: "+window+" in "+safe,
                window.top-safe.top>=minimumVertical && safe.bottom-window.bottom>=minimumVertical);
        int width=Math.min(dp(decor,560),safe.width()-2*dp(decor,8));
        assertEquals("The panel uses the available width inside the side gutters",width,decor.getWidth(),2);
        assertTrue(window.left-safe.left>=dp(decor,7) && safe.right-window.right>=dp(decor,7));
        Outline outline=new Outline();
        decor.getOutlineProvider().getOutline(decor,outline);
        Rect shape=new Rect();
        assertTrue("One rounded outline covers the whole dialog window",outline.getRadius()>0 && outline.getRect(shape));
        assertEquals(new Rect(0,0,decor.getWidth(),decor.getHeight()),shape);
        assertEquals("The settings panel uses the dialog width",decor.getWidth(),panel.getWidth());

        int[] panelAt=new int[2],previewAt=new int[2];
        panel.getLocationInWindow(panelAt);
        preview.getLocationInWindow(previewAt);
        int left=previewAt[0]-panelAt[0];
        int right=panel.getWidth()-left-preview.getWidth();
        int inset=UiSpacing.pxFor(panel.getContext(),DisplayChoiceRow.HORIZONTAL_INSET_DP);
        assertTrue("预览两侧应保留留白",left>=inset && right>=inset);
    }

    private static boolean laidOut(View view){
        return view!=null && view.isAttachedToWindow() && view.isLaidOut() && !view.isLayoutRequested()
                && view.getWidth()>0 && view.getHeight()>0;
    }

    private static int visibleTiles(DisplaySample<?> sample){
        int count=0;
        for(int i=0;i<sample.getChildCount();i++){
            View tile=sample.getChildAt(i);
            if(tile.getVisibility()==View.VISIBLE && laidOut(tile))count++;
        }
        return count;
    }

    private static View photoInFirstTile(DisplaySample<?> sample){
        return sample.getChildAt(0) instanceof ViewGroup row?row.getChildAt(0):null;
    }

    private static void assertGridTiles(DisplaySample<?> sample){
        View first=null,previous=null;
        for(int i=0;i<sample.getChildCount();i++){
            View tile=sample.getChildAt(i);
            if(tile.getVisibility()!=View.VISIBLE || !laidOut(tile))continue;
            if(first==null)first=tile;
            assertEquals("缩略图在同一横排",first.getTop(),tile.getTop());
            assertTrue(tile.getLeft()>=0 && tile.getRight()<=sample.getWidth());
            if(previous!=null)assertTrue("相邻缩略图不能重叠",
                    previous.getRight()<=tile.getLeft() || tile.getRight()<=previous.getLeft());
            previous=tile;
        }
    }

    private static int dp(View view,int value){
        return Math.round(value*view.getResources().getDisplayMetrics().density);
    }

    private static void verifySharedIcon(View root,String title,int index,Bitmap[] original,Bitmap[] result){
        verifySharedIcon(headingIcon(root,title),title,index,original,result);
    }

    private static void verifySharedIcon(Drawable icon,String title,int index,Bitmap[] original,Bitmap[] result){
        Bitmap image=Bitmap.createBitmap(icon.getBounds().width(),icon.getBounds().height(),Bitmap.Config.ARGB_8888);
        icon.draw(new Canvas(image));
        if(original==null){result[index]=image;return;}
        try{assertTrue("实际图标与预期一致 "+title,image.sameAs(original[index]));}
        finally{image.recycle();}
    }

    private static Drawable headingIcon(View root,String title){
        View match=SettingsDestination.find(root,title);
        assertTrue("保留文本标题 "+title,match instanceof TextView);
        TextView label=(TextView)match;
        assertTrue("标题仍有无障碍标题语义 "+title,ViewCompat.isAccessibilityHeading(label));
        assertFalse("装饰图标不增加可点击项 "+title,label.isClickable());
        return startIcon(label,title);
    }

    private static Drawable startIcon(TextView label,String title){
        Drawable icon=label.getCompoundDrawablesRelative()[0];
        assertNotNull("设置项首侧图标 "+title,icon);
        int size=Math.round(16*label.getResources().getDisplayMetrics().density);
        assertEquals(size,icon.getBounds().width());
        assertEquals(size,icon.getBounds().height());
        assertNull("装饰图标不重复播报 "+title,label.getContentDescription());
        return icon;
    }

    private static void checkSwitch(View root,String title){
        View match=SettingsDestination.find(root,title);
        assertTrue("保留可操作开关 "+title,match instanceof Switch && match.isClickable());
        startIcon((Switch)match,title);
    }

    private static void checkIllustratedChoice(View root,String name){
        View match=SettingsDestination.find(root,name);
        assertTrue("保留可操作选项 "+name,match instanceof RadioButton && match.isClickable());
        assertNotNull("保留选项原来的示意图 "+name,((RadioButton)match).getCompoundDrawables()[1]);
    }

    private static void awaitLayout(ActivityScenario<SettingsActivity> screen,AlertDialog dialog,String label,
                                    Predicate<View> condition){
        boolean[] ready={false};
        long deadline=SystemClock.uptimeMillis()+5000;
        while(!ready[0] && SystemClock.uptimeMillis()<deadline){
            screen.onActivity(host->ready[0]=condition.test(dialog.getWindow().getDecorView()));
            if(!ready[0])SystemClock.sleep(30);
        }
        assertTrue(label,ready[0]);
    }

    private static View find(View view,Predicate<View> condition){
        if(view.getVisibility()!=View.VISIBLE)return null;
        if(condition.test(view))return view;
        if(view instanceof ViewGroup group){
            for(int i=0;i<group.getChildCount();i++){
                View match=find(group.getChildAt(i),condition);
                if(match!=null)return match;
            }
        }
        return null;
    }

    private static void recycle(Bitmap[] images){
        if(images==null)return;
        for(Bitmap image:images)if(image!=null)image.recycle();
    }
}
