package dev.picbranch.ui;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ReaderLocatorTest {
    private final ArrayDeque<Runnable> worker=new ArrayDeque<>(),main=new ArrayDeque<>();

    @Test public void onlyLatestRestoreAppliesAndExplorerSkipsUnusedGridLookup(){
        List<String> calls=new ArrayList<>();
        ReaderLocator locator=new ReaderLocator(worker::add,main::add,id->{calls.add(id);return 7;});
        List<ReaderLocator.Result> results=new ArrayList<>();
        locator.restore(new ReaderLocator.Anchor(true,"old grid",0,0,"old photo",0),true,results::add);
        worker.remove().run();
        locator.restore(new ReaderLocator.Anchor(true,"unused",0,0,"new photo",0),false,results::add);
        worker.remove().run();
        while(!main.isEmpty())main.remove().run();
        assertEquals(List.of("old photo","old grid","new photo"),calls);
        assertEquals(List.of(new ReaderLocator.Result(7,-1,true)),results);
    }

    @Test public void lookupFailureIsDistinctFromMissingAndCloseDiscardsPendingCallback(){
        ReaderLocator locator=new ReaderLocator(worker::add,main::add,id->{
            if(id.equals("offline"))throw new IOException("temporary");
            return -1;
        });
        List<ReaderLocator.Result> results=new ArrayList<>();
        locator.open("offline",results::add);
        assertTrue(locator.opening());
        worker.remove().run();
        main.remove().run();
        assertFalse(locator.opening());
        locator.open("missing",results::add);
        worker.remove().run();
        main.remove().run();
        locator.open("closing",results::add);
        worker.remove().run();
        locator.close();
        main.remove().run();
        assertEquals(List.of(new ReaderLocator.Result(-1,-1,false),new ReaderLocator.Result(-1,-1,true)),results);
    }
}
