package dev.picbranch;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public final class GridThumbnailSpacingTest {
    @Test public void everySpanCountKeepsConfiguredSeamsAndEdges(){
        for(float density:new float[]{1,1.37f,3.5f}){
            for(ThumbnailSpacing spacing:ThumbnailSpacing.values()){
                int seam=spacing.pixels(density),edge=spacing.edgePixels(density);
                if(spacing==ThumbnailSpacing.NONE){
                    assertEquals(1,seam);
                    assertEquals(0,edge);
                }else assertEquals(seam,edge);
                for(int spans=2;spans<=4;spans++){
                    int previousEnd=-1;
                    for(int col=0;col<spans;col++){
                        int start=GridThumbnailSpacing.startForColumn(seam,edge,spans,col);
                        int end=seam-GridThumbnailSpacing.startForColumn(seam,edge,spans,col+1);
                        assertTrue(start>=0 && end>=0);
                        if(col==0)assertEquals(edge,start);
                        else assertEquals(seam,previousEnd+start);
                        if(col==spans-1)assertEquals(edge,end);
                        previousEnd=end;
                    }
                }
            }
        }
    }
}
