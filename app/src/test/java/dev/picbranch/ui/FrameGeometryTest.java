package dev.picbranch.ui;

import org.junit.Test;
import static org.junit.Assert.*;

public final class FrameGeometryTest {
    @Test public void portraitFitsInsideLandscapeWithoutClipping() {
        FrameGeometry g=new FrameGeometry(600,1200,5,0,0,false);
        assertEquals(1800,g.width);
        assertEquals(1200,g.height);
        assertEquals(600,g.x,0);
        assertEquals(0,g.y,0);
    }
    @Test public void captionReservesOnlyTheRequestedEdge() {
        for (int edge=0;edge<4;edge++) {
            FrameGeometry g=new FrameGeometry(800,600,0,0,edge,true);
            assertEquals(edge%2==0 ? 800 : 872,g.width);
            assertEquals(edge%2==0 ? 672 : 600,g.height);
            assertEquals(edge==3 ? 72 : 0,g.x,0);
            assertEquals(edge==2 ? 72 : 0,g.y,0);
        }
    }
    @Test public void explicitRatioIncludesTheCaption() {
        for(int edge=0;edge<4;edge++) {
            FrameGeometry square=new FrameGeometry(1000,1000,1,12,edge,true);
            assertEquals(1240,square.width);
            assertEquals(square.width,square.height);
            FrameGeometry wide=new FrameGeometry(1000,1000,7,12,edge,true);
            assertEquals(16d/9,wide.width/(double)wide.height,.001);
            assertTrue(wide.x>=60 && wide.y>=60);
        }
    }

    @Test public void panoramaSquareAndTinyImagesStayWithinPixelBudget() {
        for (int[] size:new int[][]{{1,1},{8000,6000},{1,32768},{17250,400},{94,237}}) {
            for (int ratio=0;ratio<FrameGeometry.RATIOS.length;ratio++) {
                FrameGeometry g=new FrameGeometry(size[0],size[1],ratio,60,1,true);
                assertTrue(g.width>0 && g.height>0);
                assertTrue(g.width<=8192 && g.height<=8192 && (long)g.width*g.height<=16000000);
                assertTrue(g.x>=0 && g.y>=0);
                assertTrue((g.x+size[0])*g.scale<=g.width+1);
                assertTrue((g.y+size[1])*g.scale<=g.height+1);
            }
        }
    }
}
