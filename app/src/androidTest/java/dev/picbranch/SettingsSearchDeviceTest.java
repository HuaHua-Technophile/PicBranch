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
                    assertNotNull(result(settings,title,"首页显示","缩略图"));
                    assertNotNull(result(settings,title,"资源管理器显示","缩略图"));
                }
            });

            String query="首页 列表 名称字号";
            search(screen,query);
            screen.onActivity(a->{
                SettingsPanel settings=settings(a);
                assertEquals(1,labels(settings,"名称字号").size());
                assertTrue(labels(settings,"详情字号").isEmpty());
                View target=result(settings,"名称字号","首页显示","详细信息");
                assertNotNull("在首页的详细信息模式中命中名称字号",target);
                assertNull(result(settings,"名称字号","资源管理器显示","详细信息"));
                assertEquals("albums",new Prefs(a).home());
                assertTrue(target.performClick());
            });
            await(screen,"打开列表字号所在面板",a->{
                View dialog=dialog(a,"首页显示");
                return dialog!=null && inViewport(label(dialog,"名称字号"));
            });
            screen.onActivity(a->{
                View dialog=dialog(a,"首页显示");
                assertTrue(radio(dialog,"详细信息").isChecked());
                Prefs prefs=new Prefs(a);
                assertEquals("albums",prefs.home());
                DisplayFonts.Size savedGrid=prefs.homeFonts().thumbnails();
                TextView nameHeading=label(dialog,"名称字号");
                ViewGroup group=(ViewGroup)nameHeading.getParent();
                View sizes=group.getChildAt(group.indexOfChild(nameHeading)+1);
                radio(sizes,"18 sp").performClick();
                assertEquals(18,prefs.homeFonts().list().title());
                assertEquals(savedGrid,prefs.homeFonts().thumbnails());
                assertEquals("albums",prefs.home());
                assertTrue(label(dialog,"完成").performClick());
            });
            await(screen,"关闭面板回到原搜索",a->dialog(a,"首页显示")==null);
            screen.onActivity(a->{
                assertEquals(query,editor(a).getText().toString());
                assertNotNull(result(settings(a),"名称字号","首页显示","详细信息"));
            });
        }
    }

    @Test public void readerSearchOpensTheActualControlAndShowsAnEmptyResult()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            search(screen,"胶片带");
            screen.onActivity(a->{
                View target=result(settings(a),"底部胶片带","阅读与导航");
                assertNotNull("命中阅读与导航中的底部胶片带",target);
                assertTrue(target.performClick());
            });
            await(screen,"定位到底部胶片带开关",a->{
                View control=label(dialog(a,"阅读与导航"),"底部胶片带");
                return control instanceof Switch && inViewport(control);
            });
            screen.onActivity(a->assertTrue(label(dialog(a,"阅读与导航"),"完成").performClick()));
            await(screen,"关闭阅读面板",a->dialog(a,"阅读与导航")==null);

            search(screen,"没有匹配的测试关键词xyz");
            screen.onActivity(a->{
                SettingsPanel settings=settings(a);
                assertNotNull(label(settings,"未找到匹配的设置"));
                assertNull(label(settings,"底部胶片带"));
                assertNull(label(settings,"名称字号"));
            });
        }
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
                    && label(window,title)!=null && label(window,"完成")!=null)return window;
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
        RadioButton button=(RadioButton)find(root,v->v instanceof RadioButton b && text.contentEquals(b.getText()));
        assertNotNull(text,button);
        return button;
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
