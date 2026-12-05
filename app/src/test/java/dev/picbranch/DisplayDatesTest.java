package dev.picbranch;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class DisplayDatesTest {
    @Test public void shortensOnlyUnquotedYearTokens(){
        assertEquals("yy年M月d日 HH:mm",DisplayDates.shortYearPattern("y年M月d日 HH:mm"));
        assertEquals("dd MMM yy",DisplayDates.shortYearPattern("dd MMM yyyy"));
        assertEquals("'yyyy' yy 'o''clock'",DisplayDates.shortYearPattern("'yyyy' yyyy 'o''clock'"));
        assertEquals("MM/dd/yy",DisplayDates.shortYearPattern("MM/dd/yy"));
    }
}
