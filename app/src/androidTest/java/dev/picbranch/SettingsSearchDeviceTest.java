package dev.picbranch;

import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inspector.WindowInspector;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.Switch;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.ui.ReaderOptions;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion=29)
public final class SettingsSearchDeviceTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test public void fontSearchFindsChildrenAndOpensTheRequestedMode()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            search(screen,"字号");
            screen.onActivity(a->{
                SettingsPanel settings=settings(a);
                assertEquals(2,labels(settings,"名称字号").size());
                assertEquals(2,labels(settings,"详情字号").size());
                for(String title:List.of("名称字号","详情字号")){
                    assertNotNull(result(settings,title,"系统相册 / 自定义相册","缩略图"));
                    assertNotNull(result(settings,title,"二级资源管理器","缩略图"));
                }
            });

            String query="首页 列表 名称字号";
            search(screen,query);
            screen.onActivity(a->{
                SettingsPanel settings=settings(a);
                assertEquals(1,labels(settings,"名称字号").size());
                assertTrue(labels(settings,"详情字号").isEmpty());
                View target=result(settings,"名称字号","系统相册 / 自定义相册","详细信息");
                assertNotNull("在首页的详细信息模式中命中名称字号",target);
                assertNull(result(settings,"名称字号","二级资源管理器","详细信息"));
                assertEquals("albums",new Prefs(a).home());
                assertTrue(target.performClick());
            });
            await(screen,"打开列表字号所在面板",a->{
                View dialog=dialog(a,"系统相册 / 自定义相册");
                return dialog!=null && inViewport(label(dialog,"名称字号"));
            });
            screen.onActivity(a->{
                View dialog=dialog(a,"系统相册 / 自定义相册");
                assertTrue(radio(dialog,"详细信息").isChecked());
                Prefs prefs=new Prefs(a);
                assertEquals("albums",prefs.home());
                DisplayFonts.Size savedGrid=prefs.homeFonts().thumbnails();
                TextView nameHeading=label(dialog,"名称字号");
                ViewGroup group=(ViewGroup)nameHeading.getParent();
                android.widget.SeekBar sizes=(android.widget.SeekBar)find(group,v->v instanceof android.widget.SeekBar);
                assertNotNull(sizes);
                HomeDisplayOptionsTest.setStep(sizes,4);
                assertEquals(18,prefs.homeFonts().list().title());
                assertEquals(savedGrid,prefs.homeFonts().thumbnails());
                assertEquals("albums",prefs.home());
                assertTrue(label(dialog,"完成").performClick());
            });
            await(screen,"关闭面板回到原搜索",a->dialog(a,"系统相册 / 自定义相册")==null);
            screen.onActivity(a->{
                assertEquals(query,editor(a).getText().toString());
                assertNotNull(result(settings(a),"名称字号","系统相册 / 自定义相册","详细信息"));
            });
        }
    }

    @Test public void readerLabelsStillResolveAfterRegrouping() throws Exception {
        DeviceUi.foreground();
        SettingsSearchCatalog catalog=new SettingsSearchCatalog();
        assertTrue(catalog.results(new SearchQuery("默认缩放")).stream().anyMatch(row->
                row.panel()==SettingsSearchCatalog.Panel.READER && row.titleId()==R.string.pb_settings_default_zoom));
        for(int title:new int[]{R.string.pb_reader_navigation,R.string.pb_reader_screen}){
            assertTrue(catalog.results(new SearchQuery(AppLanguage.text(title))).stream().anyMatch(row->
                    row.panel()==SettingsSearchCatalog.Panel.READER));
        }
        assertTrue(catalog.results(new SearchQuery("屏幕与信息 胶片带")).stream().anyMatch(row->
                row.titleId()==R.string.pb_settings_bottom_filmstrip));
        assertTrue(catalog.results(new SearchQuery("翻页与手势 双击")).stream().anyMatch(row->
                row.titleId()==R.string.pb_settings_double_tap));
        assertTrue(catalog.results(new SearchQuery("看图效果 默认缩放")).stream().anyMatch(row->
                row.titleId()==R.string.pb_settings_default_zoom));
        for(String query:List.of("调节","看图效果")){
            assertTrue(query,catalog.results(new SearchQuery(query)).stream().anyMatch(row->
                    row.panel()==SettingsSearchCatalog.Panel.ADJUSTMENTS && row.panelLink()));
        }
        assertTrue(catalog.results(new SearchQuery("高级画质")).stream().anyMatch(row->
                row.panel()==SettingsSearchCatalog.Panel.RENDER && row.panelLink()));
    }

    @Test public void readerSearchOpensTheActualControlAndShowsAnEmptyResult()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            search(screen,"双击操作");
            screen.onActivity(a->{
                View target=result(settings(a),"双击操作","阅读与导航");
                assertNotNull("命中阅读与导航中的双击操作",target);
                assertTrue(target.performClick());
            });
            await(screen,"定位到双击操作和实际选择控件",a->{
                View title=label(dialog(a,"阅读与导航"),"双击操作");
                if(title==null || !(title.getParent() instanceof ViewGroup column))return false;
                View choice=column.getChildAt(column.indexOfChild(title)+1);
                return choice instanceof DialogChoice && inViewport(title) && inViewport(choice);
            });
            closeDialog(screen,"阅读与导航");

            search(screen,"胶片带");
            screen.onActivity(a->{
                Switch film=(Switch)label(settings(a),"底部胶片带");
                assertNotNull(film);
                assertFalse(film.isChecked());
                // CompoundButton toggles before dispatching the optional OnClickListener.
                // The result of performClick only indicates whether that listener handled it.
                assertTrue(film.isEnabled() && film.isClickable());
                film.performClick();
                assertTrue(film.isChecked());
                assertTrue(new ReaderOptions(a).film());
                assertNull(dialog(a,"阅读与导航"));
            });

            search(screen,"没有匹配的测试关键词xyz");
            screen.onActivity(a->{
                SettingsPanel settings=settings(a);
                assertNotNull(label(settings,"未找到匹配的设置"));
                assertNull(label(settings,"底部胶片带"));
                assertNull(label(settings,"名称字号"));
            });
        }
    }

    @Test public void screenTimeoutSearchTogglesKeepScreenOnDirectly()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            search(screen,"自动息屏");
            screen.onActivity(a->{
                Switch keep=(Switch)label(settings(a),"看图时保持亮屏");
                assertNotNull(keep);
                assertTrue(keep.isChecked());
                keep.performClick();
                assertFalse(new ReaderOptions(a).keepScreenOn());
                assertNull(dialog(a,"阅读与导航"));
            });
        }
    }

    @Test public void panelAliasesAndModeOnlyQueriesReachTheirActualPanels()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            search(screen,"渲染设置");
            screen.onActivity(a->openResult(settings(a),"画质与背景"));
            await(screen,"实际渲染面板",a->dialog(a,"渲染设置")!=null);
            closeDialog(screen,"渲染设置");

            search(screen,"解码与采样");
            screen.onActivity(a->openResult(settings(a),"解码与采样","画质与背景"));
            await(screen,"分组结果定位实际标题",a->inViewport(label(dialog(a,"渲染设置"),"解码与采样")));
            closeDialog(screen,"渲染设置");

            for(String[] scope:new String[][]{
                    {"首页显示","系统相册 / 自定义相册"},
                    {"资源管理器显示","二级资源管理器"},
                    {"系统相册缩略图","系统相册 / 自定义相册","缩略图"},
                    {"自定义相册列表","系统相册 / 自定义相册","详细信息"},
                    {"二级资源管理器缩略图","二级资源管理器","缩略图"},
                    {"2级资源管理器详细信息","二级资源管理器","详细信息"}}){
                search(screen,scope[0]);
                screen.onActivity(a->assertNotNull(scope[0],result(settings(a),scope[1],
                        scope.length==3?scope[2]:AppLanguage.text(R.string.pb_settings_browsing))));
            }

            screen.onActivity(a->new Prefs(a).setHome("directories"));
            search(screen,"首页 网格");
            screen.onActivity(a->openResult(settings(a),"系统相册 / 自定义相册","缩略图"));
            await(screen,"按搜索限定进入首页缩略图模式",a->dialog(a,"系统相册 / 自定义相册")!=null);
            screen.onActivity(a->{
                assertTrue(radio(dialog(a,"系统相册 / 自定义相册"),"缩略图").isChecked());
                assertEquals("搜索定位不会修改偏好","directories",new Prefs(a).home());
            });
            closeDialog(screen,"系统相册 / 自定义相册");
            screen.onActivity(a->{
                assertEquals("首页 网格",editor(a).getText().toString());
                assertNotNull(result(settings(a),"系统相册 / 自定义相册","缩略图"));
            });
        }
    }

    @Test public void optionValuesSearchTheirOwningSettingAndShowTheCurrentValue()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            search(screen,"不用滤镜");
            await(screen,"搜索直接显示滤镜选项",a->inViewport(visibleRadio(settings(a),"不用滤镜")) && visibleRadio(settings(a),"减淡")!=null);
            screen.onActivity(a->{
                SettingsPanel panel=settings(a);
                assertEquals(1,labels(panel,"基础滤镜").size());
                RadioButton none=radio(panel,"不用滤镜"),light=radio(panel,"减淡");
                assertTrue(none.isChecked());
                assertSame(none.getParent(),light.getParent());
                light.performClick();
                assertTrue(light.isChecked());
                assertEquals("light",new RenderOptions(a).filter());
                assertNull(dialog(a,"渲染设置"));
            });

            search(screen,"Lanczos 3");
            await(screen,"搜索直接显示采样选项",a->visibleRadio(settings(a),"Lanczos 3")!=null && inViewport(visibleRadio(settings(a),"双线性")));
            screen.onActivity(a->{
                SettingsPanel panel=settings(a);
                RadioButton sampling=radio(panel,"Lanczos 3"),linear=radio(panel,"双线性");
                assertTrue(linear.isChecked());
                assertSame(linear.getParent(),sampling.getParent());
                sampling.performClick();
                assertTrue(sampling.isChecked());
                assertEquals("lanczos",new RenderOptions(a).sampling());
            });

            search(screen,"渲染设置");
            screen.onActivity(a->openResult(settings(a),"画质与背景"));
            await(screen,"原面板反映搜索中已保存的选项",a->{
                View root=dialog(a,"渲染设置");
                RadioButton filter=visibleRadio(root,"减淡"),sampling=visibleRadio(root,"Lanczos 3");
                return filter!=null && filter.isChecked() && sampling!=null && sampling.isChecked();
            });
            screen.onActivity(a->{
                radio(dialog(a,"渲染设置"),"同自定义颜色").performClick();
                assertEquals("custom",new RenderOptions(a).transparency());
                assertEquals("theme",new RenderOptions(a).background());
            });
            closeDialog(screen,"渲染设置");

            search(screen,"自定义颜色");
            screen.onActivity(a->openResult(settings(a),"自定义颜色","画质与背景"));
            await(screen,"透明区域使用自定义色时直接定位 RGB",a->{
                View root=dialog(a,"渲染设置");
                return inViewport(find(root,v->v instanceof EditText && "RGB 颜色".equals(v.getContentDescription())));
            });
            closeDialog(screen,"渲染设置");

            search(screen,"3 列");
            screen.onActivity(a->{
                SettingsPanel panel=settings(a);
                assertEquals(2,labels(panel,"网格列数").size());
                assertNotNull(result(panel,"网格列数","系统相册 / 自定义相册"));
                assertNotNull(result(panel,"网格列数","二级资源管理器"));
            });
        }
    }

    @Test public void duplicateNamesRetainDistinctPathsAtNarrowWidths()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            int[] compactWidth={0};
            await(screen,"设置页完成首次布局",a->settings(a).getWidth()>0);
            screen.onActivity(a->{
                SettingsPanel panel=settings(a);
                ViewGroup.LayoutParams params=panel.getLayoutParams();
                compactWidth[0]=Math.min(panel.getWidth(),Math.round(260*a.getResources().getDisplayMetrics().density));
                assertTrue(compactWidth[0]>0);
                params.width=compactWidth[0];
                panel.setLayoutParams(params);
            });
            search(screen,"自定义颜色");
            await(screen,"窄屏结果完成布局",a->{
                SettingsPanel panel=settings(a);
                return panel.getWidth()==compactWidth[0]
                        && inViewport(pathText(result(panel,"自定义颜色","系统相册 / 自定义相册"),"系统相册 / 自定义相册"))
                        && inViewport(pathText(result(panel,"自定义颜色","画质与背景"),"画质与背景"));
            });
            screen.onActivity(a->{
                SettingsPanel panel=settings(a);
                assertEquals("同名的两个实际设置都应返回",2,labels(panel,"自定义颜色").size());
                View home=result(panel,"自定义颜色","系统相册 / 自定义相册");
                View render=result(panel,"自定义颜色","画质与背景");
                assertNotNull(home);
                assertNotNull(render);
                assertNotSame(home,render);
                assertReadablePath(home,"系统相册 / 自定义相册");
                assertReadablePath(render,"画质与背景");
                assertTrue(render.performClick());
            });
            await(screen,"同名的画质结果定位到看图背景前置设置",a->
                    inViewport(label(dialog(a,"渲染设置"),"看图背景")));
            closeDialog(screen,"渲染设置");
            screen.onActivity(a->{
                assertEquals("自定义颜色",editor(a).getText().toString());
                assertNotNull(result(settings(a),"自定义颜色","系统相册 / 自定义相册"));
                assertNotNull(result(settings(a),"自定义颜色","画质与背景"));
                openResult(settings(a),"自定义颜色","系统相册 / 自定义相册");
            });
            await(screen,"同名的首页结果定位到封面显示方式",a->
                    inViewport(label(dialog(a,"系统相册 / 自定义相册"),"封面显示方式")));
            screen.onActivity(a->assertTrue(new Prefs(a).homeCrop()));
            closeDialog(screen,"系统相册 / 自定义相册");
        }
    }

    @Test public void prerequisiteTextTracksTheRealSettingWhileSearching()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(a->{
                Prefs prefs=new Prefs(a);
                prefs.setHomeShowCount(false);
                prefs.setHomeShowLast(true);
            });
            search(screen,"显示阅读进度");
            screen.onActivity(a->assertNotNull(result(settings(a),"显示阅读进度","需先","张数")));
            screen.onActivity(a->new Prefs(a).setHomeShowCount(true));
            await(screen,"开启张数后移除过期条件提示",a->
                    result(settings(a),"显示阅读进度","系统相册 / 自定义相册")!=null
                    && result(settings(a),"显示阅读进度","需先")==null);
            screen.onActivity(a->{
                assertEquals("显示阅读进度",editor(a).getText().toString());
                assertTrue(new Prefs(a).homeShowLast());
            });
            screen.onActivity(a->new Prefs(a).setHomeShowCount(false));
            await(screen,"关闭张数后重新显示前置条件",a->
                    result(settings(a),"显示阅读进度","需先","张数")!=null);
            screen.onActivity(a->openResult(settings(a),"显示阅读进度","需先","张数"));
            await(screen,"跳到张数控件",a->inViewport(label(dialog(a,"系统相册 / 自定义相册"),"张数")));
            screen.onActivity(a->{
                assertFalse(new Prefs(a).homeShowCount());
                assertTrue(new Prefs(a).homeShowLast());
            });
            closeDialog(screen,"系统相册 / 自定义相册");
        }
    }

    @Test public void independentSwitchCanBeChangedInSearchAndInItsOriginalSection()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            String name="记住图片旋转";
            search(screen,name);
            screen.onActivity(a->{
                Switch control=(Switch)label(settings(a),name);
                assertNotNull(control);
                assertFalse(control.isChecked());
                assertTrue(control.isClickable());
                control.performClick();
                assertTrue(control.isChecked());
                assertTrue(new Prefs(a).rememberRotation());
            });
            // Clearing the query returns to the original settings list.
            search(screen,"");
            screen.onActivity(a->{
                Switch control=(Switch)label(settings(a),name);
                assertNotNull(control);
                assertTrue(control.isChecked());
            });
        }
    }

    @Test public void globalResetMovesThroughTheOriginalConfirmation()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            String title="恢复应用默认值";
            String alias="还原设置";
            search(screen,alias);
            screen.onActivity(a->{
                assertNotNull(pathText(settings(a),"全局"));
                openResult(settings(a),title);
            });
            await(screen,"全局恢复需确认",a->{
                View reset=dialog(a,title);
                return find(reset,v->v instanceof TextView text && text.getText().toString().contains("全局设置"))!=null;
            });
            screen.onActivity(a->assertTrue(label(dialog(a,title),"取消").performClick()));
            await(screen,"取消恢复后返回搜索",a->dialog(a,title)==null);
            screen.onActivity(a->assertEquals(alias,editor(a).getText().toString()));
        }
    }

    @Test public void explorerDraftReopensFromSettingsAndSearchWithoutPublishing()throws Exception{
        DeviceUi.foreground();
        String title=ExplorerDisplayOptions.title();
        boolean[] savedVideos={false};
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(a->{
                savedVideos[0]=new ExplorerDisplay(a).includeVideos();
                openResult(settings(a),title);
            });
            await(screen,"二级资源管理器的直接入口",a->visibleRadio(dialog(a,title),"详细信息")!=null);
            for(boolean fromSearch:new boolean[]{false,true}){
                if(fromSearch){
                    search(screen,"资源管理器 网格");
                    screen.onActivity(a->openResult(settings(a),title,"缩略图"));
                    await(screen,"搜索结果打开缩略图设置",a->visibleRadio(dialog(a,title),"缩略图")!=null);
                }
                screen.onActivity(a->{
                    View root=dialog(a,title);
                    assertTrue("打开时是缩略图模式",radio(root,"缩略图").isChecked());
                    RadioButton list=radio(root,"详细信息");
                    list.performClick();
                    assertTrue("已选中详细信息",list.isChecked());
                });
                await(screen,"列表预览已打开",a->label(dialog(a,title),"画册显示视频") instanceof Switch);
                screen.onActivity(a->{
                    Switch videos=(Switch)label(dialog(a,title),"画册显示视频");
                    assertEquals(savedVideos[0],videos.isChecked());
                    videos.performClick();
                    assertEquals(!savedVideos[0],videos.isChecked());
                });
                screen.recreate();
                await(screen,"重建后保留显示模式和视频草稿",a->{
                    View root=dialog(a,title);
                    RadioButton list=visibleRadio(root,"详细信息");
                    return list!=null && list.isChecked() && label(root,"画册显示视频") instanceof Switch row
                            && row.isChecked()!=savedVideos[0];
                });
                screen.onActivity(a->{
                    assertEquals("grid",new Prefs(a).explorerGrid());
                    assertEquals(savedVideos[0],new ExplorerDisplay(a).includeVideos());
                    assertTrue(label(dialog(a,title),"取消").performClick());
                });
                await(screen,"取消后不恢复草稿",a->dialog(a,title)==null);
                screen.onActivity(a->{
                    assertEquals("grid",new Prefs(a).explorerGrid());
                    assertEquals(savedVideos[0],new ExplorerDisplay(a).includeVideos());
                });
            }
            screen.onActivity(a->assertEquals("资源管理器 网格",editor(a).getText().toString()));
        }
    }

    @Test public void largerPaletteExpandsItsOriginalChoicesOnDemand()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            search(screen,"森林绿");
            screen.onActivity(a->{
                SettingsPanel panel=settings(a);
                assertNull(label(panel,"森林绿"));
                openResult(panel,"主题色","主题与背景");
                assertNotNull(radio(panel,"森林绿"));
                assertNotNull(radio(panel,"玫瑰"));
            });
            search(screen,"");
            screen.onActivity(a->assertNotNull(radio(settings(a),"森林绿")));
        }
    }

    private static void openResult(SettingsPanel panel,String name,String... path){
        View target=result(panel,name,path);
        assertNotNull(name,target);
        assertTrue(target.performClick());
    }

    private static void closeDialog(ActivityScenario<SettingsActivity> screen,String title){
        screen.onActivity(a->assertTrue(label(dialog(a,title),"完成").performClick()));
        await(screen,"返回上一次搜索结果",a->dialog(a,title)==null);
    }

    private static void assertReadablePath(View result,String path){
        TextView subtitle=pathText(result,path);
        assertTrue(path,inViewport(subtitle));
        assertNotNull(subtitle.getLayout());
        for(int i=0;i<subtitle.getLineCount();i++)assertEquals(path,0,subtitle.getLayout().getEllipsisCount(i));
    }

    private static TextView pathText(View result,String path){
        return (TextView)find(result,v->v instanceof TextView text && text.getText().toString().contains(path));
    }

    private static void search(ActivityScenario<SettingsActivity> screen,String query){
        screen.onActivity(a->{
            EditText input=editor(a);
            if(!input.isShown()){
                View button=find(a.getWindow().getDecorView(),v->"搜索".equals(v.getContentDescription()));
                assertNotNull(button);
                assertTrue(button.performClick());
            }
            assertTrue(input.isShown());
            input.setText(query);
            input.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
        });
    }

    private static EditText editor(SettingsActivity activity){return activity.findViewById(R.id.pb_search_input);}

    private static SettingsPanel settings(SettingsActivity activity){
        return (SettingsPanel)find(activity.getWindow().getDecorView(),v->v instanceof SettingsPanel);
    }

    private static View dialog(SettingsActivity activity,String title){
        for(View window:WindowInspector.getGlobalWindowViews()){
            if(window!=activity.getWindow().getDecorView() && window.isLaidOut()
                    && label(window,title)!=null && (label(window,"完成")!=null || label(window,"取消")!=null))return window;
        }
        return null;
    }

    private static boolean inViewport(View view){
        return view!=null && view.isLaidOut() && view.getGlobalVisibleRect(new Rect());
    }

    private static View result(SettingsPanel settings,String title,String... path){
        for(TextView titleView:labels(settings,title)){
            for(View row=titleView;row!=settings&&row!=null;row=row.getParent() instanceof View p?p:null){
                if(!row.isClickable())continue;
                boolean matches=true;
                for(String part:path)matches&=find(row,v->v instanceof TextView t && t.getText().toString().contains(part))!=null;
                if(matches)return row;
            }
        }
        return null;
    }

    private static List<TextView> labels(View root,String text){
        ArrayList<TextView> matches=new ArrayList<>();
        collectLabels(root,text,matches);
        return matches;
    }

    private static void collectLabels(View view,String text,List<TextView> matches){
        if(view==null||!view.isShown())return;
        if(view instanceof TextView label&&text.contentEquals(label.getText()))matches.add(label);
        if(view instanceof ViewGroup group)
            for(int i=0;i<group.getChildCount();i++)collectLabels(group.getChildAt(i),text,matches);
    }

    private static TextView label(View root,String text){
        return (TextView)find(root,v->v instanceof TextView t && text.contentEquals(t.getText()));
    }

    private static RadioButton radio(View root,String text){
        RadioButton button=visibleRadio(root,text);
        assertNotNull(text,button);
        return button;
    }

    private static RadioButton visibleRadio(View root,String text){
        return (RadioButton)find(root,v->v instanceof RadioButton b && text.contentEquals(b.getText()));
    }

    private static View find(View view,Predicate<View> match){
        if(view==null||!view.isShown())return null;
        if(match.test(view))return view;
        if(view instanceof ViewGroup group){
            for(int i=0;i<group.getChildCount();i++){
                View found=find(group.getChildAt(i),match);
                if(found!=null)return found;
            }
        }
        return null;
    }

    private static void await(ActivityScenario<SettingsActivity> screen,String message,Predicate<SettingsActivity> ready){
        boolean[] done={false};
        long end=SystemClock.uptimeMillis()+5000;
        while(!done[0]&&SystemClock.uptimeMillis()<end){
            screen.onActivity(a->done[0]=ready.test(a));
            if(!done[0])SystemClock.sleep(30);
        }
        assertTrue(message,done[0]);
    }
}
