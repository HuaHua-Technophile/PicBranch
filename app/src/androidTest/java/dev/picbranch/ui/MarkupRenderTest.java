package dev.picbranch.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import static dev.picbranch.ui.MarkupStroke.*;

/** Pure raster tests: no Activity, user photos, file writes, or screen input. */
@RunWith(AndroidJUnit4.class)
public class MarkupRenderTest {
    private static Bitmap source(int w,int h) {
        Bitmap image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        image.eraseColor(Color.BLUE);
        return image;
    }

    @Test public void eraserRestoresSourceAndStrokeDoesNotRetainMutableCoordinates(){
        float[] path={.1f,.5f,.9f,.5f};
        MarkupStroke ink=new MarkupStroke(Shape.PEN,Texture.NONE,.1f,Color.RED,path);
        Arrays.fill(path,0);
        MarkupStroke eraser=new MarkupStroke(Shape.PEN,Texture.ERASE,.18f,Color.RED,
                new float[]{.5f,.25f,.5f,.75f});
        for(int size:new int[]{100,500}){
            Bitmap b=source(2*size,size);
            MarkupBoard.render(b,new Canvas(b),Arrays.asList(ink,eraser));
            assertEquals(Color.BLUE,b.getPixel(size,size/2));
            assertEquals(Color.RED,b.getPixel(size/2,size/2));
            assertEquals(Color.BLUE,b.getPixel(0,0));
        }
    }

    @Test public void mosaicChangesOnlyStrokePixels(){
        for(Texture texture:Texture.values()){
            if(texture==Texture.NONE||texture==Texture.ERASE) continue;
            Bitmap b=source(240,120);
            b.setPixel(120,60,Color.RED);
            MarkupStroke mark=new MarkupStroke(Shape.PEN,texture,.4f,Color.BLACK,new float[]{.5f,.5f});
            MarkupBoard.render(b,new Canvas(b),Collections.singletonList(mark));
            assertEquals(texture.name(),Color.BLUE,b.getPixel(0,0));
            assertNotEquals(texture.name(),Color.RED,b.getPixel(120,60));
        }
    }

    @Test public void labelKeepsUnmarkedAreaAndNoOpIsEmpty(){
        Bitmap b=source(240,120);
        Bitmap original=source(240,120);
        for(String text:new String[]{"","A\nB"}){
            MarkupLabel label=new MarkupLabel(text,.5f,.5f,.1f,12,Color.WHITE,255,
                    MarkupLabel.Style.BUBBLE,true);
            label.apply(b);
            assertEquals(text.isEmpty(),b.sameAs(original));
            assertEquals(Color.BLUE,b.getPixel(0,0));
        }
    }

    @Test public void transparentStickerPreservesAspectAndLeavesOriginalPixelsVisible(){
        Bitmap image=source(200,100);
        Bitmap sticker=Bitmap.createBitmap(40,20,Bitmap.Config.ARGB_8888);
        sticker.eraseColor(Color.RED);
        sticker.setPixel(20,10,Color.TRANSPARENT);
        new MarkupLabel("",.5f,.5f,.4f,0,Color.WHITE,255,MarkupLabel.Style.PLAIN,false,sticker).apply(image);
        assertEquals(Color.BLUE,image.getPixel(100,50));
        assertEquals(Color.RED,image.getPixel(85,50));
        assertEquals(Color.BLUE,image.getPixel(100,35));
        assertEquals(Color.TRANSPARENT,sticker.getPixel(20,10));
    }
}
