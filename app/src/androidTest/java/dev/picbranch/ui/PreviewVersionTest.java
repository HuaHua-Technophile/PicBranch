package dev.picbranch.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.widget.ImageView;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.FutureTarget;
import dev.picbranch.core.Entry;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class PreviewVersionTest {
    @org.junit.Before public void keepDecodeWorkersActive() throws Exception {
        dev.picbranch.DeviceUi.foreground();
    }
    @Test public void lateDecodeCannotReplaceEvictedNewerVersionAndReopenHasIndependentOrder(){
        Context app=ApplicationProvider.getApplicationContext();
        assertEquals("dev.picbranch.audit",app.getPackageName());
        String db="preview-fixture-"+UUID.randomUUID()+".db";
        try{
            try(var old=app.openOrCreateDatabase(db,Context.MODE_PRIVATE,null)){
                old.execSQL("CREATE TABLE previews (sequence INTEGER PRIMARY KEY AUTOINCREMENT, identity TEXT UNIQUE, version INTEGER NOT NULL)");
                old.execSQL("INSERT INTO previews(identity,version) VALUES('A',9000),('offline',74)");
                old.setVersion(1);
            }
            try(PreviewVersions writer=new PreviewVersions(app,db); PreviewVersions disk=new PreviewVersions(app,db)){
                assertEquals(Long.valueOf(9000),writer.find("A"));
                writer.record("A",103);
                waitForVersion(disk,"A",103);
                // Separate batches stay below the executor's bounded backlog. All 257 writes
                // must have passed the worker before the older completion arrives.
                for(int i=0;i<257;i++){
                    writer.record("other"+i,104+i);
                    if(i%64==63 || i==256)waitForVersion(disk,"other"+i,104+i);
                }
                writer.record("A",101);
                assertEquals(Long.valueOf(103),writer.find("A"));
                writer.record("barrier",500);
                waitForVersion(disk,"barrier",500);
                assertEquals(Long.valueOf(103),disk.find("A"));
                assertEquals(Long.valueOf(74),disk.find("offline"));
            }
            try(PreviewVersions fresh=new PreviewVersions(app,db); PreviewVersions disk=new PreviewVersions(app,db)){
                assertEquals(Long.valueOf(103),fresh.find("A"));
                fresh.record("A",-12);
                waitForVersion(disk,"A",-12);
                fresh.record("A",-14);
                fresh.record("barrier",1);
                waitForVersion(disk,"barrier",1);
                assertEquals(Long.valueOf(-12),disk.find("A"));
            }
        }finally{app.deleteDatabase(db);}
    }

    @Test public void offlineUnversionedPreviewSurvivesNewGenerationAndNewBytesReplaceIt() {
        Context context = ApplicationProvider.getApplicationContext();
        String key = "preview.test." + UUID.randomUUID();
        Entry e = new Entry("a/图.png", "图.png", "image/png", false, 1000, -1);
        AtomicReference<byte[]> bytes = new AtomicReference<>(UiImageFixture.png(Color.RED,8192,96));
        UiImageFixture.install(context,key,bytes);
        AtomicReference<ImageView> image = new AtomicReference<>();
        try (PreviewVersions disk = new PreviewVersions(context)) {
            PhotoRequests.Photo first = new PhotoRequests.Photo(key,e,101);
            String identity = PreviewVersions.identity(first,PhotoRequests.THUMB_SIZE,PhotoRequests.THUMB_SIZE,true);
            show(context,image,first);
            awaitColor(image,Color.RED);
            assertBitmapSize(image,256,256);
            waitForVersion(disk,identity,101L);
            awaitThumbnailCommit(context,first);

            bytes.set(null);
            show(context,image,new PhotoRequests.Photo(key,e,102));
            awaitColor(image,Color.RED);
            assertEquals(Long.valueOf(101),disk.find(identity));

            bytes.set(UiImageFixture.png(Color.GREEN,8192,96));
            var refreshed = new PhotoRequests.Photo(key,e,103);
            show(context,image,refreshed);
            awaitColor(image,Color.GREEN);
            waitForVersion(disk,identity,103L);
            awaitThumbnailCommit(context,refreshed);
            bytes.set(null);
            show(context,image,new PhotoRequests.Photo(key,e,104));
            awaitColor(image,Color.GREEN);

            // A full-size render keeps small sources at their actual pixel count even in a large viewport.
            bytes.set(UiImageFixture.png(Color.BLUE,640,480));
            PhotoRequests.Photo full = new PhotoRequests.Photo(key,e,105);
            int[] dimensions = PhotoRequests.displaySize(1600,1100,Runtime.getRuntime().maxMemory());
            String fullIdentity = PreviewVersions.identity(full,dimensions[0],dimensions[1],false);
            showFull(context,image,full);
            awaitColor(image,Color.BLUE);
            assertBitmapSize(image,640,480);
            waitForVersion(disk,fullIdentity,105L);
            bytes.set(null);
            showFull(context,image,new PhotoRequests.Photo(key,e,106));
            awaitColor(image,Color.BLUE);
            assertBitmapSize(image,640,480);
        } finally {
            onMain(() -> { if (image.get() != null) Glide.with(context).clear(image.get()); });
        }
    }
    @Test public void thumbnailDecodeBoundsCoverBothPanoramaAxesAndKeepOrdinaryFraming() {
        for (int[] dims : new int[][]{{8192,96},{96,8192},{24000,50},{50,24000}}) {
            float scale=PhotoRequests.ThumbDecode.INSTANCE.getScaleFactor(dims[0],dims[1],256,256);
            assertTrue(scale > 0 && scale <= 1);
            assertEquals(1024f, Math.max(dims[0],dims[1])*scale,.1f);
        }
        assertEquals(256f/480f,PhotoRequests.ThumbDecode.INSTANCE.getScaleFactor(640,480,256,256),.0001f);
        assertEquals(1f,PhotoRequests.ThumbDecode.INSTANCE.getScaleFactor(32,32,256,256),.0001f);
    }

    private static void awaitThumbnailCommit(Context context, PhotoRequests.Photo photo) {
        int size = PhotoRequests.THUMB_SIZE;
        long deadline = SystemClock.uptimeMillis() + 6000;
        do {
            FutureTarget<Drawable> probe = Glide.with(context).load(photo)
                    .override(size,size).optionalCenterCrop().downsample(PhotoRequests.ThumbDecode.INSTANCE)
                    .skipMemoryCache(true).onlyRetrieveFromCache(true).submit(size,size);
            try {
                probe.get(2,TimeUnit.SECONDS);
                return;
            } catch (ExecutionException | TimeoutException pending) {
                // The version callback can precede Glide's deferred disk write.
                SystemClock.sleep(45);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new AssertionError(interrupted);
            } finally {
                Glide.with(context).clear(probe);
            }
        } while (SystemClock.uptimeMillis() < deadline);
        fail("Thumbnail generation did not reach the disk cache");
    }

    private static void show(Context context,AtomicReference<ImageView> image,PhotoRequests.Photo photo) {
        onMain(() -> {
            if (image.get() != null) Glide.with(context).clear(image.get());
            Glide.get(context).clearMemory();
            image.set(new ImageView(context));
            PhotoRequests.thumbnail(Glide.with(context),photo).into(image.get());
        });
    }
    private static void showFull(Context context,AtomicReference<ImageView> image,PhotoRequests.Photo photo) {
        onMain(() -> {
            if (image.get() != null) Glide.with(context).clear(image.get());
            Glide.get(context).clearMemory();
            image.set(new ImageView(context));
            PhotoRequests.full(Glide.with(context),photo,image.get(),1600,1100,null);
        });
    }
    private static void assertBitmapSize(AtomicReference<ImageView> image, int w, int h) {
        onMain(() -> {
            Bitmap bitmap=((BitmapDrawable)image.get().getDrawable()).getBitmap();
            assertEquals(w, bitmap.getWidth());
            assertEquals(h, bitmap.getHeight());
        });
    }
    private static void awaitColor(AtomicReference<ImageView> image,int color) {
        long end = SystemClock.uptimeMillis() + 6000;
        boolean[] match = {false};
        while (SystemClock.uptimeMillis() < end) {
            onMain(() -> {
                if (!(image.get().getDrawable() instanceof BitmapDrawable)) return;
                Bitmap b = ((BitmapDrawable)image.get().getDrawable()).getBitmap();
                Bitmap copy = b.copy(Bitmap.Config.ARGB_8888,false);
                int actual = copy.getPixel(copy.getWidth()/2,copy.getHeight()/2);
                match[0] = Math.abs(Color.red(actual)-Color.red(color)) <= 4
                    && Math.abs(Color.green(actual)-Color.green(color)) <= 4
                    && Math.abs(Color.blue(actual)-Color.blue(color)) <= 4;
                copy.recycle();
            });
            if (match[0]) return;
            SystemClock.sleep(30);
        }
        fail("Cached or refreshed image did not reach the target");
    }
    private static void waitForVersion(PreviewVersions disk,String id,long generation) {
        long end = SystemClock.uptimeMillis() + 6000;
        while (SystemClock.uptimeMillis() < end) {
            if (Long.valueOf(generation).equals(disk.find(id))) return;
            SystemClock.sleep(25);
        }
        fail("Successful rendition was not recorded");
    }
    private static void onMain(Runnable r) { InstrumentationRegistry.getInstrumentation().runOnMainSync(r); }
}
