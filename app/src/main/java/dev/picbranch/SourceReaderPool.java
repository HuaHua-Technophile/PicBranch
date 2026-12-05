package dev.picbranch;

import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Keeps the current reader reusable until a transport failure or a source change. */
final class SourceReaderPool {
    @FunctionalInterface interface Connector { Source open(String key) throws IOException; }

    private static final class Reader {
        final String key;
        final Source source;
        int leases;
        boolean retired;

        Reader(String key, Source source) {
            this.key = key;
            this.source = source;
        }
    }

    private final Connector connector;
    private final Consumer<Source> closeSource;
    private Reader current;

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
        if (current != null) retire(current);
    }

    private synchronized void retire(Reader owner) {
        if (current != owner) return;
        current = null;
        owner.retired = true;
        if (owner.leases == 0) closeSource.accept(owner.source);
    }

    private Reader acquire(String key) throws IOException {
        synchronized (this) {
            if (current != null && current.key.equals(key)) {
                current.leases++;
                return current;
            }
        }
        // Connecting may block. No lease or UI caller waits behind the network under this lock.
        Source candidate = connector.open(key);
        synchronized (this) {
            if (current == null || !current.key.equals(key)) {
                retire();
                current = new Reader(key, candidate);
            } else closeSource.accept(candidate);
            current.leases++;
            return current;
        }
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
