package dev.picbranch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import dev.picbranch.core.Cancel;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;

public final class SourceReaderPoolTest {
    private final List<Connection> connections = new ArrayList<>();
    private final SourceReaderPool readers = new SourceReaderPool(key -> {
        Connection next = new Connection(connections.size() + 1);
        connections.add(next);
        return next;
    }, source -> ((Connection) source).close());

    @Test public void removedImportCannotReuseAnOpenReaderAndOtherImportsStayConnected() throws Exception {
        var exists=new java.util.concurrent.atomic.AtomicBoolean(true);
        Connection prior=new Connection(1),updated=new Connection(2);
        AtomicInteger connections=new AtomicInteger();
        SourceReaderPool pool=new SourceReaderPool(key->{
            if(!exists.get())throw new IOException("Source removed");
            return connections.incrementAndGet()==1?prior:updated;
        },source->((Connection)source).close());
        try(InputStream lease=pool.open("smb.album","first")){
            pool.retireSource("smb.another");
            try(InputStream same=pool.open("smb.album","second")){assertEquals(1,same.read());}
            exists.set(false);
            pool.retireSource("smb.album");
            assertThrows(IOException.class,()->pool.open("smb.album","third"));
            assertEquals(0,prior.closes);
            exists.set(true);
            try(InputStream replacement=pool.open("smb.album","fourth")){assertEquals(2,replacement.read());}
        }
        assertEquals(1,prior.closes);
        pool.retire();
        assertEquals(1,updated.closes);
    }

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

    @Test public void refreshRejectsAConnectionThatStartedBeforeRetirementEvenWhenPoolWasEmpty() throws Exception {
        Connection stale = new Connection(1), fresh = new Connection(2);
        CountDownLatch connecting = new CountDownLatch(1), continueOpening = new CountDownLatch(1);
        AtomicInteger attempts = new AtomicInteger();
        SourceReaderPool pool = new SourceReaderPool(key -> {
            if (attempts.incrementAndGet() > 1) return fresh;
            connecting.countDown();
            awaitConnector(continueOpening);
            return stale;
        }, source -> ((Connection) source).close());

        FutureTask<InputStream> pending = new FutureTask<>(() -> pool.open("smb.album", "other"));
        new Thread(pending, "pool-orphan-candidate").start();
        try {
            assertTrue(connecting.await(5, TimeUnit.SECONDS));
            pool.retire();
            try (InputStream current = pool.open("smb.album", "other")) {
                assertEquals(2, current.read());
                continueOpening.countDown();
                try (InputStream reopened = pending.get(5, TimeUnit.SECONDS)) {
                    assertEquals(2, reopened.read());
                    assertEquals(1, stale.closes);
                    pool.retire();
                    assertEquals(0, fresh.closes);
                    assertEquals(2, current.read());
                    assertEquals(2, reopened.read());
                }
                assertEquals(0, fresh.closes);
            }
            assertEquals(1, fresh.closes);
            assertEquals(2, attempts.get());
        } finally {
            continueOpening.countDown();
            pool.retire();
        }
    }

    @Test public void slowerDifferentSourceDoesNotReplaceTheNewerHealthySession() throws Exception {
        Connection slow = new Connection(1), fresh = new Connection(2);
        CountDownLatch connecting = new CountDownLatch(1), continueOpening = new CountDownLatch(1);
        AtomicInteger fastAttempts = new AtomicInteger();
        SourceReaderPool pool = new SourceReaderPool(key -> {
            if (key.equals("smb.fast")) {
                fastAttempts.incrementAndGet();
                return fresh;
            }
            connecting.countDown();
            awaitConnector(continueOpening);
            return slow;
        }, source -> ((Connection) source).close());

        FutureTask<InputStream> pending = new FutureTask<>(() -> pool.open("smb.slow", "other"));
        new Thread(pending, "pool-slow-source").start();
        try {
            assertTrue(connecting.await(5, TimeUnit.SECONDS));
            try (InputStream current = pool.open("smb.fast", "other")) {
                continueOpening.countDown();
                try (InputStream slower = pending.get(5, TimeUnit.SECONDS)) {
                    assertEquals(1, slower.read());
                    assertEquals(0, slow.closes);
                    try (InputStream newer = pool.open("smb.fast", "other")) {
                        assertEquals(2, newer.read());
                        assertEquals(2, current.read());
                        assertEquals(1, fastAttempts.get());
                    }
                }
                assertEquals(1, slow.closes);
            }
            assertEquals(0, fresh.closes);
        } finally {
            continueOpening.countDown();
            pool.retire();
        }
        assertEquals(1, fresh.closes);
    }

    private static void awaitConnector(CountDownLatch latch) throws IOException {
        try { assertTrue(latch.await(5, TimeUnit.SECONDS)); }
        catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IOException(interrupted);
        }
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
