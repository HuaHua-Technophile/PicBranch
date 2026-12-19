package dev.picbranch.ui;

import org.junit.Test;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import static org.junit.Assert.*;

public class ToneToolsTest {
    private static ToneTools.Cube read(String source)throws IOException{
        return ToneTools.Cube.read(new ByteArrayInputStream(source.getBytes(StandardCharsets.UTF_8)));
    }

    @Test public void cubeUsesRedFastestAndInterpolatesAllAxes()throws IOException{
        ToneTools.Cube c=read("# red and blue swapped\nLUT_3D_SIZE 2\nDOMAIN_MIN 0 0 0\nDOMAIN_MAX 1 1 1\n"
                +"0 0 0\n0 0 1\n0 1 0\n0 1 1\n1 0 0\n1 0 1\n1 1 0\n1 1 1\n");
        assertEquals(0x41543210,c.map(0x41103254,100));
        assertEquals(0x41323232,c.map(0x41103254,50));
        assertEquals(0x41ff00ff,c.map(0x41ff00ff,100));
    }

    @Test public void invalidCubeFailsClosed(){
        for(String s:new String[]{"LUT_3D_SIZE 66","LUT_3D_SIZE 1","LUT_3D_SIZE 2\n0 0 0","LUT_3D_SIZE 2\nNaN 0 0",
                "LUT_3D_SIZE 2\n"+"0 0 0\n".repeat(9),"LUT_3D_SIZE 2\nDOMAIN_MIN 1 2 3","LUT_1D_SIZE 3"})
            assertThrows(IOException.class,()->read(s));
    }

    @Test public void curveInterpolatesAndSnapshotsBothControls(){
        int[][] curves=new int[4][256];
        for(int[] curve:curves)ToneTools.resetCurve(curve);
        curves[1][100]=150;
        int[] values=new int[54];
        ToneTools.Recipe op=new ToneTools.Recipe(values,curves);
        ToneTools.resetCurve(curves[1]);
        values[2]=100;
        assertEquals(0x804b0055,op.pixel(0x80000000,50,0,85,0,0,0));
    }

    @Test public void hslBandsAreIndependentAndNeutralPixelsStayNeutral(){
        int[] values=new int[54];
        values[30]=-100;
        ToneTools.Recipe op=new ToneTools.Recipe(values,null);
        assertEquals(0xff808080,op.pixel(-1,255,0,0,0,0,0));
        assertEquals(0xff00ff00,op.pixel(-1,0,255,0,0,0,0));
        assertEquals(0xff646464,op.pixel(-1,100,100,100,0,0,0));
    }

    @Test public void allGradesRespectZeroStrengthAndPreserveAlpha(){
        for(int i=0;i<152;i++){
            assertEquals(0x15ca0582,ToneTools.profile(i,0).pixel(0x15000000,202,5,130,1,2,3));
            assertEquals(0x15,ToneTools.profile(i,100).pixel(0x15000000,202,5,130,1,2,3)>>>24);
        }
        assertEquals(0xff35fa7d,ToneTools.profile(109,100).pixel(-1,202,5,130,1,2,3));
    }
}
