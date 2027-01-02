package dev.picbranch.source;

import dev.picbranch.core.Source;
import dev.picbranch.core.Entry;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import static org.junit.Assert.*;

/** Shared by host and Android. No host, port, share or target path can be supplied by a caller. */
public final class DisposableSmbProbe {
    private static final String PNG="iVBORw0KGgoAAAANSUhEUgAAAAgAAAAGCAIAAABxZ0isAAAAHElEQVR4nGNU6jvDgA0wYRUlWmLdhRA4m5FkOwCU9wTVy8IrFgAAAABJRU5ErkJggg==";
    final String share,id;
    final char[] password;
    final byte[] expected;

    DisposableSmbProbe(byte[] data) throws IOException {
        String[] lines=new String(data,StandardCharsets.US_ASCII).trim().split("\\s+");
        if(lines.length!=2||!lines[0].matches("[0-9a-f]{32}")||!lines[1].matches("[0-9a-f]{48}"))
            throw new IOException("缺少本次专用夹具凭据");
        share="PB_DEL_"+lines[0].substring(0,12);
        id="probe-"+lines[0]+".png";
        password=lines[1].toCharArray();
        ByteArrayOutputStream marker=new ByteArrayOutputStream();
        marker.write(Base64.getDecoder().decode(PNG));
        marker.write(("PicBranch/disposable/"+lines[0]).getBytes(StandardCharsets.US_ASCII));
        expected=marker.toByteArray();
    }
    SmbSource connect() throws IOException {
        return new SmbSource(new SmbEndpoint("127.0.0.1",18447,share,"","","fixture",password),SmbSource.config().build());
    }
    Entry verifyExactFile(Source source) throws IOException {
        List<Entry> found=new ArrayList<>();
        source.list(source.root(),e->{
            assertFalse(e.directory);
            assertEquals(expected.length,e.size);
            assertEquals(id,e.id);
            found.add(e);
        },()->{});
        assertEquals(1,found.size());
        try(InputStream in=source.open(id)){
            byte[] bytes=new byte[expected.length];
            int pos=0;
            while(pos<bytes.length){
                int got=in.read(bytes,pos,bytes.length-pos);
                if(got<=0)throw new IOException("文件不是本次生成的合成图片");
                pos+=got;
            }
            assertEquals(-1,in.read());assertArrayEquals(expected,bytes);
        }
        return found.get(0);
    }
    void verifyDeleted(Source source) throws IOException {
        source.list(source.root(),e->{throw new AssertionError("夹具非空");},()->{});
    }
    public static void main(String[] ignored) throws Exception {
        if(ignored.length!=0)throw new IllegalArgumentException("No arguments permitted");
        DisposableSmbProbe fixture=new DisposableSmbProbe(Files.readAllBytes(Paths.get(
                System.getenv("TEMP"),"PicBranchTools","delete-fixture-token")));
        try(Source source=fixture.connect()){
            source.deleteSelected(fixture.verifyExactFile(source));
            fixture.verifyDeleted(source);
        }finally{Arrays.fill(fixture.password,'\0');}
        System.out.println("PASS SMB: unique file contents and single-item manifest verified before delete; empty after close");
    }
}
