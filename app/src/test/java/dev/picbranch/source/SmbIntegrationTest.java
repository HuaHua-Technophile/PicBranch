package dev.picbranch.source;

import com.hierynomus.mssmb2.SMB2Dialect;
import com.hierynomus.protocol.commons.socket.ProxySocketFactory;
import com.hierynomus.smbj.SmbConfig;
import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.net.Socket;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Assume;
import org.junit.Test;
import static org.junit.Assert.*;

/** Opt in with PICBRANCH_SMB_HOST and PICBRANCH_SMB_SHARE pointing to the documented three-picture fixture. */
public class SmbIntegrationTest {
    private static String env(String name, String fallback) {
        return System.getenv().getOrDefault("PICBRANCH_SMB_" + name, fallback);
    }

    private static SmbSource openFixture(Gate network) throws IOException {
        return openFixture(network,env("BASE",""));
    }

    private static SmbSource openFixture(Gate network,String directory) throws IOException {
        String host = env("HOST", ""), share = env("SHARE", "");
        Assume.assumeTrue("缺少专用 SMB 测试共享", !host.isEmpty() && !share.isEmpty());
        SmbConfig.Builder config = SmbSource.config().withSocketFactory(network);
        if (!env("DIALECT", "").isEmpty()) {
            SMB2Dialect dialect = SMB2Dialect.valueOf(env("DIALECT", ""));
            config.withDialects(dialect).withEncryptData(dialect.isSmb3x());
        }
        SmbEndpoint fixture = new SmbEndpoint(host, Integer.parseInt(env("PORT", "445")), share,
                directory, env("DOMAIN", ""), env("USER", ""), env("PASSWORD", "").toCharArray());
        return new SmbSource(fixture, config.build());
    }

    private static final class Gate extends ProxySocketFactory {
        boolean offline;
        Socket socket;

        @Override public Socket createSocket(String address, int port) throws IOException {
            if (offline) throw new IOException("测试网络离线");
            return socket = super.createSocket(address, port);
        }

        void disconnect() throws IOException {
            offline = true;
            socket.close();
        }
    }

    private static void compareManifest(Source source) throws IOException {
        ArrayDeque<String> pending = new ArrayDeque<>();
        pending.add(source.root());
        Set<String> images = new HashSet<>();
        while (!pending.isEmpty()) {
            source.list(pending.remove(), entry -> {
                if (entry.directory) {
                    pending.add(entry.id);
                } else if (entry.name.endsWith(".png") || entry.name.endsWith(".jpg")) {
                    assertTrue("图片重复", images.add(entry.id));
                    try (InputStream in = source.open(entry.id)) {
                        byte[] bytes = in.readAllBytes();
                        assertEquals(entry.size, bytes.length);
                        if (entry.name.endsWith(".png")) assertArrayEquals(new byte[]{(byte) 137,80,78,71},
                                java.util.Arrays.copyOf(bytes, 4));
                        else assertArrayEquals(new byte[]{(byte) 255,(byte) 216},
                                java.util.Arrays.copyOf(bytes, 2));
                    }
                }
            }, () -> {});
        }
        assertEquals(Set.of("a/同名.jpg", "b/同名.jpg", "b/深/图.png"), images);
    }

    @Test public void shareReadRejectsChangedItemAndDoesNotReadItsSibling() throws Exception {
        try(SmbSource source=openFixture(new Gate())){
            var items=new java.util.ArrayList<dev.picbranch.core.Entry>();
            source.list("a",items::add,()->{});
            assertEquals(1,items.size());
            var item=items.get(0);
            assertEquals("a/同名.jpg",item.id);
            var stale=new dev.picbranch.core.Entry(item.id,item.name,item.mime,false,item.size,item.modified+1);
            assertThrows(IOException.class,()->Sources.readForShare(source,stale,in->fail("stale item was read")));
            Sources.readForShare(source,item,in->assertEquals(item.size,in.readAllBytes().length));
            compareManifest(source);
        }
    }

    @Test public void manifestCancellationAndTransportLoss() throws Exception {
        Gate network = new Gate();
        long disconnected;
        try (SmbSource source = openFixture(network)) {
            source.verifyRoot();
            compareManifest(source);
            AtomicBoolean stop = new AtomicBoolean();
            assertThrows(InterruptedIOException.class, () -> source.list(source.root(),
                    entry -> stop.set(true), () -> {
                        if (stop.get()) throw new InterruptedIOException();
                    }));
            disconnected=System.nanoTime();
            network.disconnect();
            assertThrows(SourceUnavailableException.class, () -> source.list(source.root(), entry -> {}, () -> {}));
        }
        try (Source reopened = openFixture(new Gate())) {
            compareManifest(reopened);
            System.out.println("SMB disconnect to verified 3-image manifest (ms)="+(System.nanoTime()-disconnected)/1_000_000);
        }
        try(SmbSource invalid=openFixture(new Gate(),env("BASE","")+"/a/同名.jpg")){
            assertThrows(IOException.class,invalid::verifyRoot);
        }
    }
}
