package dev.picbranch;

import android.app.Instrumentation;
import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Debug;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.view.FrameMetrics;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.Glide;
import dev.picbranch.core.Entry;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.index.Index;
import dev.picbranch.ui.GalleryActivity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Opt in via -e album smb|local. Both roots must contain the identical serve_fixture.py tree. */
@RunWith(AndroidJUnit4.class)
public class GalleryPerfTest {
    @org.junit.Rule public final dev.picbranch.DisplayPrefsRule displayPrefs = new dev.picbranch.DisplayPrefsRule();
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private final Context context = instrumentation.getTargetContext();
    private final App app = App.get(context);
    private String key;

    private static <T extends View> T find(View view, Class<T> type) {
        if (type.isInstance(view)) return type.cast(view);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)view;
            for (int i=0; i<group.getChildCount(); i++) {
                T child = find(group.getChildAt(i), type);
                if (child != null) return child;
            }
        }
        return null;
    }
    private static RecyclerView grid(GalleryActivity a) {
        ArrayList<View> grids = new ArrayList<>();
        a.getWindow().getDecorView().findViewsWithText(grids, a.getString(R.string.pb_reader_photo_grid), View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
        for (View grid : grids) if (grid instanceof RecyclerView) return (RecyclerView)grid;
        return null;
    }
    private static int countViews(View view){
        int count=1;
        if(view instanceof ViewGroup group)
            for(int i=0;i<group.getChildCount();i++)count+=countViews(group.getChildAt(i));
        return count;
    }
    private static boolean hasThumbnail(RecyclerView grid) {
        if (grid == null) return false;
        for (int i=0; i<grid.getChildCount(); i++) {
            ImageView image = find(grid.getChildAt(i), ImageView.class);
            if (image != null && image.getDrawable() != null && image.getDrawable().getIntrinsicWidth()>1 && image.isShown()) return true;
        }
        return false;
    }
    private static long now() { return SystemClock.elapsedRealtime(); }

    private List<String> priorOrder;
    private long deadline;

    private static List<String> identities(List<Entry> entries){
        List<String> ids=new ArrayList<>();
        for(Entry e:entries)ids.add(e.id);
        return ids;
    }

    private List<Entry> verifyManifest(String kind) {
        List<Entry> entries = app.catalog().page(key, 0, 205);
        Set<String> paths = new HashSet<>();
        for (Entry e : entries) {
            String id = e.id;
            if (kind.equals("local")) id = id.substring(id.indexOf("/album/") + "/album/".length());
            assertTrue("duplicate identity", paths.add(id));
        }
        Set<String> expected = new HashSet<>();
        Collections.addAll(expected, "a/同名.jpg", "b/同名.jpg", "b/深/图.png");
        for (int i=0; i<189; i++) expected.add(String.format(Locale.ROOT, "b/深/组%d/照片%04d.jpg", i%8, i));
        assertEquals(expected, paths);
        List<String> actual=identities(entries);
        if(priorOrder!=null)assertEquals("refresh changed the fixture order",priorOrder,actual);
        priorOrder=actual;
        List<Entry> sorted=new ArrayList<>(entries);
        sorted.sort(java.util.Comparator.comparing((Entry e)->e.name).thenComparing(e->e.id));
        assertEquals("name order including duplicate basenames",identities(sorted),
                identities(app.catalog().browse(key,null,true,BrowseOrder.NAME,false,0,205)));
        return entries;
    }

    @Test public void coldWarmAndScroll() throws Exception {
        Bundle args = InstrumentationRegistry.getArguments();
        String kind = args.getString("album", "");
        Assume.assumeTrue(kind.equals("local") || kind.equals("smb"));
        deadline=now()+3650;
        DeviceUi.foreground();
        if (kind.equals("smb")) {
            key = app.sources().addSmb("127.0.0.1",18445,"GALLERY","album","","fixture","local-fixture".toCharArray());
        } else {
            key = app.sources().addLocal(Uri.parse(args.getString("tree")));
        }
        String phase=args.getString("phase","both");
        if(phase.equals("warm")){
            try(Index ready=new Index(context)){assertEquals(192,ready.count(key));}
            priorOrder=identities(app.catalog().page(key,0,205));
            assertEquals(192,priorOrder.size());
            reportPhase(kind,phase,pass(kind,true));
            return;
        }
        try (Index ready = new Index(context)) { ready.clear(key); }
        Glide.get(context).clearDiskCache();
        instrumentation.runOnMainSync(() -> Glide.get(context).clearMemory());
        if(phase.equals("cold")){
            reportPhase(kind,phase,pass(kind,false));
            return;
        }
        assertEquals("both",phase);
        long[] cold = pass(kind,false);
        deadline=now()+3650;
        long[] warm = pass(kind,true);
        String result = String.format(Locale.ROOT,
                "album=%s count=192 first_ms=%d scan_ms=%d reopen_ms=%d warm_scan_ms=%d frame_p50_us=%d frame_p95_us=%d frames=%d dropped_reports=%d peak_pss_kib=%d",
                kind,cold[0],cold[1],warm[0],warm[1],warm[2],warm[3],warm[4],warm[8],Math.max(cold[5],warm[5]));
        Bundle output = new Bundle(); output.putString(Instrumentation.REPORT_KEY_STREAMRESULT, result+"\n");
        instrumentation.sendStatus(2,output);
    }

    private void reportPhase(String kind,String phase,long[] values){
        Bundle report=new Bundle();
        report.putString("stream",String.format(Locale.ROOT,
                "album=%s phase=%s count=192 first_ms=%d scan_ms=%d p50_us=%d p95_us=%d frames=%d peak_pss_kib=%d grid_before=%d grid_after=%d dropped_reports=%d anchor_position=%d\n",
                kind,phase,values[0],values[1],values[2],values[3],values[4],values[5],values[6],values[7],values[8],values[9]));
        instrumentation.sendStatus(2,report);
    }

    private long[] pass(String kind, boolean scroll) throws Exception {
        AtomicLong droppedReports=new AtomicLong();
        int[] anchor={-1,0};
        Intent intent = new Intent(context, GalleryActivity.class).putExtra("key", key)
                .putExtra("label", "验收相册").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        List<Long> frames = Collections.synchronizedList(new ArrayList<>());
        AtomicLong peak = new AtomicLong();
        int[] children=new int[2];
        AtomicBoolean sampling = new AtomicBoolean(true);
        Thread sampler = new Thread(() -> {
            while (sampling.get()) {
                peak.accumulateAndGet(Debug.getPss(), Math::max);
                try{Thread.sleep(100);}catch(InterruptedException stop){return;}
            }
        });
        HandlerThread frameThread = new HandlerThread("gallery-frame-samples");
        frameThread.start();
        sampler.start();
        AtomicLong first = new AtomicLong(), complete = new AtomicLong();
        // ActivityScenario can wait for the UI to idle before launch() returns. Observe
        // an actual draw and catalog completion inside the Activity lifecycle instead.
        AtomicLong start = new AtomicLong();
        Catalog.State prior=app.catalog().state(key);
        long priorRevision=prior==null ? -1 : prior.revision;
        Runnable observe=() -> {
            Catalog.State s=app.catalog().state(key);
            if(start.get()!=0 && s!=null && s.revision!=priorRevision && !s.scanning && s.statusId==R.string.pb_scan_complete)
                complete.compareAndSet(0,Math.max(1,now()-start.get()));
        };
        Application.ActivityLifecycleCallbacks lifecycle=new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityCreated(Activity a, Bundle b) {
                if(!(a instanceof GalleryActivity)) return;
                start.set(now());
                a.getWindow().getDecorView().getViewTreeObserver().addOnDrawListener(() -> {
                    if(first.get()==0 && hasThumbnail(grid((GalleryActivity)a)))
                        first.compareAndSet(0,Math.max(1,now()-start.get()));
                });
            }
            public void onActivityStarted(Activity a) {}
            public void onActivityResumed(Activity a) {}
            public void onActivityPaused(Activity a) {}
            public void onActivityStopped(Activity a) {}
            public void onActivitySaveInstanceState(Activity a,Bundle b) {}
            public void onActivityDestroyed(Activity a) {}
        };
        app.registerActivityLifecycleCallbacks(lifecycle);
        app.catalog().listen(observe);
        try (ActivityScenario<GalleryActivity> scenario = ActivityScenario.launch(intent)) {
            while (first.get()==0 || complete.get()==0) {
                if (now() > deadline) {
                    Catalog.State s=app.catalog().state(key);
                    fail("thumbnail="+first.get()+" state="+(s==null ? "null" : s.status()+" "+s.count));
                }
                SystemClock.sleep(8);
            }
            List<Entry> entries=verifyManifest(kind);
            scenario.onActivity(a->children[0]=countViews(grid(a)));
            children[1]=children[0];
            if(scroll){
                CountDownLatch idle=new CountDownLatch(1);
                Window.OnFrameMetricsAvailableListener listener=(window,metrics,dropped)->{
                    droppedReports.addAndGet(dropped);
                    frames.add(metrics.getMetric(FrameMetrics.TOTAL_DURATION)/1000);
                };
                RecyclerView.OnScrollListener completion=new RecyclerView.OnScrollListener(){
                    @Override public void onScrollStateChanged(RecyclerView list,int state){
                        if(state==RecyclerView.SCROLL_STATE_IDLE)idle.countDown();
                    }
                };
                scenario.onActivity(a->{
                    RecyclerView list=grid(a);
                    list.addOnScrollListener(completion);
                    a.getWindow().addOnFrameMetricsAvailableListener(listener,new Handler(frameThread.getLooper()));
                    list.smoothScrollBy(0,list.getHeight()*4,null,800);
                });
                boolean stopped=idle.await(Math.max(0,deadline-now()),TimeUnit.MILLISECONDS);
                scenario.onActivity(a->{
                    grid(a).removeOnScrollListener(completion);
                    a.getWindow().removeOnFrameMetricsAvailableListener(listener);
                });
                assertTrue("scroll did not settle",stopped);
                verifyViewer(scenario,entries,anchor,children);
            }
        } finally {
            app.unregisterActivityLifecycleCallbacks(lifecycle);
            app.catalog().unlisten(observe);
            sampling.set(false); sampler.interrupt(); sampler.join();
            frameThread.quitSafely(); frameThread.join();
        }
        if(scroll)assertTrue("scroll frames="+frames.size(),frames.size()>5);
        Collections.sort(frames);
        return new long[]{first.get(),complete.get(),percentile(frames,.5),percentile(frames,.95),frames.size(),peak.get(),children[0],children[1],droppedReports.get(),anchor[0]};
    }

    // A non-null drawable alone could be the warm thumbnail, even when the full request failed.
    private static boolean fullReady(RecyclerView.ViewHolder holder,String expected){
        try{
            var ready=holder.getClass().getDeclaredField("fullReady");
            var id=holder.getClass().getDeclaredField("id");
            ready.setAccessible(true);
            id.setAccessible(true);
            return ready.getBoolean(holder) && expected.equals(id.get(holder));
        }catch(ReflectiveOperationException changed){throw new AssertionError(changed);}
    }

    private void await(ActivityScenario<GalleryActivity> scenario,String step,
                       java.util.function.Predicate<GalleryActivity> condition){
        boolean[] done={false};
        do{
            scenario.onActivity(a->done[0]=condition.test(a));
            if(done[0])return;
            SystemClock.sleep(8);
        }while(now()<deadline);
        fail(step);
    }

    private void verifyViewer(ActivityScenario<GalleryActivity> scenario,List<Entry> entries,
                              int[] anchor,int[] children){
        await(scenario,"no loaded tile after scrolling",a->{
            RecyclerView list=grid(a);
            if(list==null || list.hasPendingAdapterUpdates())return false;
            var layout=(GridLayoutManager)list.getLayoutManager();
            int position=layout.findFirstCompletelyVisibleItemPosition();
            if(position<=0)return false;
            View tile=layout.findViewByPosition(position);
            Entry item=entries.get(position);
            if(tile==null || !a.getString(R.string.pb_reader_open_photo,item.name)
                    .contentEquals(tile.getContentDescription()))return false;
            anchor[0]=position;
            anchor[1]=layout.getDecoratedTop(tile);
            children[1]=countViews(list);
            assertTrue(list.getChildCount()<list.getAdapter().getItemCount());
            assertTrue(tile.performClick());
            return true;
        });
        Entry target=entries.get(anchor[0]);
        assertEquals(anchor[0],app.catalog().position(key,target.id));
        await(scenario,"full request for selected item did not finish",a->{
            ViewPager2 pager=find(a.getWindow().getDecorView(),ViewPager2.class);
            if(pager==null || !pager.isShown() || pager.getCurrentItem()!=anchor[0])return false;
            RecyclerView pages=(RecyclerView)pager.getChildAt(0);
            RecyclerView.ViewHolder holder=pages.findViewHolderForAdapterPosition(anchor[0]);
            if(holder==null || !fullReady(holder,target.id))return false;
            ImageView image=find(holder.itemView,ImageView.class);
            return image!=null && image.isShown() && image.getDrawable()!=null;
        });
        scenario.onActivity(GalleryActivity::onBackPressed);
        await(scenario,"wrong grid position or offset on return",a->{
            RecyclerView list=grid(a);
            if(list==null || !list.isShown() || list.isLayoutRequested() || list.hasPendingAdapterUpdates())return false;
            var layout=(GridLayoutManager)list.getLayoutManager();
            View tile=layout.findViewByPosition(anchor[0]);
            return tile!=null && tile.isShown() && layout.getDecoratedTop(tile)==anchor[1]
                    && a.getString(R.string.pb_reader_open_photo,target.name).contentEquals(tile.getContentDescription());
        });
    }

    private static long percentile(List<Long> values,double p) {
        return values.isEmpty()?0:values.get((int)Math.ceil(p*values.size())-1);
    }
}
