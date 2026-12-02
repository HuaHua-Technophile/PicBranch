package dev.picbranch;

import java.util.List;
import org.junit.Test;
import static dev.picbranch.Prefs.HomeField.*;
import static org.junit.Assert.*;

public final class HomeFieldOrderTest {
    @Test public void defaultPlacesLongFieldsLastAndHidesLocation(){
        assertEquals(List.of(COUNT,NAME,LOCATION),orderFrom(""));
        assertFalse(LOCATION.defaultVisible);
        assertTrue(COUNT.defaultVisible);
        assertTrue(NAME.defaultVisible);
    }

    @Test public void storedOrderKeepsKnownFieldsAndFillsInMissingFields(){
        assertEquals(List.of(LOCATION,NAME,COUNT),orderFrom("LOCATION,UNKNOWN,NAME,NAME"));
        assertEquals(List.of(LOCATION,COUNT,NAME),orderFrom("LAST,LOCATION,COUNT,NAME"));
    }
}
