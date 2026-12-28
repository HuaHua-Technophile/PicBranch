package dev.picbranch;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.graphics.Rect;
import android.os.Build;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inspector.WindowInspector;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.Switch;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion=29)
public final class AppearanceNavigationDeviceTest {
    @Rule public final DisplayPrefsRule display=new DisplayPrefsRule();

    @Test public void applicationDialogsShareWindowMotionBeforeShowing()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent(app,MainActivity.class))){
            screen.onActivity(a->{
                AlertDialog dialog=Appearance.dialog(a).setTitle("动效测试").create();
                assertFalse(dialog.isShowing());
                dialog.getWindow().getDecorView();
                assertEquals(R.style.BranchDialogMotion,dialog.getWindow().getAttributes().windowAnimations);
                DatePickerDialog calendar=new DatePickerDialog(Appearance.dialog(a).getContext(),null,2026,11,3);
                Appearance.prepareDialogMotion(calendar);
                assertFalse(calendar.isShowing());
                calendar.getWindow().getDecorView();
                assertEquals(R.style.BranchDialogMotion,calendar.getWindow().getAttributes().windowAnimations);
                int[] phases={android.R.attr.windowEnterAnimation,android.R.attr.windowExitAnimation};
                TypedArray ids=a.obtainStyledAttributes(R.style.BranchDialogMotion,phases);
                try{
                    assertEquals(R.anim.pb_dialog_enter,ids.getResourceId(0,0));
                    assertEquals(R.anim.pb_dialog_exit,ids.getResourceId(1,0));
                }finally{ids.recycle();}
            });
        }
    }

    @Test public void themeAndAccentApplyToNativeWidgetsAndSurviveRecreation()throws Exception {
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences prefs=app.getSharedPreferences("appearance",Context.MODE_PRIVATE);
        String previousMode=prefs.getString("mode",null),previousAccent=prefs.getString("accent",null);
        prefs.edit().remove("mode").remove("accent").commit();
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(intent(app,SettingsActivity.class))){
            assertEquals("system",Appearance.mode(app));assertEquals("system",Appearance.accent(app));
            await(screen,"主题区完成布局",a->settingLabel(a,"主题").isLaidOut() && a.findViewById(R.id.pb_home_browsing).isLaidOut());
            screen.onActivity(a->{
                View stripe=(View)settingLabel(a,"主题").getParent();
                View scroll=(View)stripe.getParent();
                ThemeDeviceTest.assertPanelLightweight((View)scroll.getParent());
                ThemeDeviceTest.assertPanelLightweight(a.findViewById(R.id.pb_home_browsing));
                RadioButton first=inlineOption(a,"主题，跟随系统");
                assertSame(stripe,((View)first.getParent()).getParent());
                assertAppearanceCardInsets(a);
                for(String name:Appearance.modeNames()){
                    RadioButton option=inlineOption(a,"主题，"+name);
                    assertSame(first.getParent(),option.getParent());
                    assertEquals(first.getTop(),option.getTop());
                    assertNotNull(option.getCompoundDrawablesRelative()[0]);
                }
                SettingsPanel panel=(SettingsPanel)find(a.getWindow().getDecorView(),v->v instanceof SettingsPanel);
                panel.search("纯黑");
                assertTrue(inlineOption(a,"主题，黑色").isShown());
                panel.search("适配系统");
                assertTrue(inlineOption(a,"主题，跟随系统").isShown());
                panel.search("");
            });
            chooseMode(screen,"亮色",0xfff6f7f1);
            chooseMode(screen,"暗色",0xff14161a);
            chooseMode(screen,"黑色",0xff000000);
            screen.onActivity(a->assertTrue(inlineOption(a,"主题色，海蓝").performClick()));
            await(screen,"暗色海蓝已应用",a->a.ink(R.color.pb_accent)==0xff9ccaff);
            screen.recreate();
            await(screen,"新主题完成布局",a->a.findViewById(R.id.pb_home_browsing).isLaidOut());
            screen.onActivity(a->{
                assertEquals(0xff9ccaff,a.ink(R.color.pb_accent));
                assertEquals(0xff9ccaff,nativeAccent(a));
                assertEquals(0xff000000,a.ink(R.color.pb_background));
                assertTrue(inlineOption(a,"主题色，海蓝").isChecked());
                assertAppearanceCardInsets(a);
            });
            screen.onActivity(a->assertTrue(inlineOption(a,"主题色，适配系统").performClick()));
            try{
                await(screen,"系统主题色",a->"system".equals(Appearance.accent(a)) &&
                        a.ink(R.color.pb_accent)==nativeAccent(a) &&
                        (Build.VERSION.SDK_INT<31 || a.ink(R.color.pb_accent)==a.getColor(android.R.color.system_accent1_200)));
            }catch(AssertionError failure){
                String[] diagnostic={""};
                screen.onActivity(a->diagnostic[0]=String.format(java.util.Locale.ROOT,
                        "主题色 %s，绘制 #%08X，原生控件 #%08X，系统 #%08X，配置 %d",
                        Appearance.accent(a),a.ink(R.color.pb_accent),nativeAccent(a),
                        Build.VERSION.SDK_INT>=31?a.getColor(android.R.color.system_accent1_200):0,
                        a.getResources().getConfiguration().uiMode));
                throw new AssertionError(diagnostic[0],failure);
            }
            boolean night=(app.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    ==Configuration.UI_MODE_NIGHT_YES;
            chooseMode(screen,"跟随系统",night?0xff000000:0xfff6f7f1);
        }finally{
            restore(prefs.edit(),"mode",previousMode).apply();
            restore(prefs.edit(),"accent",previousAccent).apply();
        }
    }

    @Test public void dockFollowsScrollAndSwitchesSourceTabs()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent(app,MainActivity.class))){
            await(screen,"首页索引就绪",a->((ShelfAlbums)albums(a).getAdapter()).loaded());
            screen.onActivity(a->{
                List<LibraryShelf.Album> system=new ArrayList<>();
                for(int i=0;i<45;i++)system.add(new LibraryShelf.Album("media.fixture-"+i,"相册 "+i,"",1,null,1));
                List<LibraryShelf.Album> custom=List.of(new LibraryShelf.Album("local.fixture","导入画册","",1,null,1));
                ((ShelfAlbums)albums(a).getAdapter()).replace(system,custom,false,false);
            });
            await(screen,"合成画册可滚动",a->albums(a).canScrollVertically(1));
            screen.onActivity(a->albums(a).smoothScrollBy(0,albums(a).getHeight()/2));
            await(screen,"顺向滚动隐藏底栏",a->dock(a).getVisibility()==View.INVISIBLE);
            screen.onActivity(a->{
                View dock=dock(a);
                for(String label:new String[]{"系统相册","自定义相册","播放列表","看图历史","设置"}){
                    View item=description(dock,label);
                    assertFalse("底栏隐藏后项目不接收点按",item.isClickable());
                    assertFalse("底栏隐藏后项目不抢占焦点",item.isFocusable());
                }
            });
            screen.onActivity(a->albums(a).smoothScrollBy(0,-albums(a).getHeight()/4));
            await(screen,"反向滚动显示底栏",a->dock(a).isShown() && dock(a).getTranslationY()==0);
            screen.onActivity(a->{
                ViewGroup dock=(ViewGroup)dock(a);
                View parent=(View)dock.getParent();
                float density=a.getResources().getDisplayMetrics().density;
                assertEquals("底栏水平居中",parent.getWidth(),dock.getLeft()+dock.getRight(),1);
                assertTrue("底栏限制最大宽度",dock.getWidth()<=Math.round(340*density));
                assertTrue("底栏与顶栏两侧留出距离",dock.getWidth()<parent.getWidth()-parent.getPaddingLeft()-parent.getPaddingRight());
                View custom=description(dock,"自定义相册");
                ViewGroup row=(ViewGroup)custom.getParent();
                for(int i=0;i<row.getChildCount();i++){
                    View item=row.getChildAt(i);
                    assertTrue("底栏入口可点按",item.isClickable() && item.getWidth()>=Math.round(48*density));
                    item.setPressed(true);
                    assertNull("点按只显示共用的玻璃背景",item.getBackground());
                    assertNull("点按没有前景叠层",item.getForeground());
                    item.setPressed(false);
                }
                assertTrue(custom.performClick());assertTrue(custom.isSelected());
                if(ValueAnimator.areAnimatorsEnabled())
                    assertFalse("玻璃背景从上一项位置开始移动",indicatorCentered(dock,"自定义相册"));
                assertEntryAnimation(find(frame(a).content,view->view instanceof LibraryShelf));
                ShelfAlbums adapter=(ShelfAlbums)albums(a).getAdapter();
                assertTrue(adapter.positionOf("local.fixture")>=0);
                assertEquals(-1,adapter.positionOf("media.fixture-0"));
                View history=description(dock,"看图历史");
                assertTrue(history.performClick());assertTrue(history.isSelected());
                assertFalse(albums(a).isShown());
                assertEntryAnimation((View)description(a.getWindow().getDecorView(),"看图历史列表").getParent());
            });
            await(screen,"看图历史页与选中背景到位",a->description(a.getWindow().getDecorView(),"看图历史列表").isShown()
                    && indicatorCentered(dock(a),"看图历史")
                    && description(frame(a).header,"按图片").isClickable());
            screen.onActivity(a->{
                LibraryFrame frame=frame(a);
                assertFalse(frame.chrome.getClipChildren());
                assertFalse(frame.chrome.getClipToPadding());
                assertFalse(((ViewGroup)frame.chrome.getParent()).getClipChildren());
                SegmentedChoice grouping=frame.header.findViewById(R.id.pb_history_grouping);
                assertNotNull(grouping);
                assertFalse(grouping.isClickable());
                assertEquals(new Prefs(a).groupHistoryByAlbum()?1:0,grouping.selectedIndex());
                int[] centers=new int[3],xy=new int[2];
                int index=0;
                for(String label:new String[]{"按图片","按相册","清除看图历史"}){
                    View action=description(frame.header,label);
                    assertTrue(action instanceof ImageButton && action.isShown());
                    assertSame(index<2?grouping:frame.actions,action.getParent());
                    assertNotNull(((ImageButton)action).getDrawable());
                    assertEquals(label,action.getTooltipText());
                    action.getLocationInWindow(xy);
                    centers[index++]=xy[0]+action.getWidth()/2;
                }
                assertEquals(Math.abs(centers[1]-centers[0]),Math.abs(centers[2]-centers[1]));
                assertNotEquals(description(frame.header,"按图片").isSelected(),description(frame.header,"按相册").isSelected());
            });
            screen.recreate();
            await(screen,"重建后仍在看图历史",a->description(dock(a),"看图历史").isSelected());
            screen.onActivity(a->{
                LibraryFrame frame=(LibraryFrame)find(a.getWindow().getDecorView(),v->v instanceof LibraryFrame);
                View wallpaper=frame.findViewById(R.id.pb_home_background);
                View settings=description(dock(a),"设置");
                assertTrue(settings.performClick());
                assertTrue(settings.isSelected());
                View panel=find(frame.content,v->v instanceof SettingsPanel);
                assertTrue(panel.isShown());assertEntryAnimation(panel);
                assertSame(wallpaper,a.findViewById(R.id.pb_home_background));
                assertNotNull(find(frame.header,v->v instanceof TextView t && "设置".contentEquals(t.getText())));
                a.onBackPressed();
                assertTrue(description(dock(a),"看图历史").isSelected());
                View system=description(dock(a),"系统相册");
                assertTrue(system.performClick());
                assertTrue(system.isSelected());
                assertEntryAnimation(find(frame(a).content,view->view instanceof LibraryShelf));
                assertSame(wallpaper,a.findViewById(R.id.pb_home_background));
            });
            await(screen,"选中背景在相册项下方",a->indicatorCentered(dock(a),"系统相册"));
        }
    }
    private static boolean indicatorCentered(View dock,String tab){
        View indicator=dock.findViewById(R.id.pb_dock_selection),target=description(dock,tab);
        if(indicator==null || !indicator.isShown() || target==null)return false;
        int[] marker=new int[2],item=new int[2];
        indicator.getLocationInWindow(marker);target.getLocationInWindow(item);
        float markerCenter=marker[0]+indicator.getWidth()*indicator.getScaleX()/2f;
        return Math.abs(markerCenter-item[0]-target.getWidth()/2f)<2;
    }

    @Test public void dockIndicatorFollowsMirroredItemsWithoutResizing()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String custom=AppLanguage.text(R.string.pb_home_custom);
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent(app,MainActivity.class))){
            screen.onActivity(a->{
                dock(a).setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
                a.selectTab(HomeNavigation.CUSTOM);
            });
            await(screen,"LTR selection settled",a->indicatorCentered(dock(a),custom));
            int[] geometry=new int[3];
            screen.onActivity(a->{
                View navigation=dock(a);
                geometry[0]=navigation.getWidth();
                geometry[1]=navigation.getHeight();
                geometry[2]=description(navigation,custom).getLeft();
                navigation.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            });
            await(screen,"RTL layout settled",a->description(dock(a),custom).getLeft()!=geometry[2]
                    && !dock(a).isLayoutRequested());
            screen.onActivity(a->{
                assertEquals(geometry[0],dock(a).getWidth());
                assertEquals(geometry[1],dock(a).getHeight());
                assertTrue(indicatorCentered(dock(a),custom));
            });
        }
    }

    @Test public void dockLabelsUpdateImmediatelyFromSettingsAndSettingsSearch() throws Exception {
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences store=app.getSharedPreferences("display-preferences",Context.MODE_PRIVATE);
        Boolean previous=storedDockLabelChoice(store);
        DeviceUi.foreground();
        assertTrue(store.edit().remove(Prefs.HOME_NAVIGATION_LABELS).commit());
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent(app,MainActivity.class))){
            String settings=AppLanguage.text(R.string.pb_home_settings);
            await(screen,"底栏位于默认选中栏目",a->indicatorCentered(dock(a),AppLanguage.text(R.string.pb_home_system)));
            View[] originalDock={null};
            Switch[] originalSwitch={null};
            int[] labeledHeight={0},labeledBottomInset={0};
            screen.onActivity(a->{
                assertTrue(new Prefs(a).homeNavigationLabels());
                checkDockLabels(a,true,AppLanguage.text(R.string.pb_home_system));
                originalDock[0]=dock(a);
                assertTrue(description(dock(a),settings).performClick());
            });
            await(screen,"带文字的底栏及设置留白完成布局",
                    a->dockSelectionSettled(a,settings) && !settingsPanel(a).isLayoutRequested());
            screen.onActivity(a->{
                labeledHeight[0]=dock(a).getHeight();
                labeledBottomInset[0]=settingsPanel(a).getPaddingBottom();
                Switch toggle=dockLabelsSwitch(a);
                originalSwitch[0]=toggle;
                assertTrue(toggle.isChecked());
                toggle.performClick();
                assertFalse(toggle.isChecked());
                assertFalse(new Prefs(a).homeNavigationLabels());
                assertEquals(View.GONE,dockItemLabel(dock(a),settings).getVisibility());
            });
            await(screen,"隐藏文字后保留选中背景",
                    a->dockSelectionSettled(a,settings) && !settingsPanel(a).isLayoutRequested());
            screen.onActivity(a->{
                assertSame(originalDock[0],dock(a));
                checkDockLabels(a,false,settings);
                assertTrue("纯图标底栏变矮",dock(a).getHeight()<labeledHeight[0]);
                assertTrue("设置内容底部留白随底栏缩小",settingsPanel(a).getPaddingBottom()<labeledBottomInset[0]);
                assertTrue(description(frame(a).header,AppLanguage.text(R.string.pb_action_search)).performClick());
                EditText editor=a.findViewById(R.id.pb_search_input);
                // A localized alias, rather than the switch title, exercises normal settings search.
                editor.setText(AppLanguage.text(R.string.pb_settings_alias_home_navigation_labels).split(" ")[0]);
            });
            await(screen,"搜索结果直接提供同一个开关",a->{
                Switch toggle=dockLabelsSwitch(a);
                return toggle!=null && toggle.isShown() && toggle.getContentDescription()!=null;
            });
            screen.onActivity(a->{
                assertSame(originalDock[0],dock(a));
                Switch result=dockLabelsSwitch(a);
                assertSame(originalSwitch[0],result);
                assertFalse(result.isChecked());
                result.performClick();
                assertTrue(result.isChecked());
                assertTrue(new Prefs(a).homeNavigationLabels());
                assertEquals(View.VISIBLE,dockItemLabel(dock(a),settings).getVisibility());
                a.onBackPressed();
                assertSame(originalSwitch[0],dockLabelsSwitch(a));
                assertTrue(dockLabelsSwitch(a).isChecked());
            });
            await(screen,"恢复文字后保持底栏选择",
                    a->dockSelectionSettled(a,settings) && !settingsPanel(a).isLayoutRequested());
            screen.onActivity(a->{
                assertSame(originalDock[0],dock(a));
                checkDockLabels(a,true,settings);
                assertEquals("显示文字后恢复底栏高度",labeledHeight[0],dock(a).getHeight());
                assertEquals("显示文字后恢复内容底部留白",labeledBottomInset[0],settingsPanel(a).getPaddingBottom());
            });
        }finally{
            restoreDockLabelChoice(store,previous);
        }
    }

    @Test public void readerSettingsEntrySharesTheDockLabelChoiceAfterRecreation() throws Exception {
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences store=app.getSharedPreferences("display-preferences",Context.MODE_PRIVATE);
        Boolean previous=storedDockLabelChoice(store);
        DeviceUi.foreground();
        new Prefs(app).setHomeNavigationLabels(true);
        try{
            // This is the full-screen SettingsActivity opened by the reading menu.
            try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(intent(app,SettingsActivity.class))){
                screen.onActivity(a->{
                    Switch toggle=dockLabelsSwitch(a);
                    assertTrue(toggle.isChecked());
                    toggle.performClick();
                    assertFalse(toggle.isChecked());
                    assertFalse(new Prefs(a).homeNavigationLabels());
                });
                screen.recreate();
                screen.onActivity(a->assertFalse(dockLabelsSwitch(a).isChecked()));
            }
            // Reopen from a newly bound launcher after the settings scenario closes its task.
            DeviceUi.foreground();
            try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent(app,MainActivity.class))){
                String system=AppLanguage.text(R.string.pb_home_system);
                await(screen,"从看图设置保存的选项在首页生效",a->dockSelectionSettled(a,system)
                        && dockItemLabel(dock(a),system).getVisibility()==View.GONE);
                screen.onActivity(a->checkDockLabels(a,false,system));
            }
        }finally{
            restoreDockLabelChoice(store,previous);
        }
    }

    private static void checkDockLabels(MainActivity activity,boolean labelsVisible,String current){
        View dock=dock(activity);
        int target=Math.round(48*activity.getResources().getDisplayMetrics().density);
        for(int resource:new int[]{R.string.pb_home_system,R.string.pb_home_custom,
                R.string.pb_playlist_title,R.string.pb_home_history,R.string.pb_home_settings}){
            String name=AppLanguage.text(resource);
            ViewGroup item=(ViewGroup)description(dock,name);
            assertNotNull(name,item);
            assertTrue(name,item.isShown() && item.isClickable() && item.isFocusable());
            assertTrue("Minimum touch target for "+name,item.getWidth()>=target && item.getHeight()>=target);
            boolean selected=name.equals(current);
            AccessibilityNodeInfo accessibility=item.createAccessibilityNodeInfo();
            assertEquals(name,accessibility.getContentDescription());
            assertEquals(name,selected,accessibility.isSelected());
            assertEquals(name,selected,item.isSelected());
            ImageView icon=dockIcon(dock,name);
            assertTrue(name,icon.isShown());
            assertEquals(name,activity.ink(selected?R.color.pb_accent:R.color.pb_text),
                    icon.getImageTintList().getDefaultColor());
            TextView caption=dockItemLabel(dock,name);
            assertEquals(name,labelsVisible?View.VISIBLE:View.GONE,caption.getVisibility());
            assertEquals(name,caption.getText().toString());
            if(!labelsVisible){
                assertEquals(name,item.getWidth(),icon.getLeft()+icon.getRight(),2);
                assertEquals(name,item.getHeight(),icon.getTop()+icon.getBottom(),2);
                assertTrue("Keyboard focus stays visible for "+name,item.getDefaultFocusHighlightEnabled());
            }
        }
    }

    private static boolean dockSelectionSettled(MainActivity activity,String current){
        View navigation=dock(activity);
        if(navigation==null || navigation.isLayoutRequested() || !indicatorCentered(navigation,current))return false;
        for(int resource:new int[]{R.string.pb_home_system,R.string.pb_home_custom,
                R.string.pb_playlist_title,R.string.pb_home_history,R.string.pb_home_settings}){
            String name=AppLanguage.text(resource);
            ImageView icon=dockIcon(navigation,name);
            int tint=activity.ink(name.equals(current)?R.color.pb_accent:R.color.pb_text);
            if(icon.getTranslationY()!=0 || icon.getScaleX()!=1
                    || icon.getImageTintList().getDefaultColor()!=tint)return false;
        }
        return true;
    }

    private static Switch dockLabelsSwitch(Activity activity){
        String title=AppLanguage.text(R.string.pb_settings_home_navigation_labels);
        return (Switch)find(activity.getWindow().getDecorView(),
                view->view instanceof Switch toggle && title.contentEquals(toggle.getText()));
    }

    private static SettingsPanel settingsPanel(MainActivity activity){
        return (SettingsPanel)find(frame(activity).content,view->view instanceof SettingsPanel);
    }

    private static ImageView dockIcon(View dock,String name){
        return (ImageView)((ViewGroup)description(dock,name)).getChildAt(0);
    }

    private static TextView dockItemLabel(View dock,String name){
        return (TextView)((ViewGroup)description(dock,name)).getChildAt(1);
    }

    private static Boolean storedDockLabelChoice(SharedPreferences store){
        return store.contains(Prefs.HOME_NAVIGATION_LABELS)?store.getBoolean(Prefs.HOME_NAVIGATION_LABELS,true):null;
    }

    private static void restoreDockLabelChoice(SharedPreferences store,Boolean previous){
        SharedPreferences.Editor editor=store.edit();
        if(previous==null)editor.remove(Prefs.HOME_NAVIGATION_LABELS);
        else editor.putBoolean(Prefs.HOME_NAVIGATION_LABELS,previous);
        assertTrue(editor.commit());
    }
    private static void assertEntryAnimation(View page){
        if(ValueAnimator.areAnimatorsEnabled()){
            assertTrue("切换从淡入状态开始",page.getAlpha()<1);
            assertNotEquals(0f,page.getTranslationX(),0f);
        }
    }

    @Test public void sharedToolbarActionsSlideAndRecoverOnRapidTabChanges() throws Exception {
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent(app,MainActivity.class))){
            // A wider window keeps all commands visible while Add joins the shared actions.
            screen.onActivity(a->{
                LibraryFrame frame=frame(a);
                ViewGroup.LayoutParams size=frame.getLayoutParams();
                size.width=Math.round(560*frame.getResources().getDisplayMetrics().density);
                frame.setLayoutParams(size);
            });
            await(screen,"系统相册顶栏完成布局",a->frame(a).header.isLaidOut() &&
                    !frame(a).header.isLayoutRequested() && shown(frame(a).header,"显示设置") && !shown(frame(a).header,"添加连接"));
            ToolbarFrames trace=new ToolbarFrames();
            int[][] positions=new int[2][];
            boolean[] animated={false};
            screen.onActivity(a->{
                View header=frame(a).header;
                positions[0]=toolbarCenters(header);
                animated[0]=ValueAnimator.areAnimatorsEnabled();
                trace.start(header);
                assertTrue(description(dock(a),"自定义相册").performClick());
            });
            await(screen,"自定义相册顶栏和加号到位",a->{
                View header=frame(a).header;
                View add=description(header,"添加连接");
                return add.isShown() && add.isEnabled() && add.isClickable() &&
                        add.getAlpha()==1f && add.getScaleX()==1f &&
                        !header.isLayoutRequested() && !Arrays.equals(positions[0],toolbarCenters(header));
            });
            screen.onActivity(a->{
                View header=frame(a).header;
                positions[1]=toolbarCenters(header);
                boolean rtl=header.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL;
                for(int i=0;i<positions[0].length;i++)
                    assertTrue("共用按钮向顶栏起始侧让出加号位置",
                            rtl?positions[1][i]>positions[0][i]:positions[1][i]<positions[0][i]);
                if(animated[0]){
                    assertTrue("视图组与其他按钮经过相册布局之间的中间帧",trace.crossed(positions[0],positions[1]));
                    assertTrue("独立操作的移动时序仍分别处理",trace.independent(positions[0],positions[1]));
                    assertTrue("两个视图选项在两页之间始终作为整组移动",trace.together(positions[0]));
                    assertTrue("加号有可见的入场缩放帧",trace.addAnimated);
                }
                trace.start(header);
                assertTrue(description(dock(a),"系统相册").performClick());
                View add=description(header,"添加连接");
                assertTrue("退场加号立即失去点击",!add.isShown() || !add.isClickable() || !add.isEnabled());
            });
            await(screen,"加号退场并恢复原始位置",a->{
                View header=frame(a).header;
                return !shown(header,"添加连接") && Arrays.equals(positions[0],toolbarCenters(header));
            });
            screen.onActivity(a->{
                trace.stop();
                if(animated[0]){
                    assertTrue("回切也经过中间帧",trace.crossed(positions[1],positions[0]));
                    assertTrue("回切时也各自移动",trace.independent(positions[1],positions[0]));
                    assertTrue("回切也保留视图组内的间距",trace.together(positions[1]));
                }
                for(String label:new String[]{"自定义相册","播放列表","看图历史","设置","系统相册"})
                    assertTrue(label,description(dock(a),label).performClick());
            });
            await(screen,"连续切换后只显示系统相册的顶栏按钮",a->{
                View header=frame(a).header;
                return description(dock(a),"系统相册").isSelected() &&
                        Arrays.equals(positions[0],toolbarCenters(header)) &&
                        header.findViewById(R.id.pb_home_view_toggle).isShown() &&
                        header.findViewById(R.id.pb_home_sort).isShown() && shown(header,"显示设置") &&
                        !shown(header,"添加连接") && !shown(header,"按图片") &&
                        !shown(header,"按相册") && !shown(header,"清除看图历史");
            });
        }
    }

    @Test public void fittedToolbarStartsAtTheCurrentlyDrawnIconCenters()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent(app,MainActivity.class))){
            screen.onActivity(a->{
                LibraryFrame frame=frame(a);
                ViewGroup.LayoutParams size=frame.getLayoutParams();
                size.width=Math.round(360*frame.getResources().getDisplayMetrics().density);
                frame.setLayoutParams(size);
            });
            await(screen,"System toolbar laid out",a->toolbarReady(a,HomeNavigation.SYSTEM));
            int[] widths=new int[2];
            screen.onActivity(a->widths[0]=a.findViewById(R.id.pb_home_sort).getWidth());
            float[][] toCustom=firstToolbarFrame(screen,HomeNavigation.CUSTOM,false);
            await(screen,"Custom toolbar laid out",a->toolbarReady(a,HomeNavigation.CUSTOM));
            screen.onActivity(a->widths[1]=a.findViewById(R.id.pb_home_sort).getWidth());
            float[][] toSystem=firstToolbarFrame(screen,HomeNavigation.SYSTEM,false);
            await(screen,"System toolbar restored",a->toolbarReady(a,HomeNavigation.SYSTEM));
            assertTrue("Test must exercise a slot resize",widths[0]>widths[1]);
            if(ValueAnimator.areAnimatorsEnabled()){
                assertToolbarCentersUnchanged("System to custom",toCustom);
                assertToolbarCentersUnchanged("Custom to system",toSystem);
                float[][] reversing=firstToolbarFrame(screen,HomeNavigation.CUSTOM,true);
                assertToolbarCentersUnchanged("Mid-animation return to system",reversing);
                await(screen,"System toolbar settled after reversal",a->toolbarReady(a,HomeNavigation.SYSTEM));
                float[][] settled=new float[1][];
                screen.onActivity(a->settled[0]=fittedToolbarCenters(frame(a).header));
                assertArrayEquals(toCustom[0],settled[0],1f);
            }
        }
    }

    private static boolean toolbarReady(MainActivity activity,int tab){
        View header=frame(activity).header;
        View add=description(header,activity.getString(R.string.pb_home_add_source));
        View sort=header.findViewById(R.id.pb_home_sort);
        View selection=header.findViewById(R.id.pb_selection_start);
        return sort.isLaidOut() && !header.isLayoutRequested() && sort.getTranslationX()==0f
                && sort.getScaleX()==1f && selection.getTranslationX()==0f && selection.getScaleX()==1f
                && add.isShown()==(tab==HomeNavigation.CUSTOM)
                && (!add.isShown() || add.isClickable());
    }

    private static float[][] firstToolbarFrame(ActivityScenario<MainActivity> screen,int next,boolean reverse)throws Exception{
        float[][] centers=new float[2][];
        var drawn=new java.util.concurrent.CountDownLatch(1);
        ViewTreeObserver.OnDrawListener[] listener={null};
        screen.onActivity(a->{
            View header=frame(a).header;
            centers[0]=fittedToolbarCenters(header);
            int selectionIndex=centers[0].length-2;
            boolean[] reversal={false,!reverse};
            listener[0]=()->{
                if(centers[1]!=null)return;
                float[] current=fittedToolbarCenters(header);
                if(reversal[1]){
                    centers[1]=current;
                    drawn.countDown();
                }else if(!reversal[0] && Math.abs(current[selectionIndex]-centers[0][selectionIndex])>1
                        && header.findViewById(R.id.pb_selection_start).getTranslationX()!=0){
                    reversal[0]=true;
                    header.post(()->{
                        centers[0]=fittedToolbarCenters(header);
                        a.selectTab(HomeNavigation.SYSTEM);
                        reversal[1]=true;
                    });
                }
            };
            header.getViewTreeObserver().addOnDrawListener(listener[0]);
            a.selectTab(next);
        });
        try{
            assertTrue("Toolbar drew its first frame",drawn.await(3,java.util.concurrent.TimeUnit.SECONDS));
            return centers;
        }finally{
            screen.onActivity(a->frame(a).header.getViewTreeObserver().removeOnDrawListener(listener[0]));
        }
    }

    private static float[] fittedToolbarCenters(View header){
        View[] icons={header.findViewById(R.id.pb_home_scope_all_photos),header.findViewById(R.id.pb_home_scope_albums),
                header.findViewById(R.id.pb_home_view_toggle),header.findViewById(R.id.pb_home_view_list),
                header.findViewById(R.id.pb_home_sort),header.findViewById(R.id.pb_home_display),
                header.findViewById(R.id.pb_selection_start),
                description(header,header.getContext().getString(R.string.pb_action_search))};
        float[] centers=new float[icons.length];
        for(int i=0;i<icons.length;i++){
            float[] point={icons[i].getWidth()/2f,icons[i].getHeight()/2f};
            for(View view=icons[i];view!=header;view=(View)view.getParent()){
                view.getMatrix().mapPoints(point);
                point[0]+=view.getLeft();
                point[1]+=view.getTop();
            }
            centers[i]=point[0];
        }
        return centers;
    }

    private static void assertToolbarCentersUnchanged(String direction,float[][] centers){
        float maxDelta=0;
        for(int i=0;i<centers[0].length;i++)maxDelta=Math.max(maxDelta,Math.abs(centers[0][i]-centers[1][i]));
        android.util.Log.i("PicBranchToolbar",direction+" first-frame max delta: "+maxDelta+" px");
        for(int i=0;i<centers[0].length;i++)
            assertEquals(direction+" icon "+i+" first frame",centers[0][i],centers[1][i],1f);
    }

    @Test public void homeTraversalDefaultsAndKeepsBothTabsIndependent()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertTrue(app.getSharedPreferences("display-preferences",Context.MODE_PRIVATE).edit()
                .remove("homeTraverseSystem").remove("homeTraverseCustom").commit());
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent(app,MainActivity.class))){
            await(screen,"系统相册默认选择全部图片",a->a.findViewById(R.id.pb_home_scope_all_photos).isSelected()
                    && a.findViewById(R.id.pb_home_scope_albums).isLaidOut());
            screen.onActivity(a->{
                View folders=a.findViewById(R.id.pb_home_scope_albums), all=a.findViewById(R.id.pb_home_scope_all_photos);
                assertSame(folders.getParent(),all.getParent());
                assertTrue("默认的全部图片在按画册左侧",all.getLeft()<folders.getLeft());
                assertTrue(folders.performClick());
                assertFalse(new Prefs(a).homeTraversal(true));
                a.selectTab(HomeNavigation.CUSTOM);
            });
            await(screen,"自定义仍是全部图片",a->a.findViewById(R.id.pb_home_scope_all_photos).isSelected()
                    && a.findViewById(R.id.pb_home_view_list).isClickable());
            screen.onActivity(a->{
                View folders=a.findViewById(R.id.pb_home_scope_albums), all=a.findViewById(R.id.pb_home_scope_all_photos);
                assertTrue(all.getLeft()<folders.getLeft());
                View details=a.findViewById(R.id.pb_home_view_list);
                assertEquals(AppLanguage.text(R.string.pb_settings_details),details.getContentDescription());
                assertTrue(details.performClick());
                assertFalse(new Prefs(a).homeFeedGrid(false));
                assertTrue(new Prefs(a).homeFeedGrid(true));
                a.selectTab(HomeNavigation.SYSTEM);
            });
            await(screen,"返回系统相册仍为分画册",a->a.findViewById(R.id.pb_home_scope_albums).isSelected()
                    && a.findViewById(R.id.pb_home_view_toggle).isSelected());
            screen.onActivity(a->{
                View all=a.findViewById(R.id.pb_home_scope_all_photos);
                assertTrue(all.performClick());
                assertTrue(all.isSelected());
                assertTrue(new Prefs(a).homeTraversal(true));
            });
        }
    }

    @Test public void narrowHomeToolbarKeepsTheViewPairAndSearchReachable() throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent(app,MainActivity.class))){
            screen.onActivity(a->a.selectTab(HomeNavigation.CUSTOM));
            await(screen,"自定义相册工具栏和加号完成入场",a->{
                ViewGroup header=frame(a).header;
                View add=description(header,a.getString(R.string.pb_home_add_source));
                return header.isLaidOut() && !header.isLayoutRequested()
                        && a.findViewById(R.id.pb_home_scope_all_photos).isShown()
                        && a.findViewById(R.id.pb_home_view_list).isClickable()
                        && add!=null && add.isShown() && add.isClickable()
                        && add.getAlpha()==1f && add.getScaleX()==1f;
            });
            screen.onActivity(a->{
                layoutLibraryAtWidth(frame(a),320);
                View sort=a.findViewById(R.id.pb_home_sort);
                assertToolbarTarget(frame(a).header,sort);
                assertTrue(sort.performClick());
            });
            await(screen,"窄屏首页排序直接打开",a->
                    dialogButton(a,R.string.pb_home_sort_custom,android.R.id.button2)!=null);
            screen.onActivity(a->assertTrue(dialogButton(a,R.string.pb_home_sort_custom,android.R.id.button2).performClick()));
            await(screen,"关闭首页排序",a->dialogButton(a,R.string.pb_home_sort_custom,android.R.id.button2)==null);
            screen.onActivity(a->{
                layoutLibraryAtWidth(frame(a),320);
                View display=a.findViewById(R.id.pb_home_display);
                assertToolbarTarget(frame(a).header,display);
                assertTrue(display.performClick());
            });
            await(screen,"窄屏显示设置直接打开",a->
                    dialogButton(a,R.string.pb_settings_home_display,android.R.id.button1)!=null);
            screen.onActivity(a->assertTrue(dialogButton(a,R.string.pb_settings_home_display,android.R.id.button1).performClick()));
            await(screen,"关闭显示设置",a->dialogButton(a,R.string.pb_settings_home_display,android.R.id.button1)==null);
            int[] windowWidths=new int[2];
            screen.onActivity(a->{
                LibraryFrame frame=frame(a);
                ViewGroup header=frame.header;
                View mode=header.findViewById(R.id.pb_home_view_toggle);
                View list=separateListButton(header);
                View albums=header.findViewById(R.id.pb_home_scope_albums);
                View photos=header.findViewById(R.id.pb_home_scope_all_photos);
                View sort=header.findViewById(R.id.pb_home_sort);
                View display=header.findViewById(R.id.pb_home_display);
                View multiSelect=header.findViewById(R.id.pb_selection_start);
                View add=description(header,a.getString(R.string.pb_home_add_source));
                String thumbnails=a.getString(R.string.pb_home_thumbnails);
                String folders=a.getString(R.string.pb_home_album_list);
                String search=a.getString(R.string.pb_action_search);
                View searchButton=description(header,search);
                assertNotNull(list);
                assertNotNull(mode);

                layoutLibraryAtWidth(frame,560);
                assertTrue(mode.isShown() && list.isShown());
                assertEquals(thumbnails,mode.getContentDescription());
                assertSame(mode.getParent(),list.getParent());
                assertTrue(mode.getParent() instanceof SegmentedChoice);
                for(int width:new int[]{384,360,320}){
                    layoutLibraryAtWidth(frame,width);
                    assertSameToolbarRow(header,photos,albums,mode,list,sort,display,add,multiSelect,searchButton);
                    assertEquals("多选不能增加第二行",Math.round(48*header.getResources().getDisplayMetrics().density),header.getHeight());
                    assertFalse("常见手机宽度下操作全部直达",shown(header,a.getString(R.string.pb_action_more)));
                }
                assertEquals(folders,list.getContentDescription());
                assertTrue(list.performClick());
                assertEquals("directories",new Prefs(a).home());
                assertFalse(mode.isSelected());
                assertTrue(list.isSelected());
                AccessibilityNodeInfo listNode=list.createAccessibilityNodeInfo();
                assertTrue(listNode.isCheckable());
                assertTrue(listNode.isChecked());

                int direction=frame.getLayoutDirection();
                for(int order:new int[]{View.LAYOUT_DIRECTION_LTR,View.LAYOUT_DIRECTION_RTL}){
                    frame.setLayoutDirection(order);
                    layoutLibraryAtWidth(frame,220);
                    assertSameToolbarRow(header,photos,albums,mode,list,sort,display,add,multiSelect,searchButton);
                    assertEquals("多选不能增加第二行",Math.round(48*header.getResources().getDisplayMetrics().density),header.getHeight());
                    Rect gridBounds=toolbarBounds(header,mode),listBounds=toolbarBounds(header,list);
                    assertEquals(gridBounds.top,listBounds.top);
                    assertEquals(order==View.LAYOUT_DIRECTION_LTR?gridBounds.right:listBounds.right,
                            order==View.LAYOUT_DIRECTION_LTR?listBounds.left:gridBounds.left);
                }
                frame.setLayoutDirection(direction);
                layoutLibraryAtWidth(frame,220);
                assertTrue(searchButton.performClick());
                assertFalse(mode.isShown());
                assertFalse(list.isShown());
                assertTrue(frame.findViewById(R.id.pb_search_input).isShown());
                layoutLibraryAtWidth(frame,220);
                assertToolbarTarget(header,multiSelect);
                a.onBackPressed();
                assertTrue(mode.isShown() && list.isShown());
                assertTrue(list.isSelected());

                layoutLibraryAtWidth(frame,560);
                assertTrue(mode.isShown() && list.isShown());
                assertTrue(list.isSelected());
                assertTrue(mode.performClick());
                assertEquals("albums",new Prefs(a).home());
                ViewGroup.LayoutParams params=frame.getLayoutParams();
                windowWidths[0]=params.width;
                windowWidths[1]=Math.round(220*frame.getResources().getDisplayMetrics().density);
                params.width=windowWidths[1];
                frame.setLayoutParams(params);
            });
            await(screen,"极窄窗口显示完整的一行",a->{
                LibraryFrame frame=frame(a);
                ViewGroup header=frame.header;
                return frame.getWidth()==windowWidths[1] && !header.isLayoutRequested() &&
                        toolbarBounds(header,description(header,a.getString(R.string.pb_action_search))).top
                                ==toolbarBounds(header,header.findViewById(R.id.pb_home_view_toggle)).top;
            });
            screen.onActivity(a->a.selectTab(HomeNavigation.HISTORY));
            await(screen,"进入历史后，相册视图组选项退场",a->{
                View header=frame(a).header;
                View history=header.findViewById(R.id.pb_history_grouping);
                return !header.findViewById(R.id.pb_home_view_toggle).isShown() &&
                        history.isShown() && history.getAlpha()==1f && history.getScaleX()==1f;
            });
            screen.onActivity(a->a.selectTab(HomeNavigation.CUSTOM));
            await(screen,"返回后视图组在窄窗原位复显",a->{
                View header=frame(a).header;
                View grid=header.findViewById(R.id.pb_home_view_toggle);
                View group=(View)grid.getParent();
                View list=separateListButton(header);
                return !header.isLayoutRequested() && grid.isShown() && list!=null && list.isShown() &&
                        grid.isSelected() && grid.isClickable() && list.isClickable() && group.getAlpha()==1f &&
                        group.getTranslationX()==0f && group.getTranslationY()==0f;
            });
            screen.onActivity(a->{
                LibraryFrame frame=frame(a);
                ViewGroup.LayoutParams params=frame.getLayoutParams();
                params.width=windowWidths[0];
                frame.setLayoutParams(params);
            });
        }
    }

    @Test public void floatingAlbumToolbarsKeepEqualModeWidthsAcrossSpacingModes()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        UiSpacing original=UiSpacing.get(app);
        DeviceUi.foreground();
        try{
            for(UiSpacing spacing:UiSpacing.values()){
                UiSpacing.set(app,spacing);
                // The preceding scenario closes its task. Start a fresh launcher before
                // ActivityScenario registers a listener for the same activity class.
                DeviceUi.foreground();
                try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent(app,MainActivity.class))){
                    await(screen,"系统相册顶栏完成布局",a->frame(a).header.isLaidOut() && !frame(a).header.isLayoutRequested());
                    screen.onActivity(a->{
                        assertAlbumToolbarGeometry(frame(a));
                        a.selectTab(HomeNavigation.CUSTOM);
                    });
                    await(screen,"自定义相册加号完成布局",a->{
                        View add=description(frame(a).header,a.getString(R.string.pb_home_add_source));
                        return add!=null && add.isShown() && add.isClickable() && !frame(a).header.isLayoutRequested();
                    });
                    screen.onActivity(a->{
                        assertAlbumToolbarGeometry(frame(a));
                        a.selectTab(HomeNavigation.HISTORY);
                    });
                    await(screen,"历史顶栏完成布局",a->{
                        var bar=frame(a).header;
                        View clear=description(bar,a.getString(R.string.pb_history_clear));
                        return clear!=null && clear.isShown() && clear.isClickable() && !bar.isLayoutRequested();
                    });
                    screen.onActivity(a->{
                        assertUtilityToolbarGeometry(frame(a));
                        LibraryFrame frame=frame(a);
                        layoutLibraryAtWidth(frame,166);
                        SegmentedChoice grouping=frame.header.findViewById(R.id.pb_history_grouping);
                        assertSameToolbarRow(frame.header,grouping.option(0),grouping.option(1));
                        a.selectTab(HomeNavigation.SETTINGS);
                    });
                    await(screen,"设置顶栏完成布局",a->{
                        var frame=frame(a);
                        View panel=find(frame.content,v->v instanceof SettingsPanel);
                        return panel!=null && panel.isShown() && !frame.header.isLayoutRequested();
                    });
                    screen.onActivity(a->assertUtilityToolbarGeometry(frame(a)));
                }
                try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
                    await(screen,"独立设置顶栏完成布局",a->frame(a).header.isLaidOut() && !frame(a).header.isLayoutRequested());
                    screen.onActivity(a->{
                        assertUtilityToolbarGeometry(frame(a));
                        assertToolbarTarget(frame(a).header,description(frame(a).header,a.getString(R.string.pb_action_back)));
                    });
                }
            }
        }finally{
            UiSpacing.set(app,original);
        }
    }

    @Test public void floatingToolbarWidthFollowsOrientationAndTabletSize(){
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            var phone=new android.content.res.Configuration(app.getResources().getConfiguration());
            phone.orientation=android.content.res.Configuration.ORIENTATION_PORTRAIT;
            phone.smallestScreenWidthDp=384;
            View portrait=new View(app.createConfigurationContext(phone));
            float density=portrait.getResources().getDisplayMetrics().density;
            int gutter=Math.round(8*density);
            for(int phoneDp:new int[]{360,379,380,384,410}){
                int available=Math.round(phoneDp*density);
                int actual=FloatingToolbar.gutter(portrait,available,UiSpacing.STANDARD);
                assertEquals("顶栏不应在 380dp 突然收窄",gutter,actual);
                assertEquals(available-2*gutter,FloatingToolbar.width(portrait,available,actual));
            }
            int phoneWidth=Math.round(500*density);
            assertEquals(phoneWidth-2*gutter,FloatingToolbar.width(portrait,phoneWidth,gutter));

            phone.orientation=android.content.res.Configuration.ORIENTATION_LANDSCAPE;
            View landscape=new View(app.createConfigurationContext(phone));
            assertEquals(Math.round(phoneWidth*.8f),FloatingToolbar.width(landscape,phoneWidth,gutter));
            int splitWidth=Math.round(320*density);
            int splitGutter=FloatingToolbar.gutter(landscape,splitWidth,UiSpacing.STANDARD);
            assertEquals(splitWidth-2*splitGutter,FloatingToolbar.width(landscape,splitWidth,splitGutter));

            phone.orientation=android.content.res.Configuration.ORIENTATION_PORTRAIT;
            phone.smallestScreenWidthDp=600;
            View tablet=new View(app.createConfigurationContext(phone));
            int tabletSafeWidth=Math.round(590*density);
            assertEquals(Math.round(tabletSafeWidth*.8f),FloatingToolbar.width(tablet,tabletSafeWidth,gutter));
            assertEquals(Math.round(560*density),FloatingToolbar.width(tablet,Math.round(840*density),gutter));
        });
    }

    private static void assertAlbumToolbarGeometry(LibraryFrame frame){
        for(int width:new int[]{320,360,384,840}){
            layoutLibraryAtWidth(frame,width);
            ViewGroup bar=frame.header;
            assertFloatingToolbar(frame);
            assertEquals(bar.getWidth()-bar.getPaddingLeft()-bar.getPaddingRight(),frame.actions.getWidth());
            View scope=bar.findViewById(R.id.pb_home_scope_all_photos);
            View mode=bar.findViewById(R.id.pb_home_view_toggle);
            int size=Math.round(48*frame.getResources().getDisplayMetrics().density);
            assertTrue(Math.abs(scope.getWidth()-mode.getWidth())<=1);
            if(width==840)assertEquals(size,scope.getWidth());
            Rect scopeGroup=toolbarBounds(bar,(View)scope.getParent());
            Rect modeGroup=toolbarBounds(bar,(View)mode.getParent());
            assertTrue(Math.abs(scopeGroup.width()-modeGroup.width())<=1);
            assertEquals(scopeGroup.top,modeGroup.top);
            assertToolbarTarget(bar,bar.findViewById(R.id.pb_home_sort));
            assertToolbarTarget(bar,bar.findViewById(R.id.pb_home_display));
            View selection=bar.findViewById(R.id.pb_selection_start);
            View search=bar.findViewById(R.id.pb_toolbar_search);
            assertSameToolbarRow(bar,selection,search);
            assertEquals(size,bar.getHeight());
            assertEquals(toolbarBounds(bar,scope).top,toolbarBounds(bar,selection).top);
        }
    }

    private static void assertUtilityToolbarGeometry(LibraryFrame frame){
        for(int width:new int[]{320,840}){
            layoutLibraryAtWidth(frame,width);
            assertFloatingToolbar(frame);
            assertToolbarTarget(frame.header,description(frame.header,frame.getContext().getString(R.string.pb_action_search)));
        }
    }

    private static void assertFloatingToolbar(LibraryFrame frame){
        Rect chrome=toolbarBounds(frame,frame.header);
        int available=frame.getMeasuredWidth()-frame.getPaddingLeft()-frame.getPaddingRight();
        assertTrue(chrome.top>frame.getPaddingTop());
        assertTrue(chrome.left>frame.getPaddingLeft() && chrome.right<frame.getMeasuredWidth()-frame.getPaddingRight());
        assertTrue(Math.abs(chrome.left-frame.getPaddingLeft()-(available-chrome.width())/2)<=1);
        int cap=Math.round(560*frame.getResources().getDisplayMetrics().density);
        if(available>cap)assertEquals(cap,chrome.width());
        var outline=new android.graphics.Outline();
        frame.header.getOutlineProvider().getOutline(frame.header,outline);
        assertTrue(outline.getRadius()>0);
    }

    private static void layoutLibraryAtWidth(LibraryFrame frame,int dp){
        int width=Math.round(dp*frame.getResources().getDisplayMetrics().density);
        int height=frame.getHeight();
        frame.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        frame.layout(0,0,width,height);
    }

    private static void assertToolbarTarget(ViewGroup header,View target){
        assertNotNull("顶栏操作需要存在",target);
        String label=String.valueOf(target.getContentDescription());
        assertTrue(label+" 必须可见且可点击，shown="+target.isShown()
                +", enabled="+target.isEnabled()+", clickable="+target.isClickable(),
                target.isShown() && target.isEnabled() && target.isClickable());
        float density=header.getResources().getDisplayMetrics().density;
        Rect bounds=toolbarBounds(header,target);
        assertTrue(label+" 的触控区域过小 "+bounds,
                bounds.width()>=Math.round(24*density) && bounds.height()>=Math.round(48*density));
        assertTrue(label+" 的图标显示空间过小 "+bounds,
                bounds.width()-target.getPaddingLeft()-target.getPaddingRight()>=Math.round(23*density));
        assertTrue(label+" 超出顶栏范围 "+bounds+" / "+header.getWidth()+"×"+header.getHeight(),
                bounds.left>=0 && bounds.right<=header.getWidth() && bounds.top>=0 && bounds.bottom<=header.getHeight());
    }

    private static void assertSameToolbarRow(ViewGroup header,View... targets){
        boolean rtl=header.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL;
        Rect previous=null;
        for(View target:targets){
            assertToolbarTarget(header,target);
            Rect bounds=toolbarBounds(header,target);
            if(previous!=null){
                assertEquals("全部按钮都在同一行",previous.top,bounds.top);
                assertTrue("相邻按钮的触控区域不重叠",rtl?previous.left>=bounds.right:previous.right<=bounds.left);
            }
            previous=bounds;
        }
    }

    private static View dialogButton(MainActivity host,int title,int button){
        View decor=host.getWindow().getDecorView();
        String label=host.getString(title);
        for(View window:WindowInspector.getGlobalWindowViews()){
            if(window==decor || window.getDisplay()==null || !window.hasWindowFocus()
                    || window.getDisplay().getDisplayId()!=decor.getDisplay().getDisplayId())continue;
            if(find(window,v->v instanceof TextView text && label.contentEquals(text.getText()))!=null)
                return window.findViewById(button);
        }
        return null;
    }

    private static Rect toolbarBounds(ViewGroup header,View target){
        Rect bounds=new Rect(0,0,target.getWidth(),target.getHeight());
        header.offsetDescendantRectToMyCoords(target,bounds);
        return bounds;
    }

    private static int[] toolbarCenters(View header){
        List<View> buttons=new ArrayList<>();
        buttons.add(header.findViewById(R.id.pb_home_scope_albums));
        buttons.add(header.findViewById(R.id.pb_home_scope_all_photos));
        buttons.add(header.findViewById(R.id.pb_home_view_toggle));
        View list=separateListButton(header);
        if(list!=null && list.isShown())buttons.add(list);
        // Sort announces the active field and direction, which can change between tabs.
        buttons.add(header.findViewById(R.id.pb_home_sort));
        buttons.add(header.findViewById(R.id.pb_home_display));
        int[] centers=new int[buttons.size()];
        int[] xy=new int[2];
        for(int i=0;i<buttons.size();i++){
            View action=buttons.get(i);
            action.getLocationInWindow(xy);
            centers[i]=xy[0]+action.getWidth()/2;
        }
        return centers;
    }

    private static View separateListButton(View header){
        String label=header.getContext().getString(R.string.pb_home_album_list);
        return find(header,view->view instanceof ImageButton && view.getId()!=R.id.pb_home_view_toggle
                && label.equals(view.getContentDescription()));
    }
    private static boolean shown(View root,String label){
        View view=description(root,label);
        return view!=null && view.isShown();
    }

    /** Samples layout positions before drawing, so an animated width counts as motion too. */
    private static final class ToolbarFrames implements ViewTreeObserver.OnPreDrawListener {
        private final List<int[]> frames=new ArrayList<>();
        private View header;
        private boolean addAnimated;
        void start(View view){
            stop();
            frames.clear();
            addAnimated=false;
            header=view;
            view.getViewTreeObserver().addOnPreDrawListener(this);
        }
        void stop(){
            if(header==null)return;
            header.getViewTreeObserver().removeOnPreDrawListener(this);
            header=null;
        }
        @Override public boolean onPreDraw(){
            frames.add(toolbarCenters(header));
            View add=description(header,"添加连接");
            if(add.isShown() && add.getAlpha()>.01f && Math.abs(add.getScaleX()-1f)>.01f)addAnimated=true;
            return true;
        }
        boolean crossed(int[] start,int[] end){
            for(int[] frame:frames){
                boolean between=true;
                for(int i=0;i<frame.length;i++)
                    if(frame[i]<=Math.min(start[i],end[i]) || frame[i]>=Math.max(start[i],end[i])){
                        between=false;
                        break;
                    }
                if(between)return true;
            }
            return false;
        }
        boolean independent(int[] start,int[] end){
            for(int[] frame:frames){
                float least=1,furthest=0;
                for(int i=0;i<frame.length;i++){
                    float progress=(frame[i]-start[i])/(float)(end[i]-start[i]);
                    least=Math.min(least,progress);
                    furthest=Math.max(furthest,progress);
                }
                if(least>0 && furthest<1 && furthest-least>.04f)return true;
            }
            return false;
        }
        boolean together(int[] resting){
            int scope=resting[1]-resting[0],view=resting[3]-resting[2];
            for(int[] sample:frames)if(Math.abs(sample[1]-sample[0]-scope)>1 || Math.abs(sample[3]-sample[2]-view)>1)return false;
            return !frames.isEmpty();
        }
    }

    @Test public void inlineFontChoiceAndSettingsScrollSurviveRecreation()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences prefs=app.getSharedPreferences("interface-font",Context.MODE_PRIVATE);
        String previous=prefs.getString("choice",null);
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent(app,MainActivity.class))){
            SettingsAnchor[] anchor={null};
            screen.onActivity(a->a.selectTab(HomeNavigation.SETTINGS));
            await(screen,"设置页已布局",a->settingLabel(a,"软件字体").isLaidOut());
            screen.onActivity(a->assertTrue(inlineOption(a,"软件字体，衬线").performClick()));
            await(screen,"衬线字体已重新布局",a->inlineOption(a,"软件字体，衬线").isChecked()
                    && !settings(a).isLayoutRequested());
            screen.onActivity(a->{
                SettingsPanel panel=settings(a);
                panel.scrollTo(0,panel.getHeight()/4);
                assertTrue(panel.getScrollY()>0);
                anchor[0]=settingsAnchor(panel);
                assertNotNull(anchor[0]);
            });
            screen.recreate();
            await(screen,"重建后保留字体选项与设置滚动位置",a->{
                SettingsAnchor restored=settingsAnchor(settings(a));
                return description(dock(a),"设置").isSelected() && inlineOption(a,"软件字体，衬线").isChecked()
                        && restored!=null && anchor[0].row()==restored.row()
                        && Math.abs(anchor[0].offset()-restored.offset())<=1;
            });
        }finally{
            restore(prefs.edit(),"choice",previous).apply();
        }
    }

    private record SettingsAnchor(int row,int offset) {}

    private static SettingsAnchor settingsAnchor(SettingsPanel panel){
        ViewGroup content=(ViewGroup)panel.getChildAt(0);
        Rect viewport=new Rect(0,panel.getPaddingTop(),panel.getWidth(),panel.getHeight());
        for(int index=0;index<content.getChildCount();index++){
            View row=content.getChildAt(index);
            if(!row.isShown())continue;
            Rect bounds=new Rect(0,0,row.getWidth(),row.getHeight());
            panel.offsetDescendantRectToMyCoords(row,bounds);
            int edge=panel.getScrollY()+viewport.top;
            if(bounds.bottom>edge)return new SettingsAnchor(index,edge-bounds.top);
        }
        return null;
    }

    private static SettingsPanel settings(MainActivity activity){
        return (SettingsPanel)find(activity.getWindow().getDecorView(),v->v instanceof SettingsPanel);
    }

    @Test public void horizontalSwipeMovesOneTabAndKeepsOnlyOnePageVisible()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(intent(app,MainActivity.class))){
            await(screen,"五页内容区完成布局",a->frame(a).content.isLaidOut());
            String[] pages={"系统相册","自定义相册","播放列表","看图历史","设置"};
            screen.onActivity(a->{
                a.selectTab(HomeNavigation.SYSTEM);
                ViewGroup content=frame(a).content;
                float left=content.getWidth()*.24f,right=content.getWidth()*.76f,y=content.getHeight()*.45f;
                boolean rtl=content.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL;
                float start=rtl?left:right,end=rtl?right:left;
                for(int i=1;i<pages.length;i++){
                    gesture(content,start,y,end,y);
                    assertTab(a,content,pages[i]);
                }
                gesture(content,start,y,end,y);
                assertTab(a,content,"设置");
                float shortMove=40*a.getResources().getDisplayMetrics().density;
                gesture(content,end,y,end+Math.copySign(shortMove,start-end),y);
                gesture(content,start,y,start,y+content.getHeight()*.25f);
                assertTab(a,content,"设置");
                for(int i=pages.length-2;i>=0;i--){
                    gesture(content,end,y,start,y);
                    assertTab(a,content,pages[i]);
                }
                gesture(content,end,y,start,y);
                assertTab(a,content,"系统相册");
                gesture(content,rtl?1:content.getWidth()-1,y,end,y);
                assertTab(a,content,"系统相册");
            });
            await(screen,"横滑后的玻璃背景位置",a->indicatorCentered(dock(a),"系统相册"));
        }
    }
    private static LibraryFrame frame(Activity a){
        return (LibraryFrame)find(a.getWindow().getDecorView(),v->v instanceof LibraryFrame);
    }
    private static void assertTab(MainActivity a,ViewGroup content,String tab){
        assertTrue(tab,description(dock(a),tab).isSelected());
        int visible=0;
        for(int i=0;i<content.getChildCount();i++)if(content.getChildAt(i).getVisibility()==View.VISIBLE)visible++;
        assertEquals("仅布局当前标签页",1,visible);
    }
    private static void gesture(View content,float x0,float y0,float x1,float y1){
        long start=SystemClock.uptimeMillis();
        touch(content,start,start,MotionEvent.ACTION_DOWN,x0,y0);
        for(int i=1;i<6;i++){
            touch(content,start,start+i*24,MotionEvent.ACTION_MOVE,x0+(x1-x0)*i/6,y0+(y1-y0)*i/6);
        }
        touch(content,start,start+144,MotionEvent.ACTION_UP,x1,y1);
    }
    private static void touch(View content,long start,long time,int action,float x,float y){
        MotionEvent event=MotionEvent.obtain(start,time,action,x,y,0);
        try{content.dispatchTouchEvent(event);}
        finally{event.recycle();}
    }
    private static SharedPreferences.Editor restore(SharedPreferences.Editor edit,String key,String value){
        return value==null?edit.remove(key):edit.putString(key,value);
    }
    private static Intent intent(Context c,Class<? extends Activity> activity){
        return new Intent(c,activity).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
    private static void chooseMode(ActivityScenario<SettingsActivity> screen,String label,int paper){
        String option="主题，"+label;
        screen.onActivity(a->assertTrue(inlineOption(a,option).performClick()));
        await(screen,"主题背景 "+label,a->a.ink(R.color.pb_background)==paper && inlineOption(a,option).isChecked());
    }
    private static int nativeAccent(Activity a){
        TypedValue color=new TypedValue();
        assertTrue(a.getTheme().resolveAttribute(android.R.attr.colorAccent,color,true));
        return color.data;
    }
    private static RecyclerView albums(MainActivity a){
        return (RecyclerView)description(a.getWindow().getDecorView(),"首页相册");
    }
    private static View dock(MainActivity a){
        return find(a.getWindow().getDecorView(),v->v instanceof HomeNavigation);
    }
    private static RadioButton inlineOption(Activity a,String name){
        return (RadioButton)description(a.getWindow().getDecorView(),name);
    }
    private static View settingLabel(Activity a,String name){
        return find(a.getWindow().getDecorView(),v->v instanceof TextView t && name.contentEquals(t.getText()));
    }
    private static void assertAppearanceCardInsets(Activity a){
        int inset=UiSpacing.pxFor(a,4);
        View scroll=(View)((View)settingLabel(a,"主题").getParent()).getParent();
        assertCardInsets("主题",(ViewGroup)scroll.getParent(),scroll,scroll,inset);

        View appearanceHeading=settingLabel(a,"主题色");
        View choices=(View)inlineOption(a,"主题色，适配系统").getParent();
        assertCardInsets("主题色",(ViewGroup)appearanceHeading.getParent(),appearanceHeading,choices,inset);

        ViewGroup background=(ViewGroup)a.findViewById(R.id.pb_wallpaper_preview).getParent();
        View first=background.getChildAt(0);
        View last=first;
        for(int i=1;i<background.getChildCount();i++){
            View child=background.getChildAt(i);
            if(child.getVisibility()==View.VISIBLE)last=child;
        }
        assertCardInsets("自定义背景",background,first,last,inset);
    }
    private static void assertCardInsets(String name,ViewGroup card,View first,View last,int inset){
        Rect top=new Rect(0,first.getPaddingTop(),first.getWidth(),first.getHeight());
        Rect bottom=new Rect(0,0,last.getWidth(),last.getHeight());
        card.offsetDescendantRectToMyCoords(first,top);
        card.offsetDescendantRectToMyCoords(last,bottom);
        assertEquals(name+"可见内容上边距",inset,top.top);
        assertEquals(name+"可见内容下边距",inset,card.getHeight()-bottom.bottom);
    }
    private static View description(View root,String label){return find(root,v->label.equals(v.getContentDescription()));}
    private static View find(View root,Predicate<View> test){
        if(root==null || test.test(root))return root;
        if(root instanceof ViewGroup children)for(int i=0;i<children.getChildCount();i++){
            View match=find(children.getChildAt(i),test);
            if(match!=null)return match;
        }
        return null;
    }
    private static <A extends Activity> void await(ActivityScenario<A> scenario,String phase,Predicate<A> test){
        boolean[] ready={false};
        long end=SystemClock.uptimeMillis()+Integer.parseInt(InstrumentationRegistry.getArguments().getString("uiWaitMs","7500"));
        while(SystemClock.uptimeMillis()<end){
            scenario.onActivity(a->ready[0]=test.test(a));
            if(ready[0])return;
            SystemClock.sleep(42);
        }
        fail(phase);
    }
}
