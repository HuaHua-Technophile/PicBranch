package dev.picbranch.ui;

import static org.junit.Assert.*;
import org.junit.Test;

public final class VideoPositionTest {
    @Test public void retryUsesLatestObservedPlaybackPositionRatherThanTheInitialPosition(){
        VideoPosition progress=new VideoPosition();
        progress.restore(1200);
        progress.observe(17_420);
        progress.observe(0); // A transient player state does not move the last known position backwards.
        progress.disconnect();
        assertEquals(17_420,progress.resume());
        assertEquals(17_420,progress.display(60_000));
        assertFalse(progress.seeking());
    }

    @Test public void failureDuringSeekRetainsTheMostRecentExplicitTarget(){
        VideoPosition progress=new VideoPosition();
        progress.observe(9_000);
        assertEquals(3_500,progress.requestSeek(3_500));
        assertEquals(VideoPosition.NO_SEEK,progress.requestSeek(24_700));
        progress.observe(3_500);
        assertFalse(progress.complete());
        progress.disconnect();
        assertEquals(24_700,progress.resume());
        assertEquals(24_700,progress.requestSeek(progress.resume()));
        assertEquals(VideoPosition.NO_SEEK,progress.completeSeek(()->24_560));
        assertEquals(24_560,progress.resume());
    }

    @Test public void olderSeekCompletionDoesNotCommitAStaleFrame(){
        VideoPosition progress=new VideoPosition();
        progress.observe(45_000);
        assertEquals(34_000,progress.requestSeek(34_000));
        assertEquals(VideoPosition.NO_SEEK,progress.requestSeek(15_000));
        assertEquals(15_000,progress.completeSeek(()->{throw new AssertionError("旧请求的实际位置无需读取");}));
        assertEquals(15_000,progress.display(60_000));
        assertEquals(VideoPosition.NO_SEEK,progress.completeSeek(()->14_870));
        progress.observe(14_900);
        assertEquals(14_900,progress.resume());
    }

    @Test public void completedVideoShowsTheEndButReopensAtTheBeginning(){
        VideoPosition progress=new VideoPosition();
        progress.observe(59_800);
        assertTrue(progress.complete());
        progress.observe(60_000);
        assertTrue(progress.ended());
        assertEquals(60_000,progress.display(60_000));
        assertEquals(0,progress.resume());
        progress.disconnect();
        assertFalse(progress.ended());
        assertEquals(0,progress.resume());
    }
}
