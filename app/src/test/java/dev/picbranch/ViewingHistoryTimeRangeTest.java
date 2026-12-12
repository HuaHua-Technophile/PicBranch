package dev.picbranch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.Test;

public final class ViewingHistoryTimeRangeTest {
    @Test public void treatsTheWholeLocalDayAsInclusiveEvenWhenItHasTwentyThreeHours(){
        LocalDate transition=LocalDate.of(2024,3,10);
        ZoneId zone=ZoneId.of("America/New_York");
        ViewingHistory.TimeRange range=ViewingHistory.TimeRange.days(transition,transition,zone);
        assertEquals(Duration.ofHours(23).toMillis(),range.end()-range.start());
        assertFalse(range.includes(range.start()-1));
        assertTrue(range.includes(range.start()));
        assertTrue(range.includes(range.end()-1));
        assertFalse(range.includes(range.end()));
    }

    @Test public void includesTheLastSelectedDateOnAnAutumnClockChange(){
        LocalDate first=LocalDate.of(2024,11,2);
        LocalDate last=first.plusDays(1);
        ZoneId zone=ZoneId.of("America/New_York");
        ViewingHistory.TimeRange range=ViewingHistory.TimeRange.days(first,last,zone);
        assertEquals(Duration.ofHours(49).toMillis(),range.end()-range.start());
        assertTrue(range.includes(last.atStartOfDay(zone).toInstant().toEpochMilli()));
        assertFalse(range.includes(last.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()));
    }

    @Test(expected=IllegalArgumentException.class)
    public void rejectsAnInvertedDateRange(){
        LocalDate day=LocalDate.of(2024,3,10);
        ViewingHistory.TimeRange.days(day,day.minusDays(1),ZoneId.of("UTC"));
    }
}
