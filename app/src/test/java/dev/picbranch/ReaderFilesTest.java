package dev.picbranch;

import static org.junit.Assert.*;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import java.util.List;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.junit.Test;

public class ReaderFilesTest {
    @Test public void outstandingShareBudgetNeverDeletesAnActiveGrant()throws Exception{
        var dir=java.nio.file.Files.createTempDirectory("picbranch-budget");
        var item=dir.resolve("sample.jpg");
        try{
            java.nio.file.Files.write(item,new byte[19]);
            assertEquals(1,ReaderShareProvider.remaining(dir.toFile(),20));
            assertEquals(0,ReaderShareProvider.remaining(dir.toFile(),18));
            assertEquals(0,ReaderShareProvider.remaining(dir.toFile(),100,1));
            assertEquals(19,java.nio.file.Files.size(item));
        }finally{
            java.nio.file.Files.deleteIfExists(item);
            java.nio.file.Files.deleteIfExists(dir);
        }
    }

    @Test public void renameAndDeleteFollowSourceIdentityAndPreserveQueueOrder(){
        Entry photo=new Entry("p","same.jpg","image/jpeg",false,42,100,"folder","Trip");
        var local=new SelectionPlayback.Track("local.a",photo);
        var remote=new SelectionPlayback.Track("smb.b",photo);
        var renamed=new SelectionPlayback.Track("local.a",photo.renamed("q","new.jpg"));
        var before=List.of(remote,local);
        var changed=SelectionPlayback.replaceTracks(before,new HomePhotoId("local.a","p"),renamed);
        assertEquals(List.of(remote,renamed),changed);
        assertEquals("folder",changed.get(1).entry().parentId);
        assertEquals("new.jpg",changed.get(1).entry().name);
        assertEquals("same.jpg",before.get(1).entry().name);
        assertEquals(List.of(remote),SelectionPlayback.replaceTracks(changed,new HomePhotoId("local.a","q"),null));
    }

    @Test public void sendPreservesBytesAcrossChunksEvenWithUnknownLength() throws IOException {
        byte[] bytes=new byte[131073];
        new java.util.Random(228).nextBytes(bytes);
        for(long length:new long[]{-1,0,bytes.length}){
            var copy=new ByteArrayOutputStream();
            ReaderShareProvider.transfer(new ByteArrayInputStream(bytes),copy,length,bytes.length);
            assertArrayEquals(bytes,copy.toByteArray());
        }
    }

    @Test public void rejectEmptyTruncatedOversizedAndInconsistentCopies(){
        assertThrows(IOException.class,()->ReaderShareProvider.transfer(
                new java.io.InputStream(){
                    public int read(){return 0;}
                    public int read(byte[] buffer){return 0;}
                },new ByteArrayOutputStream(),-1,32));
        for(int[] item:new int[][]{{0,0},{2,3},{4,3},{6,6},{6,-1}}){
            var copy=new ByteArrayOutputStream();
            assertThrows(IOException.class,()->ReaderShareProvider.transfer(
                    new ByteArrayInputStream(new byte[item[0]]),copy,item[1],5));
            assertTrue(copy.size()<=5);
        }
    }

    @Test public void shareCopiesKeepOnlySimpleFileExtensions(){
        assertEquals(".jpg",ReaderShareProvider.suffix("Trip.2026.jpg"));
        assertEquals(".img",ReaderShareProvider.suffix("file.jpg/other"));
        assertEquals(".img",ReaderShareProvider.suffix("file"));
        assertEquals(".img",ReaderShareProvider.suffix("a.12345678901"));
    }
}
