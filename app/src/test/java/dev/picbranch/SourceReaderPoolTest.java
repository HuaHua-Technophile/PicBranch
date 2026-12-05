package dev.picbranch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import dev.picbranch.core.Cancel;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public final class SourceReaderPoolTest {
    private final List<Connection> connections = new ArrayList<>();
    private final SourceReaderPool readers = new SourceReaderPool(key -> {
        Connection next = new Connection(connections.size() + 1);
        connections.add(next);
        return next;
    }, source -> ((Connection) source).close());

    @Test public void transportFailureRetiresReaderBeforeFirstRetryButKeepsItsLeases() throws Exception {
        byte[] buffer = new byte[1];
        InputStream old = readers.open("smb.album", "disconnect"), staleLease = readers.open("smb.album", "other");
        try (old; staleLease) {
            assertEquals(1, old.read(buffer));
            assertEquals(1, buffer[0]);
            assertThrows(SourceUnavailableException.class, () -> old.read(buffer));

            try (InputStream retry = readers.open("smb.album", "disconnect")) {
                assertEquals("第一次重试应使用新会话", 2, retry.read());
            }
            assertThrows(SourceUnavailableException.class, staleLease::read);
            old.close();
            assertEquals("仍有旧租约时保留旧会话", 0, connections.get(0).closes);
            try (InputStream again = readers.open("smb.album", "other")) {
                assertEquals("旧流的后续失败不会退休新会话", 2, again.read());
            }
        }
        assertEquals(1, connections.get(0).closes);
        assertEquals(0, connections.get(1).closes);
        readers.retire();
        assertEquals(1, connections.get(1).closes);
    }

    @Test public void skipFailureOnPreviousSourceLeavesCurrentSourceOpen() throws Exception {
        try (InputStream previous = readers.open("smb.previous", "skip failure");
             InputStream current = readers.open("smb.current", "other")) {
            assertEquals(0, connections.get(0).closes);
            assertThrows(SourceUnavailableException.class, () -> previous.skip(4));
            try (InputStream same = readers.open("smb.current", "other")) {
                assertEquals(2, same.read());
            }
            assertEquals(2, current.read());
        }
        assertEquals(1, connections.get(0).closes);
        readers.retire();
        assertEquals(1, connections.get(1).closes);
    }

    @Test public void missingOrUnreadableFileDoesNotRetireHealthySource() throws Exception {
        assertThrows(IOException.class, () -> readers.open("smb.album", "missing"));
        assertThrows(IllegalStateException.class, () -> readers.open("smb.album", "invalid"));
        try (InputStream restricted = readers.open("smb.album", "unreadable")) {
            assertThrows(IOException.class, restricted::read);
        }
        try (InputStream healthy = readers.open("smb.album", "other")) {
            assertEquals(1, healthy.read());
        }
        assertEquals(1, connections.size());
        readers.retire();
        assertEquals(1, connections.get(0).closes);
    }

    private static final class Connection implements Source {
        private final int number;
        private boolean unavailable;
        private int closes;

        Connection(int number) { this.number = number; }

        @Override public String root() { return ""; }
        @Override public void list(String directory, Sink sink, Cancel cancel) { }

        @Override public InputStream open(String id) throws IOException {
            check();
            if (id.equals("missing")) throw new IOException("missing file");
            if (id.equals("invalid")) throw new IllegalStateException("invalid file");
            return new InputStream() {
                boolean read;

                @Override public int read() throws IOException {
                    check();
                    if (id.equals("unreadable")) throw new IOException("access to this file denied");
                    if (id.equals("disconnect") && read) disconnect();
                    read = true;
                    return number;
                }

                @Override public int read(byte[] data, int offset, int length) throws IOException {
                    if (length == 0) return 0;
                    data[offset] = (byte) read();
                    return 1;
                }

                @Override public long skip(long n) throws IOException {
                    if (id.equals("skip failure")) disconnect();
                    return n;
                }
            };
        }

        private void check() throws SourceUnavailableException {
            if (unavailable || closes > 0) throw new SourceUnavailableException("transport lost");
        }

        private void disconnect() throws SourceUnavailableException {
            unavailable = true;
            throw new SourceUnavailableException("transport lost");
        }

        @Override public void close() { closes++; }
    }
}
