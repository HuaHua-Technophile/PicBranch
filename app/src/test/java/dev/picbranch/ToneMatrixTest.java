package dev.picbranch;

import static org.junit.Assert.*;
import org.junit.Test;

public class ToneMatrixTest {
    private static int[] pixel(float[] m,int r,int g,int b,int a) {
        int[] input={r,g,b,a}, output=new int[4];
        for (int row=0; row<4; row++) {
            float value=m[row*5+4];
            for (int ch=0; ch<4; ch++) value+=m[row*5+ch]*input[ch];
            output[row]=Math.max(0,Math.min(255,Math.round(value)));
        }
        return output;
    }
    @Test public void originalInverseAndBrightnessPreserveAlpha() {
        assertArrayEquals(new int[]{10,20,30,40},pixel(ToneMatrix.of(0,0,false,false),10,20,30,40));
        assertArrayEquals(new int[]{245,235,225,40},pixel(ToneMatrix.of(0,0,true,false),10,20,30,40));
        assertArrayEquals(new int[]{0,0,0,123},pixel(ToneMatrix.of(0,-100,false,false),36,97,255,123));
        assertArrayEquals(new int[]{255,255,255,0},pixel(ToneMatrix.of(0,100,false,false),0,12,255,0));
    }
    @Test public void grayscaleUsesLuminanceAndComposesWithNegative() {
        assertArrayEquals(new int[]{54,54,54,255},pixel(ToneMatrix.of(0,0,false,true),255,0,0,255));
        assertArrayEquals(new int[]{201,201,201,63},pixel(ToneMatrix.of(88,0,true,true),255,0,0,63));
    }
    @Test public void hueQuarterTurnFollowsRotationAndKeepsNeutralGray() {
        assertArrayEquals(new int[]{0,91,0,210},pixel(ToneMatrix.of(90,0,false,false),255,0,0,210));
        for (int h : new int[]{-180,-90,-23,60,115,180}) {
            assertArrayEquals(new int[]{87,87,87,126},pixel(ToneMatrix.of(h,0,false,false),87,87,87,126));
        }
    }
}
