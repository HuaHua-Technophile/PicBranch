package dev.picbranch;

import dev.picbranch.core.Entry;
import java.util.List;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public class MediaRangeTest {
    private final Entry a=photo("source/one"),b=photo("source/two"),
            c=new Entry("video","clip.mp4","video/mp4",false,1,1),d=photo("other/one");
    private final List<Entry> items=List.of(a,b,c,d);

    private static Entry photo(String id){return new Entry(id,"same.jpg","image/jpeg",false,1,1);}

    @Test public void reverseDirectionRestoresOriginalSelectionAcrossSkippedMoves(){
        var range=new MediaRange(1,b,false);
        var original=Set.of(c.id);
        assertTrue(range.move(3,items::get,e->original.contains(e.id)));
        assertEquals(List.of(b,d),range.changes());
        assertTrue(range.preview(c,true));
        assertTrue(range.move(0,items::get,e->original.contains(e.id)));
        assertEquals(List.of(b,a),range.changes());
        assertFalse(range.preview(new Entry(a.id,"folder","",true,0,0),false));
        assertFalse(range.preview(d,false));
        assertTrue(range.preview(c,true));
        assertEquals(Set.of(c.id),original);
    }

    @Test public void selectedOriginClearsOnlyCheckedItemsAndRetreatRestoresThem(){
        var range=new MediaRange(3,d,true);
        assertTrue(range.move(0,items::get,e->e!=b));
        assertEquals(List.of(d,c,a),range.changes());
        assertFalse(range.preview(a,true));
        assertTrue(range.move(3,items::get,e->e!=b));
        assertEquals(List.of(d),range.changes());
        assertTrue(range.preview(a,true));
    }

    @Test public void invalidRangeNeverCommitsPartialChanges(){
        Entry[] obstacles={null,new Entry("dir","dir","",true,0,0),
                new Entry("txt","file.txt","text/plain",false,1,1),photo(a.id)};
        for(Entry obstacle:obstacles){
            var range=new MediaRange(0,a,false);
            assertTrue(range.move(1,items::get,e->false));
            assertFalse(range.move(3,i->i==2?obstacle:items.get(i),e->false));
            assertTrue(range.changes().isEmpty());
        }
        assertFalse(new MediaRange(0,b,false).move(3,items::get,e->false));
    }
}
