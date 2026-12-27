package dev.picbranch.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.MotionEvent;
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
    @Test public void opaqueMaskCoversFractionalEdgesAtPreviewAndExportScale(){
        for(int scale:new int[]{1,4}){
            Bitmap b=source(120*scale,80*scale);
            b.setPixel(60*scale,40*scale,Color.TRANSPARENT);
            var mask=new MarkupStroke(Shape.FILL,Texture.BLACK,.3f,Color.TRANSPARENT,
                    new float[]{.743f,.741f,.253f,.257f});
            assertNull(MarkupStroke.shader(b,Texture.BLACK,.3f));
            MarkupBoard.render(b,new Canvas(b),Collections.singletonList(mask));
            int left=(int)Math.floor(.253f*b.getWidth()),right=(int)Math.ceil(.743f*b.getWidth());
            int top=(int)Math.floor(.257f*b.getHeight()),bottom=(int)Math.ceil(.741f*b.getHeight());
            for(int y=0;y<b.getHeight();y++)for(int x=0;x<b.getWidth();x++)
                assertEquals(x>=left && x<right && y>=top && y<bottom?Color.BLACK:Color.BLUE,b.getPixel(x,y));
            b.recycle();
        }
    }

    private static void touch(MarkupBoard board,int action,float x,float y){
        MotionEvent event=MotionEvent.obtain(0,1,action,x,y,0);
        try{assertTrue(board.onTouchEvent(event));}finally{event.recycle();}
    }

    @Test public void maskPreviewMatchesReplayAndCancelledMovesKeepRedo(){
        var runner=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation();
        var app=runner.getTargetContext();
        assertEquals("dev.picbranch.audit",app.getPackageName());
        dev.picbranch.DeviceUi.verifiedDisplay();
        runner.runOnMainSync(()->{
            Bitmap original=source(160,80);
            var board=new MarkupBoard(app,()->original);
            new android.widget.FrameLayout(app).addView(board);
            board.layout(0,0,160,80);
            board.changed=()->{};
            board.shape=Shape.FILL;board.texture=Texture.BLACK;
            touch(board,MotionEvent.ACTION_DOWN,119.25f,59.25f);
            touch(board,MotionEvent.ACTION_MOVE,40.75f,20.75f);
            Bitmap preview=source(160,80);
            board.draw(new Canvas(preview));
            assertEquals(Color.BLACK,preview.getPixel(40,20));
            touch(board,MotionEvent.ACTION_UP,40.75f,20.75f);
            EditorOp snapshot=board.snapshot();
            assertTrue(preview.sameAs(snapshot.apply(source(160,80))));
            assertTrue(board.canUndo());
            board.step(-1);
            for(int cancel:new int[]{MotionEvent.ACTION_CANCEL,MotionEvent.ACTION_POINTER_DOWN}){
                touch(board,MotionEvent.ACTION_DOWN,0,0);
                touch(board,MotionEvent.ACTION_MOVE,150,75);
                touch(board,cancel,150,75);
                touch(board,MotionEvent.ACTION_UP,150,75);
                assertFalse(board.canUndo());assertTrue(board.canRedo());
                assertTrue(original.sameAs(board.snapshot().apply(source(160,80))));
            }
            touch(board,MotionEvent.ACTION_DOWN,80,20);
            touch(board,MotionEvent.ACTION_UP,80,55);
            assertTrue(board.canRedo());
            board.step(1);
            assertTrue(preview.sameAs(board.snapshot().apply(source(160,80))));
            assertEquals(Color.BLUE,original.getPixel(40,20));
            Bitmap export=snapshot.apply(source(320,160));
            assertEquals(Color.BLACK,export.getPixel(80,40));
            assertEquals(Color.BLACK,export.getPixel(239,119));
            assertEquals(Color.BLUE,export.getPixel(240,120));
        });
    }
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
