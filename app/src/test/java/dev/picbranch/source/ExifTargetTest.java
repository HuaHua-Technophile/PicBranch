package dev.picbranch.source;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Random;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class ExifTargetTest {
    @Rule public final TemporaryFolder folder=new TemporaryFolder();

    private static byte[] pattern(int size){
        byte[] bytes=new byte[size];
        new Random(size).nextBytes(bytes);
        return bytes;
    }

    private File snapshot(byte[] data)throws IOException{
        File file=folder.newFile();
        Files.write(file.toPath(),data);
        return file;
    }

    private static final class Memory implements ExifTarget.Handle {
        byte[] content;
        int writes,flushes;
        boolean shortWrite,disconnected,corrupt;

        Memory(byte[] original){content=original.clone();}
        public long length(){return content.length;}
        public int read(byte[] b,long pos,int n){
            System.arraycopy(content,(int)pos,b,0,n);
            return n;
        }
        public long write(byte[] b,long pos,int n)throws IOException{
            writes++;
            if(disconnected && writes>=2)throw new IOException("Disconnected");
            int count=shortWrite && writes==2?n-1:n;
            if(pos+count>content.length)content=Arrays.copyOf(content,(int)pos+count);
            System.arraycopy(b,0,content,(int)pos,count);
            return count;
        }
        public void finish(long size){
            content=Arrays.copyOf(content,(int)size);
            if(++flushes==1 && corrupt)content[content.length-1]^=1;
        }
    }

    private final byte[] original=pattern(100001),edited=pattern(150005);

    @Test public void rejectSameSizeChangeBeforeFirstWrite()throws IOException{
        Memory target=new Memory(original);
        target.content[original.length-1]^=1;
        byte[] changed=target.content.clone();
        assertThrows(IOException.class,()->ExifTarget.update(target,snapshot(original),snapshot(edited)));
        assertEquals(0,target.writes);
        assertArrayEquals(changed,target.content);
    }

    @Test public void growThenShrinkOnSameHandle()throws IOException{
        Memory target=new Memory(original);
        ExifTarget.update(target,snapshot(original),snapshot(edited));
        assertArrayEquals(edited,target.content);
        ExifTarget.update(target,snapshot(edited),snapshot(original));
        assertArrayEquals(original,target.content);
    }

    @Test public void shortWriteRestoresOriginalIncludingLength()throws IOException{
        Memory target=new Memory(original);
        target.shortWrite=true;
        File backup=snapshot(original);
        IOException failure=assertThrows(IOException.class,()->ExifTarget.update(target,backup,snapshot(edited)));
        assertFalse(failure instanceof ExifTarget.Uncertain);
        assertEquals(1,target.flushes);
        assertArrayEquals(original,target.content);
        assertArrayEquals(original,Files.readAllBytes(backup.toPath()));
    }

    @Test public void corruptionDetectedOnReadbackTriggersRollback()throws IOException{
        Memory target=new Memory(original);
        target.corrupt=true;
        IOException failure=assertThrows(IOException.class,()->ExifTarget.update(target,snapshot(original),snapshot(edited)));
        assertFalse(failure instanceof ExifTarget.Uncertain);
        assertEquals(2,target.flushes);
        assertArrayEquals(original,target.content);
    }

    @Test public void lostConnectionDuringRollbackRequiresRecovery()throws IOException{
        Memory target=new Memory(original);
        target.disconnected=true;
        File backup=snapshot(original);
        assertThrows(ExifTarget.Uncertain.class,()->ExifTarget.update(target,backup,snapshot(edited)));
        assertEquals(3,target.writes);
        assertFalse(Arrays.equals(original,target.content));
        assertArrayEquals(original,Files.readAllBytes(backup.toPath()));
    }
}
