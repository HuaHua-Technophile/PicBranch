package dev.picbranch.ui;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.render.RenderOptions;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public final class ReaderTransformDeviceTest {
    @Rule public final DisplayPrefsRule prefs=new DisplayPrefsRule();

    @Test public void mirroredQuarterTurnsKeepMarkerAndZoomFocusOnScreen(){
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        instrumentation.runOnMainSync(()->{
            var context=instrumentation.getTargetContext();
            ZoomImage image=new ZoomImage(context);
            RenderOptions options=new RenderOptions(context);
            Bitmap source=Bitmap.createBitmap(160,80,Bitmap.Config.ARGB_8888);
            source.setDensity(context.getResources().getDisplayMetrics().densityDpi);
            source.eraseColor(Color.BLACK);
            for(int y=16;y<24;y++)for(int x=36;x<44;x++)source.setPixel(x,y,Color.RED);
            Bitmap frame=Bitmap.createBitmap(320,320,Bitmap.Config.ARGB_8888);
            image.layout(0,0,320,320);
            image.setImageBitmap(source);
            // Marker at a quarter of both axes on a non-square original.
            int[][] points={{80,120},{200,80},{240,200},{120,240}};
            for(int mirrors=0;mirrors<4;mirrors++){
                boolean x=(mirrors&1)!=0,y=(mirrors&2)!=0;
                options.set("flipX",x);
                options.set("flipY",y);
                image.applyOptions(options);
                int angle=0;
                for(int turn=0;turn<4;turn++){
                    String scenario="mirrors="+mirrors+" turn="+turn;
                    image.render("contain",angle,null);
                    frame.eraseColor(Color.BLACK);
                    image.draw(new Canvas(frame));
                    int[] expected=points[angle/90];
                    int px=x?320-expected[0]:expected[0],py=y?320-expected[1]:expected[1];
                    assertEquals(scenario,Color.RED,frame.getPixel(px,py));
                    Matrix inverse=new Matrix();
                    assertTrue(image.getImageMatrix().invert(inverse));
                    float[] focus={176,144};
                    inverse.mapPoints(focus);
                    image.zoomAt(.55f,.45f);
                    assertEquals(scenario,2.5f,image.snapshot()[0],.001f);
                    image.getImageMatrix().mapPoints(focus);
                    assertArrayEquals(scenario,new float[]{176,144},focus,.01f);
                    image.zoomAt(.55f,.45f);
                    assertArrayEquals(scenario,new float[]{1,0,0},image.snapshot(),.001f);
                    angle=ReaderTransform.rotate(angle,90,x,y);
                }
            }
            image.setImageDrawable(null);
            source.recycle();
            frame.recycle();
        });
    }
}
