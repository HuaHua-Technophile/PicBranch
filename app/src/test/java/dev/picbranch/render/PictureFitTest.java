package dev.picbranch.render;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public final class PictureFitTest {
    @Test public void zoomedUpperRightShowsExactlyOneQuarterOfMatchingAspect(){
        float x=PictureFit.initialOffset(400,200,2);
        float y=PictureFit.initialOffset(400,200,0);
        range(.5f,1,PictureFit.visibleRange(400,200,x));
        range(0,.5f,PictureFit.visibleRange(400,200,y));
    }

    @Test public void containOnPortraitLeavesPaddingAndPreservesTheWholeShortAxis(){
        float scale=PictureFit.scale("contain",300f/120,500f/480,true);
        float w=120*scale,h=480*scale;
        range(0,1,PictureFit.visibleRange(w,300,PictureFit.initialOffset(w,300,2)));
        range(0,1,PictureFit.visibleRange(h,500,0));
        float zoomedH=h*2;
        range(.25f,.75f,PictureFit.visibleRange(zoomedH,500,0));
    }

    @Test public void reverseAndCenterAnchorsUseTheSameBoundsAsPanning(){
        float drawn=600,viewport=200;
        float panLimit=PictureFit.constrainOffset(-10,drawn,viewport,false);
        assertEquals(PictureFit.initialOffset(drawn,viewport,2),panLimit,0.0001f);
        range(2f/3f,1,PictureFit.visibleRange(drawn,viewport,panLimit));
        range(1f/3f,2f/3f,PictureFit.visibleRange(drawn,viewport,0));
        assertEquals(0,PictureFit.constrainOffset(.5f,100,200,false),0.0001f);
        assertEquals(.5f,PictureFit.constrainOffset(.5f,100,200,true),0.0001f);
    }

    private static void range(float start,float end,PictureFit.Range range){
        assertEquals(start,range.start(),0.0001f);
        assertEquals(end,range.end(),0.0001f);
    }
}
