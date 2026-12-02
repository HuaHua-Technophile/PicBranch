package dev.picbranch;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.TextView;
import android.widget.ListView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion=29)
public final class AppearanceNavigationDeviceTest {
    @Rule public final DisplayPrefsRule display=new DisplayPrefsRule();

    @Test public void themeAndAccentApplyToNativeWidgetsAndSurviveRecreation()throws Exception {
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences prefs=app.getSharedPreferences("appearance",Context.MODE_PRIVATE);
        String previousMode=prefs.getString("mode",null),previousAccent=prefs.getString("accent",null);
        prefs.edit().remove("mode").remove("accent").commit();
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(intent(app,SettingsActivity.class))){
            assertEquals("system",Appearance.mode(app));assertEquals("system",Appearance.accent(app));
            await(screen,"主题区完成布局",a->settingLabel(a,"主题").isLaidOut() && settingLabel(a,"首页视图").isLaidOut());
            screen.onActivity(a->{
                ThemeDeviceTest.assertPanelLightweight((View)settingLabel(a,"主题").getParent().getParent());
                ThemeDeviceTest.assertPanelLightweight((View)settingLabel(a,"首页视图").getParent());
            });
            chooseMode(screen,"亮色",0xfff6f7f1);
            chooseMode(screen,"暗色",0xff14161a);
            chooseMode(screen,"纯黑",0xff000000);
            screen.onActivity(a->clickRow(a,"主题色"));
            await(screen,"主题色选项",a->dialogText("海蓝")!=null);
            screen.onActivity(a->assertTrue(dialogText("海蓝").performClick()));
            await(screen,"暗色海蓝已应用",a->a.ink(R.color.pb_accent)==0xff9ccaff);
            screen.recreate();
            screen.onActivity(a->{
                assertEquals(0xff9ccaff,a.ink(R.color.pb_accent));
                assertEquals(0xff9ccaff,nativeAccent(a));
                assertEquals(0xff000000,a.ink(R.color.pb_background));
            });
            screen.onActivity(a->clickRow(a,"主题色"));
            await(screen,"系统主题色选项",a->dialogText("适配系统")!=null);
            screen.onActivity(a->assertTrue(dialogText("适配系统").performClick()));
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
            chooseMode(screen,"适配系统",night?0xff000000:0xfff6f7f1);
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
            screen.onActivity(a->albums(a).smoothScrollBy(0,-albums(a).getHeight()/4));
            await(screen,"反向滚动显示底栏",a->dock(a).isShown() && dock(a).getTranslationY()==0);
            screen.onActivity(a->{
                View custom=description(dock(a),"自定义相册");
                assertTrue(custom.performClick());assertTrue(custom.isSelected());
                ShelfAlbums adapter=(ShelfAlbums)albums(a).getAdapter();
                assertTrue(adapter.positionOf("local.fixture")>=0);
                assertEquals(-1,adapter.positionOf("media.fixture-0"));
                View history=description(dock(a),"看图历史");
                assertTrue(history.performClick());assertTrue(history.isSelected());
                assertFalse(albums(a).isShown());
            });
            await(screen,"看图历史页",a->description(a.getWindow().getDecorView(),"看图历史列表").isShown());
            screen.recreate();
            await(screen,"重建后仍在看图历史",a->description(dock(a),"看图历史").isSelected());
        }
    }
    private static SharedPreferences.Editor restore(SharedPreferences.Editor edit,String key,String value){
        return value==null?edit.remove(key):edit.putString(key,value);
    }
    private static Intent intent(Context c,Class<? extends Activity> activity){
        return new Intent(c,activity).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
    private static void chooseMode(ActivityScenario<SettingsActivity> screen,String label,int paper){
        screen.onActivity(a->clickRow(a,"主题"));
        await(screen,"主题选项 "+label,a->dialogText(label)!=null);
        screen.onActivity(a->{
            View item=dialogText(label);
            ListView options=(ListView)item.getParent();
            int position=options.getPositionForView(item);
            assertTrue(options.performItemClick(item,position,options.getItemIdAtPosition(position)));
        });
        await(screen,"主题背景 "+label,a->a.ink(R.color.pb_background)==paper);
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
    private static void clickRow(Activity a,String name){
        View label=settingLabel(a,name);
        assertNotNull(name,label);assertTrue(((View)label.getParent()).performClick());
    }
    private static View settingLabel(Activity a,String name){
        return find(a.getWindow().getDecorView(),v->v instanceof TextView t && name.contentEquals(t.getText()));
    }
    private static View dialogText(String name){
        for(View root:WindowInspector.getGlobalWindowViews()){
            if(!root.isShown() || root.getParent()==null)continue;
            View found=find(root,v->v instanceof TextView t && name.contentEquals(t.getText()) && t.isShown() &&
                    (v instanceof android.widget.CheckedTextView || v instanceof android.widget.Button));
            if(found!=null)return found;
        }
        return null;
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
        long end=SystemClock.uptimeMillis()+7500;
        while(SystemClock.uptimeMillis()<end){
            scenario.onActivity(a->ready[0]=test.test(a));
            if(ready[0])return;
            SystemClock.sleep(42);
        }
        fail(phase);
    }
}
