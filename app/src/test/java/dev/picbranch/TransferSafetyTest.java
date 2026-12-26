package dev.picbranch;

import dev.picbranch.core.FileCopy;
import dev.picbranch.core.LocalizedIOException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.*;

public class TransferSafetyTest {
    @Test public void sameFileIsOnlyAnAllowedTargetForRename()throws Exception{
        var transfer=new SystemSelectionFiles.NameChecks();
        transfer.reserve("A.jpg",101,false);
        transfer.check("other.jpg",101);
        assertThrows(LocalizedIOException.class,()->transfer.check("a.JPG",101));
        assertThrows(LocalizedIOException.class,()->transfer.check("a.JPG",202));
        var rename=new SystemSelectionFiles.NameChecks();
        rename.reserve("A.jpg",101,true);
        rename.check("a.JPG",101);
        assertThrows(LocalizedIOException.class,()->rename.check("a.JPG",202));
    }

    @Test public void duplicateSelectionsMatchTheSameCaseRulesAsExistingFiles()throws Exception{
        var names=new SystemSelectionFiles.NameChecks();
        names.reserve("图Σ.jpg",1,false);
        names.reserve("图1.jpg",2,false);
        assertThrows(LocalizedIOException.class,()->names.reserve("图ς.JPG",3,false));
        assertThrows(LocalizedIOException.class,()->names.check("图ς.JPG",4));
    }

    @Test public void onlyCanonicalMediaPathsInTheAppropriateCollectionAreOffered(){
        for(boolean video:List.of(false,true)){
            assertTrue(SystemSelectionFiles.validPath("DCIM/Camera/",video));
            assertEquals(video,SystemSelectionFiles.validPath("Movies/Holiday/",video));
            assertEquals(!video,SystemSelectionFiles.validPath("Pictures/Holiday/",video));
            for(String path:List.of("DCIM//","DCIM/../","DCIM/.private/","DCIM/a//b/","/DCIM/","DCIM"))
                assertFalse(path,SystemSelectionFiles.validPath(path,video));
        }
    }

    @Test public void knownAndUnknownLengthsPreserveEveryByteAcrossBlocks()throws Exception{
        byte[] content=new byte[65539];
        content[0]=2;
        content[65538]=3;
        for(long length:new long[]{-1,content.length}){
            var out=new ByteArrayOutputStream();
            FileCopy.transfer(new ByteArrayInputStream(content),out,length);
            assertArrayEquals(content,out.toByteArray());
        }
        FileCopy.transfer(new ByteArrayInputStream(new byte[0]),new ByteArrayOutputStream(),0);
    }

    @Test public void staleLengthAndStalledReaderNeverPublishASuccess(){
        var out=new ByteArrayOutputStream();
        assertThrows(LocalizedIOException.class,()->FileCopy.transfer(new ByteArrayInputStream(new byte[3]),out,2));
        assertEquals(0,out.size());
        assertThrows(LocalizedIOException.class,()->FileCopy.transfer(new ByteArrayInputStream(new byte[3]),out,4));
        var stalled=new InputStream(){
            @Override public int read(){throw new AssertionError();}
            @Override public int read(byte[] buffer){return 0;}
        };
        assertThrows(LocalizedIOException.class,()->FileCopy.transfer(stalled,out,-1));
    }
}
