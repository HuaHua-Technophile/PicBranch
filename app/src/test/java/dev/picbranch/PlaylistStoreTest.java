package dev.picbranch;

import static org.junit.Assert.*;

import dev.picbranch.SelectionPlayback.Track;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public final class PlaylistStoreTest {
    @Test public void normalizeOnlyForComparisonAndKeepDistinctUserLabels(){
        assertEquals("旅 行",PlaylistStore.cleanName("　旅 行 "));
        assertEquals(PlaylistStore.nameKey("Café"),PlaylistStore.nameKey("CAFE\u0301"));
        assertNotEquals(PlaylistStore.nameKey("Trip 1"),PlaylistStore.nameKey("Trip1"));
        for(String name:List.of(""," \t　","bad\nname","x\u0000y"))
            assertThrows(IllegalArgumentException.class,()->PlaylistStore.cleanName(name));
        assertThrows(IllegalArgumentException.class,()->PlaylistStore.cleanName(null));
    }

    @Test public void limitCountsCodePointsInsteadOfUtf16Units(){
        String label=String.join("",Collections.nCopies(PlaylistStore.MAX_NAME_LENGTH,"🌄"));
        assertEquals(label,PlaylistStore.cleanName(label));
        assertThrows(IllegalArgumentException.class,()->PlaylistStore.cleanName(label+"x"));
    }

    @Test public void reorderRequiresTheExactSetOfDistinctSourceAndFilePairs(){
        Entry file=new Entry("opaque:7","a.jpg",null,false,5,12);
        Track a=new Track("local.a",file),b=new Track("smb.b",file);
        Map<HomePhotoId,Long> current=Map.of(a.identity(),0L,b.identity(),3L);
        assertTrue(PlaylistStore.sameMembers(current,List.of(b,a)));
        assertTrue(PlaylistStore.sameMembers(current,List.of(new Track(a.source(),file.renamed(file.id,"b.jpg")),b)));
        assertFalse(PlaylistStore.sameMembers(current,List.of(a,a)));
        assertFalse(PlaylistStore.sameMembers(current,List.of(a)));
        assertFalse(PlaylistStore.sameMembers(current,List.of(a,new Track(b.source(),file.withIdentity("opaque:9")))));
    }
}
