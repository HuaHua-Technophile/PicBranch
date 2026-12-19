package dev.picbranch.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.Appearance;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.R;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public final class ZoomViewportDeviceTest {
    @Rule public final DisplayPrefsRule prefs=new DisplayPrefsRule();

    @Test public void originalFrameTracksDisplayedTopLeftAfterRotationAndMirroring(){
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        instrumentation.runOnMainSync(()->{
            var context=instrumentation.getTargetContext();
            RenderOptions options=new RenderOptions(context);
            options.basic.setFit("stretch");
            options.set("fixedScale",true);
            options.set("zoom",200);
            options.set("fixedPosition",true);
            options.set("anchor",0);
            ZoomViewportPreview preview=new ZoomViewportPreview(context,options,()->90);
            preview.layout(0,0,640,280);
            int accent=Appearance.color(context,R.color.pb_accent);
            Bitmap image=Bitmap.createBitmap(640,280,Bitmap.Config.ARGB_8888);
            int[] pixels=new int[320*280];
            for(int mirrors=0;mirrors<4;mirrors++){
                boolean flipX=(mirrors&1)!=0,flipY=(mirrors&2)!=0;
                options.set("flipX",flipX);
                options.set("flipY",flipY);
                image.eraseColor(0);
                preview.draw(new Canvas(image));
                image.getPixels(pixels,0,320,0,0,320,280);
                // Locate the frame by its stroke, without duplicating the preview's matrix math.
                int count=0,xSum=0,ySum=0;
                for(int i=0;i<pixels.length;i++)if(pixels[i]==accent){
                    count++;
                    xSum+=i%320;
                    ySum+=i/320;
                }
                assertTrue("No visible frame",count>100);
                // A clockwise turn moves the original bottom-left quadrant to the top left.
                assertEquals("Original right half",flipY,xSum>160*count);
                assertEquals("Original bottom half",!flipX,ySum>140*count);
            }
            image.recycle();
        });
    }
}
