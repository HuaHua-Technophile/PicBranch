package dev.picbranch.ui;

import static org.junit.Assert.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.FrameLayout;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.DeviceUi;
import dev.picbranch.MainActivity;
import dev.picbranch.render.PixelKernel;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.render.SoftwarePixels;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import org.junit.runner.RunWith;

/** PixelCopy exercises the production ZoomImage drawing code on a real hardware window. */
@RunWith(AndroidJUnit4.class)
public final class RenderDeviceTest {
    private static final int SIDE=144;
    private static final int[] RAMP={7,10,7,165,39,196,87,120,225,64,192,9};
    @Test public void interruptingViewportFadeDoesNotBringBackTheMap()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(new Intent(app,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
            screen.onActivity(a->{
                float dp=a.getResources().getDisplayMetrics().density;
                int side=Math.round(160*dp);
                ZoomImage image=new ZoomImage(a);
                ((FrameLayout)a.findViewById(android.R.id.content)).addView(image,side,side);
                image.layout(0,0,side,side);
                Bitmap green=Bitmap.createBitmap(8,8,Bitmap.Config.ARGB_8888);
                green.eraseColor(Color.GREEN);
                image.setImageBitmap(green);
                image.restore(new float[]{2,0,0});
                Bitmap frame=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888);
                Canvas canvas=new Canvas(frame);
                int x=side-Math.round(18*dp),y=Math.round(18*dp);
                long down=SystemClock.uptimeMillis(),time=down;
                for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP}){
                    MotionEvent event=MotionEvent.obtain(down,time,action,
                            action==MotionEvent.ACTION_DOWN?80*dp:48*dp,80*dp,0);
                    time+=10;
                    image.onTouchEvent(event);
                    event.recycle();
                    image.draw(canvas);
                    if(action==MotionEvent.ACTION_MOVE)assertNotEquals(frame.getPixel(side/2,side/2),frame.getPixel(x,y));
                }
                assertEquals(android.animation.ValueAnimator.areAnimatorsEnabled(),frame.getPixel(x,y)!=frame.getPixel(side/2,side/2));
                image.readerMotion(true);
                image.readerMotion(false);
                image.draw(canvas);
                assertEquals(frame.getPixel(side/2,side/2),frame.getPixel(x,y));
            });
        }
    }
    @Test public void backdropAlphaKernelGammaAndInitialAnchor()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String prefix="render-probe-"+UUID.randomUUID();
        Context fixture=new ContextWrapper(app){
            @Override public Context getApplicationContext(){return this;}
            @Override public SharedPreferences getSharedPreferences(String n,int m){return app.getSharedPreferences(prefix+n,m);}
        };
        RenderOptions o=new RenderOptions(fixture);ZoomImage[] image={null};
        Bitmap grid=Bitmap.createBitmap(12,12,Bitmap.Config.ARGB_8888);
        int[] rgb=new int[144];for(int i=0;i<144;i++)rgb[i]=Color.rgb(RAMP[i%12],RAMP[i%12],RAMP[i%12]);
        grid.setPixels(rgb,0,12,0,0,12,12);grid.setDensity(Bitmap.DENSITY_NONE);
        Bitmap logo=Bitmap.createBitmap(12,6,Bitmap.Config.ARGB_8888);
        for(int y=0;y<6;y++)for(int x=2;x<12;x++)logo.setPixel(x,y,Color.rgb(72,120,180));
        logo.setDensity(Bitmap.DENSITY_NONE);
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(new Intent(app,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
            screen.onActivity(a->{ZoomImage v=new ZoomImage(a);image[0]=v;
                ((FrameLayout)a.findViewById(android.R.id.content)).addView(v,new FrameLayout.LayoutParams(SIDE,SIDE,Gravity.CENTER));
                v.setImageBitmap(grid);v.render("contain",0,null,o);});
            for(int radius=1;radius<=3;radius++){
                final int kernel=radius;
                o.set("sampling",new String[]{"linear","cubic","lanczos"}[radius-1]);screen.onActivity(a->image[0].render("contain",0,null,o));
                inspect(screen,image[0],"kernel "+kernel,b->{
                    int worst=0;
                    for(int x=11;x<SIDE-12;x+=3){
                        int expected=PixelKernel.sample(rgb,12,12,(x+.5f)/12-.5f,6,kernel)&255;
                        worst=Math.max(worst,Math.abs(expected-Color.red(b.getPixel(x,72))));
                    }
                    return worst<=5;
                });
            }
            // Exercise the old-API reconstruction path on the same device with a software
            // layer and a worker-owned snapshot. Physical API26–32 performance is a separate run.
            SoftwarePixels.prepare(grid);
            o.set("sampling","cubic");
            screen.onActivity(a->{image[0].setLayerType(View.LAYER_TYPE_SOFTWARE,null);image[0].render("contain",0,null,o);});
            inspect(screen,image[0],"software viewport cubic",b->{
                for(int x=11;x<SIDE-12;x+=3)if(Math.abs((PixelKernel.sample(rgb,12,12,(x+.5f)/12-.5f,6,2)&255)
                        -Color.red(b.getPixel(x,72)))>5)return false;
                return true;
            });
            screen.onActivity(a->image[0].setLayerType(View.LAYER_TYPE_NONE,null));
            o.set("sampling","linear");o.set("background","custom");o.set("color",0xff820ec2);
            o.set("transparency","white");
            screen.onActivity(a->{image[0].setImageBitmap(logo);image[0].render("contain",0,null,o);});
            inspect(screen,image[0],"background and transparency",b->close(b.getPixel(2,2),0xff820ec2)
                    && close(b.getPixel(5,72),Color.WHITE) && close(b.getPixel(90,72),0xff4878b4));
            o.set("transparency","black");o.set("background","auto");o.set("gamma",200);
            screen.onActivity(a->image[0].render("contain",0,null,o));
            inspect(screen,image[0],"dominant color and nonlinear gamma",b->close(b.getPixel(2,2),0xff4878b4)
                    && close(b.getPixel(4,72),Color.BLACK) && close(b.getPixel(90,72),0xff87afd6));
            screen.onActivity(a->image[0].readerMotion(true));
            inspect(screen,image[0],"native reader drawing during motion",b->close(b.getPixel(2,2),0xff4878b4)
                    && close(b.getPixel(4,72),Color.BLACK) && close(b.getPixel(90,72),0xff4878b4));
            screen.onActivity(a->image[0].readerMotion(false));
            inspect(screen,image[0],"nonlinear gamma restores when motion ends",b->close(b.getPixel(90,72),0xff87afd6));
            o.set("filter","light");
            screen.onActivity(a->image[0].render("contain",0,null,o));
            inspect(screen,image[0],"filter only",b->close(b.getPixel(90,72),0xffa0c0df));
            o.set("gamma",100);
            screen.onActivity(a->image[0].render("contain",0,null,o));
            inspect(screen,image[0],"gamma only",b->close(b.getPixel(90,72),0xff6591c3));
            o.set("filter","none");
            o.set("background","blur");o.set("flipX",true);
            screen.onActivity(a->image[0].render("contain",0,null,o));
            inspect(screen,image[0],"mirror and blurred paper",b->close(b.getPixel(138,72),Color.BLACK)
                    && close(b.getPixel(25,72),0xff4878b4) && Color.blue(b.getPixel(120,4))>120);
            o.set("flipX",false);o.set("fixedScale",true);o.set("zoom",200);o.set("fixedPosition",true);o.set("anchor",8);
            screen.onActivity(a->{image[0].setImageBitmap(grid);image[0].render("contain",0,null,o);
                RectF rect=new RectF(0,0,image[0].getDrawable().getIntrinsicWidth(),image[0].getDrawable().getIntrinsicHeight());
                image[0].getImageMatrix().mapRect(rect);assertEquals(288,rect.width(),.5f);
                assertEquals(144,rect.right,.5f);assertEquals(144,rect.bottom,.5f);});
        }finally{
            app.deleteSharedPreferences(prefix+"picture-render");app.deleteSharedPreferences(prefix+"display-preferences");
            app.deleteSharedPreferences(prefix+"image-rotations");SoftwarePixels.release(grid);grid.recycle();logo.recycle();
        }
    }
    private static boolean close(int actual,int expected){
        return Math.abs(Color.red(actual)-Color.red(expected))<=5 && Math.abs(Color.green(actual)-Color.green(expected))<=5
                && Math.abs(Color.blue(actual)-Color.blue(expected))<=5;
    }
    private interface Check{boolean pass(Bitmap captured);}
    private static void inspect(ActivityScenario<MainActivity> screen,ZoomImage view,String stage,Check condition)throws Exception{
        long until=SystemClock.uptimeMillis()+6000;String last="";
        do{
            Bitmap shot=Bitmap.createBitmap(SIDE,SIDE,Bitmap.Config.ARGB_8888);CountDownLatch done=new CountDownLatch(1);
            int[] status={-1};
            screen.onActivity(a->{if(view.getWidth()!=SIDE || !view.isShown()){done.countDown();return;}
                int[] p=new int[2];view.getLocationInWindow(p);
                PixelCopy.request(a.getWindow(),new Rect(p[0],p[1],p[0]+SIDE,p[1]+SIDE),shot,
                        k->{status[0]=k;done.countDown();},new Handler(Looper.getMainLooper()));});
            assertTrue(done.await(1500,TimeUnit.MILLISECONDS));
            boolean good=status[0]==PixelCopy.SUCCESS && condition.pass(shot);
            last="copy="+status[0]+", samples="+Integer.toHexString(shot.getPixel(2,2))+","+
                    Integer.toHexString(shot.getPixel(4,72))+","+Integer.toHexString(shot.getPixel(90,72));
            shot.recycle();if(good)return;SystemClock.sleep(45);
        }while(SystemClock.uptimeMillis()<until);
        fail(stage+" "+last);
    }
}
