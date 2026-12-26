package dev.picbranch.ui;

import dev.picbranch.AppLanguage;
import dev.picbranch.R;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.core.Cancel;
import dev.picbranch.DeviceUi;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.Test;
import org.junit.Before;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Exercises Android UI using an offline cached catalog, including touch gestures through child views. */
@RunWith(AndroidJUnit4.class)
public class GalleryDeviceTest {
    @org.junit.Rule public final dev.picbranch.DisplayPrefsRule displayPrefs = new dev.picbranch.DisplayPrefsRule();
    @Before public void foreground() throws Exception { DeviceUi.foreground(); }
    @Test public void compactAndExpandedGridWidthsPreserveScrolledAnchor() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        String key = "fixture." + UUID.randomUUID();
        Index fixture = new Index(context);
        try {
            fixture.scan(key, new Source() {
                public String root() { return ""; }
                public void list(String path, Sink sink, Cancel cancel) throws IOException {
                    for (int i = 0; i < 360; i++) sink.accept(new Entry("f" + i,i + ".jpg","",false,80,10));
                }
                public InputStream open(String id) { throw new UnsupportedOperationException(); }
                public void close() {}
            }, () -> {}, () -> {});
            Intent launch = new Intent(context,GalleryActivity.class).putExtra("key",key).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try (ActivityScenario<GalleryActivity> scenario = ActivityScenario.launch(launch)) {
                waitFor(scenario, a -> grid(a) != null && grid(a).getAdapter().getItemCount() == 360);
                for (int widthDp : new int[]{360, 840}) {
                    scenario.onActivity(a -> setGridWidth(a, widthDp));
                    int cols = widthDp == 360 ? 3 : 7;
                    waitFor(scenario, a -> ((GridLayoutManager)grid(a).getLayoutManager()).getSpanCount() == cols);
                    scenario.onActivity(a -> ((GridLayoutManager)grid(a).getLayoutManager()).scrollToPositionWithOffset(210, 0));
                    waitFor(scenario, a -> boundTile(a, 210));
                    scenario.recreate();
                    // The new activity uses its real window width; the saved item must still be visible.
                    waitFor(scenario, a -> boundTile(a, 210));
                }
            }
        } finally {
            fixture.clear(key);
            fixture.close();
        }
    }

    private static void setGridWidth(GalleryActivity a, int dp) {
        RecyclerView grid = grid(a);
        ViewGroup.LayoutParams params = grid.getLayoutParams();
        params.width = Math.round(dp * a.getResources().getDisplayMetrics().density);
        grid.setLayoutParams(params);
    }
    private static boolean boundTile(GalleryActivity a, int index) {
        RecyclerView grid = grid(a);
        RecyclerView.ViewHolder h = grid.findViewHolderForAdapterPosition(index);
        GridLayoutManager layout = (GridLayoutManager)grid.getLayoutManager();
        return h != null && AppLanguage.text(R.string.pb_reader_open_photo,index + ".jpg").equals(h.itemView.getContentDescription())
            && layout.findFirstVisibleItemPosition() <= index && layout.findLastVisibleItemPosition() >= index;
    }

    @Test public void sameNamedPicturesAcrossFoldersSwipeAndRestoreAfterRecreation() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        String key = "fixture." + UUID.randomUUID();
        Index fixture = new Index(context);
        try {
            fixture.scan(key, new Source() {
                public String root() { return ""; }
                public void list(String path, Sink sink, Cancel cancel) throws IOException {
                    switch (path) {
                        case "":
                            sink.accept(new Entry("a","a","",true,0,0));
                            sink.accept(new Entry("b","b","",true,0,0));
                            break;
                        case "a":
                        case "b":
                            sink.accept(new Entry(path + "/同名.jpg","同名.jpg","",false,88,10));
                            if (path.equals("b")) sink.accept(new Entry("b/深","深","",true,0,0));
                            break;
                        case "b/深": sink.accept(new Entry("b/深/图.png","图.png","",false,97,10)); break;
                    }
                }
                public InputStream open(String id) { throw new UnsupportedOperationException(); }
                public void close() {}
            }, () -> {}, () -> {});
            Intent launch = new Intent(context, GalleryActivity.class).putExtra("key",key)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try (ActivityScenario<GalleryActivity> scenario = ActivityScenario.launch(launch)) {
                waitFor(scenario, a -> {
                    RecyclerView grid = grid(a);
                    if (grid == null || grid.getAdapter().getItemCount() != 3) return false;
                    RecyclerView.ViewHolder first = grid.findViewHolderForAdapterPosition(0);
                    if (first == null || !AppLanguage.text(R.string.pb_reader_open_photo,"同名.jpg").contentEquals(first.itemView.getContentDescription())) return false;
                    return first.itemView.performClick();
                });
                waitFor(scenario, a -> page(a, 0));
                scenario.onActivity(a -> swipe(pager(a)));
                waitFor(scenario, a -> page(a, 1));
                scenario.recreate();
                waitFor(scenario, a -> page(a, 1));
                scenario.onActivity(a -> swipe(pager(a)));
                waitFor(scenario, a -> page(a, 2));
                scenario.onActivity(GalleryActivity::onBackPressed);
                waitFor(scenario, a -> grid(a).isShown() && !pager(a).isShown());
                assertEquals(1, fixture.position(key, "b/同名.jpg"));
                assertEquals(2, fixture.position(key, "b/深/图.png"));
            }
        } finally {
            fixture.clear(key);
            fixture.close();
        }
    }

    private static void swipe(View view) {
        long start = SystemClock.uptimeMillis();
        float y = view.getHeight() * .45f;
        for (int i = 0; i <= 12; i++) {
            int action = i == 0 ? MotionEvent.ACTION_DOWN : i == 12 ? MotionEvent.ACTION_UP : MotionEvent.ACTION_MOVE;
            float x = view.getWidth() * (.88f - i * .76f / 12f);
            MotionEvent event = MotionEvent.obtain(start, start + 16L * i, action, x, y, 0);
            view.dispatchTouchEvent(event);
            event.recycle();
        }
    }

    private static boolean page(GalleryActivity a, int index) {
        ViewPager2 pager = pager(a);
        return pager != null && pager.isShown() && pager.getCurrentItem() == index
            && pager.getScrollState() == ViewPager2.SCROLL_STATE_IDLE;
    }
    static RecyclerView grid(GalleryActivity a) {
        return (RecyclerView)find(a.getWindow().getDecorView(), v -> AppLanguage.text(R.string.pb_reader_photo_grid).contentEquals(
            v.getContentDescription() == null ? "" : v.getContentDescription()));
    }
    static void pageKey(GalleryActivity activity,int direction){
        int code=direction<0?android.view.KeyEvent.KEYCODE_PAGE_UP:android.view.KeyEvent.KEYCODE_PAGE_DOWN;
        assertTrue(activity.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,code)));
        activity.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_UP,code));
    }

    static ViewPager2 pager(GalleryActivity a) {
        return (ViewPager2)find(a.getWindow().getDecorView(), v -> v instanceof ViewPager2);
    }
    public static View visibleReaderImage(GalleryActivity activity) {
        return readerImage(activity);
    }
    static ZoomImage readerImage(GalleryActivity activity) {
        View root=activity.getWindow().getDecorView();
        android.graphics.Rect viewport=new android.graphics.Rect();
        if(!root.getGlobalVisibleRect(viewport))return null;
        return (ZoomImage)find(root,v->{
            if(!(v instanceof ZoomImage) || !v.isShown())return false;
            android.graphics.Rect image=new android.graphics.Rect();
            return v.getGlobalVisibleRect(image) && image.contains(viewport.centerX(),viewport.centerY());
        });
    }
    private static View find(View root, Predicate<View> matches) {
        if (matches.test(root)) return root;
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)root;
            for (int i=0;i<group.getChildCount();i++) {
                View found = find(group.getChildAt(i),matches);
                if (found != null) return found;
            }
        }
        return null;
    }
    static void waitFor(ActivityScenario<GalleryActivity> scenario, Predicate<GalleryActivity> check) {
        long until = SystemClock.uptimeMillis() + Integer.parseInt(
                androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("readerWaitMs","8000"));
        boolean[] passed = {false};
        while (SystemClock.uptimeMillis() < until) {
            scenario.onActivity(a -> passed[0] = check.test(a));
            if (passed[0]) return;
            SystemClock.sleep(40);
        }
        fail("Timed out waiting for GalleryActivity");
    }
}
