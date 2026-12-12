package dev.picbranch.source;

import dev.picbranch.R;
import dev.picbranch.core.Entry;
import dev.picbranch.core.LocalizedIOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

public class SourceCopyTest {
    @Test public void safDestinationKeepsTheNameAndStaysInsideTheGrant()throws Exception {
        Entry original=file("primary:Pictures/in/图.png","图.png");
        assertEquals("primary:Pictures/out/图.png",LocalSource.copyDestination("primary:Pictures",original,"primary:Pictures/out"));
        assertEquals("primary:图.png",LocalSource.copyDestination("primary:",original,"primary:"));
        assertThrows(LocalizedIOException.class,
                ()->LocalSource.copyDestination("primary:Pictures",original,"primary:PicturesElsewhere"));
        assertThrows(LocalizedIOException.class,
                ()->LocalSource.copyDestination("primary:Pictures",original,"primary:Pictures/../outside"));
        var same=assertThrows(LocalizedIOException.class,
                ()->LocalSource.copyDestination("primary:Pictures",original,"primary:Pictures/in"));
        assertEquals(R.string.pb_source_move_conflict,same.resource());
    }

    @Test public void smbCopyKeepsTheFileNameAndRejectsDirectoriesAndSelfCopies()throws Exception {
        Entry original=file("source/图.png","图.png");
        assertEquals("target/图.png",SmbSource.copyDestination(original,"target"));
        assertEquals("图.png",SmbSource.copyDestination(original,""));
        assertThrows(LocalizedIOException.class,()->SmbSource.copyDestination(original,"SOURCE"));
        assertThrows(LocalizedIOException.class,()->SmbSource.copyDestination(file("source/图.png","other.png"),"target"));
        assertThrows(LocalizedIOException.class,()->SmbSource.copyDestination(new Entry("source","source","",true,-1,-1),"target"));
    }

    @Test public void smbCopiesTwoFilesAndCleansItsStagingFileAfterAConflict()throws Exception {
        String port=System.getenv("PICBRANCH_COPY_FIXTURE_PORT");
        Assume.assumeTrue("Requires an isolated writable loopback fixture",port!=null && !port.isEmpty());
        var endpoint=new SmbEndpoint("127.0.0.1",Integer.parseInt(port),"PB_MOVE",
                "","","fixture","picbranch-move-fixture".toCharArray());
        try(SmbSource source=new SmbSource(endpoint,SmbSource.config().build())){
            source.verifyRoot();
            for(String name:List.of("one.txt","two.txt")){
                Entry original=entry(source,"source",name);
                assertEquals("destination/"+name,source.copyFile(original,"destination"));
                assertEquals(name,contents(source,original.id));
                assertEquals(name,contents(source,"destination/"+name));
                source.deleteSelected(entry(source,"destination",name));
            }
            Entry original=entry(source,"source","conflict.txt");
            var conflict=assertThrows(LocalizedIOException.class,()->source.copyFile(original,"destination"));
            assertEquals(R.string.pb_source_move_conflict,conflict.resource());
            assertEquals("source copy",contents(source,original.id));
            assertEquals("destination copy",contents(source,"destination/conflict.txt"));
            assertEquals(List.of("conflict.txt"),listing(source,"destination").stream().map(item->item.name)
                    .collect(java.util.stream.Collectors.toList()));

            Entry renamed=entry(source,"source","one.txt");
            assertThrows(LocalizedIOException.class,()->source.renameSelected(renamed,"two.txt"));
            assertEquals("source/renamed.txt",source.renameSelected(renamed,"renamed.txt"));
            assertEquals("one.txt",contents(source,"source/renamed.txt"));
            assertFalse(listing(source,"source").stream().anyMatch(item->item.name.equals("one.txt")));
        }
    }

    private static java.util.List<Entry> listing(SmbSource source,String parent)throws Exception{
        ArrayList<Entry> entries=new ArrayList<>();
        source.list(parent,entries::add,()->{});
        return entries;
    }

    private static Entry entry(SmbSource source,String parent,String name)throws Exception{
        return listing(source,parent).stream().filter(item->item.name.equals(name)).findFirst().orElseThrow();
    }

    private static String contents(SmbSource source,String id)throws Exception{
        try(InputStream stream=source.open(id)){
            return new String(stream.readAllBytes(),StandardCharsets.UTF_8);
        }
    }

    private static Entry file(String id,String name){return new Entry(id,name,"image/png",false,64,1000);}
}
