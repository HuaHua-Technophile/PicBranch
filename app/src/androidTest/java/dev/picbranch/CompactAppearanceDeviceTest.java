package dev.picbranch;

import android.app.Instrumentation;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeFalse;

@SdkSuppress(minSdkVersion=29)
public final class CompactAppearanceDeviceTest {
    private final Instrumentation instrumentation=InstrumentationRegistry.getInstrumentation();
    private SharedPreferences presentation;
    private String oldSpacing,oldFontSize;

    @Before public void useStandardPresentation(){
        presentation=instrumentation.getTargetContext().getSharedPreferences("interface-presentation",Context.MODE_PRIVATE);
        oldSpacing=presentation.getString("spacing",null);
        oldFontSize=presentation.getString("fontSize",null);
        assertTrue(presentation.edit().remove("spacing").remove("fontSize").commit());
    }

    @After public void restorePresentation(){
        SharedPreferences.Editor edit=presentation.edit();
        restore(edit,"spacing",oldSpacing);
        restore(edit,"fontSize",oldFontSize);
        assertTrue(edit.commit());
    }

    @Test public void fontStripIsOneRowAndScrollsOnANarrowWidth()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            await(screen,"软件字体完成布局",a->laidOut(a.findViewById(R.id.pb_settings_import_font_action)));
            screen.onActivity(a->{
                TextView title=label(a,"软件字体");
                Button importFont=a.findViewById(R.id.pb_settings_import_font_action);
                View row=(View)importFont.getParent();
                RadioGroup choices=(RadioGroup)described(a,"软件字体，跟随系统").getParent();
                assertFontRow(title,choices,importFont);
                SettingsPanel panel=(SettingsPanel)find(a.getWindow().getDecorView(),v->v instanceof SettingsPanel);
                panel.search("软件字体");
                ViewGroup.LayoutParams layout=row.getLayoutParams();
                layout.width=dp(row,220);
                row.setLayoutParams(layout);
            });
            await(screen,"软件字体在窄视口内完成布局",a->{
                HorizontalScrollView scroller=fontScroller(a);
                View row=(View)scroller.getParent();
                return row.getWidth()==dp(row,220) && scroller.getChildAt(0).getWidth()>scroller.getWidth();
            });
            screen.onActivity(a->{
                TextView title=label(a,"软件字体");
                Button importFont=a.findViewById(R.id.pb_settings_import_font_action);
                RadioGroup choices=(RadioGroup)described(a,"软件字体，跟随系统").getParent();
                assertFontRow(title,choices,importFont);
                HorizontalScrollView scroller=fontScroller(a);
                Rect visible=new Rect(),afterScroll=new Rect();
                assertTrue(importFont.getGlobalVisibleRect(visible));
                assertEquals(importFont.getWidth(),visible.width());
                scroller.scrollTo(scroller.getChildAt(0).getWidth()-scroller.getWidth(),0);
                assertTrue(scroller.getScrollX()>0);
                assertTrue(importFont.getGlobalVisibleRect(afterScroll));
                assertEquals(visible,afterScroll);
            });
        }
    }

    private static HorizontalScrollView fontScroller(SettingsActivity activity){
        return (HorizontalScrollView)((View)label(activity,"软件字体").getParent()).getParent();
    }

    @Test public void sevenFixedAccentsAppearBesideTheSystemChoice()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            await(screen,"主题色完成布局",a->laidOut(described(a,"主题色，适配系统")));
            screen.onActivity(a->{
                RadioButton system=(RadioButton)described(a,"主题色，适配系统");
                RadioGroup choices=(RadioGroup)system.getParent();
                assertEquals("七种预设及系统动态色",8,choices.getChildCount());
                Set<Integer> fixedColors=new HashSet<>();
                Set<String> fixedLabels=new HashSet<>();
                int checked=0;
                for(int i=0;i<choices.getChildCount();i++){
                    RadioButton option=(RadioButton)choices.getChildAt(i);
                    assertTrue("每项主题色可触达",option.isShown() && option.isEnabled() && option.isClickable());
                    if(option.isChecked())checked++;
                    if(option!=system){
                        GradientDrawable swatch=(GradientDrawable)option.getCompoundDrawables()[1];
                        assertNotNull(swatch);
                        assertTrue("固定色值不可重复",fixedColors.add(swatch.getColor().getDefaultColor()));
                        assertTrue("固定色名不可重复",fixedLabels.add(option.getText().toString()));
                    }
                }
                assertEquals(7,fixedColors.size());
                assertEquals("主题色仍为单选",1,checked);
            });
        }
    }

    @Test public void backgroundKeepsItsPreviewSizeAndFollowsGlobalSpacing()throws Exception{
        Context context=instrumentation.getTargetContext();
        HomeBackground background=App.get(context).homeBackground();
        assumeFalse("保留已有背景",background.hasImage() || background.busy());
        DeviceUi.foreground();
        File image=fixture(context);
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            await(screen,"背景卡片完成布局",a->laidOut(label(a,"选择图片")));
            screen.onActivity(a->{
                View preview=preview(a);
                ViewGroup card=(ViewGroup)preview.getParent();
                View choose=label(a,"选择图片");
                assertEquals(View.GONE,preview.getVisibility());
                assertNull(label(a,SettingsDefaults.label()));
                assertTouchTarget(choose);
                assertVerticalInset(card,choose,choose,dp(card,8));
                background.select(Uri.fromFile(image));
            });
            await(screen,"背景预览完成布局",a->!background.busy() && preview(a).isShown() && laidOut(preview(a))
                    && laidOut(label(a,SettingsDefaults.label())));
            screen.onActivity(a->assertBackgroundWithPreview(a,8));

            UiSpacing.set(context,UiSpacing.SUPER_COMPACT);
            screen.recreate();
            await(screen,"狭窄档的背景预览完成布局",a->laidOut(preview(a)) && laidOut(label(a,SettingsDefaults.label())));
            screen.onActivity(a->assertBackgroundWithPreview(a,4));
        }finally{
            awaitBackgroundIdle(background);
            instrumentation.runOnMainSync(background::reset);
            awaitBackgroundIdle(background);
            assertTrue(image.delete());
        }
    }

    private static void assertBackgroundWithPreview(SettingsActivity activity,int expectedInsetDp){
        View preview=preview(activity);
        ViewGroup card=(ViewGroup)preview.getParent();
        View replace=label(activity,"更换图片"),reset=label(activity,SettingsDefaults.label());
        assertEquals("预览保持图片本体尺寸",dp(preview,122),preview.getHeight());
        assertTouchTarget(replace);
        assertTouchTarget(reset);
        Rect image=boundInRow(card,preview);
        assertTrue(boundInRow(card,replace).bottom<=image.top);
        assertTrue(image.bottom<=boundInRow(card,reset).top);
        assertVerticalInset(card,replace,reset,dp(card,expectedInsetDp));
    }

    private static void assertVerticalInset(ViewGroup card,View first,View last,int expected){
        assertEquals("内容上缘",expected,boundInRow(card,first).top);
        assertEquals("内容下缘",expected,card.getHeight()-boundInRow(card,last).bottom);
    }

    private static void assertFontRow(TextView title,RadioGroup choices,Button importFont){
        ViewGroup options=(ViewGroup)title.getParent();
        assertSame(options,choices.getParent());
        ViewGroup row=(ViewGroup)importFont.getParent();
        assertSame(row,((View)options.getParent()).getParent());
        assertTouchTarget(importFont);
        assertEquals("导入",importFont.getText().toString());
        assertEquals("导入字体",importFont.getContentDescription());
        assertTrue(importFont.getTooltipText().toString().contains("TTF"));
        assertEquals(1,importFont.getLineCount());
        assertEquals(0,importFont.getLayout().getEllipsisCount(0));
        Rect heading=boundInRow(row,title);
        Rect action=boundInRow(row,importFont);
        assertEquals(heading.centerY(),action.centerY(),1);
        for(int i=0;i<choices.getChildCount();i++){
            View option=choices.getChildAt(i);
            assertTrue(option instanceof RadioButton);
            assertTouchTarget(option);
            assertEquals(heading.centerY(),boundInRow(row,option).centerY(),1);
        }
    }

    private static Rect boundInRow(ViewGroup row,View view){
        Rect bounds=new Rect(0,0,view.getWidth(),view.getHeight());
        row.offsetDescendantRectToMyCoords(view,bounds);
        return bounds;
    }

    private static void assertTouchTarget(View view){
        assertTrue(view.isClickable() && view.isEnabled());
        assertTrue(view.getWidth()>=dp(view,48));
        assertTrue(view.getHeight()>=dp(view,48));
    }

    private static File fixture(Context context)throws Exception{
        File file=File.createTempFile("compact-appearance-", ".png",context.getCacheDir());
        Bitmap bitmap=Bitmap.createBitmap(120,90,Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.BLUE);
        try(FileOutputStream stream=new FileOutputStream(file)){
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,stream));
        }finally{bitmap.recycle();}
        return file;
    }

    private void awaitBackgroundIdle(HomeBackground background){
        long until=SystemClock.uptimeMillis()+8000;
        boolean[] idle={false};
        while(SystemClock.uptimeMillis()<until){
            instrumentation.runOnMainSync(()->idle[0]=!background.busy());
            if(idle[0])return;
            SystemClock.sleep(32);
        }
        fail("背景读写未完成");
    }

    private static void restore(SharedPreferences.Editor edit,String key,String value){
        if(value==null)edit.remove(key);
        else edit.putString(key,value);
    }

    private static View preview(SettingsActivity activity){
        return activity.findViewById(R.id.pb_wallpaper_preview);
    }

    private static TextView label(SettingsActivity activity,String value){
        return (TextView)find(activity.getWindow().getDecorView(),v->v.isShown() && v instanceof TextView text
                && value.contentEquals(text.getText()));
    }

    private static View described(SettingsActivity activity,String value){
        return find(activity.getWindow().getDecorView(),v->v.isShown() && value.equals(v.getContentDescription()));
    }

    private static View find(View view,Predicate<View> match){
        if(match.test(view))return view;
        if(view instanceof ViewGroup group){
            for(int i=0;i<group.getChildCount();i++){
                View result=find(group.getChildAt(i),match);
                if(result!=null)return result;
            }
        }
        return null;
    }

    private static boolean laidOut(View view){return view!=null && view.getWidth()>0 && view.getHeight()>0;}

    private static int dp(View view,int value){
        return Math.round(value*view.getResources().getDisplayMetrics().density);
    }

    private static void await(ActivityScenario<SettingsActivity> screen,String step,Predicate<SettingsActivity> condition){
        long until=SystemClock.uptimeMillis()+8000;
        boolean[] matched={false};
        while(SystemClock.uptimeMillis()<until){
            screen.onActivity(a->matched[0]=condition.test(a));
            if(matched[0])return;
            SystemClock.sleep(32);
        }
        fail("未完成 "+step);
    }
}
