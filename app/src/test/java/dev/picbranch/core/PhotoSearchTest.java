package dev.picbranch.core;

import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoSearchTest {
    @Test public void regularFilenamesAndInvalidTokensStayLiteral(){
        assertNull(PhotoSearch.parse(" \u3000"));
        for(String q:new String[]{"2025","@1968","@2025.jpg","day@2025","@2025-02-29","@2025-04-01..2025-03-01"}){
            assertFalse(q,PhotoSearch.parse(q).dated());
            assertEquals(q,NameSearch.likePattern(q),PhotoSearch.parse(q).like());
        }
        assertEquals("@2025",PhotoSearch.parse("@@2025").name());
        var exact=PhotoSearch.parse("@2025-01-01..2025-01-31 Plan_50%");
        assertEquals("%Plan\\_50\\%%",exact.like());
    }

    @Test public void yearMonthAndDayEndAtTheNextLocalMidnight(){
        var zone=ZoneId.of("America/New_York");
        var y=PhotoSearch.parse("@2024",zone);
        assertEquals(LocalDate.of(2024,12,31),y.last());
        assertEquals(366*86400000L,y.until()-y.from());
        assertEquals(29,PhotoSearch.parse("@2024-02",zone).last().getDayOfMonth());
        var range=PhotoSearch.parse("@2024-12-31..2025-01-01",zone);
        assertEquals(2*86400000L,range.until()-range.from());
        assertEquals(23*3600000L,day("2024-03-10",zone));
        assertEquals(25*3600000L,day("2024-11-03",zone));
    }

    private static long day(String s,ZoneId zone){
        var p=PhotoSearch.parse("@"+s,zone);
        return p.until()-p.from();
    }
}
