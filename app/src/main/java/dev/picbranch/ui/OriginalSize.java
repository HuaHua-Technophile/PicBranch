package dev.picbranch.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.ImageHeaderParserUtils;
import dev.picbranch.Catalog;
import dev.picbranch.core.Entry;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Only original-pixel rendering asks for header dimensions. Fixed slots bound local metadata. */
final class OriginalSize {
    interface Result { void received(int width,int height,boolean verified); }
    private static final class Job implements Runnable {
        final Runnable read, discarded;
        Job(Runnable read,Runnable discarded) { this.read=read; this.discarded=discarded; }
        public void run() { read.run(); }
    }
    private final Context context;
    private final Catalog catalog;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ThreadPoolExecutor worker=new ThreadPoolExecutor(1,1,15,TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(1));
    OriginalSize(Context c,Catalog catalog) { context=c.getApplicationContext(); this.catalog=catalog; }

    void read(String key, Entry entry, long generation, Result callback) {
        Job stale=(Job)worker.getQueue().poll();
        if (stale!=null) stale.discarded.run();
        worker.execute(new Job(() -> {
            boolean autoExif=new dev.picbranch.render.RenderOptions(context).exif();
            String identity=hash(new PhotoRequests.Photo(key,entry,0).signature+(autoExif?"":" raw"));
            String slot=identity.substring(0,2);
            SharedPreferences saved=context.getSharedPreferences("original-dimensions",Context.MODE_PRIVATE);
            String[] data=saved.getString(slot,"").split(" ");
            int width=0,height=0;
            long valid=entry.modified>0?0:generation;
            boolean hit=false;
            if (data.length==4 && identity.equals(data[0])) {
                try {
                    width=Integer.parseInt(data[2]); height=Integer.parseInt(data[3]);
                    hit=Long.parseLong(data[1])==valid;
                } catch (NumberFormatException ignored) { width=0; height=0; }
            }
            if (!hit) {
                try (InputStream in=catalog.open(key,entry.id)) {
                    int[] measured=measure(context,in,autoExif);
                    if (measured!=null) {
                        width=measured[0]; height=measured[1];
                        hit=true;
                        saved.edit().putString(slot,identity+" "+valid+" "+width+" "+height).apply();
                    }
                } catch (IOException | RuntimeException ignored) { /* Previously measured dimensions also work offline. */ }
            }
            int w=width,h=height;
            boolean verified=hit;
            if (!worker.isShutdown()) main.post(() -> callback.received(w,h,verified));
        },()->callback.received(-1,-1,false)));
    }
    static int[] measure(Context context, InputStream stream) throws IOException {
        return measure(context,stream,true);
    }
    static int[] measure(Context context, InputStream stream,boolean autoExif) throws IOException {
        BufferedInputStream in=new BufferedInputStream(stream);
        Glide glide=Glide.get(context);
        int orientation=autoExif?ImageHeaderParserUtils.getOrientation(glide.getRegistry().getImageHeaderParsers(),in,glide.getArrayPool()):1;
        BitmapFactory.Options bounds=new BitmapFactory.Options();
        bounds.inJustDecodeBounds=true;
        BitmapFactory.decodeStream(in,null,bounds);
        if (bounds.outWidth<=0 || bounds.outHeight<=0) return null;
        return orientation>=5 && orientation<=8 ? new int[]{bounds.outHeight,bounds.outWidth} : new int[]{bounds.outWidth,bounds.outHeight};
    }
    private static String hash(String value) {
        try {
            byte[] bytes=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder s=new StringBuilder(64);
            for (byte b:bytes) { s.append(Character.forDigit((b>>>4)&15,16)); s.append(Character.forDigit(b&15,16)); }
            return s.toString();
        } catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }
    void close() { worker.shutdownNow(); main.removeCallbacksAndMessages(null); }
}
