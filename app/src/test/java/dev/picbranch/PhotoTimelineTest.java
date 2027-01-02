package dev.picbranch;

import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.PhotoTimeline;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.Test;
import static org.junit.Assert.*;

public final class PhotoTimelineTest {
    @Test public void onlyModifiedOrderUsesModificationDatesUnconditionally(){
        for(BrowseOrder order:BrowseOrder.values()){
            assertEquals(order==BrowseOrder.MODIFIED?200:100,PhotoTimeline.timestamp(order,100,200));
            assertEquals(200,PhotoTimeline.timestamp(order,-1,200));
        }
        assertEquals(-1,PhotoTimeline.timestamp(BrowseOrder.MODIFIED,100,-1));
    }

    @Test public void localDaysMatchCalendarAcrossOffsetChangesAndEpoch(){
        ZoneId zone=ZoneId.of("America/New_York");
        long dst=Instant.parse("2026-03-08T07:00:00Z").toEpochMilli();
        long[] times={1,18000000,dst-1,dst,dst+21*3600000L,Long.MAX_VALUE};
        for(long first:times){
            var builder=new PhotoTimeline.Builder(zone);
            builder.add(first);
            var timeline=builder.build();
            for(long time:times)assertEquals(Instant.ofEpochMilli(first).atZone(zone).toLocalDate()
                    .equals(Instant.ofEpochMilli(time).atZone(zone).toLocalDate()),timeline.sameDay(0,time));
        }
    }

    @Test public void localMidnightAndUnknownDatesSplitAdjacentRuns(){
        var builder=new PhotoTimeline.Builder(ZoneId.of("Asia/Shanghai"));
        long midnight=Instant.parse("2026-01-10T16:00:00Z").toEpochMilli();
        for(long time:new long[]{midnight-1,midnight,midnight+1,-1,0,midnight})builder.add(time);
        var days=builder.build();
        assertEquals(4,days.headers());
        assertEquals(midnight-1,days.date(0));
        assertEquals(midnight,days.date(2));
        assertEquals(-1,days.date(5));
        assertEquals(midnight,days.date(8));
        assertEquals(1,days.groupSize(0));
        assertEquals(0,days.groupSize(1));
        assertEquals(2,days.groupSize(2));
        assertEquals(2,days.groupSize(5));
        assertEquals(1,days.groupSize(8));
        assertTrue(days.sameDay(2,midnight+1));
        assertFalse(days.sameDay(2,midnight-1));
        assertTrue(days.sameDay(5,-1));
        assertFalse(days.sameDay(5,midnight));
        assertFalse(days.sameHeaders(PhotoTimeline.NONE));
    }

    @Test public void pinchThresholdsAreReciprocalAndClampAtTheAvailableDensities(){
        assertEquals(3,GridPinch.columns(3,1.1f));
        assertEquals(2,GridPinch.columns(3,1.3f));
        assertEquals(4,GridPinch.columns(3,1/1.3f));
        assertEquals(2,GridPinch.columns(4,1.7f));
        assertEquals(4,GridPinch.columns(2,1/1.7f));
        assertEquals(2,GridPinch.columns(2,2f));
        assertEquals(4,GridPinch.columns(4,.3f));
    }

    @Test public void detailsAndThumbnailColumnsResetAfterHeadersAcrossPageBoundaries(){
        var builder=new PhotoTimeline.Builder(ZoneId.of("UTC"));
        for(int i=0;i<1024;i++)builder.add((i/63+1)*86400000L);
        var days=builder.build();
        for(int columns=1;columns<=8;columns++){
            int row=0;
            for(int media=0;media<days.count;media++){
                assertEquals(row,days.row(media,true));
                if(media%63==0){
                    assertTrue(days.header(row));
                    assertEquals(media,days.media(row));
                    assertEquals(columns,days.span(row,columns));
                    assertEquals(0,days.column(row,columns));
                    row++;
                }
                assertFalse(days.header(row));
                assertEquals(1,days.span(row,columns));
                assertEquals(media%63%columns,days.column(row,columns));
                assertEquals(row,days.row(media,false));
                assertEquals(media,days.media(row++));
                assertEquals(media,PhotoTimeline.NONE.row(media,false));
                assertEquals(media,PhotoTimeline.NONE.media(media));
            }
            assertEquals(days.count+days.headers(),row);
        }
    }
}
