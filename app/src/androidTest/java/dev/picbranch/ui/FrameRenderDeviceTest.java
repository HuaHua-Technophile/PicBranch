package dev.picbranch.ui;

import android.graphics.Bitmap;
import android.graphics.Color;
import org.junit.Test;
import static org.junit.Assert.*;

public final class FrameRenderDeviceTest {
    @Test public void frameKeepsTheSourceAndFitsTheSpecifiedRatio() {
        Bitmap photo=Bitmap.createBitmap(120,60,Bitmap.Config.ARGB_8888);
        photo.eraseColor(Color.RED);
        var large=new FrameRender(0,0,12,0,0,100,80,0,"","",null);
        var dims=large.outputSize(new android.util.Size(6000,4000));
        assertTrue((long)dims.getWidth()*dims.getHeight()<=16_000_000L);
        for(int edge=0;edge<4;edge++) {
            FrameRender frame=new FrameRender(2,1,12,edge,0,100,80,0,"Camera","f/2",null);
            Bitmap out=frame.apply(photo);
            assertEquals(out.getWidth(),out.getHeight());
            assertEquals(Color.RED,out.getPixel(out.getWidth()/2,out.getHeight()/2));
            assertEquals(Color.WHITE,out.getPixel(0,0));
            assertFalse(photo.isRecycled());
            out.recycle();
        }
        photo.recycle();
    }

    @Test public void customWatermarkIsCenteredOnTheSelectedEdge() {
        Bitmap photo=Bitmap.createBitmap(400,400,Bitmap.Config.ARGB_8888);
        photo.eraseColor(Color.BLACK);
        Bitmap image=Bitmap.createBitmap(20,20,Bitmap.Config.ARGB_8888);
        image.eraseColor(Color.RED);
        FrameRender op=new FrameRender(1,0,0,0,0,100,85,1,"","",image);
        Bitmap out=op.apply(photo);
        assertEquals(Color.RED,out.getPixel(200,372));
        assertEquals(Color.BLACK,out.getPixel(200,200));
        assertFalse(image.isRecycled());
        out.recycle();
        image.recycle();
    }
}
