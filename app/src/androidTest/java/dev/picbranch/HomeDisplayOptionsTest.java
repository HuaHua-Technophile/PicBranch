package dev.picbranch;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.render.RenderOptions;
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
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> home=ActivityScenario.launch(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
            home.onActivity(a->assertTrue(named(a.getWindow().getDecorView(),"首页显示").performClick()));
            dialog(home);
            home.onActivity(a->{
                RecyclerView list=(RecyclerView)named(a.getWindow().getDecorView(),"首页相册");
                GridLayoutManager layout=(GridLayoutManager)list.getLayoutManager();
                assertEquals(2,layout.getSpanCount());assertTrue(checked("1:1"));
                assertFalse(inDialog("留白填充，自定义").isShown());
                toggle("3 列");assertEquals(3,layout.getSpanCount());
                toggle("4 列");assertEquals(4,layout.getSpanCount());
                toggle("2:3");assertEquals(Prefs.HomeShape.PORTRAIT,p.homeShape());
                toggle("3:4");assertEquals(Prefs.HomeShape.CLASSIC,p.homeShape());
                toggle("上次阅读");toggle("名字");toggle("等比完整显示，不裁剪");
                assertTrue(inDialog("留白填充，自定义").performClick());
                ((EditText)inDialog("RGB 颜色")).setText("#173B5F");
                assertTrue(inDialog("应用").performClick());
                assertEquals(0xff173b5f,p.homeBackdropColor());
                assertEquals("theme",new RenderOptions(a).background());
                assertEquals("custom",p.homeBackdrop());
                assertTrue(inDialog("留白填充，模糊").performClick());
                assertEquals("blur",p.homeBackdrop());
                assertFalse(p.homeShowLast());assertFalse(p.homeShowName());assertTrue(p.homeShowLocation());assertTrue(p.homeShowCount());
                assertFalse(p.homeCrop());
            });
            home.recreate();dialog(home);
            home.onActivity(a->{assertFalse(checked("名字"));
                assertTrue(checked("等比完整显示，不裁剪"));
                assertTrue(checked("4 列"));assertTrue(checked("3:4"));
                assertTrue(inDialog("留白填充，模糊").isSelected());
                assertTrue(inDialog("完成").performClick());});
        }
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> settings=ActivityScenario.launch(new Intent(c,SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
            settings.onActivity(a->{View name=named(a.getWindow().getDecorView(),"首页显示");assertNotNull(name);
                assertTrue(((View)name.getParent()).performClick());});
            dialog(settings);
            settings.onActivity(a->{assertTrue(checked("3:4"));
                assertTrue(inDialog("跟随主题").performClick());assertEquals("theme",p.homeBackdrop());
                toggle("等比填满，裁剪边缘");assertFalse(inDialog("留白填充，自定义").isShown());
                toggle("位置");toggle("张数");assertFalse(p.homeShowLocation());assertFalse(p.homeShowCount());
                assertTrue(inDialog("完成").performClick());});
        }
    }
    private static boolean checked(String name){return ((CompoundButton)inDialog(name)).isChecked();}
    private static void toggle(String s){View check=inDialog(s);assertTrue(check instanceof CompoundButton);check.performClick();}
    private static <A extends Activity> void dialog(ActivityScenario<A> s){
        boolean[] yes={false};long end=SystemClock.elapsedRealtime()+5500;
        while(!yes[0]&&SystemClock.elapsedRealtime()<end){s.onActivity(a->yes[0]=inDialog("等比完整显示，不裁剪")!=null);SystemClock.sleep(30);}
        assertTrue("首页显示面板已打开",yes[0]);
    }
    private static View inDialog(String name){
        for(View r:WindowInspector.getGlobalWindowViews())if(r.isShown()&&named(r,"等比完整显示，不裁剪")!=null)return named(r,name);
        return null;
    }
    private static View named(View root,String label){
        if(label.equals(root.getContentDescription()))return root;
        if(root instanceof TextView && label.contentEquals(((TextView)root).getText()))return root;
        if(root instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++){View n=named(g.getChildAt(i),label);if(n!=null)return n;}
        return null;
    }
}
