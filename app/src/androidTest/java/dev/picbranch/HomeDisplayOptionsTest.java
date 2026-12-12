package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.inspector.WindowInspector;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.Prefs.HomeField;
import dev.picbranch.render.RenderOptions;
import java.util.List;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion=29)
public final class HomeDisplayOptionsTest {
    @Rule public DisplayPrefsRule previous=new DisplayPrefsRule();
    @Test public void launcherAndSettingsEditTheSameAppearanceAndMigrateOneToOneZoom()throws Exception{
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();Prefs p=new Prefs(c);
        c.getSharedPreferences("display-preferences",Context.MODE_PRIVATE).edit().putString("fit","original").commit();
        assertEquals("contain",p.fit());
        assertEquals("contain",c.getSharedPreferences("display-preferences",0).getString("fit",""));
        DisplayDensity explorerDensity=new ExplorerDisplay(c).density();
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> home=ActivityScenario.launch(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
            home.onActivity(HomeDisplayOptionsTest::openFromToolbar);
            dialog(home);
            home.onActivity(a->{
                RecyclerView list=(RecyclerView)named(a.getWindow().getDecorView(),"首页相册");
                GridLayoutManager layout=(GridLayoutManager)list.getLayoutManager();
                assertEquals(2,layout.getSpanCount());assertTrue(checked("1:1"));
                assertTrue(checked("标准"));
                assertEquals(ThumbnailSpacing.STANDARD,p.homeThumbnailSpacing());
                toggle("无（1 px）");assertEquals(ThumbnailSpacing.NONE,p.homeThumbnailSpacing());
                toggle("详细信息");
            });
            await(home,"显示列表密度选项",a->inDialog("宽松")!=null);
            home.onActivity(a->{
                toggle("宽松");assertEquals(DisplayDensity.ROOMY,p.homeDensity());
            });
            showFields(home);
            home.onActivity(a->{
                toggle("显示阅读进度");
                assertNotNull(inDialog("5/12张"));
                toggle("张数");
                assertNull(inDialog("5/12张"));
                assertFalse(inDialog("显示阅读进度").isEnabled());
                assertTrue(p.homeShowLast());
                toggle("张数");
                assertTrue(inDialog("显示阅读进度").isEnabled());
                assertNotNull(inDialog("5/12张"));
                toggle("显示阅读进度");
                toggle("缩略图");
            });
            await(home,"切回缩略图设置",a->inDialog("4 列")!=null);
            home.onActivity(a->{
                RecyclerView list=(RecyclerView)named(a.getWindow().getDecorView(),"首页相册");
                GridLayoutManager layout=(GridLayoutManager)list.getLayoutManager();
                assertEquals(ThumbnailSpacing.NONE,p.homeThumbnailSpacing());
                assertEquals(explorerDensity,new ExplorerDisplay(a).density());
                for(String name:new String[]{"2 列","3 列","4 列","1:1","3:4","2:3","等比填满，裁剪边缘","等比完整显示，不裁剪"})
                    assertNotNull(((RadioButton)inDialog(name)).getCompoundDrawables()[1]);
                ViewGroup ratios=(ViewGroup)inDialog("1:1").getParent();
                assertSame(inDialog("3:4"),ratios.getChildAt(1));
                assertSame(inDialog("2:3"),ratios.getChildAt(2));
                assertFalse(inDialog("留白填充，自定义").isShown());
                toggle("3 列");assertEquals(3,layout.getSpanCount());
                toggle("4 列");assertEquals(4,layout.getSpanCount());
                toggle("2:3");assertEquals(ThumbnailRatio.PORTRAIT,p.homeShape());
                toggle("3:4");assertEquals(ThumbnailRatio.CLASSIC,p.homeShape());
                toggle("等比完整显示，不裁剪");
                assertTrue(inDialog("留白填充，自定义").performClick());
                ((EditText)inDialog("RGB 颜色")).setText("#173B5F");
                assertTrue(inDialog("应用").performClick());
                assertEquals(0xff173b5f,p.homeBackdropColor());
                assertEquals("theme",new RenderOptions(a).background());
                assertEquals("custom",p.homeBackdrop());
                assertTrue(inDialog("留白填充，模糊").performClick());
                assertEquals("blur",p.homeBackdrop());
                assertTrue(inDialog("留白填充，透出背景").performClick());
                assertEquals("transparent",p.homeBackdrop());
                assertEquals("theme",new RenderOptions(a).background());
                assertFalse(p.homeCrop());
            });
            showFields(home);
            home.onActivity(a->{
                View name=inDialog("名字"),lines=inDialog(AppLanguage.text(DisplayFieldOptions.TITLE_LINES_LABEL));
                assertTrue(lines instanceof android.widget.RadioGroup);
                assertSame(fieldList().findContainingItemView(name),fieldList().findContainingItemView(lines));
                ViewGroup choices=(ViewGroup)lines;
                assertEquals(3,choices.getChildCount());
                assertTrue(((RadioButton)choices.getChildAt(0)).isChecked());
                choices.getChildAt(1).performClick();
                assertEquals(2,p.homeThumbnailTitleLines());
                View count=inDialog("张数"),progress=inDialog("显示阅读进度");
                assertNotNull(inDialog("12张"));
                assertNull(inDialog("12 张图片"));
                assertSame("张数和阅读进度同一行",count.getParent(),progress.getParent());
                assertSame(progress,((ViewGroup)count.getParent()).getChildAt(1));
                assertFalse(checked("显示阅读进度"));
                toggle("张数");assertNull(inDialog("12张"));
                assertFalse(progress.isEnabled());
                assertEquals("显示阅读进度，需先勾选张数",progress.getContentDescription());
                toggle("显示阅读进度");
                assertFalse(p.homeShowLast());
                toggle("张数");assertTrue(progress.isEnabled());
                assertNull(progress.getContentDescription());
                toggle("显示阅读进度");assertNotNull(inDialog("5/12张"));
                toggle("张数");
                assertFalse(p.homeShowCount());assertTrue(p.homeShowLast());
                assertFalse(progress.isEnabled());assertTrue(checked("显示阅读进度"));
                assertNull(inDialog("5/12张"));
                toggle("张数");assertNotNull(inDialog("5/12张"));
                toggle("名字");toggle("位置");
                assertTrue(p.homeShowLast());assertFalse(p.homeShowName());assertTrue(p.homeShowLocation());assertTrue(p.homeShowCount());
            });
            home.recreate();dialog(home);
            home.onActivity(a->{
                assertTrue(checked("等比完整显示，不裁剪"));
                assertEquals(DisplayDensity.ROOMY,p.homeDensity());
                assertTrue(checked("4 列"));assertTrue(checked("3:4"));
                assertTrue(inDialog("留白填充，透出背景").isSelected());
            });
            showFields(home);
            home.onActivity(a->{assertFalse(checked("名字"));assertTrue(inDialog("完成").performClick());});
        }
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> settings=ActivityScenario.launch(new Intent(c,SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
            settings.onActivity(a->{View name=named(a.getWindow().getDecorView(),"系统相册 / 自定义相册");assertNotNull(name);
                assertTrue(((View)name.getParent()).performClick());});
            dialog(settings);
            settings.onActivity(a->{assertTrue(checked("3:4"));
                assertTrue(inDialog("跟随主题").performClick());assertEquals("theme",p.homeBackdrop());
                toggle("等比填满，裁剪边缘");assertFalse(inDialog("留白填充，自定义").isShown());
            });
            showFields(settings);
            settings.onActivity(a->{
                toggle("位置");toggle("张数");assertFalse(p.homeShowLocation());assertFalse(p.homeShowCount());
                assertTrue(inDialog("完成").performClick());});
        }
    }

    @Test public void homeAndExplorerUseIdenticalThumbnailPreviews()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> home=ActivityScenario.launch(MainActivity.class)){
            String[] labels={"2 列","3 列","4 列","1:1","3:4","2:3","标准","无（1 px）","极窄","较窄"};
            Bitmap[] expected=new Bitmap[labels.length];
            AlertDialog[] panel=new AlertDialog[1];
            home.onActivity(a->panel[0]=HomeDisplayOptions.show(a,new Prefs(a),()->{}));
            await(home,"首页缩略图图示已挂载",a->previewOption(panel[0],"2 列")!=null);
            home.onActivity(a->{
                for(int i=0;i<labels.length;i++)expected[i]=preview(panel[0],labels[i]);
                panel[0].dismiss();
                panel[0]=ExplorerDisplayOptions.show(a,null);
            });
            await(home,"资源管理器缩略图图示已挂载",a->previewOption(panel[0],"2 列")!=null);
            home.onActivity(a->{
                try{
                    for(int i=0;i<labels.length;i++)
                        assertTrue("图示一致 "+labels[i],expected[i].sameAs(preview(panel[0],labels[i])));
                }finally{panel[0].dismiss();}
            });
        }
    }

    @Test public void completeCoversSelectAutoColorByDefaultAndRememberManualFill()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> home=ActivityScenario.launch(MainActivity.class)){
            home.onActivity(a->{
                Prefs prefs=new Prefs(a);
                prefs.resetHomeDisplay();
                HomeDisplayOptions.show(a,prefs,()->{});
            });
            dialog(home);
            home.onActivity(a->{
                Prefs prefs=new Prefs(a);
                View auto=inDialog("留白填充，自动取色"),blur=inDialog("留白填充，模糊");
                assertFalse(auto.isShown());
                toggle("等比完整显示，不裁剪");
                assertTrue(auto.isShown());
                assertTrue(auto.isSelected());
                assertEquals("auto",prefs.homeBackdrop());
                assertTrue(blur.performClick());
                toggle("等比填满，裁剪边缘");
                toggle("等比完整显示，不裁剪");
                assertTrue(blur.isSelected());
                assertEquals("blur",prefs.homeBackdrop());
                toggle("详细信息");
                assertEquals("directories",prefs.home());
                assertTrue(inDialog("恢复默认值").performClick());
                assertEquals("albums",prefs.home());
                assertTrue(checked("缩略图"));
                assertTrue(prefs.homeCrop());
            });
            dialog(home);
            home.onActivity(a->{
                toggle("等比完整显示，不裁剪");
                assertTrue(inDialog("留白填充，自动取色").isSelected());
                assertTrue(inDialog("完成").performClick());
            });
        }
    }

    private static RadioButton previewOption(AlertDialog dialog,String label){
        return (RadioButton)find(dialog.getWindow().getDecorView(),
                v->v instanceof RadioButton && label.equals(v.getContentDescription()));
    }

    private static void chooseDisplayMode(AlertDialog dialog,int label) {
        String expected=AppLanguage.text(label);
        View option=find(dialog.getWindow().getDecorView(),v->v instanceof RadioButton button
                && v.getParent() instanceof SegmentedChoice && expected.contentEquals(button.getText()));
        assertNotNull(expected,option);
        assertTrue(option.performClick());
        assertTrue(((RadioButton)option).isChecked());
    }

    @Test public void homeAndExplorerShareFiveTextPresetsWithIndependentValues()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> home=ActivityScenario.launch(MainActivity.class)){
            AlertDialog[] panel=new AlertDialog[1];
            home.onActivity(a->panel[0]=HomeDisplayOptions.show(a,new Prefs(a),()->{}));
            await(home,"首页字号预设",a->{
                RadioButton option=previewOption(panel[0],"22 sp");
                return option!=null && option.isLaidOut();
            });
            int explorerTitle=new ExplorerDisplay(InstrumentationRegistry.getInstrumentation().getTargetContext()).titleSp();
            home.onActivity(a->{
                checkTextPresets(panel[0]);
                Prefs prefs=new Prefs(a);
                previewOption(panel[0],"22 sp").performClick();
                previewOption(panel[0],"10 sp").performClick();
                assertEquals(new DisplayFonts.Size(22,10),prefs.homeFonts().thumbnails());
                assertEquals(DisplayFonts.DEFAULT.list(),prefs.homeFonts().list());
                chooseDisplayMode(panel[0],R.string.pb_settings_details);
                assertNull(previewOption(panel[0],"2 列"));
            });
            await(home,"首页列表字号预设",a->previewOption(panel[0],"12 sp")!=null);
            home.onActivity(a->{
                Prefs prefs=new Prefs(a);
                previewOption(panel[0],"12 sp").performClick();
                assertEquals(new DisplayFonts.Size(12,12),prefs.homeFonts().list());
                assertEquals(new DisplayFonts.Size(22,10),prefs.homeFonts().thumbnails());
                assertEquals(explorerTitle,new ExplorerDisplay(a).titleSp());
                panel[0].dismiss();
                panel[0]=ExplorerDisplayOptions.show(a,null);
            });
            await(home,"二级字号预设",a->previewOption(panel[0],"22 sp")!=null);
            home.onActivity(a->chooseDisplayMode(panel[0],R.string.pb_settings_details));
            await(home,"二级列表密度选项",a->previewOption(panel[0],"宽松")!=null);
            for(DisplayDensity density:DisplayDensity.values()){
                home.onActivity(a->{
                    var choices=(ViewGroup)previewOption(panel[0],"宽松").getParent();
                    RadioButton option=(RadioButton)choices.getChildAt(density.ordinal());
                    option.performClick();
                    assertTrue(option.isChecked());
                });
                await(home,"字号行完成布局",a->{
                    RadioButton preset=previewOption(panel[0],"22 sp");
                    return preset.isLaidOut() && !preset.isLayoutRequested();
                });
                home.onActivity(a->{
                    checkTextPresets(panel[0]);
                    assertNull(previewOption(panel[0],ThumbnailSpacing.NONE.label()));
                });
            }
            home.onActivity(a->chooseDisplayMode(panel[0],R.string.pb_settings_thumbnails));
            await(home,"二级缩略图间距选项",a->previewOption(panel[0],ThumbnailSpacing.NONE.label())!=null);
            home.onActivity(a->{
                assertNull(previewOption(panel[0],"宽松"));
                var gaps=(ViewGroup)previewOption(panel[0],ThumbnailSpacing.NONE.label()).getParent();
                assertTrue(((RadioButton)gaps.getChildAt(new ExplorerDisplay(a).thumbnailSpacing().ordinal())).isChecked());
                panel[0].dismiss();
            });
        }
    }

    private static void checkTextPresets(AlertDialog panel){
        assertPresetOrder(panel,"22 sp",List.of("12 sp","14 sp","15 sp","18 sp","22 sp"));
        assertPresetOrder(panel,"11 sp",List.of("10 sp","11 sp","12 sp","15 sp","18 sp"));
        assertNull(find(panel.getWindow().getDecorView(),v->v instanceof android.widget.SeekBar));
    }

    private static void assertPresetOrder(AlertDialog panel,String uniqueLabel,List<String> expected){
        RadioButton option=previewOption(panel,uniqueLabel);
        assertNotNull(option);
        ViewGroup group=(ViewGroup)option.getParent();
        assertEquals(expected.size(),group.getChildCount());
        float density=option.getResources().getDisplayMetrics().density;
        for(int i=0;i<expected.size();i++){
            RadioButton preset=(RadioButton)group.getChildAt(i);
            assertEquals(expected.get(i),preset.getText().toString());
            assertEquals(Math.round(48*density),preset.getMinHeight());
            assertEquals(Math.round(48*density),preset.getHeight());
            assertEquals(1,preset.getLineCount());
            assertEquals(0,preset.getLayout().getEllipsisCount(0));
            assertTrue(Math.abs(option.getWidth()-preset.getWidth())<=1);
            assertTrue(preset.getBackground() instanceof android.graphics.drawable.InsetDrawable);
            Rect padding=new Rect();
            preset.getBackground().getPadding(padding);
            assertEquals(Math.round(8*density),padding.top);
            assertEquals(Math.round(8*density),padding.bottom);
        }
    }

    private static Bitmap preview(AlertDialog dialog,String label){
        RadioButton option=previewOption(dialog,label);
        assertNotNull("显示选项 "+label,option);
        return ((BitmapDrawable)option.getCompoundDrawables()[1]).getBitmap();
    }

    @Test public void draggingAFieldChangesTheSavedCoverOrder()throws Exception{
        Instrumentation ins=InstrumentationRegistry.getInstrumentation();
        Context c=ins.getTargetContext();
        Prefs prefs=new Prefs(c);
        assertFalse(prefs.homeShowLocation());
        assertEquals(HomeField.orderFrom(""),prefs.homeFieldOrder());
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> home=ActivityScenario.launch(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
            home.onActivity(HomeDisplayOptionsTest::openFromToolbar);
            dialog(home);
            showFields(home);
            await(home,"拖拽面板完成布局并获得焦点",a->{
                View root=dialogRoot();
                return root!=null && root.hasWindowFocus() && !root.isLayoutRequested() &&
                        inDialog("位置，排序").isLaidOut() && inDialog("张数，排序").isLaidOut();
            });
            ins.waitForIdleSync();
            HomeFieldOptions[] list={null};
            Rect[] points=new Rect[2];
            home.onActivity(a->{
                assertFalse(checked("位置"));
                list[0]=fieldList();
                points[0]=controlBounds(list[0],"位置，排序");
                points[1]=controlBounds(list[0],"张数，排序");
            });
            Rect from=points[0],to=points[1];
            long start=SystemClock.uptimeMillis();
            touch(ins,list[0],start,MotionEvent.ACTION_DOWN,from.centerX(),from.centerY());
            SystemClock.sleep(ViewConfiguration.getLongPressTimeout()+150);
            for(int step=1;step<=12;step++){
                int y=from.centerY()+(to.centerY()-from.centerY())*step/12;
                touch(ins,list[0],start,MotionEvent.ACTION_MOVE,from.centerX(),y);
                SystemClock.sleep(35);
            }
            touch(ins,list[0],start,MotionEvent.ACTION_UP,to.centerX(),to.centerY());
            List<HomeField> expected=HomeField.orderFrom("LOCATION,COUNT,NAME");
            try{
                await(home,"拖拽顺序未保存",a->expected.equals(prefs.homeFieldOrder()));
            }catch(AssertionError failure){
                throw new AssertionError("拖动 "+from+" → "+to+"，实际顺序 "+prefs.homeFieldOrder(),failure);
            }
            home.recreate();dialog(home);
            showFields(home);
            home.onActivity(a->{
                assertFalse(checked("位置"));
                HomeFieldOptions fields=fieldList();
                assertTrue(controlBounds(fields,"位置，排序").centerY()<controlBounds(fields,"张数，排序").centerY());
                assertSame(inDialog("张数").getParent(),inDialog("显示阅读进度").getParent());
                assertTrue(inDialog("位置，排序").performClick());
            });
            await(home,"点按手柄打开排序弹窗",a->sortOption("下移")!=null);
            home.onActivity(a->{
                View row=sortOption("下移");
                ListView choices=(ListView)row.getParent();
                int index=choices.getPositionForView(row);
                assertTrue(choices.performItemClick(row,index,choices.getItemIdAtPosition(index)));
                assertEquals(HomeField.orderFrom("COUNT,LOCATION,NAME"),prefs.homeFieldOrder());
            });
        }
    }
    private static void openFromToolbar(MainActivity activity){
        View button=find(activity.getWindow().getDecorView(),
                v->v.isShown() && "显示设置".equals(v.getContentDescription()));
        assertNotNull(button);
        assertTrue(button.performClick());
    }
    private static View sortOption(String text){
        for(View root:WindowInspector.getGlobalWindowViews()){
            if(root.isShown() && named(root,"位置排序")!=null){
                View option=named(root,text);
                if(option!=null && option.getParent() instanceof ListView)return option;
            }
        }
        return null;
    }

    private static Rect controlBounds(HomeFieldOptions list,String label){
        View view=inDialog(label);assertNotNull(view);
        Rect visible=new Rect();assertTrue(view.getLocalVisibleRect(visible));
        list.offsetDescendantRectToMyCoords(view,visible);
        return visible;
    }
    private static void touch(Instrumentation ins,View view,long start,int action,int x,int y){
        ins.runOnMainSync(()->{
            MotionEvent event=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,x,y,0);
            event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            try{view.dispatchTouchEvent(event);}
            finally{event.recycle();}
        });
    }
    private static boolean checked(String name){return ((CompoundButton)inDialog(name)).isChecked();}
    private static void toggle(String s){View check=inDialog(s);assertTrue(check instanceof CompoundButton);check.performClick();}
    private static <A extends Activity> void dialog(ActivityScenario<A> s){
        await(s,"系统相册 / 自定义相册面板未打开",a->inDialog("等比完整显示，不裁剪")!=null);
    }
    private static <A extends Activity> void showFields(ActivityScenario<A> s){
        s.onActivity(a->{
            HomeFieldOptions list=fieldList();
            ((LinearLayoutManager)list.getLayoutManager()).scrollToPositionWithOffset(1,0);
        });
        await(s,"未显示画册封面展示信息",a->inDialog("位置")!=null && inDialog("张数")!=null);
    }
    private static HomeFieldOptions fieldList(){
        return (HomeFieldOptions)find(dialogRoot(),v->v instanceof HomeFieldOptions);
    }
    private static <A extends Activity> void await(ActivityScenario<A> s,String error,Predicate<A> ready){
        boolean[] yes={false};long end=SystemClock.elapsedRealtime()+5500;
        while(!yes[0]&&SystemClock.elapsedRealtime()<end){s.onActivity(a->yes[0]=ready.test(a));SystemClock.sleep(30);}
        assertTrue(error,yes[0]);
    }
    private static View dialogRoot(){
        for(View root:WindowInspector.getGlobalWindowViews())
            if(root.isShown()&&find(root,v->v instanceof HomeFieldOptions)!=null)return root;
        return null;
    }
    private static View inDialog(String name){
        return named(dialogRoot(),name);
    }
    private static View named(View root,String label){
        return find(root,v->label.equals(v.getContentDescription()) || v instanceof TextView t && label.contentEquals(t.getText()));
    }
    private static View find(View root,Predicate<View> matches){
        if(root==null||matches.test(root))return root;
        if(root instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++){View n=find(g.getChildAt(i),matches);if(n!=null)return n;}
        return null;
    }
}
