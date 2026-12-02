package dev.picbranch.render;

import android.graphics.Bitmap;
import java.util.WeakHashMap;

/** Associate immutable CPU samples with a Glide-owned decode, without borrowing its live bitmap on a worker. */
public final class SoftwarePixels {
    static final class Data {
        final int width,height;
        final int[] argb;
        Data(int width,int height,int[] argb){this.width=width;this.height=height;this.argb=argb;}
    }
    private static final WeakHashMap<Bitmap,Data> samples=new WeakHashMap<>();
    private SoftwarePixels(){}

    /** The decoder calls this away from the UI thread, before publishing the resource. */
    public static int prepare(Bitmap bitmap){
        double budget=Math.min(1_000_000d,Runtime.getRuntime().maxMemory()/192d);
        double factor=Math.min(1,Math.sqrt(budget/(bitmap.getWidth()*(double)bitmap.getHeight())));
        int w=Math.max(1,(int)(bitmap.getWidth()*factor)),h=Math.max(1,(int)(bitmap.getHeight()*factor));
        Data data=new Data(w,h,BitmapSamples.snapshot(bitmap,w,h));
        synchronized(samples){samples.put(bitmap,data);}
        return data.argb.length*4;
    }
    static Data find(Bitmap bitmap){synchronized(samples){return samples.get(bitmap);}}
    public static void release(Bitmap bitmap){synchronized(samples){samples.remove(bitmap);}}
}
