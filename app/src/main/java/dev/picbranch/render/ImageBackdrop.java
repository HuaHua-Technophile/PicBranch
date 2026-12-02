package dev.picbranch.render;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import com.bumptech.glide.load.resource.gif.GifDrawable;

/** Draws a solid or image-derived fill behind an aspect-fitted picture. */
public final class ImageBackdrop {
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF bounds=new RectF();
    private Bitmap sampled, blurred;
    private int[] pixels;
    private int sampleWidth, sampleHeight, dominant, underlying;

    static Bitmap bitmap(Drawable drawable) {
        if(drawable instanceof BitmapDrawable bitmap)return bitmap.getBitmap();
        if(drawable instanceof GifDrawable gif)return gif.getFirstFrame();
        return null;
    }

    public void clear() {
        sampled=null;
        blurred=null;
        pixels=null;
    }

    public void draw(Canvas canvas,Drawable drawable,int width,int height,String mode,int fallback) {
        if(mode.equals("custom")){
            canvas.drawColor(fallback);
            return;
        }
        if(!mode.equals("auto") && !mode.equals("blur"))return;
        Bitmap bitmap=bitmap(drawable);
        if(bitmap==null || bitmap.isRecycled()){
            canvas.drawColor(fallback);
            return;
        }
        if(sampled!=bitmap || underlying!=fallback)sample(bitmap,fallback);
        if(!mode.equals("blur")){
            canvas.drawColor(dominant);
            return;
        }
        if(blurred==null)blurred=Bitmap.createBitmap(BackdropBlur.apply(pixels,sampleWidth,sampleHeight),
                sampleWidth,sampleHeight,Bitmap.Config.ARGB_8888);
        float scale=Math.max(width/(float)sampleWidth,height/(float)sampleHeight);
        float w=sampleWidth*scale,h=sampleHeight*scale;
        bounds.set((width-w)/2,(height-h)/2,(width+w)/2,(height+h)/2);
        canvas.drawBitmap(blurred,null,bounds,paint);
    }

    private void sample(Bitmap bitmap,int fallback) {
        int maxEdge=Math.max(bitmap.getWidth(),bitmap.getHeight());
        int w=Math.max(1,Math.round(36f*bitmap.getWidth()/maxEdge));
        int h=Math.max(1,Math.round(36f*bitmap.getHeight()/maxEdge));
        int[] px=BitmapSamples.snapshot(bitmap,w,h),bins=new int[512],rs=new int[512],gs=new int[512],bs=new int[512];
        int best=0;
        for(int i=0;i<px.length;i++){
            int color=px[i],a=Color.alpha(color);
            int r=(Color.red(color)*a+Color.red(fallback)*(255-a))/255;
            int g=(Color.green(color)*a+Color.green(fallback)*(255-a))/255;
            int blue=(Color.blue(color)*a+Color.blue(fallback)*(255-a))/255;
            px[i]=Color.rgb(r,g,blue);
            if(a<16)continue;
            int bin=(r>>>5)<<6|(g>>>5)<<3|(blue>>>5);
            bins[bin]++;rs[bin]+=r;gs[bin]+=g;bs[bin]+=blue;
            if(bins[bin]>bins[best])best=bin;
        }
        dominant=bins[best]==0?fallback:Color.rgb(rs[best]/bins[best],gs[best]/bins[best],bs[best]/bins[best]);
        pixels=px;sampleWidth=w;sampleHeight=h;blurred=null;sampled=bitmap;underlying=fallback;
    }
}
