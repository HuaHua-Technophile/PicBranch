package dev.picbranch;

import static org.junit.Assert.*;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import dev.picbranch.ui.GalleryActivity;
import java.io.InterruptedIOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Opt in with -e album local|smb. Uses the same physical SAF/SMB fixture as GalleryPerfTest. */
@RunWith(AndroidJUnit4.class)
public final class RealAlbumUiTest {
    @org.junit.Rule public final dev.picbranch.DisplayPrefsRule displayPrefs = new dev.picbranch.DisplayPrefsRule();
    private final Instrumentation ins = InstrumentationRegistry.getInstrumentation();
    private long deadline;
    private final GestureTrace trace = new GestureTrace();

    @Test public void realSourceCancelSwipePixelsZoomAndRestore() throws Exception {
        Bundle args = InstrumentationRegistry.getArguments();
        String kind = args.getString("album", "");
        Assume.assumeTrue("select a configured fixture", kind.equals("local") || kind.equals("smb"));
        Context context = ins.getTargetContext();
        App app = App.get(context);
        boolean local = kind.equals("local");
        String key;
        if (local) {
            Uri tree = DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents", FixtureGrantTest.ID);
            key = app.sources().addLocal(tree);
        } else {
            key = app.sources().addSmb("127.0.0.1", 18445, "GALLERY", "album", "", "fixture",
                    "local-fixture".toCharArray());
        }
        assertCanCancelRealSource(context, app, key);
        DeviceUi.foreground();
        deadline = SystemClock.uptimeMillis() + 24_000;
        Intent launch = new Intent(context, GalleryActivity.class).putExtra("key", key)
                .putExtra("label", "验收相册").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try (ActivityScenario<GalleryActivity> screen = ActivityScenario.launch(launch)) {
            await(screen, "真实相册完整扫描", a -> {
                Catalog.State s = app.catalog().state(key);
                return s != null && !s.scanning && s.statusId==R.string.pb_scan_complete && s.count == 192;
            });
            String prefix = local ? FixtureGrantTest.ID + "/" : "";
            int first = app.catalog().position(key, prefix + "a/同名.jpg");
            int second = app.catalog().position(key, prefix + "b/同名.jpg");
            assertTrue("fixture paths missing", first >= 0 && second >= 0);
            assertEquals("same-name siblings must be adjacent in this fixture", 1, Math.abs(first - second));
            try (Source source = app.sources().connect(key)) {
                assertOriginalPixel(source, prefix + "a/同名.jpg", Color.rgb(48,80,130));
                assertOriginalPixel(source, prefix + "b/同名.jpg", Color.rgb(95,97,161));
            }
            screen.onActivity(a -> grid(a).scrollToPosition(first));
            await(screen, "打开 a/同名.jpg", a -> {
                RecyclerView.ViewHolder cell = grid(a).findViewHolderForAdapterPosition(first);
                return cell != null && "打开 同名.jpg".equals(cell.itemView.getContentDescription())
                        && cell.itemView.performClick();
            });
            awaitImage(screen, first, Color.rgb(48, 80, 130), 1);
            Rect area = new Rect();
            await(screen,"图库窗口能接收触摸", GalleryActivity::hasWindowFocus);
            screen.onActivity(a -> {
                trace.observe(a, image(a, first));
                onScreen(image(a,first),area);
            });
            if (!"0".equals(args.getString("settleInput"))) {
                Rect titleBounds=new Rect();
                screen.onActivity(a->{
                    if(find(a.getWindow().getDecorView(),v->v.isShown() && v instanceof android.widget.TextView t
                            && "同名.jpg".contentEquals(t.getText()))!=null)return;
                    View image=dev.picbranch.ui.GalleryDeviceTest.visibleReaderImage(a);
                    assertNotNull(image);
                    assertTrue(image.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK,null));
                });
                await(screen,"可接收输入的浮层标题",a->{
                    View title=find(a.getWindow().getDecorView(),v->v.isShown()&&v.isLaidOut()&&
                            v instanceof android.widget.TextView&&"同名.jpg".contentEquals(((android.widget.TextView)v).getText()));
                    if(title==null)return false;onScreen(title,titleBounds);return titleBounds.width()>0&&titleBounds.height()>0;
                });
                // OEM launch animations can outlive Activity.RESUMED and the first drawable.
                // Wait for a quiescent accessibility window, without injecting an extra gesture.
                ins.waitForIdleSync();
                try { ins.getUiAutomation().waitForIdle(520, 2000); }
                catch (TimeoutException busy) { trace.settleTimedOut = true; }
                // Some OEM transitions report an idle window before it can receive input.
                // Probe its non-interactive title, then measure exactly one swipe on the image.
                long readyBy=SystemClock.uptimeMillis()+3500;
                AtomicBoolean routed=new AtomicBoolean();
                while (!routed.get() && SystemClock.uptimeMillis()<readyBy) {
                    tap(titleBounds.centerX(),titleBounds.centerY());
                    screen.onActivity(a -> routed.set(trace.window[0]>0 && trace.window[2]>0));
                    if(!routed.get()) SystemClock.sleep(100);
                }
                assertTrue("系统仍未向图库窗口投递触摸事件",routed.get());
                screen.onActivity(a -> java.util.Arrays.fill(trace.window,0));
            }
            swipe(area, second > first);
            awaitImage(screen, second, Color.rgb(95, 97, 161), 1);
            Bundle observation = new Bundle();
            observation.putString(Instrumentation.REPORT_KEY_STREAMRESULT, "\n" + trace + "\n");
            ins.sendStatus(2,observation);
            screen.onActivity(trace::detach);
            screen.onActivity(a -> onScreen(image(a,second),area));
            tap(area.centerX(), area.centerY());
            SystemClock.sleep(70);
            tap(area.centerX(), area.centerY());
            awaitImage(screen, second, Color.rgb(95, 97, 161), 2.2f);
            screen.recreate();
            awaitImage(screen, second, Color.rgb(95, 97, 161), 2.2f);
            screen.onActivity(a -> a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
            await(screen, "Activity 横屏", a -> a.getResources().getConfiguration().orientation
                    == Configuration.ORIENTATION_LANDSCAPE);
            awaitImage(screen, second, Color.rgb(95, 97, 161), 2.2f);
            screen.onActivity(a -> a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT));
            await(screen, "Activity 竖屏", a -> a.getResources().getConfiguration().orientation
                    == Configuration.ORIENTATION_PORTRAIT);
            awaitImage(screen, second, Color.rgb(95, 97, 161), 2.2f);
            screen.onActivity(GalleryActivity::onBackPressed);
            await(screen, "返回网格保留当前图片", a -> {
                RecyclerView grid = grid(a);
                RecyclerView.ViewHolder cell = grid.findViewHolderForAdapterPosition(second);
                Rect visible = new Rect();
                return grid.isShown() && !pager(a).isShown() && cell != null
                        && cell.itemView.getGlobalVisibleRect(visible);
            });
        }
    }

    private static void assertCanCancelRealSource(Context context, App app, String key) throws Exception {
        String scratch = "scan-test." + UUID.randomUUID();
        AtomicBoolean stop = new AtomicBoolean();
        try (Index db = new Index(context); Source source = app.sources().connect(key)) {
            try {
                // The root can publish folders and ignore.txt before the first photo.
                db.scanEntries(scratch,source,() -> { if(stop.get())throw new InterruptedIOException(); },
                        count->{if(count>0)stop.set(true);},1);
                fail("scan continued after cancellation");
            } catch (InterruptedIOException e) {
                assertEquals(1, db.count(scratch));
                assertFalse(db.isComplete(scratch));
                assertEquals("同名.jpg",db.page(scratch,0,1).get(0).name);
            } finally { db.clear(scratch); }
        }
    }

    private void awaitImage(ActivityScenario<GalleryActivity> screen, int index, int color, float minZoom) {
        try {
            await(screen, "完整位图、颜色与倍率 index=" + index + " zoom≥" + minZoom, a -> {
            ImageView image = image(a,index);
            if (image == null || !(image.getDrawable() instanceof BitmapDrawable)) return false;
            BitmapDrawable drawable = (BitmapDrawable) image.getDrawable();
            Bitmap bitmap = drawable.getBitmap();
            if (bitmap.getWidth() <= 256 || bitmap.getHeight() <= 256) return false;
            float base = Math.min(image.getWidth() / (float)drawable.getIntrinsicWidth(),
                    image.getHeight() / (float)drawable.getIntrinsicHeight());
            float[] transform = new float[9];
            image.getImageMatrix().getValues(transform);
            if (base <= 0 || transform[Matrix.MSCALE_X] / base < minZoom - .04f) return false;
            // This sample is outside the fixture's white rectangle and its text.
            return near(sample(bitmap), color);
            });
        } catch (AssertionError timeout) {
            String[] detail = {""};
            screen.onActivity(a -> {
                ViewPager2 p = pager(a);
                int current = p.getCurrentItem();
                detail[0] = "expectedColor=" + Integer.toHexString(color) + " currentPage=" + current
                        + " scrollState=" + p.getScrollState() + " pagerVisible=" + p.isShown()
                        + " windowFocused=" + a.hasWindowFocus() + " " + trace;
                ImageView shown = image(a,current);
                if (shown == null || !(shown.getDrawable() instanceof BitmapDrawable)) {
                    detail[0] += " drawable=" + (shown == null ? "no holder" : shown.getDrawable());
                    return;
                }
                BitmapDrawable drawable = (BitmapDrawable)shown.getDrawable();
                Bitmap bitmap = drawable.getBitmap();
                float base = Math.min(shown.getWidth() / (float)drawable.getIntrinsicWidth(),
                        shown.getHeight() / (float)drawable.getIntrinsicHeight());
                float[] matrix = new float[9];
                shown.getImageMatrix().getValues(matrix);
                Rect screenRect = new Rect();
                onScreen(shown,screenRect);
                detail[0] += " actualColor=" + Integer.toHexString(sample(bitmap)) + " bitmap="
                        + bitmap.getWidth() + "x" + bitmap.getHeight() + " zoom=" + matrix[Matrix.MSCALE_X]/base
                        + " view=" + screenRect + " name=" + shown.getContentDescription();
            });
            throw new AssertionError(timeout.getMessage() + " " + detail[0], timeout);
        }
    }

    private static void assertOriginalPixel(Source source, String id, int expected) throws Exception {
        try (InputStream in = source.open(id)) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 4;
            Bitmap decoded = BitmapFactory.decodeStream(in,null,options);
            assertNotNull("fixture cannot decode " + id, decoded);
            int pixel = sample(decoded);
            decoded.recycle();
            assertTrue("fixture pixel " + id + " expected=" + Integer.toHexString(expected)
                    + " actual=" + Integer.toHexString(pixel), near(pixel, expected));
        }
    }

    private static boolean near(int pixel, int color) {
        return Math.abs(Color.red(pixel)-Color.red(color)) < 10
                && Math.abs(Color.green(pixel)-Color.green(color)) < 10
                && Math.abs(Color.blue(pixel)-Color.blue(color)) < 10;
    }
    private static int sample(Bitmap bitmap) {
        Bitmap point = Bitmap.createBitmap(bitmap, bitmap.getWidth()*3/4, bitmap.getHeight()*3/4, 1, 1);
        Bitmap readable = point.getConfig() == Bitmap.Config.HARDWARE
                ? point.copy(Bitmap.Config.ARGB_8888, false) : point;
        int pixel = readable.getPixel(0,0);
        if (point != readable) readable.recycle();
        point.recycle();
        return pixel;
    }
    private static void onScreen(View view, Rect area) {
        int[] screen = new int[2];
        view.getLocationOnScreen(screen);
        area.set(screen[0],screen[1],screen[0]+view.getWidth(),screen[1]+view.getHeight());
    }

    /** Observers only. The original window callback and the existing child gesture handler still own dispatch. */
    private static final class GestureTrace {
        final int[] window = new int[4], photo = new int[4];
        int dragged, settled, selected = -1;
        float downX, downY, upX, upY;
        boolean settleTimedOut;
        Window.Callback original;
        ImageView targetView;
        ViewPager2.OnPageChangeCallback changes;

        void observe(GalleryActivity a, ImageView target) {
            Window w = a.getWindow();
            original = w.getCallback();
            targetView = target;
            Window.Callback probe = (Window.Callback) Proxy.newProxyInstance(
                    a.getClassLoader(), new Class<?>[]{Window.Callback.class}, (proxy, method, args) -> {
                        if (method.getName().equals("dispatchTouchEvent")) {
                            MotionEvent e = (MotionEvent)args[0];
                            count(window,e);
                            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                                downX = e.getX(); downY = e.getY();
                            } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                                upX = e.getX(); upY = e.getY();
                            }
                        }
                        try { return method.invoke(original,args); }
                        catch (InvocationTargetException wrapped) { throw wrapped.getCause(); }
                    });
            w.setCallback(probe);
            target.setOnTouchListener((view,event) -> { count(photo,event); return false; });
            changes = new ViewPager2.OnPageChangeCallback() {
                @Override public void onPageSelected(int i) { selected = i; }
                @Override public void onPageScrollStateChanged(int state) {
                    if (state == ViewPager2.SCROLL_STATE_DRAGGING) dragged++;
                    if (state == ViewPager2.SCROLL_STATE_SETTLING) settled++;
                }
            };
            pager(a).registerOnPageChangeCallback(changes);
        }
        void detach(GalleryActivity a) {
            a.getWindow().setCallback(original);
            targetView.setOnTouchListener(null);
            pager(a).unregisterOnPageChangeCallback(changes);
        }

        static void count(int[] counts, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: counts[0]++; break;
                case MotionEvent.ACTION_MOVE: counts[1]++; break;
                case MotionEvent.ACTION_UP: counts[2]++; break;
                case MotionEvent.ACTION_CANCEL: counts[3]++; break;
            }
        }
        @Override public String toString() {
            return "window/down-move-up-cancel=" + java.util.Arrays.toString(window)
                    + " photo=" + java.util.Arrays.toString(photo) + " drag/settle/select="
                    + dragged + "/" + settled + "/" + selected + " coords=" + (int)downX + ","
                    + (int)downY + "→" + (int)upX + "," + (int)upY + " idleTimeout=" + settleTimedOut;
        }
    }

    private void await(ActivityScenario<GalleryActivity> screen, String step, Predicate<GalleryActivity> ready) {
        long until = Math.min(deadline, SystemClock.uptimeMillis() + 9000);
        boolean[] ok = {false};
        do {
            screen.onActivity(a -> ok[0] = ready.test(a));
            if (ok[0]) return;
            SystemClock.sleep(32);
        } while (SystemClock.uptimeMillis() < until);
        fail("限时未完成 " + step);
    }

    private void tap(float x, float y) {
        long down = SystemClock.uptimeMillis();
        pointer(down,MotionEvent.ACTION_DOWN,x,y);
        SystemClock.sleep(35);
        pointer(down,MotionEvent.ACTION_UP,x,y);
    }
    private void swipe(Rect area, boolean towardNext) {
        long down = SystemClock.uptimeMillis();
        for (int i=0; i<=12; i++) {
            float f = (towardNext ? .83f : .17f) + (towardNext ? -.66f : .66f) * i/12f;
            pointer(down, i==0 ? MotionEvent.ACTION_DOWN : i==12 ? MotionEvent.ACTION_UP : MotionEvent.ACTION_MOVE,
                    area.left + area.width()*f, area.centerY());
            SystemClock.sleep(12);
        }
    }
    private void pointer(long down, int action, float x, float y) {
        MotionEvent event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0);
        event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        try { ins.sendPointerSync(event); } finally { event.recycle(); }
    }

    private static RecyclerView grid(GalleryActivity a) {
        return (RecyclerView)find(a.getWindow().getDecorView(), v -> v instanceof RecyclerView
                && "图片网格".equals(v.getContentDescription()));
    }
    private static ViewPager2 pager(GalleryActivity a) {
        return (ViewPager2)find(a.getWindow().getDecorView(), v -> v instanceof ViewPager2);
    }
    private static ImageView image(GalleryActivity a, int index) {
        ViewPager2 pager = pager(a);
        if (pager == null || !pager.isShown() || pager.getCurrentItem() != index
                || pager.getScrollState() != ViewPager2.SCROLL_STATE_IDLE) return null;
        RecyclerView inner = (RecyclerView)pager.getChildAt(0);
        RecyclerView.ViewHolder holder = inner.findViewHolderForAdapterPosition(index);
        return holder == null ? null : (ImageView)find(holder.itemView, v -> v instanceof ImageView);
    }
    private static View find(View root, Predicate<View> matches) {
        if (matches.test(root)) return root;
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)root;
            for (int i=0; i<group.getChildCount(); i++) {
                View v = find(group.getChildAt(i),matches);
                if (v != null) return v;
            }
        }
        return null;
    }
}
