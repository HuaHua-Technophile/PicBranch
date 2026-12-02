package dev.picbranch.render;

import android.graphics.Bitmap;

final class BitmapSamples {
    private BitmapSamples(){}
    /** Caller owns the pixels immediately, so Glide may safely release or pool the original. */
    static int[] snapshot(Bitmap source,int w,int h){
        Bitmap small=Bitmap.createScaledBitmap(source,w,h,true);
        Bitmap readable=small.getConfig()==Bitmap.Config.HARDWARE ? small.copy(Bitmap.Config.ARGB_8888,false):small;
        int[] pixels=new int[w*h];
        readable.getPixels(pixels,0,w,0,0,w,h);
        if(readable!=small)readable.recycle();
        if(small!=source)small.recycle();
        return pixels;
    }
}
