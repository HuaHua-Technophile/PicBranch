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
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.Glide;
import dev.picbranch.core.Entry;
import dev.picbranch.index.Index;
import dev.picbranch.ui.GalleryActivity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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
        a.getWindow().getDecorView().findViewsWithText(grids, "图片网格", View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
        for (View grid : grids) if (grid instanceof RecyclerView) return (RecyclerView)grid;
        return null;
    }
    private static boolean hasThumbnail(RecyclerView grid) {
        if (grid == null) return false;
        for (int i=0; i<grid.getChildCount(); i++) {
            ImageView image = find(grid.getChildAt(i), ImageView.class);
            if (image != null && image.getDrawable() != null && image.isShown()) return true;
        }
        return false;
    }
    private static long now() { return SystemClock.elapsedRealtime(); }

    private void verifyManifest(String kind) {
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
    }

    @Test public void coldWarmAndScroll() throws Exception {
        Bundle args = InstrumentationRegistry.getArguments();
        String kind = args.getString("album", "");
        Assume.assumeTrue(kind.equals("local") || kind.equals("smb"));
        DeviceUi.foreground();
        if (kind.equals("smb")) {
            key = app.sources().addSmb("127.0.0.1",18445,"GALLERY","album","","fixture","local-fixture".toCharArray());
        } else {
            key = app.sources().addLocal(Uri.parse(args.getString("tree")));
        }
        try (Index ready = new Index(context)) { ready.clear(key); }
        Glide.get(context).clearDiskCache();
        instrumentation.runOnMainSync(() -> Glide.get(context).clearMemory());
        long[] cold = pass(kind,true);
        long[] warm = pass(kind,false);
        String result = String.format(Locale.ROOT,
                "album=%s count=192 first_ms=%d scan_ms=%d reopen_ms=%d warm_scan_ms=%d frame_p50_us=%d frame_p95_us=%d frames=%d peak_pss_kib=%d",
                kind,cold[0],cold[1],warm[0],warm[1],cold[2],cold[3],cold[4],Math.max(cold[5],warm[5]));
        Bundle output = new Bundle(); output.putString(Instrumentation.REPORT_KEY_STREAMRESULT, result+"\n");
        instrumentation.sendStatus(0,output);
    }

    private long[] pass(String kind, boolean scroll) throws Exception {
        DeviceUi.foreground();
        Intent intent = new Intent(context, GalleryActivity.class).putExtra("key", key)
                .putExtra("label", "验收相册").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        List<Long> frames = Collections.synchronizedList(new ArrayList<>());
        AtomicLong peak = new AtomicLong();
        AtomicBoolean sampling = new AtomicBoolean(true);
        Thread sampler = new Thread(() -> {
            while (sampling.get()) {
                peak.accumulateAndGet(Debug.getPss(), Math::max);
                SystemClock.sleep(100);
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
        long deadline=now()+30000;
        try (ActivityScenario<GalleryActivity> scenario = ActivityScenario.launch(intent)) {
            while (first.get()==0 || complete.get()==0) {
                if (now() > deadline) {
                    Catalog.State s=app.catalog().state(key);
                    fail("thumbnail="+first.get()+" state="+(s==null ? "null" : s.status()+" "+s.count));
                }
                SystemClock.sleep(8);
            }
            verifyManifest(kind);
            if (scroll) {
                Window.OnFrameMetricsAvailableListener listener = (window, metrics, dropped) ->
                    frames.add(metrics.getMetric(FrameMetrics.TOTAL_DURATION)/1000);
                scenario.onActivity(a -> {
                    a.getWindow().addOnFrameMetricsAvailableListener(listener, new Handler(frameThread.getLooper()));
                    RecyclerView grid = grid(a);
                    grid.smoothScrollBy(0,grid.getHeight()*5,null,1600);
                });
                SystemClock.sleep(1800);
                scenario.onActivity(a -> a.getWindow().removeOnFrameMetricsAvailableListener(listener));
                assertTrue("scroll frames="+frames.size(),frames.size()>5);
            }
            // Test the real file read and the grid-to-viewer hand-off with each source.
            scenario.onActivity(a -> {
                RecyclerView grid = grid(a);
                View tile = grid.getChildAt(0);
                assertNotNull(tile);
                tile.performClick();
            });
            long until = now()+10000;
            AtomicBoolean displayed=new AtomicBoolean();
            while (!displayed.get() && now()<until) {
                scenario.onActivity(a -> {
                    ViewPager2 pager=find(a.getWindow().getDecorView(), ViewPager2.class);
                    if(pager==null || !pager.isShown()) return;
                    RecyclerView pages=(RecyclerView)pager.getChildAt(0);
                    RecyclerView.ViewHolder h=pages.findViewHolderForAdapterPosition(pager.getCurrentItem());
                    ImageView photo=h==null?null:find(h.itemView,ImageView.class);
                    displayed.set(photo!=null && photo.getDrawable()!=null);
                });
                SystemClock.sleep(10);
            }
            assertTrue("viewer decoded image", displayed.get());
        } finally {
            app.unregisterActivityLifecycleCallbacks(lifecycle);
            app.catalog().unlisten(observe);
            sampling.set(false); sampler.join();
            frameThread.quitSafely(); frameThread.join();
        }
        Collections.sort(frames);
        return new long[]{first.get(),complete.get(),percentile(frames,.5),percentile(frames,.95),frames.size(),peak.get()};
    }

    private static long percentile(List<Long> values,double p) {
        return values.isEmpty()?0:values.get((int)Math.ceil(p*values.size())-1);
    }
}
