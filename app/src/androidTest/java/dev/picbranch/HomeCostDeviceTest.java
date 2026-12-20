package dev.picbranch;

import android.os.*;
import android.app.Activity;
import android.view.*;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.*;
import static org.junit.Assert.*;

public final class HomeCostDeviceTest {
    @Rule public DisplayPrefsRule defaults=new DisplayPrefsRule();

    private static int count(View v){
        int total=1;
        if(v instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++)total+=count(g.getChildAt(i));
        return total;
    }

    private static SettingsPanel settings(View v){
        if(v instanceof SettingsPanel p)return p;
        if(v instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++){
            var result=settings(g.getChildAt(i));
            if(result!=null)return result;
        }
        return null;
    }

    @Test public void firstOpenSettingsAndSearchCost()throws Exception{
        var runner=(IsolatedRunner)InstrumentationRegistry.getInstrumentation();
        int display=runner.requireDisplay();
        long start=SystemClock.elapsedRealtime();
        DeviceUi.foreground();
        long home=SystemClock.elapsedRealtime()-start;
        int delay=InstrumentationRegistry.getArguments().getString("settled","false").equals("true")?900:0;
        var activity=new AtomicReference<MainActivity>();
        int[] counts=new int[5];
        long[] times=new long[3];
        List<Long> frames=Collections.synchronizedList(new ArrayList<>());
        HandlerThread metrics=new HandlerThread("HomeCost");
        metrics.start();
        Window.OnFrameMetricsAvailableListener listener=(w,m,drop)->frames.add(m.getMetric(FrameMetrics.TOTAL_DURATION)/1000);
        try{
            runner.runOnMainSync(()->{
                for(Activity a:ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED))
                    if(a instanceof MainActivity main && a.getWindow().getDecorView().getDisplay().getDisplayId()==display)
                        activity.set(main);
                MainActivity a=activity.get();
                assertNotNull(a);
                View root=a.getWindow().getDecorView();
                counts[0]=count(root);
                a.getWindow().addOnFrameMetricsAvailableListener(listener,new Handler(metrics.getLooper()));
            });
            SystemClock.sleep(delay);
            runner.runOnMainSync(()->{
                MainActivity a=activity.get();
                View root=a.getWindow().getDecorView();
                times[2]=frames.size();
                long before=System.nanoTime();
                a.selectTab(HomeNavigation.SETTINGS);
                times[0]=(System.nanoTime()-before)/1000;
                counts[1]=count(root);
            });
            SystemClock.sleep(330);
            runner.runOnMainSync(()->{
                MainActivity a=activity.get();
                View root=a.getWindow().getDecorView();
                SettingsPanel panel=settings(root);
                assertTrue(panel.isShown());
                String query=a.getString(R.string.pb_settings_browsing);
                long before=System.nanoTime();
                panel.search(query);
                times[1]=(System.nanoTime()-before)/1000;
                counts[2]=count(root);
                panel.search("");
                panel.search(query);
                counts[3]=count(root);
                panel.search("");
                counts[4]=count(root);
                assertEquals(counts[2],counts[3]);
                assertEquals(counts[1],counts[4]);
            });
            SystemClock.sleep(120);
            runner.runOnMainSync(()->activity.get().getWindow().removeOnFrameMetricsAvailableListener(listener));
            List<Long> sample=new ArrayList<>(frames);
            long prewarmMax=sample.subList(0,(int)times[2]).stream().mapToLong(Long::longValue).max().orElse(0);
            sample=new ArrayList<>(sample.subList((int)times[2],sample.size()));
            Collections.sort(sample);
            assertTrue("Missing frame metrics",sample.size()>=2);
            int n=sample.size();
            String report="delay="+delay+" launch_ms="+home+" views="+Arrays.toString(counts)+" tab_us="+times[0]+
                    " search_us="+times[1]+" frames="+n+" p50_us="+sample.get((n-1)/2)+
                    " p95_us="+sample.get((int)Math.ceil(.95*n)-1)+" pss_kib="+Debug.getPss()+" pre_frames="+times[2]+" pre_max_us="+prewarmMax;
            Bundle status=new Bundle();
            status.putString("stream","PB_COST "+report+"\n");
            runner.sendStatus(2,status);
        }finally{
            metrics.quitSafely();
            runner.runOnMainSync(()->{if(activity.get()!=null)activity.get().finish();});
        }
    }
}
