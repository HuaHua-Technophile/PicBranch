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

    @Test public void inclusivePixelsPreserveDateNameAndEscapes(){
        var exact=new PhotoSearch.Pixels(1080,1080,720,0);
        for(String base:new String[]{"","@2026 IMG_","@@2026","a b","@@px:1,2,3,4"}){
            String query=PhotoSearch.withPixels(base,exact);
            var filter=PhotoSearch.parse(query);
            assertEquals(exact,filter.pixels());
            assertEquals(base,PhotoSearch.withPixels(query,null));
            assertEquals(query,PhotoSearch.withPixels(query,exact));
            assertEquals(base.startsWith("@2026"),filter.dated());
        }
        assertTrue(exact.matches(1080,720));
        assertFalse(exact.matches(1080,719));
        assertFalse(exact.matches(1079,800));
        assertFalse(exact.matches(1081,800));
        assertFalse(new PhotoSearch.Pixels(0,1080,0,0).matches(0,5));
        assertFalse(PhotoSearch.parse("@px:9999999999,0,0,0").sized());
        assertThrows(IllegalArgumentException.class,()->new PhotoSearch.Pixels(101,100,0,0));
    }

    private static long day(String s,ZoneId zone){
        var p=PhotoSearch.parse("@"+s,zone);
        return p.until()-p.from();
    }
}
