package dev.picbranch.render;

import static org.junit.Assert.*;
import org.junit.Test;

public class PixelKernelTest {
    @Test public void cubicAndLanczosMatchReferenceReconstructionAtFractionalPositions(){
        int[] row={7,10,7,165,39,196,87,120,225,64,192,9};
        int[] pixels=new int[row.length];for(int i=0;i<row.length;i++)pixels[i]=0xff000000|row[i]*0x10101;
        boolean changedCubic=false,changedLanczos=false;
        for(int i=0;i<40;i++){
            float x=1+i*.21f;
            int linear=PixelKernel.sample(pixels,row.length,1,x,0,1)&255;
            for(int radius=1;radius<=3;radius++){
                double v=0,total=0;
                for(int k=(int)Math.floor(x)-radius+1;k<=(int)Math.floor(x)+radius;k++){
                    double z=Math.abs(k-x),weight;
                    if(radius==1)weight=Math.max(0,1-z);
                    else if(radius==2)weight=z<1?1-2.5*z*z+1.5*z*z*z:2-4*z+2.5*z*z-.5*z*z*z;
                    else weight=z<1e-7?1:Math.sin(Math.PI*z)/(Math.PI*z)*Math.sin(Math.PI*z/3)/(Math.PI*z/3);
                    v+=weight*row[Math.max(0,Math.min(row.length-1,k))];total+=weight;
                }
                int value=PixelKernel.sample(pixels,row.length,1,x,0,radius)&255;
                assertEquals(Math.max(0,Math.min(255,v/total)),value,1.5);
                if(radius==2 && Math.abs(linear-value)>3)changedCubic=true;
                if(radius==3 && Math.abs(linear-value)>3)changedLanczos=true;
            }
        }
        assertTrue(changedCubic && changedLanczos);
    }
    @Test public void transparentNeighborsDoNotProduceBlackBorders(){
        for(int radius=1;radius<=3;radius++){
            int argb=PixelKernel.sample(new int[]{0,0xffff0000},2,1,.5f,0,radius);
            assertEquals(255,argb>>16&255);assertEquals(128,argb>>>24,2);
        }
    }
    @Test public void gammaLightenAndSharpenHaveDifferentOutputs(){
        int mid=0xff505050;
        assertEquals(mid,PixelKernel.tone(mid,PixelKernel.toneTable(100,false)));
        assertTrue((PixelKernel.tone(mid,PixelKernel.toneTable(200,false))&255)>130);
        assertTrue((PixelKernel.tone(mid,PixelKernel.toneTable(100,true))&255)>80);
        assertTrue((PixelKernel.sharpen(mid,0xff000000,mid,mid,mid)&255)>80);
    }
}
