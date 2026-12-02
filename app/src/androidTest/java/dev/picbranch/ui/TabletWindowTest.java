package dev.picbranch.ui;

import android.app.ActivityManager;
import android.app.ActivityOptions;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.View;
import android.view.Display;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.DeviceUi;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Run the complete gallery on either an expanded primary window or an app-owned virtual display. */
@RunWith(AndroidJUnit4.class)
public final class TabletWindowTest {
    @org.junit.Rule public final dev.picbranch.DisplayPrefsRule displayPrefs = new dev.picbranch.DisplayPrefsRule();
    @Test public void wholeGalleryInExpandedWindow() throws Exception {
        String mode=InstrumentationRegistry.getArguments().getString("tablet","");
        boolean primary=mode.equals("primary");
        Assume.assumeTrue(primary || mode.equals("true"));
        Instrumentation ins = InstrumentationRegistry.getInstrumentation();
        Context context = ins.getTargetContext();
        DeviceUi.foreground();
        String key="tablet.test."+UUID.randomUUID();
        UiImageFixture.install(context,key,new AtomicReference<>(UiImageFixture.png(Color.rgb(40,93,81),640,480)));
        try (Index fixture = new Index(context)) {
            fixture.scan(key,new Source() {
                public String root() { return ""; }
                public void list(String id, Sink sink, Cancel cancel) throws IOException {
                    for (int i=0;i<40;i++) sink.accept(new Entry("entry"+i,i+".png","image/png",false,500,10));
                }
                public InputStream open(String id) { throw new UnsupportedOperationException(); }
                public void close() {}
            },() -> {},() -> {});
            Intent launch=new Intent(context,GalleryActivity.class).putExtra("key",key).putExtra("label","平板显示验收")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            try {
                if (primary) exercise(ins,launch,null,Display.DEFAULT_DISPLAY,750,"primary");
                else virtual(ins,context,launch);
            } finally { fixture.clear(key); }
        }
    }

    private static void virtual(Instrumentation ins, Context context, Intent launch) throws Exception {
        assertTrue("OS does not support launching activities on secondary displays",
            context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS));
        HandlerThread drain = new HandlerThread("tablet-test-display");
        drain.start();
        try (ImageReader target = ImageReader.newInstance(1280,800,PixelFormat.RGBA_8888,3)) {
            target.setOnImageAvailableListener(reader -> {
                try (Image frame = reader.acquireLatestImage()) { /* Returning buffers keeps rendering live. */ }
                catch (IllegalStateException released) { /* The surface was just torn down. */ }
            },new Handler(drain.getLooper()));
            DisplayManager manager=context.getSystemService(DisplayManager.class);
            VirtualDisplay display=null;
            try {
                display=manager.createVirtualDisplay("PicBranch tablet fixture",1280,800,160,target.getSurface(),
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION | DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY);
                assertNotNull("The OS refused the app-owned virtual display",display);
                int id=display.getDisplay().getDisplayId();
                if (Build.VERSION.SDK_INT >= 29) assertTrue("The system launch policy denied this private display",
                    context.getSystemService(ActivityManager.class).isActivityStartAllowedOnDisplay(context,id,launch));
                Bundle options=ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle();
                exercise(ins,launch,options,id,1000,"virtual_1280x800@160");
            } finally {
                if (display!=null) display.release();
            }
        } finally { drain.quitSafely(); drain.join(); }
    }

    private static void exercise(Instrumentation ins,Intent launch,Bundle options,int displayId,int minimumDp,String mode) {
        try (ActivityScenario<GalleryActivity> screen=options==null ? ActivityScenario.launch(launch) : ActivityScenario.launch(launch,options)) {
            int[] measured=new int[3];
            screen.onActivity(a -> {
                assertEquals("The OS redirected the gallery to another display",displayId,
                    a.getWindowManager().getDefaultDisplay().getDisplayId());
                measured[0]=a.getResources().getConfiguration().screenWidthDp;
                assertTrue("Expected an expanded activity, widthDp="+measured[0],measured[0]>=minimumDp);
            });
            GalleryDeviceTest.waitFor(screen,a -> {
                RecyclerView grid=GalleryDeviceTest.grid(a);
                if (grid==null || grid.getAdapter().getItemCount()!=40 || !grid.isShown()) return false;
                measured[1]=grid.getWidth();
                measured[2]=((GridLayoutManager)grid.getLayoutManager()).getSpanCount();
                int usable=grid.getWidth()-grid.getPaddingLeft()-grid.getPaddingRight();
                int tilePx=Math.round(108*a.getResources().getDisplayMetrics().density);
                int expected=Math.min(16,usable/tilePx);
                if (expected<6 || measured[2]!=expected) return false;
                RecyclerView.ViewHolder first=grid.findViewHolderForAdapterPosition(0);
                return first!=null && bitmap(first.itemView)!=null && first.itemView.performClick();
            });
            GalleryDeviceTest.waitFor(screen,a -> {
                ViewPager2 pager=GalleryDeviceTest.pager(a);
                if (pager==null || !pager.isShown() || pager.getCurrentItem()!=0) return false;
                RecyclerView inner=(RecyclerView)pager.getChildAt(0);
                RecyclerView.ViewHolder first=inner.findViewHolderForAdapterPosition(0);
                Bitmap image=first==null ? null : bitmap(first.itemView);
                if (image==null || image.getWidth()!=640 || image.getHeight()!=480) return false;
                Bitmap sample=image.copy(Bitmap.Config.ARGB_8888,false);
                int color=sample.getPixel(320,240);
                sample.recycle();
                assertEquals(40,Color.red(color),4);
                assertEquals(93,Color.green(color),4);
                assertEquals(81,Color.blue(color),4);
                return true;
            });
            screen.onActivity(GalleryActivity::onBackPressed);
            GalleryDeviceTest.waitFor(screen,a -> GalleryDeviceTest.grid(a).isShown() && !GalleryDeviceTest.pager(a).isShown());
            Bundle result=new Bundle();
            result.putString(Instrumentation.REPORT_KEY_STREAMRESULT,"display="+mode+" width_dp="
                +measured[0]+" grid_px="+measured[1]+" columns="+measured[2]+" full_image=640x480\n");
            ins.sendStatus(0,result);
        }
    }

    private static Bitmap bitmap(View v) {
        if (v instanceof ImageView && v.isShown() && ((ImageView)v).getDrawable() instanceof BitmapDrawable) {
            return ((BitmapDrawable)((ImageView)v).getDrawable()).getBitmap();
        }
        if (v instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)v;
            for (int i=0;i<group.getChildCount();i++) {
                Bitmap child=bitmap(group.getChildAt(i));
                if (child!=null) return child;
            }
        }
        return null;
    }
}
