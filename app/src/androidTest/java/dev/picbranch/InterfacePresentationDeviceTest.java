package dev.picbranch;

import android.app.Activity;
import android.content.Context;
import android.graphics.Outline;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.SeekBar;
import android.view.accessibility.AccessibilityNodeInfo;
import android.os.Bundle;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class InterfacePresentationDeviceTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test public void settingsProfilesChangeTheRealLayoutAndText()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        UiSpacing oldSpacing=UiSpacing.get(context);
        InterfaceFontSize oldFont=InterfaceFontSize.get(context);
        UiSpacing.set(context,UiSpacing.STANDARD);
        InterfaceFontSize.set(context,InterfaceFontSize.MEDIUM);
        try{
            DeviceUi.foreground();
            try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
                int baseline=contentInset(screen);
                assertEquals(Math.round(context.getResources().getDisplayMetrics().density*12),baseline);
                int tight=pickSpacing(screen,UiSpacing.SUPER_COMPACT);
                int compact=pickSpacing(screen,UiSpacing.COMPACT);
                int roomy=pickSpacing(screen,UiSpacing.ROOMY);
                assertTrue(tight<compact && compact<baseline && baseline<roomy);
                assertEquals(baseline,pickSpacing(screen,UiSpacing.STANDARD));

                float[] medium={0,0};
                screen.onActivity(a->{
                    medium[0]=a.getResources().getConfiguration().fontScale;
                    medium[1]=fontLabel(a).getTextSize();
                });
                assertEquals(context.getResources().getConfiguration().fontScale,medium[0],.001f);
                float large=pickFont(screen,InterfaceFontSize.LARGE,medium[0]);
                float small=pickFont(screen,InterfaceFontSize.SMALL,medium[0]);
                float smallest=pickFont(screen,InterfaceFontSize.EXTRA_SMALL,medium[0]);
                float largest=pickFont(screen,InterfaceFontSize.EXTRA_LARGE,medium[0]);
                assertTrue(smallest<small && largest>=large);
                float restored=pickFont(screen,InterfaceFontSize.MEDIUM,medium[0]);
                assertTrue(small<medium[1]);
                assertTrue(large>=medium[1]);
                assertEquals(medium[1],restored,.01f);
            }
        }finally{
            UiSpacing.set(context,oldSpacing);
            InterfaceFontSize.set(context,oldFont);
        }
    }

    @Test public void roomyChromeKeepsExplicitEdgeToEdgeAndASmallerDockRadius()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        UiSpacing oldSpacing=UiSpacing.get(context);
        UiSpacing.set(context,UiSpacing.ROOMY);
        try{
            new Prefs(context).setHome("albums");
            new Prefs(context).setHomeThumbnailSpacing(ThumbnailSpacing.NONE);
            DeviceUi.foreground();
            try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
                screen.onActivity(a->a.selectTab(HomeNavigation.CUSTOM));
                await(screen,a->type(root(a),HomeNavigation.class).isLaidOut());
                screen.onActivity(a->{
                    LibraryFrame frame=type(root(a),LibraryFrame.class);
                    HomeNavigation dock=type(root(a),HomeNavigation.class);
                    assertEquals(0,frame.content.getPaddingStart());
                    Outline outline=new Outline();
                    dock.getOutlineProvider().getOutline(dock,outline);
                    float radiusDp=outline.getRadius()/a.getResources().getDisplayMetrics().density;
                    assertTrue("底栏圆角应小于以往的胶囊轮廓",radiusDp>0 && radiusDp<=20);
                    for(String tab:new String[]{"系统相册","自定义相册","播放列表","看图历史","设置"}){
                        View target=find(dock,v->tab.contentEquals(v.getContentDescription()==null?"":v.getContentDescription()));
                        assertNotNull(tab,target);
                        float density=a.getResources().getDisplayMetrics().density;
                        assertTrue(tab,target.getWidth()>=Math.round(density*48) && target.getHeight()>=Math.round(density*48));
                    }
                    assertTrue(frame.chrome.getPaddingStart()>0);
                });
            }
        }finally{UiSpacing.set(context,oldSpacing);}
    }

    private static int pickSpacing(ActivityScenario<SettingsActivity> screen,UiSpacing value){
        choose(screen,"界面间距",value.label());
        await(screen,a->UiSpacing.get(a)==value && type(root(a),LibraryFrame.class).content.getPaddingStart()==value.px(a,12));
        return contentInset(screen);
    }

    private static float pickFont(ActivityScenario<SettingsActivity> screen,InterfaceFontSize value,float systemScale){
        screen.onActivity(a->{
            SettingsPanel panel=type(root(a),SettingsPanel.class);
            panel.search("软件字号");
            SeekBar slider=(SeekBar)find(panel,v->v instanceof SeekBar && "软件字号".contentEquals(v.getContentDescription()));
            assertNotNull(slider);
            Bundle args=new Bundle();
            args.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,value.ordinal()+1);
            assertTrue(slider.performAccessibilityAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),args));
        });
        await(screen,a->InterfaceFontSize.get(a)==value && Math.abs(a.getResources().getConfiguration().fontScale
                -value.configurationScale(systemScale))<.001f && fontLabel(a)!=null);
        float[] result={0};
        screen.onActivity(a->result[0]=fontLabel(a).getTextSize());
        return result[0];
    }

    private static void choose(ActivityScenario<SettingsActivity> screen,String setting,String label){
        screen.onActivity(a->{
            SettingsPanel panel=type(root(a),SettingsPanel.class);
            panel.search(setting);
            View option=find(panel,v->v instanceof RadioButton && (setting+"，"+label).equals(v.getContentDescription()));
            assertNotNull(setting+" "+label,option);
            assertTrue(option.performClick());
        });
    }

    private static int contentInset(ActivityScenario<SettingsActivity> screen){
        int[] value={0};
        screen.onActivity(a->value[0]=type(root(a),LibraryFrame.class).content.getPaddingStart());
        return value[0];
    }

    private static TextView fontLabel(Activity a){
        return (TextView)find(root(a),v->v instanceof TextView text && "界面与性能".contentEquals(text.getText()));
    }

    private static View root(Activity a){return a.getWindow().getDecorView();}

    private static <T> T type(View root,Class<T> kind){return kind.cast(find(root,kind::isInstance));}

    private static View find(View view,Predicate<View> matches){
        if(view.getVisibility()!=View.VISIBLE)return null;
        if(matches.test(view))return view;
        if(view instanceof ViewGroup group){
            for(int i=0;i<group.getChildCount();i++){
                View match=find(group.getChildAt(i),matches);
                if(match!=null)return match;
            }
        }
        return null;
    }

    private static <A extends Activity> void await(ActivityScenario<A> screen,Predicate<A> predicate){
        long deadline=SystemClock.uptimeMillis()+7000;
        boolean[] done={false};
        while(!done[0] && SystemClock.uptimeMillis()<deadline){
            screen.onActivity(a->done[0]=predicate.test(a));
            if(!done[0])SystemClock.sleep(32);
        }
        assertTrue("等待界面应用后读回实际布局",done[0]);
    }
}
