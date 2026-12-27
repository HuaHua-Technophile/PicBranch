package dev.picbranch.ui;

import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ToneAutoLightTest {
    private static int[] ramp(int base){
        int[] pixels=new int[128];
        for(int i=0;i<pixels.length;i++)pixels[i]=0xff000000|(base+i/2)*0x010101;
        return pixels;
    }

    @Test public void liftsDarkAndReducesBrightWhilePreservingEndpoints(){
        for(int base=0;base<=192;base++){
            int[] map=ToneAutoLight.curve(ramp(base));
            assertEquals(0,map[0]);
            assertEquals(255,map[255]);
            for(int i=1;i<256;i++)assertTrue(map[i]>=map[i-1]);
            if(base==0)assertTrue(map[32]>32);
            if(base==192)assertTrue(map[224]<224);
            if(base==96){assertTrue(map[100]<100);assertTrue(map[155]>155);}
        }
    }

    @Test public void transparencyAndFlatBackgroundsDoNotGenerateArtificialContrast(){
        int[] image=ramp(12),border=Arrays.copyOf(image,16384);
        Arrays.fill(border,image.length,border.length,0x00ffffff);
        assertArrayEquals(ToneAutoLight.curve(image),ToneAutoLight.curve(border));
        for(int color:new int[]{0,0xff010101,0x80808080,0xfffefefe}){
            Arrays.fill(border,color);
            int[] map=ToneAutoLight.curve(border);
            for(int i=0;i<256;i++)assertEquals(i,map[i]);
        }
    }

    @Test public void lowAlphaOutliersCarryProportionallyLessWeight(){
        int[] image=ramp(16),padded=Arrays.copyOf(image,256);
        Arrays.fill(padded,128,256,0x01ffffff);
        int[] weighted=ToneAutoLight.curve(padded);
        Arrays.fill(padded,128,256,0xffffffff);
        assertTrue(weighted[64]>ToneAutoLight.curve(padded)[64]);
    }
}
