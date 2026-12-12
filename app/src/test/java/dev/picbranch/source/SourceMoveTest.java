package dev.picbranch.source;

import dev.picbranch.R;
import dev.picbranch.core.Entry;
import dev.picbranch.core.LocalizedIOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

public class SourceMoveTest {
    @Test public void externalStorageUsesTheDocumentParentInsideTheGrant()throws Exception {
        assertEquals("primary:Pictures",LocalSource.moveParent("primary:Pictures",file("primary:Pictures/cover.png","cover.png")));
        assertEquals("primary:",LocalSource.moveParent("primary:",file("primary:cover.png","cover.png")));
        assertEquals("primary:Pictures/Nested",LocalSource.moveParent("primary:Pictures",
                file("primary:Pictures/Nested/cover.png","cover.png")));
        assertThrows(LocalizedIOException.class,()->LocalSource.moveParent("primary:Pictures",
                file("primary:PicturesElsewhere/cover.png","cover.png")));
        assertThrows(LocalizedIOException.class,()->LocalSource.moveParent("primary:Pictures",
                file("primary:Pictures/../outside.png","outside.png")));
    }

    @Test public void smbKeepsTheSelectedNameAndCanMoveBackToTheShareRoot()throws Exception {
        Entry photo=file("source/cover.png","cover.png");
        assertEquals("target/cover.png",SmbSource.moveDestination(photo,"target"));
        assertEquals("cover.png",SmbSource.moveDestination(photo,""));
        var same=assertThrows(LocalizedIOException.class,()->SmbSource.moveDestination(photo,"SOURCE"));
        assertEquals(R.string.pb_source_move_same_folder,same.resource());
        assertThrows(LocalizedIOException.class,()->SmbSource.moveDestination(file("source/cover.png","../outside.png"),"target"));
        var folder=new Entry("source/folder","folder","",true,-1,-1);
        assertThrows(LocalizedIOException.class,()->SmbSource.moveDestination(folder,"target"));
    }

    @Test public void movesAndDeletesDisposableFilesAndPreservesTheConflictingOriginal()throws Exception {
        String port=System.getenv("PICBRANCH_MOVE_FIXTURE_PORT");
        Assume.assumeTrue("Requires an isolated writable loopback fixture",port!=null && !port.isEmpty());
        var endpoint=new SmbEndpoint("127.0.0.1",Integer.parseInt(port),"PB_MOVE",
                "","","fixture","picbranch-move-fixture".toCharArray());
        try(SmbSource source=new SmbSource(endpoint,SmbSource.config().build())){
            source.verifyRoot();
            Entry collision=entry(source,"source","conflict.txt");
            assertThrows(LocalizedIOException.class,()->source.moveFile(collision,"destination"));
            assertEquals("source copy",contents(source,collision.id));
            assertEquals("destination copy",contents(source,"destination/conflict.txt"));
            for(String name:new String[]{"one.txt","two.txt"}){
                Entry original=entry(source,"source",name);
                assertEquals("destination/"+name,source.moveFile(original,"destination"));
                assertEquals(name,contents(source,"destination/"+name));
                ArrayList<Entry> remaining=new ArrayList<>();
                source.list("source",remaining::add,()->{});
                assertFalse(remaining.stream().anyMatch(item->item.name.equals(name)));
            }
            for(String name:new String[]{"one.txt","two.txt"})source.deleteSelected(entry(source,"destination",name));
            ArrayList<Entry> destination=new ArrayList<>();
            source.list("destination",destination::add,()->{});
            assertEquals(1,destination.size());
            assertEquals("conflict.txt",destination.get(0).name);
            assertEquals("destination copy",contents(source,destination.get(0).id));
        }
    }

    private static Entry entry(SmbSource source,String parent,String name)throws Exception{
        ArrayList<Entry> entries=new ArrayList<>();
        source.list(parent,entries::add,()->{});
        return entries.stream().filter(item->item.name.equals(name)).findFirst().orElseThrow();
    }

    private static String contents(SmbSource source,String id)throws Exception{
        try(InputStream stream=source.open(id)){
            return new String(stream.readAllBytes(),StandardCharsets.UTF_8);
        }
    }

    private static Entry file(String id,String name){return new Entry(id,name,"image/png",false,64,1000);}
}
