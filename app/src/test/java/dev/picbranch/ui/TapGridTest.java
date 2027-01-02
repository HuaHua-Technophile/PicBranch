package dev.picbranch.ui;
import org.junit.Test;
import static org.junit.Assert.*;
import static dev.picbranch.ui.ReaderTapLayout.*;
import static dev.picbranch.ui.ReaderTapLayout.Action.*;

public class TapGridTest {
    @Test public void physicalCellsRoundTripAndRejectMalformedPreferences(){
        ReaderTapLayout.Action[] cells={Action.PREVIOUS,Action.TOOLS,Action.NEXT,INFO,Action.ZOOM,FAVORITE,
                Action.NONE,Action.NEXT,Action.TOOLS};
        String key=encode(cells);
        assertSame(CUSTOM,of(key));
        for(int i=0;i<9;i++)assertSame(cells[i],resolve(key,(i%3+.5f)/3,(i/3+.5f)/3));
        assertSame(Action.PREVIOUS,resolve(key,0,0));
        assertSame(Action.TOOLS,resolve(key,1,1));
        assertSame(Action.ZOOM,resolve(key,1f/3,1f/3));
        assertSame(Action.NONE,resolve("grid:xxxxxxxxx",.1f,.1f));
        assertSame(Action.NONE,resolve(key.substring(1),.1f,.1f));
    }
    @Test public void allActionsKeepUniqueCodesAndLegacyMappings(){
        assertEquals("grid:pntz-ifpn",encode(new Action[]{Action.PREVIOUS,Action.NEXT,Action.TOOLS,
                Action.ZOOM,Action.NONE,INFO,FAVORITE,Action.PREVIOUS,Action.NEXT}));
        for(Action action:Action.values()){
            Action[] cells=new Action[9];
            java.util.Arrays.fill(cells,action);
            assertSame(action,resolve(encode(cells),.5f,.5f));
        }
        assertTrue(DELETE.deferDouble());
        assertFalse(immediate("next","grid:----d----",.5f,.5f));
    }

    @Test public void customDoubleTapCannotBeEatenByImmediatePageTurn(){
        String map="grid:pntzif---";
        assertFalse(immediate("next",map,.1f,.1f));
        assertTrue(immediate("next",map,.5f,.9f));
        assertFalse(immediate(map,"zoom",.1f,.1f));
        assertTrue(immediate(map,"none",.1f,.1f));
    }
}
