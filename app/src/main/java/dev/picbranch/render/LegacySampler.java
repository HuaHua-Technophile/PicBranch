package dev.picbranch.render;

import android.graphics.*;
import android.view.View;
import java.util.Arrays;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Settled viewports use a bounded worker on pre-AGSL devices. During motion the UI can draw bilinear immediately. */
final class LegacySampler {
    private static final ThreadPoolExecutor WORKER=new ThreadPoolExecutor(1,1,10,TimeUnit.SECONDS,new LinkedBlockingQueue<>());
    private final View view;
    private volatile int epoch;
    private Bitmap source, frame;
    private int[] sourcePixels;
    private int sourceW,sourceH;
    private final RectF destination=new RectF();
    private final float[] previous=new float[9], current=new float[9];
    private int lastGamma=-1, lastRadius;
    private String lastFilter;
    private Runnable queued,start;
    LegacySampler(View view){this.view=view;}

    boolean draw(Canvas c,Bitmap b,Matrix pixelsToScreen,RectF bounds,int radius,int gamma,String filter,Paint paint){
        pixelsToScreen.getValues(current);
        if(source!=b || !Arrays.equals(previous,current) || !destination.equals(bounds) ||
                gamma!=lastGamma || radius!=lastRadius || !filter.equals(lastFilter)){
            cancel();
            if(source!=b){sourcePixels=null;source=b;}
            System.arraycopy(current,0,previous,0,9);
            frame=null;destination.set(bounds);lastGamma=gamma;lastRadius=radius;lastFilter=filter;
            Matrix inverse=new Matrix();if(!pixelsToScreen.invert(inverse))return false;
            int ticket=epoch;
            RectF rect=new RectF(bounds);
            start=()->{
                start=null;
                if(ticket!=epoch || source!=b || b.isRecycled() || !view.isAttachedToWindow())return;
                if(sourcePixels==null){
                    SoftwarePixels.Data prepared=SoftwarePixels.find(b);
                    if(prepared!=null){
                        sourceW=prepared.width;sourceH=prepared.height;sourcePixels=prepared.argb;
                    }else{
                        // A previous-generation preview may appear briefly before the requested
                        // software decode. Never perform a large readback on the UI thread.
                        float s=(float)Math.min(1,Math.sqrt(16_384d/(b.getWidth()*(double)b.getHeight())));
                        sourceW=Math.max(1,(int)(b.getWidth()*s));sourceH=Math.max(1,(int)(b.getHeight()*s));
                        sourcePixels=BitmapSamples.snapshot(b,sourceW,sourceH);
                    }
                }
                int[] data=sourcePixels;int sw=sourceW,sh=sourceH;
                float bx=sw/(float)b.getWidth(),by=sh/(float)b.getHeight();
                queued=()->render(ticket,data,sw,sh,bx,by,inverse,rect,radius,gamma,filter);
                WORKER.execute(queued);
            };
            view.postDelayed(start,65);
        }
        if(frame==null)return false;
        paint.setShader(null);c.drawBitmap(frame,null,destination,paint);return true;
    }
    private void render(int ticket,int[] data,int sw,int sh,float bx,float by,Matrix inverse,RectF rect,
                        int radius,int gamma,String filter){
        if(ticket!=epoch)return;
        double k=Math.min(1,Math.sqrt(640_000d/Math.max(1,rect.width()*rect.height())));
        int w=Math.max(1,(int)Math.ceil(rect.width()*k)),h=Math.max(1,(int)Math.ceil(rect.height()*k));
        int[] dst=new int[w*h],lut=PixelKernel.toneTable(gamma,!filter.equals("none"));
        float dx=rect.width()/w,dy=rect.height()/h;
        float[] p={rect.left+dx*.5f,rect.top+dy*.5f,rect.left+dx*1.5f,rect.top+dy*.5f,rect.left+dx*.5f,rect.top+dy*1.5f};
        inverse.mapPoints(p);
        float stepX=(p[2]-p[0])*bx,stepY=(p[3]-p[1])*by,rowX=(p[4]-p[0])*bx,rowY=(p[5]-p[1])*by;
        boolean sharpen=filter.equals("sharp");
        for(int y=0;y<h;y++){
            if(ticket!=epoch)return;
            float sx=p[0]*bx-.5f+y*rowX,sy=p[1]*by-.5f+y*rowY;
            for(int x=0;x<w;x++,sx+=stepX,sy+=stepY){
                int color=PixelKernel.sample(data,sw,sh,sx,sy,radius);
                if(sharpen){
                    int ix=Math.max(0,Math.min(sw-1,Math.round(sx))),iy=Math.max(0,Math.min(sh-1,Math.round(sy)));
                    color=PixelKernel.sharpen(color,data[iy*sw+Math.max(0,ix-1)],data[iy*sw+Math.min(sw-1,ix+1)],
                            data[Math.max(0,iy-1)*sw+ix],data[Math.min(sh-1,iy+1)*sw+ix]);
                }
                dst[y*w+x]=PixelKernel.tone(color,lut);
            }
        }
        if(ticket!=epoch)return;
        Bitmap result=Bitmap.createBitmap(dst,w,h,Bitmap.Config.ARGB_8888);
        view.post(()->{
            if(ticket==epoch){queued=null;frame=result;view.invalidate();}
            else result.recycle();
        });
    }
    void pause() {
        if(start==null && queued==null)return;
        cancel();
        // An unchanged viewport still needs a new request once it settles.
        lastGamma=-1;
    }
    private void cancel(){
        epoch++;
        if(start!=null){view.removeCallbacks(start);start=null;}
        if(queued!=null){WORKER.remove(queued);queued=null;}
    }
    void clear(){cancel();frame=null;source=null;sourcePixels=null;}
}
