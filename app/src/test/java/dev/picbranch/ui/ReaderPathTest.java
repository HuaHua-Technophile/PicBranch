package dev.picbranch.ui;

import static org.junit.Assert.*;
import org.junit.Test;

public final class ReaderPathTest {
    @Test public void headerAndCaptionUseTheSameNestedPathWithoutRepeatingFilename(){
        ReaderPath item=new ReaderPath("1",12,"a.jpg","Album");
        String full=ReaderPath.full(item.album(),"a.jpg/trip/a.jpg");
        assertEquals("Album/a.jpg/trip/a.jpg",full);
        assertEquals("Album/a.jpg/trip",item.folder(full,"Album"));
        assertEquals("Album/a.jpg",ReaderPath.full("Album/","a.jpg"));
    }

    @Test public void systemPathHasNoExtraQueueLabelOrOpaqueId(){
        ReaderPath item=new ReaderPath("content://media/1",2,"photo.jpg",null);
        String full=ReaderPath.full(null,"DCIM/Camera/photo.jpg");
        assertEquals("DCIM/Camera",item.folder(full,"Camera"));
        assertNull(ReaderPath.full("Album",""));
        assertEquals("Camera",item.folder(null,"Camera"));
        assertEquals("Camera",item.folder("photo.jpg","Camera"));
    }

    @Test public void albumAliasDoesNotReplaceStorageLocationOrLeakIntoMediaPaths(){
        ReaderPath item=new ReaderPath("1",12,"a.jpg","Trip");
        ReaderPath.Resolved local=item.resolve("2026/a.jpg","Trip","primary:DCIM/Work/Travel",false);
        assertEquals("primary:DCIM/Work/Travel/2026",local.folder());
        assertEquals("Trip/2026/a.jpg",local.caption());
        ReaderPath.Resolved media=item.resolve("DCIM/Camera/a.jpg",null,"external_primary / DCIM/Camera/",true);
        assertEquals("external_primary / DCIM/Camera/",media.folder());
        assertEquals("DCIM/Camera/a.jpg",media.caption());
    }

    @Test public void renamesAndIndexChangesInvalidateThePath(){
        ReaderPath before=new ReaderPath("file",5,"a.jpg","Album");
        assertNotEquals(before,new ReaderPath("file",5,"b.jpg","Album"));
        assertNotEquals(before,new ReaderPath("file",6,"a.jpg","Album"));
        assertNotEquals(before,new ReaderPath("file",5,"a.jpg","New name"));
    }
}
