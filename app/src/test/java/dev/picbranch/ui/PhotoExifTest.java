package dev.picbranch.ui;

import org.junit.Test;
import static org.junit.Assert.*;

public final class PhotoExifTest {
    @Test public void datesRequireARealCalendarDateAndExactExifFormat(){
        assertTrue(PhotoExif.valid("DateTimeOriginal","2024:02:29 23:59:59"));
        assertTrue(PhotoExif.valid("DateTimeOriginal",""));
        for(String invalid:new String[]{"2023:02:29 12:00:00","2026-01-01 00:00:00",
                "2026:04:31 00:00:00","2026:01:01 24:00:00","0000:01:01 01:02:03"})
            assertFalse(invalid,PhotoExif.valid("DateTimeOriginal",invalid));
    }

    @Test public void rejectLossyEncodingControlCharactersAndUnapprovedTags(){
        for(String tag:PhotoExif.EDITABLE)assertTrue(PhotoExif.valid(tag,""));
        assertTrue(PhotoExif.valid("ImageDescription","A".repeat(1024)));
        assertFalse(PhotoExif.valid("ImageDescription","A".repeat(1025)));
        assertFalse(PhotoExif.valid("Artist","摄影师"));
        assertFalse(PhotoExif.valid("Artist","A\0B"));
        assertFalse(PhotoExif.valid("Artist","A\nB"));
        assertFalse(PhotoExif.valid("Orientation","6"));
        assertFalse(PhotoExif.valid("GPSLatitude",""));
        assertFalse(PhotoExif.valid("Model",null));
    }
}
