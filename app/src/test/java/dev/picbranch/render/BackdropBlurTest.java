package dev.picbranch.render;

import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.assertArrayEquals;

public class BackdropBlurTest {
    @Test public void matchesDirectFiveByFiveReferenceAndPreservesSource(){
        Random random=new Random(8497);
        for(int w:new int[]{1,2,3,8,36})for(int h:new int[]{1,2,5,27,36}){
            int[] input=new int[w*h];
            for(int i=0;i<input.length;i++)input[i]=random.nextInt()|0xff000000;
            int[] preserved=input.clone(),expected=input.clone();
            for(int pass=0;pass<3;pass++){
                int[] out=new int[input.length];
                for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                    int r=0,g=0,b=0;
                    for(int j=-2;j<=2;j++)for(int i=-2;i<=2;i++){
                        int argb=expected[Math.max(0,Math.min(h-1,y+j))*w+Math.max(0,Math.min(w-1,x+i))];
                        r+=argb>>>16&255;g+=argb>>>8&255;b+=argb&255;
                    }
                    out[y*w+x]=0xff000000|(r/25<<16)|(g/25<<8)|b/25;
                }
                expected=out;
            }
            assertArrayEquals(expected,BackdropBlur.apply(input,w,h));
            assertArrayEquals(preserved,input);
        }
    }
}
