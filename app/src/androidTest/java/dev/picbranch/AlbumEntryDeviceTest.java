package dev.picbranch;

import android.animation.ValueAnimator;
import android.graphics.Outline;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleCallback;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion=29)
public final class AlbumEntryDeviceTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test public void shelfAndExplorerKeepTheSearchAndUpperGlassInPlace()throws Exception{
        Assume.assumeTrue(ValueAnimator.areAnimatorsEnabled());
        DeviceUi.foreground();
        var ins=InstrumentationRegistry.getInstrumentation();
        try(ExplorerStartupTest.Fixture sample=new ExplorerStartupTest.Fixture();
            ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
            screen.onActivity(home->home.selectTab(HomeNavigation.CUSTOM));
            TestTrace trace=new TestTrace();
            ActivityLifecycleCallback watcher=(activity,stage)->{
                if(stage==Stage.RESUMED && activity instanceof ExplorerActivity explorer)trace.start(explorer);
            };
            ins.runOnMainSync(()->ActivityLifecycleMonitorRegistry.getInstance().addLifecycleCallback(watcher));
            try{
                Rect[] shelf={null,null};
                await(()->{
                    screen.onActivity(home->{
                        View search=home.findViewById(R.id.pb_toolbar_search);
                        if(search.isLaidOut() && !search.isLayoutRequested() && search.getTranslationX()==0){
                            shelf[0]=bounds(search);
                            shelf[1]=bounds((View)search.getParent().getParent());
                        }
                    });
                    return shelf[0]!=null;
                });
                screen.onActivity(home->home.openAlbum(sample.key("root-folders"),"Atlas"));
                await(()->trace.fullWidthDrawn);
                ins.runOnMainSync(()->{
                    List<Drawn> frames=List.copyOf(trace.frames);
                    Drawn first=frames.get(0),last=frames.get(frames.size()-1);
                    assertEquals("Search keeps the exact location and slot",shelf[0],first.search());
                    assertEquals("First frame still shows one row of glass",shelf[1],first.glass());
                    assertTrue(last.glass().height()>first.glass().height());
                    assertEquals(0f,first.backAlpha(),.01f);
                    assertEquals(1f,last.backAlpha(),.01f);
                    assertTrue("The breadcrumb row unfolds across rendered frames",frames.stream().anyMatch(frame->
                            frame.glass().height()>first.glass().height() && frame.glass().height()<last.glass().height()));
                    for(Drawn frame:frames){
                        assertEquals(shelf[0],frame.search());
                        assertEquals(shelf[1].top,frame.glass().top);
                        assertEquals(shelf[1].left,frame.glass().left);
                        assertEquals(shelf[1].right,frame.glass().right);
                    }
                    trace.frames.clear();
                    trace.explorer.onBackPressed();
                });
                await(()->{
                    boolean[] finished={false};
                    ins.runOnMainSync(()->finished[0]=trace.explorer.isFinishing());
                    return finished[0];
                });
                ins.runOnMainSync(()->assertTrue("Returning to Home retracts the path",trace.frames.stream().anyMatch(frame->
                        frame.glass().height()>=shelf[1].height() && frame.backAlpha()>0 && frame.backAlpha()<1)));
            }finally{
                ins.runOnMainSync(()->{
                    ActivityLifecycleMonitorRegistry.getInstance().removeLifecycleCallback(watcher);
                    trace.stop();
                });
            }
        }
    }

    private record Drawn(Rect search,Rect glass,float backAlpha) {}

    private static final class TestTrace {
        final List<Drawn> frames=new ArrayList<>();
        volatile boolean fullWidthDrawn;
        ExplorerActivity explorer;
        View decor;
        ViewTreeObserver.OnDrawListener listener;

        void start(ExplorerActivity page){
            if(explorer!=null)return;
            explorer=page;
            decor=page.getWindow().getDecorView();
            View search=page.findViewById(R.id.pb_toolbar_search);
            View row=(View)search.getParent();
            View back=((ViewGroup)row).getChildAt(0);
            View pane=(View)row.getParent().getParent();
            listener=()->{
                Outline outline=new Outline();
                pane.getOutlineProvider().getOutline(pane,outline);
                Rect shape=new Rect();
                if(!outline.getRect(shape) || frames.size()>120)return;
                Rect glass=bounds(pane);
                glass.bottom=glass.top+shape.height();
                frames.add(new Drawn(bounds(search),glass,back.getAlpha()));
                if(shape.height()==pane.getHeight() && back.getAlpha()==1)fullWidthDrawn=true;
            };
            decor.getViewTreeObserver().addOnDrawListener(listener);
        }

        void stop(){
            if(decor!=null)decor.getViewTreeObserver().removeOnDrawListener(listener);
            if(explorer!=null && !explorer.isFinishing())explorer.finish();
        }
    }

    private static Rect bounds(View view){
        int[] location=new int[2];
        view.getLocationInWindow(location);
        return new Rect(location[0],location[1],location[0]+view.getWidth(),location[1]+view.getHeight());
    }

    private static void await(BooleanSupplier ready){
        long end=SystemClock.uptimeMillis()+5000;
        while(SystemClock.uptimeMillis()<end){
            if(ready.getAsBoolean())return;
            SystemClock.sleep(25);
        }
        fail("Album transition did not finish");
    }
}
