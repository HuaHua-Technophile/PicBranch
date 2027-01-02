package dev.picbranch.ui;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public final class ReaderTransformTest {
    @Test public void turnsFollowScreenDirectionForEveryOrientation(){
        for(int mirrors=0;mirrors<4;mirrors++){
            boolean x=(mirrors&1)!=0,y=(mirrors&2)!=0;
            for(int angle=0;angle<360;angle+=90){
                for(int turn:new int[]{90,-90}){
                    int next=ReaderTransform.rotate(angle,turn,x,y);
                    // Follow the top-left corner clockwise through TL, TR, BR, BL.
                    int before=corner(angle,x,y);
                    assertEquals((before+(turn>0?1:3))%4,corner(next,x,y));
                    assertEquals(angle,ReaderTransform.rotate(next,-turn,x,y));
                }
            }
        }
    }

    @Test public void automaticTurnsOnlyWideImagesInPortraitWindows(){
        assertEquals(-90,ReaderTransform.automaticTurn(1,1080,2400,1920,1080));
        assertEquals(90,ReaderTransform.automaticTurn(2,1080,2400,1920,1080));
        assertEquals(0,ReaderTransform.automaticTurn(0,1080,2400,1920,1080));
        assertEquals(0,ReaderTransform.automaticTurn(1,2400,1080,1920,1080));
        assertEquals(0,ReaderTransform.automaticTurn(2,1080,2400,1080,2400));
        assertEquals(0,ReaderTransform.automaticTurn(1,1080,2400,1080,1080));
    }

    private static int corner(int angle,boolean flipX,boolean flipY){
        int index=angle/90;
        if(flipX)index=new int[]{1,0,3,2}[index];
        if(flipY)index=new int[]{3,2,1,0}[index];
        return index;
    }
}
