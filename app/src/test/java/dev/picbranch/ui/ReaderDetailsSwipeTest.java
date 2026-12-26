package dev.picbranch.ui;

import org.junit.Test;
import static org.junit.Assert.*;

public final class ReaderDetailsSwipeTest {
    @Test public void onlyUnzoomedLoadedPagesWithoutPanRoom(){
        assertTrue(ReaderDetailsSwipe.fits(1,1080.1f,720,1080,2400));
        assertFalse(ReaderDetailsSwipe.fits(1,0,0,1080,2400));
        assertFalse(ReaderDetailsSwipe.fits(1,1080,2402,1080,2400));
        assertFalse(ReaderDetailsSwipe.fits(1,1400,2400,1080,2400));
        assertFalse(ReaderDetailsSwipe.fits(2,480,600,1080,2400));
        assertFalse(ReaderDetailsSwipe.fits(.75f,480,600,1080,2400));
    }

    @Test public void excludesHorizontalDiagonalDownwardAndNavigationGestures(){
        assertTrue(ReaderDetailsSwipe.matches(400,1400,470,1100,2400,3));
        assertFalse(ReaderDetailsSwipe.matches(400,1400,470,1161,2400,3));
        assertFalse(ReaderDetailsSwipe.matches(400,1400,960,1100,2400,3));
        assertFalse(ReaderDetailsSwipe.matches(400,1400,150,1100,2400,3));
        assertFalse(ReaderDetailsSwipe.matches(400,1400,400,1750,2400,3));
        assertFalse(ReaderDetailsSwipe.matches(400,2304,400,1700,2400,3));
    }

    @Test public void shortWindowsStillRequireDeliberateTravel(){
        assertTrue(ReaderDetailsSwipe.matches(400,500,400,332,800,3));
        assertFalse(ReaderDetailsSwipe.matches(400,500,400,333,800,3));
    }
}
