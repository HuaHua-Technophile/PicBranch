package dev.picbranch.ui;

import android.graphics.Bitmap;
import android.graphics.Color;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ToneRenderTest {
    // Baseline: 3ec522e Recipe.apply with neighbor and dispersion disabled. Keep the
    // original four rows, look-ahead read and pixel arithmetic for an equal-input comparison.
    private static void originalRows(Bitmap image,ToneTools.Recipe recipe){
        int w=image.getWidth(),h=image.getHeight();
        int[] prev=new int[w],row=new int[w],next=new int[w],out=new int[w];
        image.getPixels(row,0,w,0,0,w,1);
        System.arraycopy(row,0,prev,0,w);
        for(int y=0;y<h;y++){
            if(Thread.currentThread().isInterrupted())throw new java.util.concurrent.CancellationException();
            image.getPixels(next,0,w,0,Math.min(y+1,h-1),w,1);
            float dy=(y+.5f)*2/h-1;
            for(int x=0;x<w;x++){
                int c=row[x];
                float dx=(x+.5f)*2/w-1;
                out[x]=recipe.pixel(c,c>>>16&255,c>>>8&255,c&255,dx*dx+dy*dy,
                        x/recipe.grainSize,y/recipe.grainSize);
            }
            image.setPixels(out,0,w,0,y,w,1);
            int[] tmp=prev;prev=row;row=next;next=tmp;
        }
    }

    private static Bitmap pattern(int w,int h){
        Bitmap image=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        int[] pixels=new int[w];
        java.util.Random r=new java.util.Random(524);
        for(int y=0;y<h;y++){
            for(int x=0;x<w;x++)pixels[x]=r.nextInt() | (x%5==0?0:0xff000000);
            image.setPixels(pixels,0,w,0,y,w,1);
        }
        return image;
    }

    private static ToneTools.Recipe curveRecipe(){
        int[][] curves=new int[4][256];
        for(int[] curve:curves)ToneTools.resetCurve(curve);
        curves[0][100]=174;curves[1][41]=28;curves[2][109]=158;curves[3][194]=120;
        int[] settings=new int[54];
        settings[1]=-13;settings[3]=42;settings[14]=11;
        return new ToneTools.Recipe(settings,curves);
    }

    @Test public void lookupMatchesOriginalRowsAtBlockAndAlphaBoundaries(){
        for(int[] size:new int[][]{{1,1},{5,31},{197,32},{721,33},{2137,75}}){
            Bitmap reference=pattern(size[0],size[1]);
            Bitmap actual=reference.copy(Bitmap.Config.ARGB_8888,true);
            ToneTools.Recipe recipe=curveRecipe();
            assertTrue(recipe.lookupOnly);
            originalRows(reference,recipe);
            assertTrue(reference.sameAs(recipe.apply(actual)));
            reference.recycle();actual.recycle();
        }
        for(int i=0;i<53;i++){
            int[] parameters=new int[54];
            parameters[i]=15;
            assertEquals("control "+i,i==1||i==3||i==14,new ToneTools.Recipe(parameters,null).lookupOnly);
        }
    }

    @Test public void autoLightReplaysFrozenCurveAtPreviewAndOutputSizes(){
        int[] sample=new int[256];
        for(int i=0;i<sample.length;i++)sample[i]=0xff000000|(i/4)*0x010101;
        int[] curve=ToneAutoLight.curve(sample);
        ToneTools.Recipe recipe=new ToneTools.Recipe(new int[54],null,curve,100);
        assertTrue(recipe.lookupOnly);
        int expected=curve[32];
        assertTrue(expected>32);
        java.util.Arrays.fill(curve,0);
        for(int size:new int[]{64,641}){
            Bitmap image=pattern(size,size);
            image.setPixel(0,0,Color.TRANSPARENT);
            image.setPixel(1,1,0x80202020);
            image.setPixel(2,2,0xff202020);
            Bitmap reference=image.copy(Bitmap.Config.ARGB_8888,true);
            originalRows(reference,recipe);
            assertTrue(reference.sameAs(recipe.apply(image)));
            assertEquals(0,image.getPixel(0,0));
            assertEquals(128,Color.alpha(image.getPixel(1,1)));
            assertEquals(Color.rgb(expected,expected,expected),image.getPixel(2,2));
            image.recycle();reference.recycle();
        }
    }

    @Test public void compareFullResolutionLookupWithOriginalPixelLoop(){
        Bitmap base=pattern(1440,960);
        ToneTools.Recipe recipe=curveRecipe();
        long[] baseline=new long[7],fast=new long[7];
        for(int round=-2;round<7;round++){
            Bitmap original=base.copy(Bitmap.Config.ARGB_8888,true);
            Bitmap current=base.copy(Bitmap.Config.ARGB_8888,true);
            for(int turn=0;turn<2;turn++){
                boolean useFast=((round+turn)&1)==1;
                long start=System.nanoTime();
                if(useFast)recipe.apply(current);else originalRows(original,recipe);
                long took=System.nanoTime()-start;
                if(round>=0)(useFast?fast:baseline)[round]=took;
            }
            assertTrue("mismatched pixels at round "+round,original.sameAs(current));
            original.recycle();current.recycle();
        }
        base.recycle();
        java.util.Arrays.sort(baseline);java.util.Arrays.sort(fast);
        String stats="ToneLookup 1440x960 rounds=7 warmups=2 samePixels=true oldMedianUs="+baseline[3]/1000
                +" lookupMedianUs="+fast[3]/1000+" oldMaxUs="+baseline[6]/1000+" lookupMaxUs="+fast[6]/1000;
        android.os.Bundle result=new android.os.Bundle();
        result.putString(android.app.Instrumentation.REPORT_KEY_STREAMRESULT,"\n"+stats+"\n");
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().sendStatus(2,result);
    }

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
