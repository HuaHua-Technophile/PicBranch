package dev.picbranch.ui;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.util.Set;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public final class ExifGuardTest {
    @Rule public final TemporaryFolder dir=new TemporaryFolder();

    private File sample(String mime,int tag,int value)throws Exception{
        byte[] tiff=ByteBuffer.allocate(26).order(ByteOrder.LITTLE_ENDIAN)
                .putShort((short)0x4949).putShort((short)42).putInt(8).putShort((short)1)
                .putShort((short)tag).putShort((short)4).putInt(1).putInt(value).putInt(0).array();
        ByteBuffer output=ByteBuffer.allocate(64);
        switch(mime){
            case "image/jpeg" -> output.putInt(0xffd8ffe1).putShort((short)(tiff.length+8))
                    .putInt(0x45786966).putShort((short)0).put(tiff).putShort((short)0xffda);
            case "image/png" -> output.putLong(0x89504e470d0a1a0aL).putInt(tiff.length)
                    .putInt(0x65584966).put(tiff).putInt(0);
            case "image/webp" -> output.putInt(0x52494646).putInt(Integer.reverseBytes(12+tiff.length))
                    .putInt(0x57454250).putInt(0x45584946).putInt(Integer.reverseBytes(tiff.length)).put(tiff);
            default -> throw new AssertionError();
        }
        File f=dir.newFile();
        Files.write(f.toPath(),java.util.Arrays.copyOf(output.array(),output.position()));
        return f;
    }

    @Test public void unknownTagCannotDisappearOrChange()throws Exception{
        for(String mime:new String[]{"image/jpeg","image/png","image/webp"}){
            var before=sample(mime,0xc7f1,12);
            var edits=Set.of("Artist");
            ExifGuard.verify(before,sample(mime,0xc7f1,12),mime,edits);
            var missing=sample(mime,0x013b,12);
            var changed=sample(mime,0xc7f1,23);
            assertThrows(IOException.class,()->ExifGuard.verify(before,missing,mime,edits));
            assertThrows(IOException.class,()->ExifGuard.verify(before,changed,mime,edits));
        }
    }

    @Test public void onlyExplicitEditsCanChangeKnownTags()throws Exception{
        String mime="image/jpeg";
        var before=sample(mime,0x013b,12);
        var edited=sample(mime,0x013b,23);
        ExifGuard.verify(before,edited,mime,Set.of("Artist"));
        assertThrows(IOException.class,()->ExifGuard.verify(before,edited,mime,Set.of("Make")));
    }

    @Test public void changedJpegScanIsRejected()throws Exception{
        var before=sample("image/jpeg",0x013b,12);
        var after=sample("image/jpeg",0x013b,23);
        Files.write(before.toPath(),new byte[]{1,2,3},java.nio.file.StandardOpenOption.APPEND);
        Files.write(after.toPath(),new byte[]{1,2,4},java.nio.file.StandardOpenOption.APPEND);
        assertThrows(IOException.class,()->ExifGuard.verify(before,after,"image/jpeg",Set.of("Artist")));
    }

    @Test public void invalidExifDirectoryIsRejected()throws Exception{
        var file=sample("image/jpeg",0x8769,Integer.MAX_VALUE);
        assertThrows(IOException.class,()->ExifGuard.verify(file,file,"image/jpeg",Set.of("Artist")));
    }
}
