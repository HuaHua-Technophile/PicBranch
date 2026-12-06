package dev.picbranch.ui;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ReaderLogicTest {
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
    @Test public void randomDeckCoversEveryItemBeforeRepeatAndPreservesActualHistory(){
        RandomReading d=new RandomReading(new Random(31));
        d.reset(907,311,"initial");
        Set<Integer> seen=new HashSet<>();seen.add(311);
        int current=311,penultimate=current;
        for(int i=1;i<907;i++){
            int n=d.draw(907,current,false);assertTrue(n>=0 && n<907);
            assertTrue("repeated "+n,seen.add(n));d.visit("id"+n);
            penultimate=current;current=n;
        }
        assertEquals(-1,d.draw(907,current,false));
        assertEquals("id"+penultimate,d.history(-1));assertEquals("id"+current,d.history(1));
        assertNotEquals(current,d.draw(907,current,true));
        d.reset(1,0,"only");assertEquals(-1,d.draw(1,0,true));
    }
    @Test public void manualJumpBranchesFromHistory(){
        RandomReading d=new RandomReading(new Random(6));
        d.visit("a");d.visit("b");d.visit("c");
        assertEquals("b",d.history(-1));d.visit("d");
        assertNull(d.history(1));assertEquals("b",d.history(-1));assertEquals("a",d.history(-1));
    }
    @Test public void goingBackFromTheStartExtendsHistoryAndCanBeRetraced(){
        RandomReading d=new RandomReading(new Random(5));
        d.reset(10,9,"first");
        assertNull(d.peekHistory(-1));
        int previous=d.draw(10,9,true);assertNotEquals(9,previous);
        d.prepend("extra"+previous);
        assertEquals("first",d.peekHistory(1));assertEquals("first",d.history(1));
        assertEquals("extra"+previous,d.history(-1));
    }
}
