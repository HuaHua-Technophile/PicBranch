package dev.picbranch.ui;

import org.junit.Test;
import static org.junit.Assert.*;

public final class RandomReadingHistoryTest {
    private static RandomReading recreate(RandomReading original){
        RandomReading.History state=original.snapshot();
        assertTrue(state.ids.size()<=48);
        assertTrue(state.ids.stream().mapToInt(String::length).sum()<=12000);
        assertTrue(state.ids.stream().allMatch(id->id.length()<=1024));
        RandomReading restored=new RandomReading();
        restored.restore(state.ids,state.cursor);
        return restored;
    }

    @Test public void longPathsKeepTheCurrentPhotoAndNearbyReplayAfterProcessLoss(){
        RandomReading deck=new RandomReading();
        String path="content://example/tree/"+"albums%2F".repeat(95);
        for(int i=0;i<50;i++)deck.visit(path+i,i,7);
        for(int i=48;i>=45;i--)assertTrue(deck.replay(deck.relative(-1),-1,path+i,i,7));
        RandomReading restored=recreate(deck);
        assertNotNull(restored.current());
        assertEquals(path+45,restored.current().id());
        assertEquals(path+44,restored.relative(-1).id());
        assertEquals(path+46,restored.relative(1).id());
        assertEquals(-1,restored.current().positionAt(7));
    }

    @Test public void oversizedOldEntryOnlyCutsTheTrailAtThatEntry(){
        RandomReading deck=new RandomReading();
        deck.visit("earliest",0,4);
        deck.visit("x".repeat(1025),1,4);
        deck.visit("prior",2,4);
        deck.visit("current",3,4);
        RandomReading restored=recreate(deck);
        assertNotNull(restored.current());
        assertEquals("current",restored.current().id());
        assertEquals("prior",restored.relative(-1).id());
        assertNull(restored.relative(-2));
    }

    @Test public void neverRestoreAnUnrelatedEntryIfTheCurrentIdCannotBeSaved(){
        RandomReading deck=new RandomReading();
        deck.visit("old",0,4);
        deck.visit("x".repeat(1025),1,4);
        assertNull(recreate(deck).current());
        assertNull(recreate(new RandomReading()).current());
    }
}
