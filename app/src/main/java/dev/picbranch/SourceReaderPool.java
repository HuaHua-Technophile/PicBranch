package dev.picbranch;

import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Keeps the current reader reusable until a transport failure or a source change. */
final class SourceReaderPool {
    @FunctionalInterface interface Connector { Source open(String key) throws IOException; }

    private static final class Reader {
        final String key;
        final Source source;
        final long request;
        int leases;
        boolean retired;

        Reader(String key, Source source, long request) {
            this.key = key;
            this.source = source;
            this.request = request;
        }
    }

    private final Connector connector;
    private final Consumer<Source> closeSource;
    private Reader current;
    private long generation, requests;

    SourceReaderPool(Connector connector, Consumer<Source> closeSource) {
        this.connector = connector;
        this.closeSource = closeSource;
    }

    InputStream open(String key, String id) throws IOException {
        Reader owner = acquire(key);
        try {
            return new Lease(owner, owner.source.open(id));
        } catch (IOException | RuntimeException failure) {
            if (failure instanceof SourceUnavailableException) retire(owner);
            release(owner);
            throw failure;
        }
    }

    synchronized void retire() {
        retireSource(null);
    }

    synchronized void retireSource(String key) {
        // Also reject a connection still being created outside the lock.
        generation++;
        if (current != null && (key==null || current.key.equals(key))) retire(current);
    }

    private synchronized void retire(Reader owner) {
        if (current != owner) return;
        current = null;
        owner.retired = true;
        if (owner.leases == 0) closeSource.accept(owner.source);
    }

    private Reader acquire(String key) throws IOException {
        while (!Thread.currentThread().isInterrupted()) {
            long version, request;
            synchronized (this) {
                if (current != null && current.key.equals(key)) {
                    current.leases++;
                    return current;
                }
                version = generation;
                request = ++requests;
            }
            // Reopen outside the lock, then verify that an explicit refresh did not supersede it.
            Source candidate;
            try { candidate = connector.open(key); }
            catch (IOException | RuntimeException failure) {
                synchronized (this) {
                    if (version == generation) throw failure;
                }
                continue;
            }
            synchronized (this) {
                if (version == generation && !Thread.currentThread().isInterrupted()) {
                    if (current != null && current.key.equals(key)) {
                        closeSource.accept(candidate);
                        current.leases++;
                        return current;
                    }
                    Reader opened = new Reader(key, candidate, request);
                    opened.leases = 1;
                    if (current != null && current.request > request) {
                        // A slower request can finish using its own source without replacing the newer one.
                        opened.retired = true;
                    } else {
                        if (current != null) retire(current);
                        current = opened;
                    }
                    return opened;
                }
            }
            closeSource.accept(candidate);
        }
        throw new InterruptedIOException("来源读取已取消");
    }

    private synchronized void release(Reader owner) {
        if (--owner.leases == 0 && owner.retired) closeSource.accept(owner.source);
    }

    private final class Lease extends FilterInputStream {
        private final Reader owner;
        private final AtomicBoolean released = new AtomicBoolean();

        Lease(Reader owner, InputStream stream) {
            super(stream);
            this.owner = owner;
        }

        @Override public int read() throws IOException {
            try { return super.read(); }
            catch (SourceUnavailableException failure) { retire(owner); throw failure; }
        }

        @Override public int read(byte[] data, int offset, int length) throws IOException {
            try { return super.read(data, offset, length); }
            catch (SourceUnavailableException failure) { retire(owner); throw failure; }
        }

        @Override public long skip(long n) throws IOException {
            try { return super.skip(n); }
            catch (SourceUnavailableException failure) { retire(owner); throw failure; }
        }

        @Override public void close() throws IOException {
            if (!released.compareAndSet(false, true)) return;
            try { super.close(); }
            catch (SourceUnavailableException failure) { retire(owner); throw failure; }
            finally { release(owner); }
        }
    }
}
