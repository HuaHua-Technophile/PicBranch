package dev.picbranch.ui;

import dev.picbranch.AppLanguage;
import dev.picbranch.R;
import static org.junit.Assert.*;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.PixelCopy;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.DeviceUi;
import dev.picbranch.Prefs;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Opt in via -e displayFixture 1. PixelCopy samples the composed gallery window. */
@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion=29)
public class DisplayAdjustmentTest {
    @org.junit.Rule public final dev.picbranch.DisplayPrefsRule displayPrefs = new dev.picbranch.DisplayPrefsRule();
    private static final String FIRST="a/同名.png", SECOND="b/同名.png";
    private static final int ORIGINAL=0xff205090, INVERSE=0xffdfaf6f;

    @Test public void viewerFilterPixelsAndStoredQuarterTurnAreIndependentOfFileBytes() throws Exception {
        Assume.assumeTrue("select the private display fixture","1".equals(
                InstrumentationRegistry.getArguments().getString("displayFixture")));
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        Prefs p=new Prefs(c);
        String oldMode=p.viewer(),oldFit=p.fit(),key="display-test."+UUID.randomUUID();
        boolean oldRemember=p.rememberRotation(), oldNegative=p.negative(), oldMono=p.monochrome();
        int oldHue=p.hue(),oldBrightness=p.brightness();
        byte[] original=UiImageFixture.png(ORIGINAL,320,192);
        AtomicReference<byte[]> stored=new AtomicReference<>(original.clone());
        try (Index db=new Index(c)) {
            p.setRememberRotation(true); p.setViewer("immersive"); p.setFit("contain");
            p.setNegative(false); p.setMonochrome(false); p.setHue(0); p.setBrightness(0);
            try {
                UiImageFixture.install(c,key,stored);
                seed(db,key,original.length);
                try (ActivityScenario<GalleryActivity> screen=open(c,key)) {
                    awaitPhoto(screen,0,0); pixels(screen,0,ORIGINAL);
                    tools(screen);
                    screen.onActivity(a -> assertTrue(text(a.getWindow().getDecorView(),AppLanguage.text(R.string.pb_reader_effects)).performClick()));
                    awaitUi(screen,() -> dialog(root -> text(root,AppLanguage.text(R.string.pb_settings_invert_colors))!=null)!=null);
                    screen.onActivity(a -> {
                        View window=dialog(root -> text(root,AppLanguage.text(R.string.pb_settings_invert_colors))!=null);
                        assertNotNull(text(window,AppLanguage.text(R.string.pb_settings_decode_sampling)));
                        assertNotNull(text(window,AppLanguage.text(R.string.pb_settings_initial_zoom)));
                        Switch inverse=(Switch)text(window,AppLanguage.text(R.string.pb_settings_invert_colors));
                        inverse.performClick(); assertTrue(inverse.isChecked());
                    });
                    screen.recreate();
                    GalleryDeviceTest.waitFor(screen,a -> dialog(root -> {
                        TextView control=text(root,AppLanguage.text(R.string.pb_settings_invert_colors));
                        return control!=null && control.getContext()==a;
                    })!=null);
                    screen.onActivity(a -> {
                        View window=dialog(root -> text(root,AppLanguage.text(R.string.pb_settings_invert_colors))!=null);
                        assertTrue("重建后的负片开关",((Switch)text(window,AppLanguage.text(R.string.pb_settings_invert_colors))).isChecked());
                        assertTrue(text(window,AppLanguage.text(R.string.pb_action_done)).performClick());
                    });
                    awaitUi(screen,() -> dialog(root -> text(root,AppLanguage.text(R.string.pb_settings_invert_colors))!=null)==null);
                    pixels(screen,0,INVERSE);
                    screen.onActivity(a -> assertTrue(description(a.getWindow().getDecorView(),AppLanguage.text(R.string.pb_reader_tools_title)).performClick()));
                    awaitUi(screen,() -> dialog(root -> text(root,AppLanguage.text(R.string.pb_reader_rotate_right))!=null)!=null);
                    screen.onActivity(a -> {
                        View window=dialog(root -> text(root,AppLanguage.text(R.string.pb_reader_rotate_right))!=null);
                        ListView menu=(ListView)find(window,v -> v instanceof ListView);
                        for (int i=0;i<menu.getCount();i++) if (AppLanguage.text(R.string.pb_reader_rotate_right).equals(menu.getItemAtPosition(i))) {
                            assertTrue(menu.performItemClick(menu.getChildAt(i-menu.getFirstVisiblePosition()),
                                    i,menu.getItemIdAtPosition(i)));
                            return;
                        }
                        fail("未找到旋转命令");
                    });
                    awaitPhoto(screen,0,90);
                    assertEquals(90,p.rotation(key,FIRST));
                    assertEquals(0,p.rotation(key,SECOND));
                }
                try (ActivityScenario<GalleryActivity> reopened=open(c,key)) {
                    awaitPhoto(reopened,0,90); pixels(reopened,0,INVERSE);
                    tools(reopened);
                    reopened.onActivity(a -> GalleryDeviceTest.pageKey(a,1));
                    awaitPhoto(reopened,1,0); pixels(reopened,1,INVERSE);
                }
                assertArrayEquals(original,stored.get());
                Bitmap unchanged=BitmapFactory.decodeByteArray(stored.get(),0,stored.get().length);
                assertEquals(320,unchanged.getWidth()); assertEquals(192,unchanged.getHeight());
                assertEquals(ORIGINAL,unchanged.getPixel(160,96)); unchanged.recycle();
            } finally {
                db.clear(key);
                p.setRotation(key,FIRST,0); p.setRotation(key,SECOND,0);
            }
        } finally {
            p.setViewer(oldMode); p.setFit(oldFit); p.setRememberRotation(oldRemember);
            p.setNegative(oldNegative); p.setMonochrome(oldMono); p.setHue(oldHue); p.setBrightness(oldBrightness);
        }
    }
    private static void seed(Index db,String key,long bytes) throws IOException {
        db.scan(key,new Source() {
            public String root() { return ""; }
            public void list(String id,Sink sink,Cancel cancel) throws IOException {
                if (id.isEmpty()) {
                    sink.accept(new Entry("a","a","",true,0,0));
                    sink.accept(new Entry("b","b","",true,0,0));
                } else sink.accept(new Entry(id+"/同名.png","同名.png","image/png",false,bytes,10));
            }
            public InputStream open(String id) { throw new AssertionError(); }
            public void close() {}
        },() -> {},() -> {});
        assertEquals(0,db.position(key,FIRST)); assertEquals(1,db.position(key,SECOND));
    }
    private static ActivityScenario<GalleryActivity> open(Context c,String key) throws IOException {
        DeviceUi.foreground();
        return ActivityScenario.launch(new Intent(c,GalleryActivity.class).putExtra("key",key)
                .putExtra("label","调色验证").putExtra("openId",FIRST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
    private static void tools(ActivityScenario<GalleryActivity> screen) {
        GalleryDeviceTest.waitFor(screen,a -> {
            View root=a.getWindow().getDecorView();
            if(description(root,AppLanguage.text(R.string.pb_reader_tools_title))!=null)return true;
            ZoomImage image=GalleryDeviceTest.readerImage(a);
            if(image!=null)image.performClick();
            return false;
        });
    }
    private static void awaitPhoto(ActivityScenario<GalleryActivity> screen,int index,int expected) {
        GalleryDeviceTest.waitFor(screen,a -> {
            ZoomImage image=photo(a,index);
            if (image==null || image.getDrawable()==null) return false;
            float[] axis={1,0}; image.getImageMatrix().mapVectors(axis);
            int actual=Math.floorMod((int)Math.round(Math.toDegrees(Math.atan2(axis[1],axis[0]))),360);
            return actual==expected;
        });
    }
    private static void pixels(ActivityScenario<GalleryActivity> screen,int index,int expected) throws Exception {
        long deadline=SystemClock.uptimeMillis()+6000;
        int actual=0, status=PixelCopy.ERROR_SOURCE_NO_DATA;
        while (SystemClock.uptimeMillis()<deadline) {
            Bitmap one=Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888);
            CountDownLatch done=new CountDownLatch(1);
            int[] copy={PixelCopy.ERROR_SOURCE_NO_DATA};
            screen.onActivity(a -> {
                ZoomImage image=photo(a,index);
                if (image==null || !image.isLaidOut()) { done.countDown(); return; }
                int[] at=new int[2]; image.getLocationInWindow(at);
                int x=at[0]+image.getWidth()/2, y=at[1]+image.getHeight()/2;
                PixelCopy.request(a.getWindow(),new Rect(x-1,y-1,x+2,y+2),one,
                        code -> { copy[0]=code; done.countDown(); },new Handler(Looper.getMainLooper()));
            });
            assertTrue("PixelCopy callback timeout",done.await(1200,TimeUnit.MILLISECONDS));
            status=copy[0]; actual=one.getPixel(0,0); one.recycle();
            if (status==PixelCopy.SUCCESS && Math.abs(Color.red(actual)-Color.red(expected))<=5
                    && Math.abs(Color.green(actual)-Color.green(expected))<=5
                    && Math.abs(Color.blue(actual)-Color.blue(expected))<=5) return;
            SystemClock.sleep(32);
        }
        fail("窗口像素不符 index="+index+" copy="+status+" actual="+Integer.toHexString(actual)
                +" expected="+Integer.toHexString(expected));
    }
    private static ZoomImage photo(GalleryActivity a,int index) {
        ViewPager2 pager=GalleryDeviceTest.pager(a);
        if (pager==null || !pager.isShown() || pager.getCurrentItem()!=index
                || pager.getScrollState()!=ViewPager2.SCROLL_STATE_IDLE) return null;
        RecyclerView.ViewHolder h=((RecyclerView)pager.getChildAt(0)).findViewHolderForAdapterPosition(index);
        return h==null ? null : (ZoomImage)find(h.itemView,v -> v instanceof ZoomImage);
    }
    private static void awaitUi(ActivityScenario<GalleryActivity> screen,BooleanSupplier condition) {
        GalleryDeviceTest.waitFor(screen,a -> condition.getAsBoolean());
    }
    private static View dialog(Predicate<View> check) {
        for (View v : WindowInspector.getGlobalWindowViews()) if (v.isShown() && v.isLaidOut() && check.test(v)) return v;
        return null;
    }
    private static View description(View root,String text) {
        return find(root,v -> v.isShown() && text.equals(v.getContentDescription()));
    }
    private static TextView text(View root,String text) {
        return (TextView)find(root,v -> v.isShown() && v instanceof TextView && text.contentEquals(((TextView)v).getText()));
    }
    private static View find(View root,Predicate<View> check) {
        if (root==null || check.test(root)) return root;
        if (root instanceof ViewGroup) {
            ViewGroup g=(ViewGroup)root;
            for (int i=0;i<g.getChildCount();i++) {
                View result=find(g.getChildAt(i),check); if(result!=null) return result;
            }
        }
        return null;
    }
}
