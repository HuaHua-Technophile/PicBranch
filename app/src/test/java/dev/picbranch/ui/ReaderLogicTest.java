package dev.picbranch.ui;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ReaderLogicTest {
    @Test public void instantPageTapsKeepReachableDoubleTapActions(){
        assertTrue(ReaderTapLayout.SIDES.turnsImmediately(.15f,.5f,ReaderTapLayout.ZOOM));
        assertTrue(ReaderTapLayout.SIDES.turnsImmediately(.85f,.5f,ReaderTapLayout.ZOOM));
        assertFalse(ReaderTapLayout.SIDES.turnsImmediately(.50f,.5f,ReaderTapLayout.ZOOM));
        assertTrue(ReaderTapLayout.VERTICAL.turnsImmediately(.5f,.10f,ReaderTapLayout.ZOOM));
        assertFalse(ReaderTapLayout.NEXT.turnsImmediately(.5f,.5f,ReaderTapLayout.ZOOM));
        assertTrue(ReaderTapLayout.NEXT.turnsImmediately(.5f,.5f,ReaderTapLayout.NONE));
        assertFalse(ReaderTapLayout.SIDES.turnsImmediately(.10f,.5f,ReaderTapLayout.FORWARD));
        assertTrue(ReaderTapLayout.SIDES.turnsImmediately(.90f,.5f,ReaderTapLayout.FORWARD));
    }
    @Test public void tapDiagramsAndHitAreasUseTheSameBoundaries(){
        ReaderTapLayout sides=ReaderTapLayout.of("sides");
        assertEquals(ReaderTapLayout.Action.PREVIOUS,sides.hit(sides.end(0)-.001f,.5f));
        assertEquals(ReaderTapLayout.Action.TOOLS,sides.hit(sides.end(0),.5f));
        assertEquals(ReaderTapLayout.Action.TOOLS,sides.hit(sides.end(1),.5f));
        assertEquals(ReaderTapLayout.Action.NEXT,sides.hit(sides.end(1)+.001f,.5f));

        ReaderTapLayout forward=ReaderTapLayout.of("forward");
        assertEquals(.28f,forward.end(0),.0001f);
        assertEquals(ReaderTapLayout.Action.PREVIOUS,forward.hit(.279f,.5f));
        assertEquals(ReaderTapLayout.Action.NEXT,forward.hit(.28f,.5f));

        ReaderTapLayout reverse=ReaderTapLayout.of("reverse");
        assertEquals(ReaderTapLayout.Action.NEXT,reverse.hit(.05f,.5f));
        assertEquals(ReaderTapLayout.Action.PREVIOUS,reverse.hit(.95f,.5f));

        ReaderTapLayout vertical=ReaderTapLayout.of("vertical");
        assertTrue(vertical.vertical());
        assertEquals(ReaderTapLayout.Action.PREVIOUS,vertical.hit(.95f,.05f));
        assertEquals(ReaderTapLayout.Action.TOOLS,vertical.hit(.95f,.5f));
        assertEquals(ReaderTapLayout.Action.NEXT,vertical.hit(.05f,.95f));
        assertEquals(ReaderTapLayout.Action.ZOOM,ReaderTapLayout.of("zoom").hit(.05f,.05f));
        assertEquals(ReaderTapLayout.Action.NONE,ReaderTapLayout.of("unknown").hit(.05f,.05f));
    }

    @Test public void templatesRespectLiteralNamesAndAllVariables() {
        assertEquals(7,ReaderCaption.PATTERNS.length);
        assertEquals("FolderName>FileName.jpg(1024x768,123456)[2/10]",ReaderCaption.example(ReaderCaption.PATTERNS[6],">","FolderName","FileName.jpg"));
        String value=ReaderCaption.fill("${pathname} / ${file} / ${folder} / ${width} ${height} ${filesize} ${sep} [${page}/${total}]",
            "\\","父","图$${page}.png","树/父/图$${page}.png",3,701,-1,0,-1);
        assertEquals("树/父/图$${page}.png / 图$${page}.png / 父 / — — — \\ [3/701]",value);
        assertEquals("${unsupported}",ReaderCaption.example("${unsupported}",">","FolderName","FileName.jpg"));
    }
    @Test public void randomRoundReservesTheSameNextImageAndCoversTheAlbumWithoutRepeats(){
        for(int count:new int[]{2,3,31,64,65,907,8191,8192,8193}){
            RandomReading deck=new RandomReading(new Random(31));
            Set<Integer> seen=new HashSet<>();
            int current=count/3;
            seen.add(current);
            for(int i=1;i<count;i++){
                int warm=deck.next(count,current,false,false);
                assertEquals(warm,deck.next(count,current,false,false));
                int next=deck.next(count,current,false,true);
                assertEquals(warm,next);
                assertTrue(next>=0 && next<count && seen.add(next));
                current=next;
            }
            assertEquals(-1,deck.next(count,current,false,false));
            int following=deck.next(count,current,true,false);
            assertNotEquals(current,following);
            assertEquals(-1,deck.next(count,current,false,true));
            assertEquals(following,deck.next(count,current,true,true));
        }
    }

    @Test public void historyReturnsOnlyActuallyDisplayedImagesAndKeepsForwardReplay(){
        RandomReading deck=new RandomReading(new Random(6));
        deck.visit("a",1,1);
        assertNull(deck.relative(-1));
        deck.visit("b",4,1);
        deck.visit("c",0,1);
        RandomReading.Visit prior=deck.relative(-1);
        assertEquals(4,prior.positionAt(1));
        assertEquals(-1,prior.positionAt(2));
        assertFalse(deck.replay(prior,-1,"wrong",4,2));
        assertTrue(deck.replay(prior,-1,"b",8,2));
        assertEquals("c",deck.relative(1).id());
        assertEquals(8,deck.current().positionAt(2));
        deck.visit("d",3,2);
        assertNull(deck.relative(1));
        assertEquals("b",deck.relative(-1).id());
    }

    @Test public void restoredHistoryKeepsIdsAndDropsUnreliablePositions(){
        RandomReading original=new RandomReading();
        original.visit("a",0,4);
        original.visit("b",8,4);
        original.replay(original.relative(-1),-1,"a",0,4);
        RandomReading.History state=original.snapshot();
        RandomReading restored=new RandomReading();
        restored.restore(state.ids,state.cursor);
        assertEquals("a",restored.current().id());
        assertEquals(-1,restored.current().positionAt(4));
        assertNull(restored.relative(-1));
        assertEquals("b",restored.relative(1).id());
        assertTrue(restored.discard(restored.relative(1),1));
        assertNull(restored.relative(1));
        assertEquals("a",restored.current().id());
    }

    @Test public void returningFromAnImageThatNeverAppearedKeepsTheLastVisit(){
        RandomReading deck=new RandomReading();
        deck.visit("a",0,0);
        deck.visit("b",10,0);
        assertTrue(deck.replay(deck.current(),0,"b",10,0));
        assertEquals("b",deck.current().id());
        assertEquals("a",deck.relative(-1).id());
        assertNull(deck.relative(1));
    }
}
