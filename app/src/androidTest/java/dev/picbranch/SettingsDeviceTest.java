package dev.picbranch;

import static org.junit.Assert.*;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inspector.WindowInspector;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import dev.picbranch.core.Entry;
import dev.picbranch.ui.ReaderOptions;
import dev.picbranch.ui.ReaderTapLayout;
import dev.picbranch.ui.VideoActivity;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion = 29)
public class SettingsDeviceTest {
    @org.junit.Rule public final dev.picbranch.DisplayPrefsRule displayPrefs = new dev.picbranch.DisplayPrefsRule();

    @Test public void settingsChoiceFamiliesUseTheAnimatedRadioGroup()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(activity->{
                View root=activity.getWindow().getDecorView();
                assertAnimatedChoice(root,R.string.pb_settings_theme,Appearance.modeNames()[0]);
                assertAnimatedChoice(root,R.string.pb_settings_accent_color,Appearance.accentNames()[0]);
                assertAnimatedChoice(root,R.string.pb_settings_home_view,AppLanguage.text(R.string.pb_settings_album_list));
                assertAnimatedChoice(root,R.string.pb_settings_explorer_view,AppLanguage.text(R.string.pb_settings_file_list));
                assertAnimatedChoice(root,R.string.pb_settings_orientation,AppLanguage.text(R.string.pb_settings_landscape));
                assertAnimatedChoice(root,R.string.pb_settings_app_font,AppLanguage.text(R.string.pb_settings_font_serif));
                assertAnimatedChoice(root,R.string.pb_settings_interface_spacing,UiSpacing.values()[0].label());
                assertDistinctPreviews(root,R.string.pb_settings_interface_spacing,UiSpacing.SUPER_COMPACT.label(),UiSpacing.ROOMY.label());
                TextView title=text(root,AppLanguage.text(R.string.pb_settings_app_font_size));
                LinearLayout row=(LinearLayout)title.getParent();
                SeekBar size=slider(row);
                assertEquals(LinearLayout.HORIZONTAL,row.getOrientation());
                assertEquals(1,size.getMin());
                assertEquals(5,size.getMax());
                assertEquals(InterfaceFontSize.get(activity).ordinal()+1,size.getProgress());
                assertNotNull(text(row,InterfaceFontSize.get(activity).measurement(activity)));
                assertVisibleThumb(size);
                assertScanThreadSlider(root,new Prefs(activity).scanThreads());
                assertAnimatedChoice(root,R.string.pb_language_title,"English");
            });
        }
    }

    private static void assertAnimatedChoice(View root,int title,String choice){
        String description=AppLanguage.text(R.string.pb_settings_control_desc,AppLanguage.text(title),choice);
        View button=find(root,view->view instanceof RadioButton && description.contentEquals(String.valueOf(view.getContentDescription())));
        assertNotNull(description,button);
        assertTrue(description,button.getParent() instanceof AnimatedRadioGroup);
    }

    private static void assertDistinctPreviews(View root,int title,String first,String last){
        BitmapDrawable firstPreview=choicePreview(root,title,first);
        BitmapDrawable lastPreview=choicePreview(root,title,last);
        assertEquals(firstPreview.getIntrinsicWidth(),lastPreview.getIntrinsicWidth());
        assertEquals(firstPreview.getIntrinsicHeight(),lastPreview.getIntrinsicHeight());
        assertFalse("The samples must show visibly different layouts",firstPreview.getBitmap().sameAs(lastPreview.getBitmap()));
    }

    private static void assertVisibleThumb(SeekBar slider){
        assertNotNull(slider.getThumb());
        assertTrue(slider.getThumb().getIntrinsicWidth()>slider.getTickMark().getIntrinsicWidth());
        assertEquals(slider.getThumb().getIntrinsicWidth(),2*slider.getThumbOffset());
        assertTrue(slider.getPaddingLeft()>=slider.getThumbOffset());
        assertTrue(slider.getPaddingRight()>=slider.getThumbOffset());
    }

    private static BitmapDrawable choicePreview(View root,int title,String choice){
        String description=AppLanguage.text(R.string.pb_settings_control_desc,AppLanguage.text(title),choice);
        RadioButton option=(RadioButton)find(root,view->view instanceof RadioButton && description.contentEquals(String.valueOf(view.getContentDescription())));
        assertNotNull(description,option);
        assertEquals(choice,option.getText().toString());
        View heading=text(root,AppLanguage.text(title));
        View viewport=find((View)heading.getParent(),v->v instanceof android.widget.HorizontalScrollView);
        assertNotNull(viewport);
        assertSame(option,find(viewport,v->v==option));
        assertNull(find(viewport,v->v==heading));
        assertEquals(LinearLayout.HORIZONTAL,((LinearLayout)heading.getParent()).getOrientation());
        assertTrue("The measured choice provides a 48 dp target",
                option.getMeasuredHeight()>=Math.round(48*option.getResources().getDisplayMetrics().density));
        assertTrue(option.getCompoundDrawablesRelative()[0] instanceof BitmapDrawable);
        return (BitmapDrawable)option.getCompoundDrawablesRelative()[0];
    }

    @Test public void feedbackRequiresOnlyNonBlankTextAndSupportsCancel()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            String label=AppLanguage.text(R.string.pb_feedback);
            String notice=AppLanguage.text(R.string.pb_fb_notice);
            screen.onActivity(activity->clickRow(activity.getWindow().getDecorView(),label));
            await(screen,label,()->dialog(root->root.hasWindowFocus() && text(root,notice)!=null)!=null);
            screen.onActivity(activity->{
                View root=dialog(window->text(window,notice)!=null);
                assertNotNull(root);
                android.widget.EditText draft=root.findViewById(android.R.id.edit);
                View send=root.findViewById(android.R.id.button1);
                assertFalse(send.isEnabled());
                assertTrue(root.hasWindowFocus());
                assertEquals(((IsolatedRunner)androidx.test.platform.app.InstrumentationRegistry.getInstrumentation())
                        .requireDisplay(),root.getDisplay().getDisplayId());
                draft.setText("\u3000\u00a0\ufeff");
                assertFalse(send.isEnabled());
                draft.setText("  ");
                assertFalse(send.isEnabled());
                draft.setText("PicBranch");
                assertTrue(send.isEnabled());
                draft.setText(new String(new char[2001]).replace((char)0,'A'));
                assertEquals(2001,draft.length());
                assertFalse(send.isEnabled());
                draft.setText("🚀".repeat(2000));
                assertEquals(4000,draft.length());
                assertTrue(send.isEnabled());
                draft.append("🚀");
                assertFalse(send.isEnabled());
                draft.setText("https://www.example.org ".repeat(4));
                assertFalse(send.isEnabled());
                assertNotNull(text(root,AppLanguage.text(R.string.pb_fb_links)));
                draft.setText("https://www.example.org ".repeat(3));
                assertTrue(send.isEnabled());
                draft.setText("\u200b\u200d\ufeff\u0085");
                assertFalse(send.isEnabled());
                assertTrue(root.findViewById(android.R.id.button2).performClick());
            });
            await(screen,label,()->dialog(root->text(root,notice)!=null)==null);
        }
    }

    @Test public void feedbackLogIsOptionalPreviewableAndResetOnClose()throws Exception{
        var runner=(IsolatedRunner)androidx.test.platform.app.InstrumentationRegistry.getInstrumentation();
        int display=runner.requireDisplay();
        Context app=runner.getTargetContext();
        String original=Appearance.mode(app);
        boolean capture="true".equals(androidx.test.platform.app.InstrumentationRegistry.getArguments()
                .getString("captureFeedback"));
        String language=androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("feedbackLocale");
        String previous=AppLanguage.selection(app);
        if(capture)Appearance.mode(app,"light");
        try{
            if(capture && language!=null){
                assertTrue(java.util.List.of("zh","en","fr","es","pt","ru","ja").contains(language));
                AppLanguage.set(app,"zh".equals(language)?"zh-Hans":language);
                long deadline=SystemClock.uptimeMillis()+5000;
                while(!language.equals(AppLanguage.locale().getLanguage()) && SystemClock.uptimeMillis()<deadline)
                    SystemClock.sleep(40);
                assertEquals(language,AppLanguage.locale().getLanguage());
            }
            DeviceUi.foreground();
            try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
                String label=AppLanguage.text(R.string.pb_feedback);
                String attach=AppLanguage.text(R.string.pb_fb_attach);
                Predicate<View> focused=root->root.hasWindowFocus() && root.getDisplay().getDisplayId()==display
                        && text(root,attach)!=null;
                Predicate<View> log=view->view instanceof TextView tv && tv.isShown()
                        && tv.getText().toString().contains("Android API");
                await(screen,label,()->dialog(root->root.hasWindowFocus() && text(root,label)!=null)!=null);
                screen.onActivity(a->{
                    assertEquals(display,a.getWindow().getDecorView().getDisplay().getDisplayId());
                    assertTrue(a.hasWindowFocus());
                    clickRow(a.getWindow().getDecorView(),label);
                });
                await(screen,label,()->dialog(focused)!=null);
                screen.onActivity(a->{
                    View root=dialog(focused);
                    assertFalse(((android.widget.CheckBox)text(root,attach)).isChecked());
                    assertNull(find(root,log));
                    assertFalse(root.findViewById(android.R.id.button1).isEnabled());
                    text(root,attach).performClick();
                });
                await(screen,attach,()->find(dialog(focused),log)!=null);
                if(capture){
                    SystemClock.sleep(550);
                    screen.onActivity(a->{
                        View root=dialog(focused);
                        assertNotNull(root);
                        assertNotNull(find(root,log));
                        assertEquals(display,root.getDisplay().getDisplayId());
                        assertEquals("dev.picbranch.audit",a.getPackageName());
                    });
                    android.os.Bundle status=new android.os.Bundle();
                    status.putString("feedbackPreview",AppLanguage.locale().getLanguage());
                    runner.sendStatus(2,status);
                    SystemClock.sleep(1300);
                }
                screen.onActivity(a->{
                    View root=dialog(focused);
                    View send=root.findViewById(android.R.id.button1);
                    assertTrue(send.isEnabled());
                    android.widget.EditText draft=root.findViewById(android.R.id.edit);
                    draft.setText(new String(new char[2000]).replace((char)0,'A'));
                    assertFalse(send.isEnabled());
                    text(root,attach).performClick();
                    assertNull(find(root,log));
                    assertTrue(send.isEnabled());
                    assertEquals(2000,draft.length());
                    draft.setText("");
                    assertFalse(send.isEnabled());
                    text(root,attach).performClick();
                    assertTrue(root.findViewById(android.R.id.button2).performClick());
                });
                await(screen,label,()->dialog(focused)==null && dialog(root->root.hasWindowFocus()
                        && text(root,label)!=null)!=null);
                screen.onActivity(a->clickRow(a.getWindow().getDecorView(),label));
                await(screen,label,()->dialog(focused)!=null);
                screen.onActivity(a->{
                    View root=dialog(focused);
                    assertFalse(((android.widget.CheckBox)text(root,attach)).isChecked());
                    assertNull(find(root,log));
                    assertTrue(root.findViewById(android.R.id.button2).performClick());
                });
            }
        }finally{
            if(capture){
                Appearance.mode(app,original);
                if(language!=null)AppLanguage.set(app,previous);
            }
        }
    }
    @Test public void applicationResetExplainsWhichSortingModesAreKept()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            String resetLabel=AppLanguage.text(R.string.pb_settings_reset_app);
            String resetGroup=AppLanguage.text(R.string.pb_visual_reset_group);
            String keepGroup=AppLanguage.text(R.string.pb_visual_keep_group);
            String resetDetails=AppLanguage.text(R.string.pb_settings_reset_app_explanation)+" "
                    +AppLanguage.text(R.string.pb_visual_reset_home_sort);
            String keptDetails=AppLanguage.text(R.string.pb_settings_reset_retained)+" "
                    +AppLanguage.text(R.string.pb_visual_keep_home_photo_sort);
            screen.onActivity(activity->clickRow(activity.getWindow().getDecorView(),resetLabel));
            await(screen,resetLabel,()->dialog(root->text(root,resetGroup)!=null)!=null);
            screen.onActivity(activity->{
                View root=dialog(window->text(window,resetGroup)!=null);
                assertNotNull(root);
                TextView resetting=text(root,resetGroup),retaining=text(root,keepGroup);
                assertNotNull(retaining);
                assertTrue(ViewCompat.isAccessibilityHeading(resetting));
                assertTrue(ViewCompat.isAccessibilityHeading(retaining));
                assertNotNull(resetting.getCompoundDrawablesRelative()[0]);
                assertNotNull(retaining.getCompoundDrawablesRelative()[0]);
                assertNotNull(text(root,resetDetails));
                assertNotNull(text(root,keptDetails));
                assertTrue(root.findViewById(android.R.id.button2).performClick());
            });
            await(screen,resetLabel,()->dialog(root->text(root,resetGroup)!=null)==null);
        }
    }

    @Test public void browsingGroupsShareOneSurfaceAndKeepPanelAndSearchActionsIndependent()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            View[] controls=new View[2];
            screen.onActivity(a->{
                View root=a.getWindow().getDecorView();
                for(int i=0;i<2;i++){
                    String title=i==0?"系统相册 / 自定义相册":"二级资源管理器";
                    int cardId=i==0?R.id.pb_home_browsing:R.id.pb_explorer_browsing;
                    View card=a.findViewById(cardId);
                    assertNotNull(card);
                    assertNotNull(card.getBackground());
                    TextView entry=text(card,title);
                    assertNotNull(entry);
                    assertNotNull(entry.getCompoundDrawablesRelative()[0]);
                    RadioButton radio=option(card,i==0?"相册列表":"文件列表");
                    controls[i]=radio;
                    assertEquals(2,((RadioGroup)radio.getParent()).getChildCount());
                    radio.performClick();
                    assertTrue(radio.isChecked());
                    assertNull("选择视图时不会打开高级显示面板",dialog(v->v.findViewById(cardId)==null && text(v,title)!=null));
                }
                SettingsPanel settings=(SettingsPanel)find(root,v->v instanceof SettingsPanel);
                settings.search("位置索引");
                assertTrue(controls[0].isShown());
                assertFalse(controls[1].isShown());
                assertFalse(a.findViewById(R.id.pb_home_browsing).isShown());
                assertFalse(a.findViewById(R.id.pb_explorer_browsing).isShown());
                settings.search("");
                assertSame(controls[0],option(a.findViewById(R.id.pb_home_browsing),"相册列表"));
                assertSame(controls[1],option(a.findViewById(R.id.pb_explorer_browsing),"文件列表"));
                clickRow(a.findViewById(R.id.pb_home_browsing),"系统相册 / 自定义相册");
            });
            await(screen,"首页高级显示打开",()->dialog(v->v.findViewById(R.id.pb_home_browsing)==null
                    && text(v,"系统相册 / 自定义相册")!=null && text(v,"完成")!=null)!=null);
            screen.onActivity(a->clickRow(dialog(v->v.findViewById(R.id.pb_home_browsing)==null
                    && text(v,"系统相册 / 自定义相册")!=null && text(v,"完成")!=null),"完成"));
            await(screen,"首页高级显示关闭",()->dialog(v->v.findViewById(R.id.pb_home_browsing)==null
                    && text(v,"系统相册 / 自定义相册")!=null && text(v,"完成")!=null)==null);
            screen.onActivity(a->clickRow(a.findViewById(R.id.pb_explorer_browsing),"二级资源管理器"));
            await(screen,"资源管理器高级显示打开",()->dialog(v->v.findViewById(R.id.pb_explorer_browsing)==null
                    && text(v,"二级资源管理器")!=null && text(v,"应用")!=null)!=null);
        }
    }

    @Test public void shortChoicesAreDirectSearchableAndSyncWithPreferences()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        Prefs stored=new Prefs(context);
        int originalThreads=stored.scanThreads(), targetThreads=originalThreads==3?4:3;
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            View[] threadRow={null};
            screen.onActivity(a->{
                Prefs prefs=new Prefs(a);
                View root=a.getWindow().getDecorView();
                RadioButton home=option(root,"相册列表"),explorer=option(root,"文件列表"),landscape=option(root,"横屏");
                assertSame(option(root,"缩略图画册").getParent(),home.getParent());
                assertSame(option(root,"缩略图网格").getParent(),explorer.getParent());
                assertEquals(3,((RadioGroup)landscape.getParent()).getChildCount());
                home.performClick();explorer.performClick();
                assertTrue(home.isChecked() && explorer.isChecked());
                assertEquals("directories",prefs.home());assertEquals("list",prefs.explorerGrid());
                SettingsPanel panel=(SettingsPanel)find(root,v->v instanceof SettingsPanel);
                panel.search("位置索引");
                assertTrue(home.isShown());
                assertFalse(explorer.isShown());
                panel.search("固定横屏");
                assertTrue(landscape.isShown());
                assertTrue(option(root,"跟随").isShown());
                assertFalse(home.isShown());
                int settingsOrientation=a.getRequestedOrientation();
                landscape.performClick();
                assertEquals("landscape",prefs.orientation());
                assertTrue(landscape.isChecked());
                assertEquals(settingsOrientation,a.getRequestedOrientation());
                panel.search("工作线程");
                assertFalse(landscape.isShown());
                TextView heading=text(root,AppLanguage.text(R.string.pb_settings_scan_threads));
                assertNotNull("旧别名仍应搜到扫描线程数",heading);
                threadRow[0]=(View)heading.getParent();
                SeekBar found=slider(threadRow[0]);
                assertNotNull(found);
                assertTrue(found.isShown());
            });
            await(screen,"扫描线程数完成布局",()->threadRow[0].isLaidOut() && !threadRow[0].isLayoutRequested());
            screen.onActivity(a->{
                View root=a.getWindow().getDecorView();
                LinearLayout row=(LinearLayout)threadRow[0];
                SeekBar threads=slider(row);
                assertEquals("滑轨用真实线程数作为区间",4,threads.getMax());
                assertEquals(1,threads.getMin());
                assertEquals(originalThreads,threads.getProgress());
                assertEquals("标题与滑轨在同一横排",LinearLayout.HORIZONTAL,row.getOrientation());
                assertNotNull("滑轨显示独立读数",text(row,threadLabel(originalThreads)));
                assertEquals("滑轨用标题作无障碍名称",AppLanguage.text(R.string.pb_settings_scan_threads),
                        threads.getContentDescription());
                assertEquals("当前值只由无障碍状态描述播报",threadLabel(originalThreads),
                        String.valueOf(ViewCompat.getStateDescription(threads)));
                seekTo(threads,targetThreads);
                assertEquals(targetThreads,stored.scanThreads());
                assertNotNull(text(row,threadLabel(targetThreads)));
                assertEquals("拖动结束后状态描述同步",threadLabel(targetThreads),
                        String.valueOf(ViewCompat.getStateDescription(threads)));
                SettingsPanel panel=(SettingsPanel)find(root,v->v instanceof SettingsPanel);
                panel.search("导入字体");
                assertTrue(root.findViewById(R.id.pb_settings_import_font_action).isShown());
                assertFalse(threads.isShown());
                panel.search("壁纸");
                assertTrue(text(root,"自定义背景").isShown());
                assertFalse(root.findViewById(R.id.pb_settings_import_font_action).isShown());
                panel.search("");
                // The album toolbar can update the same preference while the settings view is attached.
                new Prefs(a).setHome("albums");
                assertFalse(option(root,"相册列表").isChecked());
                assertTrue(option(root,"缩略图画册").isChecked());
            });
            screen.recreate();
            screen.onActivity(a->{
                View root=a.getWindow().getDecorView();
                assertTrue(option(root,"文件列表").isChecked());
                assertTrue(option(root,"横屏").isChecked());
                SeekBar threads=slider((View)text(root,AppLanguage.text(R.string.pb_settings_scan_threads)).getParent());
                assertEquals(targetThreads,threads.getProgress());
                assertEquals(targetThreads,stored.scanThreads());
            });
        }finally{stored.setScanThreads(originalThreads);}
    }

    @Test public void orientationChoicesHaveIconsOnOneScrollableRowAndKeepStoredValues()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            HorizontalScrollView[] viewport={null};
            RadioButton[] lastChoice={null};
            int[] narrowWidth={0};
            screen.onActivity(a->{
                View root=a.getWindow().getDecorView();
                SettingsPanel panel=(SettingsPanel)find(root,v->v instanceof SettingsPanel);
                RadioButton follow=option(root,"跟随"), portrait=option(root,"竖屏");
                RadioGroup group=(RadioGroup)follow.getParent();
                TextView heading=text(root,"屏幕方向");
                assertTrue(follow.isChecked());
                assertSame(heading.getParent(),group.getParent());
                for(String alias:new String[]{"跟随系统","固定横屏","固定竖屏"}){
                    panel.search(alias);
                    assertTrue(alias,group.isShown());
                }
                viewport[0]=(HorizontalScrollView)((View)group.getParent()).getParent();
                lastChoice[0]=portrait;
                narrowWidth[0]=Math.round(160*a.getResources().getDisplayMetrics().density);
                ViewGroup.LayoutParams params=viewport[0].getLayoutParams();
                params.width=narrowWidth[0];
                viewport[0].setLayoutParams(params);
            });
            await(screen,"横向视口重新布局",()->viewport[0].getWidth()==narrowWidth[0]
                    && viewport[0].getChildAt(0).getWidth()>narrowWidth[0]);
            screen.onActivity(a->{
                View root=a.getWindow().getDecorView();
                TextView heading=text(root,"屏幕方向");
                RadioGroup group=(RadioGroup)lastChoice[0].getParent();
                String[] expected={"跟随","横屏","竖屏"};
                assertOneRow(heading,group,expected);
                for(int i=0;i<expected.length;i++){
                    RadioButton choice=(RadioButton)group.getChildAt(i);
                    assertNotNull(choice.getCompoundDrawablesRelative()[0]);
                }
                int right=group.getLeft()+lastChoice[0].getRight();
                int width=viewport[0].getWidth();
                assertTrue(right>viewport[0].getScrollX()+width);
                viewport[0].scrollTo(right-width,0);
                int offset=viewport[0].getScrollX();
                assertTrue(group.getLeft()+lastChoice[0].getLeft()>=offset);
                assertTrue(right<=offset+width);
                Prefs prefs=new Prefs(a);
                assertTrue(lastChoice[0].performClick());
                assertEquals("portrait",prefs.orientation());
                assertTrue(option(root,"跟随").performClick());
                assertEquals("auto",prefs.orientation());
            });
        }
    }

    private static void assertOneRow(TextView heading,RadioGroup group,String... expected){
        assertSame(heading.getParent(),group.getParent());
        assertEquals(expected.length,group.getChildCount());
        AccessibilityNodeInfo.CollectionInfo collection=group.createAccessibilityNodeInfo().getCollectionInfo();
        assertNotNull(collection);
        assertEquals(1,collection.getRowCount());
        assertEquals(expected.length,collection.getColumnCount());
        int touchTarget=Math.round(48*group.getResources().getDisplayMetrics().density);
        for(int i=0;i<expected.length;i++){
            assertTrue(group.getChildAt(i) instanceof RadioButton);
            RadioButton choice=(RadioButton)group.getChildAt(i);
            assertEquals(expected[i],choice.getText().toString());
            assertEquals(heading.getText()+"，"+expected[i],choice.getContentDescription());
            assertEquals(heading.getTop()+heading.getHeight()/2f,
                    group.getTop()+choice.getTop()+choice.getHeight()/2f,1f);
            assertTrue(choice.getWidth()>=touchTarget && choice.getHeight()>=touchTarget);
        }
    }

    private static RadioButton option(View root,String name){
        View view=find(root,v->v instanceof RadioButton b && name.contentEquals(b.getText()));
        assertNotNull(name,view);
        return (RadioButton)view;
    }

    @Test public void browsingIllustrationsFollowEachScreensPreferencesInPlace()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        ExplorerDisplay explorer=new ExplorerDisplay(context);
        int priorColumns=explorer.thumbnailColumns();
        DisplayDensity priorDensity=explorer.density();
        int nextColumns=priorColumns==2?3:2;
        DisplayDensity nextDensity=priorDensity==DisplayDensity.COMPACT?DisplayDensity.STANDARD:DisplayDensity.COMPACT;
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(a->{
                Prefs home=new Prefs(a);
                View root=a.getWindow().getDecorView();
                RadioButton homeGrid=option(root,"缩略图画册"),homeList=option(root,"相册列表");
                RadioButton filesGrid=option(root,"缩略图网格"),filesList=option(root,"文件列表");
                Drawable initialFilesGrid=filesGrid.getCompoundDrawables()[1];
                Drawable initialFilesList=filesList.getCompoundDrawables()[1];
                home.setHomeColumns(4);
                home.setHomeDensity(DisplayDensity.ROOMY);
                assertIllustration(homeGrid,DisplayChoiceRow.columnPreview(a,4));
                assertIllustration(homeList,DisplayChoiceRow.densityPreview(a,DisplayDensity.ROOMY));
                assertSame(initialFilesGrid,filesGrid.getCompoundDrawables()[1]);
                assertSame(initialFilesList,filesList.getCompoundDrawables()[1]);
                Drawable updatedHomeGrid=homeGrid.getCompoundDrawables()[1];
                Drawable updatedHomeList=homeList.getCompoundDrawables()[1];
                saveExplorerLayout(explorer,nextColumns,nextDensity);
                assertIllustration(filesGrid,DisplayChoiceRow.columnPreview(a,nextColumns));
                assertIllustration(filesList,DisplayChoiceRow.densityPreview(a,nextDensity));
                assertNotSame(initialFilesGrid,filesGrid.getCompoundDrawables()[1]);
                assertNotSame(initialFilesList,filesList.getCompoundDrawables()[1]);
                assertSame(updatedHomeGrid,homeGrid.getCompoundDrawables()[1]);
                assertSame(updatedHomeList,homeList.getCompoundDrawables()[1]);
                assertSame(homeGrid,option(root,"缩略图画册"));
                assertSame(filesGrid,option(root,"缩略图网格"));
            });
        }finally{saveExplorerLayout(explorer,priorColumns,priorDensity);}
    }

    private static void saveExplorerLayout(ExplorerDisplay display,int columns,DisplayDensity density){
        display.save(display.fieldLayout(true),display.fieldLayout(false),display.fonts(),display.includeVideos(),columns,
                density,display.thumbnailRatio(),display.thumbnailOverlay(),display.savedSpacing(),display.thumbnailTitleLines());
    }

    private static void assertIllustration(RadioButton option,Drawable expected){
        Drawable shown=option.getCompoundDrawables()[1];
        assertTrue(((BitmapDrawable)shown).getBitmap().sameAs(((BitmapDrawable)expected).getBitmap()));
    }

    @Test public void modeChoicesSaveAndAdjustmentsResetOnScreen() throws Exception {
        Context c=ApplicationProvider.getApplicationContext();
        Prefs p=new Prefs(c);
        int priorThreads=p.scanThreads(); String priorFit=p.fit();
        boolean negative=p.negative(), mono=p.monochrome();
        int hue=p.hue(), brightness=p.brightness();
        DeviceUi.foreground();
        try (ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)) {
            SeekBar[] threadBars={null};
            screen.onActivity(a->threadBars[0]=threadSlider(a.getWindow().getDecorView()));
            await(screen,"扫描线程滑轨完成布局",()->threadBars[0]!=null && threadBars[0].isLaidOut()
                    && threadBars[0].getWidth()>0);
            screen.onActivity(a->{
                seekTo(threadBars[0],3);
                assertEquals(3,new Prefs(a).scanThreads());
            });
            screen.onActivity(a->clickRow(a.getWindow().getDecorView(),AppLanguage.text(R.string.pb_settings_reader_title)));
            await(screen,"默认缩放",()->dialog(v->text(v,"默认缩放")!=null)!=null);
            screen.onActivity(a->{
                View root=dialog(v->text(v,"默认缩放")!=null);
                RadioButton fill=option(root,"填满并裁切");
                fill.performClick();
                assertTrue(fill.isChecked());
                assertTrue(text(root,"完成").performClick());
            });
            await(screen,"关闭阅读与导航",()->dialog(v->text(v,"默认缩放")!=null)==null);
            screen.recreate();
            screen.onActivity(a -> {
                View root=a.getWindow().getDecorView();
                assertEquals(3,threadSlider(root).getProgress()); assertNull(text(root,"默认缩放"));
                assertEquals(3,new Prefs(a).scanThreads()); assertEquals("cover",new Prefs(a).fit());
                clickRow(root,"图像调整");
            });
            await(screen,"调色面板",() -> dialog(root -> text(root,"负片")!=null)!=null);
            screen.onActivity(a -> {
                View root=dialog(v -> text(v,"负片")!=null);
                assertTrue(text(root,SettingsDefaults.label()).performClick());
                // CompoundButton toggles before delegating to View.performClick.
                // A false return is valid when no separate click listener is registered.
                Switch inverse=(Switch)text(root,"负片"), gray=(Switch)text(root,"黑白");
                inverse.performClick(); gray.performClick();
                assertTrue("负片开关",inverse.isChecked()); assertTrue("黑白开关",gray.isChecked());
                ((SeekBar)find(root,v -> "色调".equals(v.getContentDescription()))).setProgress(90);
                ((SeekBar)find(root,v -> "亮度".equals(v.getContentDescription()))).setProgress(25);
                assertTrue(p.negative()); assertTrue(p.monochrome());
                assertEquals(90,p.hue()); assertEquals(25,p.brightness());
            });
            screen.recreate();
            await(screen,"调色面板随重建恢复",() -> dialog(root -> text(root,"负片")!=null)!=null);
            screen.onActivity(a -> {
                View root=dialog(v -> text(v,"负片")!=null);
                assertTrue(((Switch)text(root,"负片")).isChecked());
                assertTrue(((Switch)text(root,"黑白")).isChecked());
                assertNotNull(text(root,"90°")); assertNotNull(text(root,"25%"));
                assertTrue(text(root,SettingsDefaults.label()).performClick());
                assertNull(p.colorFilter());
                assertTrue(text(root,"完成").performClick());
                assertNotNull(text(a.getWindow().getDecorView(),"原色"));
            });
        } finally {
            p.setScanThreads(priorThreads); p.setFit(priorFit);
            p.setNegative(negative); p.setMonochrome(mono); p.setHue(hue); p.setBrightness(brightness);
        }
    }

    @Test public void singleTapShortcutKeepsCustomActionsUntilAnOptionIsChosen() throws Exception {
        Context app=ApplicationProvider.getApplicationContext();
        ReaderOptions reader=new ReaderOptions(app);
        DeviceUi.foreground();
        reader.put("single","vertical");
        assertEquals("vertical",reader.single());
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            exerciseSingleTapChoices(screen,reader);
        }
    }

    private static void exerciseSingleTapChoices(ActivityScenario<SettingsActivity> screen,ReaderOptions reader){
        awaitSingleTapSummary(screen,ReaderTapLayout.VERTICAL);
        String title=AppLanguage.text(R.string.pb_settings_single_tap_regions);
        String vertical=ReaderTapLayout.VERTICAL.label();
        String zoom=ReaderTapLayout.ZOOM.label();
        String cancel=AppLanguage.text(R.string.pb_action_cancel);
        screen.onActivity(activity->assertTrue(singleTapRow(activity).performClick()));
        await(screen,"单击选项已打开",()->singleTapDialog(title)!=null);
        screen.onActivity(activity->{
            View dialog=singleTapDialog(title);
            ListView choices=(ListView)find(dialog,view->view instanceof ListView);
            assertEquals(10,choices.getCount());
            assertEquals(vertical,choices.getItemAtPosition(choices.getCheckedItemPosition()));
            View cancelButton=text(dialog,cancel);
            assertNotNull(cancelButton);
            assertTrue(cancelButton.performClick());
            assertEquals("vertical",reader.single());
        });
        await(screen,"取消未修改单击方案",()->singleTapDialog(title)==null);
        awaitSingleTapSummary(screen,ReaderTapLayout.VERTICAL);
        choose(screen,title,zoom);
        await(screen,"选择后关闭",()->singleTapDialog(title)==null);
        awaitSingleTapSummary(screen,ReaderTapLayout.ZOOM);
        screen.onActivity(activity->{
            assertEquals("zoom",reader.single());
            clickRow(activity.getWindow().getDecorView(),AppLanguage.text(R.string.pb_settings_reader_title));
        });
        String readerTitle=AppLanguage.text(R.string.pb_settings_reader_title);
        await(screen,"阅读与导航面板可调同一动作",()->readerTapChoice(readerTitle,title)!=null);
        screen.onActivity(activity->assertTrue(readerTapChoice(readerTitle,title).performClick()));
        await(screen,"两处入口显示同一个选中动作",()->singleTapDialog(title)!=null);
        screen.onActivity(activity->{
            ListView options=(ListView)find(singleTapDialog(title),view->view instanceof ListView);
            assertEquals(zoom,options.getItemAtPosition(options.getCheckedItemPosition()));
        });
    }

    private static View readerTapChoice(String readerTitle,String title){
        View window=dialog(root->text(root,readerTitle)!=null
                && find(root,view->view.isClickable() && title.contentEquals(String.valueOf(view.getContentDescription())))!=null);
        return find(window,view->view.isClickable() && title.contentEquals(String.valueOf(view.getContentDescription())));
    }

    private static View singleTapRow(SettingsActivity activity){
        View row=text(activity.getWindow().getDecorView(),AppLanguage.text(R.string.pb_settings_single_tap_regions));
        if(row==null)return null;
        while(!row.isClickable() && row.getParent() instanceof View parent)row=parent;
        return row.isClickable()?row:null;
    }

    private static void awaitSingleTapSummary(ActivityScenario<SettingsActivity> screen,ReaderTapLayout layout){
        long deadline=SystemClock.uptimeMillis()+5000;
        boolean[] ready={false};
        String[] actual={""};
        do{
            screen.onActivity(activity->{
                View row=singleTapRow(activity);
                ready[0]=row!=null && row.isLaidOut() && text(row,layout.label())!=null;
                View summary=find(row,view->view instanceof TextView value
                        && !AppLanguage.text(R.string.pb_settings_single_tap_regions).contentEquals(value.getText()));
                actual[0]=(summary instanceof TextView label?label.getText():"无摘要")
                        +" / ReaderOptions="+new ReaderOptions(activity).single();
            });
            if(ready[0])return;
            SystemClock.sleep(32);
        }while(SystemClock.uptimeMillis()<deadline);
        fail("单击分区摘要应为 "+layout.label()+"，实际 "+actual[0]);
    }

    private static View singleTapDialog(String title){
        return dialog(root->text(root,title)!=null && find(root,view->view instanceof ListView)!=null);
    }

    @Test public void videoSpeedCanCancelAndResetBeforePlaybackIsReady() throws Exception {
        Context context=ApplicationProvider.getApplicationContext();
        Entry entry=new Entry("missing","测试.mp4","video/mp4",false,0,0);
        Intent intent=VideoActivity.openIntent(context,"local."+UUID.randomUUID(),entry).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        DeviceUi.foreground();
        try(ActivityScenario<VideoActivity> screen=ActivityScenario.launch(intent)){
            choose(screen,"倍速 1×","1.5×");
            screen.recreate();
            clickSpeedControl(screen);
            screen.onActivity(a->{
                View root=dialog(v->text(v,"播放倍速")!=null && find(v,t->t instanceof ListView)!=null);
                ListView options=(ListView)find(root,t->t instanceof ListView);
                assertEquals("1.5×",options.getItemAtPosition(options.getCheckedItemPosition()));
                assertTrue(text(root,"取消").performClick());
            });
            clickSpeedControl(screen);
            screen.onActivity(a->{
                View root=dialog(v->text(v,"播放倍速")!=null && text(v,SettingsDefaults.label())!=null);
                assertTrue(text(root,SettingsDefaults.label()).performClick());
            });
            screen.onActivity(a->assertNotNull(text(a.getWindow().getDecorView(),"倍速 1×")));
        }
    }

    private static void clickSpeedControl(ActivityScenario<VideoActivity> screen){
        await(screen,"倍速弹窗关闭",()->dialog(v->text(v,"播放倍速")!=null)==null);
        screen.onActivity(a->clickRow(a.getWindow().getDecorView(),"倍速 1.5×"));
        await(screen,"倍速弹窗打开",()->dialog(v->text(v,"播放倍速")!=null && find(v,t->t instanceof ListView)!=null)!=null);
    }

    private static void choose(ActivityScenario<?> screen,String setting,String option) {
        screen.onActivity(a -> clickRow(a.getWindow().getDecorView(),setting));
        await(screen,setting,() -> dialog(v -> find(v,t -> t instanceof ListView)!=null)!=null);
        screen.onActivity(a -> {
            View root=dialog(v -> find(v,t -> t instanceof ListView)!=null);
            ListView options=(ListView)find(root,t -> t instanceof ListView);
            for (int i=0; i<options.getCount(); i++) {
                if (option.equals(options.getItemAtPosition(i))) {
                    View child=options.getChildAt(i-options.getFirstVisiblePosition());
                    assertTrue(options.performItemClick(child,i,options.getItemIdAtPosition(i)));
                    return;
                }
            }
            fail("找不到选项 "+option);
        });
    }
    private static void clickRow(View root,String label) {
        View v=text(root,label);
        assertNotNull(label,v);
        while (!v.isClickable() && v.getParent() instanceof View) v=(View)v.getParent();
        assertTrue(label,v.performClick());
    }
    private static View dialog(Predicate<View> match) {
        for (View root : WindowInspector.getGlobalWindowViews())
            if (root.isShown() && root.isLaidOut() && match.test(root)) return root;
        return null;
    }
    private static TextView text(View v,String value) {
        return (TextView)find(v, child -> child instanceof TextView
                && value.contentEquals(((TextView)child).getText()));
    }
    private static SeekBar slider(View row) {
        return (SeekBar)find(row, child -> child instanceof SeekBar);
    }
    private static SeekBar threadSlider(View root) {
        String title=AppLanguage.text(R.string.pb_settings_scan_threads);
        return (SeekBar)find(root,child->child instanceof SeekBar bar
                && title.contentEquals(bar.getContentDescription()));
    }
    private static void assertScanThreadSlider(View root,int threads) {
        SeekBar slider=threadSlider(root);
        assertNotNull("扫描线程数使用滑轨",slider);
        assertEquals(1,slider.getMin());
        assertEquals(4,slider.getMax());
        assertEquals(threads,slider.getProgress());
        assertNotNull("滑轨带刻度",slider.getTickMark());
        assertVisibleThumb(slider);
    }
    /** Taps the centre of a discrete slot; a bare ACTION_UP commits it exactly like a finger does. */
    private static void seekTo(SeekBar bar,int value) {
        int min=bar.getMin(),max=bar.getMax();
        int slots=Math.max(2,max-min+1);
        int slot=Math.max(0,Math.min(slots-1,value-min));
        int available=Math.max(1,bar.getWidth()-bar.getPaddingLeft()-bar.getPaddingRight());
        float x=bar.getPaddingLeft()+available*(2f*slot+1)/(2f*slots);
        long now=SystemClock.uptimeMillis();
        MotionEvent up=MotionEvent.obtain(now,now,MotionEvent.ACTION_UP,x,bar.getHeight()/2f,0);
        bar.dispatchTouchEvent(up);
        up.recycle();
    }
    private static String threadLabel(int threads) {
        int id=threads<=1?R.string.pb_settings_threads_one:threads==2?R.string.pb_settings_threads_two
                :threads==3?R.string.pb_settings_threads_three:R.string.pb_settings_threads_four;
        return AppLanguage.text(id);
    }
    private static View find(View v,Predicate<View> match) {
        if (v==null || match.test(v)) return v;
        if (v instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)v;
            for (int i=0;i<group.getChildCount();i++) {
                View result=find(group.getChildAt(i),match);
                if (result!=null) return result;
            }
        }
        return null;
    }
    private static void await(ActivityScenario<?> screen,String name,
                              java.util.function.BooleanSupplier present) {
        long until=SystemClock.uptimeMillis()+5000;
        boolean[] ok={false};
        while (SystemClock.uptimeMillis()<until) {
            screen.onActivity(a -> ok[0]=present.getAsBoolean());
            if (ok[0]) return;
            SystemClock.sleep(32);
        }
        fail("界面超时 "+name);
    }
}
