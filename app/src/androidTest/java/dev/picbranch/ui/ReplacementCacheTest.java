package dev.picbranch.ui;

import static org.junit.Assert.*;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.FutureTarget;
import dev.picbranch.PhotoEpochs;
import dev.picbranch.core.Entry;
import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ReplacementCacheTest {
    @Test public void deleteAndReplaceWithIdenticalMetadataLoadsNewPixels()throws Exception{
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        File f=File.createTempFile("replace-image",".png",c.getCacheDir());
        String key="replace."+UUID.randomUUID(),id=f.getName();long time=1_670_000_000_000L;
        byte[] red=UiImageFixture.png(Color.RED,24,16),green=UiImageFixture.png(Color.GREEN,24,16);
        int size=Math.max(red.length,green.length);
        try{
            Files.write(f.toPath(),Arrays.copyOf(red,size));assertTrue(f.setLastModified(time));
            Entry same=new Entry(id,id,"image/png",false,f.length(),f.lastModified());
            UiImageFixture.install(c,key,f);
            assertColor(c,key,same,Color.RED,false);clearMemory(c);
            assertColor(c,key,same,Color.RED,true);clearMemory(c);
            Files.delete(f.toPath());
            new PhotoEpochs(c).removed(key,id);
            Files.write(f.toPath(),Arrays.copyOf(green,size));assertTrue(f.setLastModified(time));
            assertEquals(same.size,f.length());assertEquals(same.modified,f.lastModified());
            assertColor(c,key,same,Color.GREEN,false);clearMemory(c);
            assertColor(c,key,same,Color.GREEN,true);
        }finally{Files.deleteIfExists(f.toPath());}
    }
    @Test public void externalEditWithNewChangeStampReplacesSameSizeCachedImage()throws Exception{
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        File f=File.createTempFile("changed-image",".png",c.getCacheDir());
        String key="changed."+UUID.randomUUID(),id=f.getName();
        long time=1_670_000_000_000L;
        byte[] red=UiImageFixture.png(Color.RED,24,16),green=UiImageFixture.png(Color.GREEN,24,16);
        int size=Math.max(red.length,green.length);
        try{
            Files.write(f.toPath(),Arrays.copyOf(red,size));
            assertTrue(f.setLastModified(time));
            Entry first=new Entry(id,id,"image/png",false,f.length(),f.lastModified(),null,null,-1,-1,time);
            UiImageFixture.install(c,key,f);
            assertColor(c,key,first,Color.RED,false);
            clearMemory(c);
            assertColor(c,key,first,Color.RED,true);
            Files.write(f.toPath(),Arrays.copyOf(green,size));
            assertTrue(f.setLastModified(time));
            Entry next=new Entry(id,id,"image/png",false,f.length(),f.lastModified(),null,null,-1,-1,time+1);
            assertEquals(first.modified,next.modified);
            assertEquals(first.size,next.size);
            assertColor(c,key,next,Color.GREEN,false);
            clearMemory(c);
            assertColor(c,key,next,Color.GREEN,true);
        }finally{Files.deleteIfExists(f.toPath());}
    }

    @Test public void manualRefreshReplacesPixelsWithIdenticalFingerprint()throws Exception{
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        File f=File.createTempFile("changed-image",".png",c.getCacheDir());
        String key="changed."+UUID.randomUUID(),id=f.getName();
        long time=1_670_000_000_000L;
        byte[] red=UiImageFixture.png(Color.RED,24,16),green=UiImageFixture.png(Color.GREEN,24,16);
        int size=Math.max(red.length,green.length);
        try{
            Files.write(f.toPath(),Arrays.copyOf(red,size));
            assertTrue(f.setLastModified(time));
            Entry first=new Entry(id,id,"image/png",false,f.length(),f.lastModified(),null,null,-1,-1,time);
            UiImageFixture.install(c,key,f);
            assertColor(c,key,first,Color.RED,false);
            clearMemory(c);
            assertColor(c,key,first,Color.RED,true);
            Files.write(f.toPath(),Arrays.copyOf(green,size));
            assertTrue(f.setLastModified(time));
            Entry next=new Entry(id,id,"image/png",false,f.length(),f.lastModified(),null,null,-1,-1,time);
            PhotoEpochs epochs=new PhotoEpochs(c);
            long previous=epochs.get(key,id);
            epochs.refreshPixels(key);
            assertNotEquals(previous,epochs.get(key,id));
            assertEquals(first.modified,next.modified);
            assertEquals(first.size,next.size);
            assertColor(c,key,next,Color.GREEN,false);
            clearMemory(c);
            assertColor(c,key,next,Color.GREEN,true);
        }finally{Files.deleteIfExists(f.toPath());}
    }

    private static void clearMemory(Context c){
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->Glide.get(c).clearMemory());
    }
    private static void assertColor(Context c,String key,Entry file,int expected,boolean cached)throws Exception{
        long deadline=android.os.SystemClock.uptimeMillis()+4000;
        while(true){
            try{readColor(c,key,file,expected,cached);return;}
            catch(java.util.concurrent.ExecutionException failure){
                // A FutureTarget can deliver before Glide commits its deferred disk encode.
                // Every probe here is cache-only; a wrong pixel is immediately fatal.
                if(!cached || android.os.SystemClock.uptimeMillis()>=deadline)throw failure;
                android.os.SystemClock.sleep(40);
            }
        }
    }
    private static void readColor(Context c,String key,Entry file,int expected,boolean cached)throws Exception{
        FutureTarget<Drawable> req=PhotoRequests.thumbnail(Glide.with(c),new PhotoRequests.Photo(key,file,1))
                .onlyRetrieveFromCache(cached).submit(256,256);
        try{
            Bitmap b=((BitmapDrawable)req.get(6,TimeUnit.SECONDS)).getBitmap();
            Bitmap px=b.copy(Bitmap.Config.ARGB_8888,false);
            try{int p=px.getPixel(px.getWidth()/2,px.getHeight()/2);
                assertEquals(Color.red(expected),Color.red(p),4);assertEquals(Color.green(expected),Color.green(p),4);}
            finally{px.recycle();}
        }finally{Glide.with(c).clear(req);}
    }
}
