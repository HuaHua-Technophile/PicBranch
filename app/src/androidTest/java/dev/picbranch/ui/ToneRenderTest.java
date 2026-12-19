package dev.picbranch.ui;

import android.graphics.Bitmap;
import android.graphics.Color;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ToneRenderTest {
    @Test public void allLocalGradesRespectIntensityAndTransparency(){
        int[] colors={Color.RED,Color.GREEN,Color.BLUE,Color.GRAY,0xffa3b641,0x80112233};
        Bitmap base=Bitmap.createBitmap(colors,3,2,Bitmap.Config.ARGB_8888);
        for(int id=0;id<152;id++){
            Bitmap sample=base.copy(Bitmap.Config.ARGB_8888,true);
            ToneTools.profile(id,0).apply(sample);
            assertTrue("zero "+id,base.sameAs(sample));
            ToneTools.profile(id,100).apply(sample);
            assertFalse("full "+id,base.sameAs(sample));
            assertEquals(128,Color.alpha(sample.getPixel(2,1)));
            if(id==109)assertEquals(Color.CYAN,sample.getPixel(0,0));
        }
    }

    @Test public void releaseAndPreviewUseSameMasterCurve(){
        int[][] curves=new int[4][256];
        for(int[] curve:curves)ToneTools.resetCurve(curve);
        curves[0][64]=140;
        ToneTools.Recipe op=new ToneTools.Recipe(new int[54],curves);
        for(int size:new int[]{1,40,500}){
            Bitmap b=Bitmap.createBitmap(size,2*size,Bitmap.Config.ARGB_8888);
            b.eraseColor(0xff404040);
            op.apply(b);
            assertEquals(0xff8c8c8c,b.getPixel(size-1,2*size-1));
        }
    }

    @Test public void noiseReductionSamplesOriginalRows(){
        Bitmap b=Bitmap.createBitmap(new int[]{Color.BLACK,Color.WHITE,Color.BLACK},1,3,Bitmap.Config.ARGB_8888)
                .copy(Bitmap.Config.ARGB_8888,true);
        int[] controls=new int[54];
        controls[20]=controls[21]=100;
        new ToneTools.Recipe(controls,null).apply(b);
        assertEquals(0xff404040,b.getPixel(0,0));
        assertEquals(0xff808080,b.getPixel(0,1));
        assertEquals(0xff404040,b.getPixel(0,2));
    }
}
