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
                Rect[] shelf=new Rect[5];
                Rect[] explorerSelection=new Rect[1];
                await(()->{
                    screen.onActivity(home->{
                        View search=home.findViewById(R.id.pb_toolbar_search);
                        View scope=(View)home.findViewById(R.id.pb_home_scope_all_photos).getParent();
                        View layout=(View)home.findViewById(R.id.pb_home_view_toggle).getParent();
                        if(search.isLaidOut() && !search.isLayoutRequested() && search.getTranslationX()==0
                                && scope.isShown() && scope.getWidth()>0 && scope.getScaleX()==1 && scope.getTranslationX()==0){
                            shelf[0]=bounds(search);
                            shelf[1]=bounds((View)search.getParent().getParent());
                            shelf[2]=bounds(scope);
                            shelf[3]=bounds(layout);
                            shelf[4]=bounds(home.findViewById(R.id.pb_selection_start));
                        }
                    });
                    return shelf[0]!=null;
                });
                screen.onActivity(home->home.openAlbum(sample.key("root-folders"),"Atlas"));
                await(()->trace.fullWidthDrawn);
                ins.runOnMainSync(()->{
                    assertTrue(trace.explorer.findViewById(R.id.pb_explorer_scope).isSelected());
                    assertFalse(trace.explorer.findViewById(R.id.pb_explorer_folder_mode).isSelected());
                    List<Drawn> frames=List.copyOf(trace.frames);
                    Drawn first=frames.get(0),last=frames.get(frames.size()-1);
                    assertEquals("Search keeps the exact location and slot",shelf[0],first.search());
                    assertEquals("First frame still shows one row of glass",shelf[1],first.glass());
                    assertEquals("Scope starts at its already drawn position",shelf[2],first.scope());
                    assertEquals("Grid/list starts at its already drawn position",shelf[3],first.layout());
                    assertEquals("Multi-select starts at its already drawn position",shelf[4],first.selection());
                    assertEquals(1f,first.selectionAlpha(),.01f);
                    assertEquals(1f,first.scopeAlpha(),.01f);
                    assertEquals(1f,first.layoutAlpha(),.01f);
                    assertTrue(last.glass().height()>first.glass().height());
                    assertEquals(0f,first.backAlpha(),.01f);
                    assertEquals(1f,last.backAlpha(),.01f);
                    assertEquals(0f,first.scanAlpha(),.01f);
                    assertEquals(1f,last.scanAlpha(),.01f);
                    assertTrue("Back slides before the scan action enters",frames.stream().anyMatch(frame->
                            frame.backAlpha()>0 && frame.backAlpha()<1 && frame.backShift()!=0 && frame.scanAlpha()==0));
                    assertTrue("Scan action slides in after its delay",frames.stream().anyMatch(frame->
                            frame.scanAlpha()>0 && frame.scanAlpha()<1 && frame.scanShift()>0));
                    if(first.scope().centerX()!=last.scope().centerX())assertTrue("Scope moves from its old slot",frames.stream().anyMatch(frame->
                            between(frame.scope().centerX(),first.scope().centerX(),last.scope().centerX())));
                    if(first.layout().centerX()!=last.layout().centerX())assertTrue("The layout selector moves from its old slot",frames.stream().anyMatch(frame->
                            between(frame.layout().centerX(),first.layout().centerX(),last.layout().centerX())));
                    if(first.scope().width()!=last.scope().width())assertTrue("Scope resizes on the rendered frames",frames.stream().anyMatch(frame->
                            between(frame.scope().width(),first.scope().width(),last.scope().width())));
                    if(first.layout().width()!=last.layout().width())assertTrue("Grid/list resizes on the rendered frames",frames.stream().anyMatch(frame->
                            between(frame.layout().width(),first.layout().width(),last.layout().width())));
                    assertSelectionMoves(frames,first.selection(),last.selection());
                    explorerSelection[0]=last.selection();
                    assertTrue("The breadcrumb row unfolds across rendered frames",frames.stream().anyMatch(frame->
                            frame.glass().height()>first.glass().height() && frame.glass().height()<last.glass().height()));
                    for(Drawn frame:frames){
                        assertEquals(shelf[0],frame.search());
                        assertEquals(shelf[1].top,frame.glass().top);
                        assertEquals(shelf[1].left,frame.glass().left);
                        assertEquals(shelf[1].right,frame.glass().right);
                        assertEquals(1f,frame.scopeAlpha(),.01f);
                        assertEquals(1f,frame.layoutAlpha(),.01f);
                        assertTrue("Adjacent selectors never overlap",frame.scope().right<=frame.layout().left+1
                                || frame.layout().right<=frame.scope().left+1);
                    }
                    trace.frames.clear();
                    trace.explorer.onBackPressed();
                });
                await(()->{
                    boolean[] finished={false};
                    ins.runOnMainSync(()->finished[0]=trace.explorer.isFinishing());
                    return finished[0];
                });
                ins.runOnMainSync(()->{
                    assertTrue("Returning to Home retracts the path",trace.frames.stream().anyMatch(frame->
                            frame.glass().height()>=shelf[1].height() && frame.backAlpha()>0 && frame.backAlpha()<1));
                    assertSelectionMoves(trace.frames,explorerSelection[0],shelf[4]);
                });
                screen.onActivity(home->assertEquals("Home resumes with the original multi-select slot",shelf[4],
                        bounds(home.findViewById(R.id.pb_selection_start))));
            }finally{
                ins.runOnMainSync(()->{
                    ActivityLifecycleMonitorRegistry.getInstance().removeLifecycleCallback(watcher);
                    trace.stop();
                });
            }
        }
    }

    private static boolean between(int value,int start,int end){return value>Math.min(start,end) && value<Math.max(start,end);}

    private static void assertSelectionMoves(List<Drawn> frames,Rect start,Rect end){
        if(start.centerX()!=end.centerX())assertTrue("Multi-select moves across drawn frames",frames.stream().anyMatch(frame->
                between(frame.selection().centerX(),start.centerX(),end.centerX())));
        if(start.width()!=end.width())assertTrue("Multi-select resizes across drawn frames",frames.stream().anyMatch(frame->
                between(frame.selection().width(),start.width(),end.width())));
    }

    private record Drawn(Rect search,Rect glass,Rect scope,Rect layout,Rect selection,float selectionAlpha,float scopeAlpha,float layoutAlpha,
                         float backAlpha,float backShift,float scanAlpha,float scanShift) {}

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
            View scope=(View)page.findViewById(R.id.pb_explorer_scope).getParent();
            View layout=(View)page.findViewById(R.id.pb_explorer_grid_mode).getParent();
            View selection=page.findViewById(R.id.pb_selection_start);
            View scan=page.findViewById(R.id.pb_explorer_refresh);
            View pane=(View)row.getParent().getParent();
            listener=()->{
                Outline outline=new Outline();
                pane.getOutlineProvider().getOutline(pane,outline);
                Rect shape=new Rect();
                if(!outline.getRect(shape) || frames.size()>120)return;
                Rect glass=bounds(pane);
                glass.bottom=glass.top+shape.height();
                frames.add(new Drawn(bounds(search),glass,bounds(scope),bounds(layout),bounds(selection),selection.getAlpha(),
                        scope.getAlpha(),layout.getAlpha(),
                        back.getAlpha(),back.getTranslationX(),scan.getAlpha(),scan.getTranslationY()));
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
        return new Rect(location[0],location[1],location[0]+Math.round(view.getWidth()*view.getScaleX()),
                location[1]+Math.round(view.getHeight()*view.getScaleY()));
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
