package dev.picbranch;

import static org.junit.Assert.*;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.SelectionPlayback.Track;
import dev.picbranch.core.Entry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** An isolated private database. No real albums, filesystem grants or playback are needed. */
@RunWith(AndroidJUnit4.class)
public final class PlaylistStoreDeviceTest {
    private Context context;
    private String file;
    private PlaylistStore store;

    @Before public void open(){
        var runner=(IsolatedRunner)InstrumentationRegistry.getInstrumentation();
        assertTrue(runner.requireDisplay()>0);
        context=runner.getTargetContext();
        assertEquals("dev.picbranch.audit",context.getPackageName());
        file="playlist-test-"+UUID.randomUUID()+".db";
        store=new PlaylistStore(context,file);
    }

    @After public void clean(){
        if(store!=null)store.close();
        if(file!=null && context.getDatabasePath(file).exists())assertTrue(context.deleteDatabase(file));
    }

    private static Track track(String source,String id){
        return new Track(source,new Entry(id,"photo.jpg",null,false,4294967300L,100,"p","Parent",3,4,5).withTaken(6));
    }

    private List<String> ids(long list){
        List<String> ids=new ArrayList<>();
        for(Track item:store.tracks(list))ids.add(item.source()+"|"+item.entry().id);
        return ids;
    }

    @Test public void reopenKeepsNamedListsOrderExactIdentityAndMediaMetadata(){
        var a=track("local.a","1");
        var b=track("smb.b","1");
        var c=new Track("media.demo",new Entry("content://media/external_primary/video/media/123",
                "clip.bin","video/mp4",false,-1,0).asSystemMedia());
        long first=store.create(" 旅 行 ",List.of(a,b,a));
        long second=store.create("新建",List.of());
        assertEquals(1,store.add(first,List.of(b,c,c)));
        assertTrue(store.rename(second,"Other"));
        store.close();
        store=new PlaylistStore(context,file);
        assertEquals(List.of(new PlaylistStore.Summary(second,"Other",0),
                new PlaylistStore.Summary(first,"旅 行",3)),store.lists());
        List<Track> tracks=store.tracks(first);
        assertEquals(a.identity(),tracks.get(0).identity());
        assertEquals(b.identity(),tracks.get(1).identity());
        assertTrue(tracks.get(2).entry().isVideo());
        Entry entry=tracks.get(0).entry();
        assertEquals(4294967300L,entry.size);
        assertEquals("Parent",entry.parentName);
        assertEquals(5,entry.changed);
        assertEquals(6,entry.taken);
        assertTrue(store.delete(first));
        assertTrue(store.tracks(first).isEmpty());
        assertFalse(store.delete(first));
        assertNotEquals(first,store.create("旅 行",List.of(a)));
        assertThrows(IllegalStateException.class,()->store.add(first,List.of(a)));
    }

    @Test public void failedBatchAndNameConflictLeaveBothListsUnmodified(){
        Track a=track("local.a","a"),b=track("local.a","b"),invalid=track(Catalog.CUSTOM_FEED,"bad");
        long first=store.create("Café",List.of(a));
        long second=store.create("Second",List.of(b));
        var before=store.lists();
        assertThrows(IllegalArgumentException.class,()->store.rename(second,"CAFE\u0301"));
        assertThrows(IllegalArgumentException.class,()->store.create("café",List.of()));
        assertThrows(IllegalArgumentException.class,()->store.create("Rollback",List.of(a,invalid)));
        assertThrows(IllegalArgumentException.class,()->store.add(first,List.of(b,invalid)));
        assertEquals(before,store.lists());
        assertEquals(List.of("local.a|a"),ids(first));
        assertEquals(List.of("local.a|b"),ids(second));
    }

    @Test public void movingOverGapsAndReorderingDoNotRestoreStaleEntries(){
        Track a=track("local.a","a"),b=track("local.a","b"),c=track("local.a","c"),d=track("local.a","d");
        long id=store.create("List",List.of(a,b,c,d));
        assertTrue(store.remove(id,b));
        assertFalse(store.remove(id,b));
        assertFalse(store.move(id,b,1));
        assertFalse(store.move(id,a,-1));
        assertTrue(store.move(id,a,2));
        assertEquals(List.of("local.a|c","local.a|d","local.a|a"),ids(id));
        assertTrue(store.move(id,d,-1));
        assertEquals(List.of("local.a|d","local.a|c","local.a|a"),ids(id));
        assertFalse(store.reorder(id,List.of(a,b,c,d)));
        assertFalse(store.reorder(id,List.of(a,b,d)));
        assertFalse(store.reorder(id,List.of(a,a,d)));
        assertEquals(List.of("local.a|d","local.a|c","local.a|a"),ids(id));
        store.renamed(a.source(),a.entry(),"a","updated.jpg");
        assertTrue(store.reorder(id,List.of(a,d,c)));
        assertEquals(List.of("local.a|a","local.a|d","local.a|c"),ids(id));
        assertEquals("updated.jpg",store.tracks(id).get(0).entry().name);
        assertFalse(store.reorder(id+100,List.of()));
    }

    @Test public void mediaUpdatesAcrossListsRespectSourceAndDirectoryBoundaries(){
        String folder="Trip🌄_%";
        Track a=track("smb.a",folder+"/sub/file"),b=track("smb.a",folder+"x/file"),other=track("smb.b",a.entry().id);
        Track stale=track("smb.a","new");
        long first=store.create("1",List.of(a,b,other,stale));
        long second=store.create("2",List.of(a,b));
        store.renamedTree("smb.a",folder,"fresh");
        assertEquals(List.of("smb.a|fresh/sub/file","smb.a|"+b.entry().id,"smb.b|"+a.entry().id,"smb.a|new"),ids(first));
        store.renamed("smb.a",store.tracks(first).get(0).entry(),"new","new.jpg");
        assertEquals(List.of("smb.a|new","smb.a|"+b.entry().id,"smb.b|"+a.entry().id),ids(first));
        store.relocated("smb.a","new","local.a","outside",null);
        assertEquals("new.jpg",store.tracks(second).get(0).entry().name);
        assertNull(store.tracks(second).get(0).entry().parentName);
        store.deletedTree("smb.a",folder);
        assertEquals(3,ids(first).size());
        store.relocatedTree("smb.b",folder,"local.new","moved");
        assertEquals("local.new|moved/sub/file",ids(first).get(2));
        store.deletedTree("local.new","moved");
        assertEquals(2,ids(first).size());
        store.deleted("local.a",List.of("outside","not present","outside"));
        assertEquals(List.of("smb.a|"+b.entry().id),ids(second));
        store.removeSource("smb.a");
        assertTrue(ids(first).isEmpty());
        assertTrue(ids(second).isEmpty());
        assertEquals(2,store.lists().size());
    }

    @Test public void concurrentAppendsDeduplicateWithoutInterleavingBatches()throws Exception{
        long id=store.create("Repeated",List.of());
        List<Track> batch=new ArrayList<>();
        for(int i=0;i<1200;i++)batch.add(track("smb.x",Integer.toString(i)));
        var workers=Executors.newFixedThreadPool(2);
        try{
            var a=workers.submit(()->store.add(id,batch));
            var b=workers.submit(()->store.add(id,batch));
            assertEquals(1200,a.get(15,TimeUnit.SECONDS)+b.get(15,TimeUnit.SECONDS));
            assertEquals(1200,store.lists().get(0).count());
            assertEquals("1199",store.tracks(id).get(1199).entry().id);
            store.deleted("smb.x","0");
            assertEquals(1199,store.lists().get(0).count());
        }finally{workers.shutdownNow();}
    }
}
