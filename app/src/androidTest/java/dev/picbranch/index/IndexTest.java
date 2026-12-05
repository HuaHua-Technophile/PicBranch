package dev.picbranch.index;

import static org.junit.Assert.*;
import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import dev.picbranch.core.Sink;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class IndexTest {
    private final String key = UUID.randomUUID().toString();
    private final Cancel running = () -> {};
    private Index index;
    private Context context;

    @Before public void open() {
        context = ApplicationProvider.getApplicationContext();
        index = new Index(context);
    }

    @After public void cleanup() {
        index.clear(key);
        index.close();
    }

    abstract static class Tree implements Source {
        @Override public String root() { return "root"; }
        @Override public InputStream open(String id) { throw new AssertionError(); }
        @Override public void close() {}
    }

    private static Entry dir(String id) { return new Entry(id, id, "", true, -1, -1); }
    private static Entry file(String id, String name) {
        return new Entry(id, name, "", false, 32, 15);
    }

    private List<String> pageIds(int start, int size) {
        List<String> ids = new ArrayList<>();
        for (Entry entry : index.page(key, start, size)) ids.add(entry.id);
        return ids;
    }

    @Test public void cachedReopenAndPartialRefreshKeepReachableAndPreviousItems() throws Exception {
        AtomicBoolean failA = new AtomicBoolean(false);
        Source tree = new Tree() {
            @Override public void list(String id, Sink sink, Cancel cancel) throws IOException {
                switch (id) {
                    case "root":
                        sink.accept(dir("a")); sink.accept(dir("b"));
                        sink.accept(file("not-an-image", "ignore.txt")); break;
                    case "a":
                        if (failA.get()) throw new IOException("offline");
                        sink.accept(file("a/同名.jpg", "同名.jpg")); break;
                    case "b":
                        sink.accept(file("b/同名.jpg", "同名.jpg")); sink.accept(dir("深")); break;
                    case "深":
                        sink.accept(file("b/深/图.png", "图.png"));
                        if (failA.get()) sink.accept(file("new", "新图.JPEG"));
                        sink.accept(dir("root")); break;
                    default: throw new AssertionError(id);
                }
            }
        };
        List<Integer> observed = new ArrayList<>();
        index.scan(key, tree, running, () -> observed.add(index.count(key)));
        assertEquals("目录可以先发布，首张图片仍单独提交",Integer.valueOf(1),
                observed.stream().filter(count->count>0).findFirst().orElse(null));
        List<String> known = Arrays.asList("a/同名.jpg", "b/同名.jpg", "b/深/图.png");
        assertEquals(known, pageIds(0, 10));
        assertTrue(index.isComplete(key));
        index.close();
        index = new Index(context);
        assertEquals(known, pageIds(0, 10));
        failA.set(true);
        try {
            index.scan(key, tree, running, () -> {});
            fail("partial refresh must be visible");
        } catch (IOException expected) { assertFalse(index.isComplete(key)); }
        assertEquals(known, pageIds(0, 3));
        assertEquals(Collections.singletonList("new"), pageIds(3, 3));
        failA.set(false);
        index.scan(key, tree, running, () -> {});
        assertEquals(-1, index.position(key, "new"));
        assertEquals(known, pageIds(0, 20));
        assertTrue(index.isComplete(key));
    }

    @Test public void pruningCompactsMultipleWindowsAndKeepsStableRelativeOrder() throws Exception {
        AtomicBoolean prune = new AtomicBoolean(false);
        Source tree = new Tree() {
            @Override public void list(String dir, Sink sink, Cancel cancel) throws IOException {
                for (int i = 0; i < 900; i++) {
                    int n = prune.get() ? 899 - i : i;
                    if (!prune.get() || n % 3 != 0) sink.accept(file("id" + n, n + ".png"));
                }
                if (prune.get()) {
                    sink.accept(file("new", "new.webp"));
                    sink.accept(file("new", "renamed.webp"));
                }
            }
        };
        index.scan(key, tree, running, () -> {});
        prune.set(true);
        index.scan(key, tree, running, () -> {});
        List<String> known = new ArrayList<>();
        for (int i = 0; i < 900; i++) if (i % 3 != 0) known.add("id" + i);
        known.add("new");
        List<String> actual = new ArrayList<>();
        for (int i = 0; i < index.count(key); i += 37) actual.addAll(pageIds(i, 37));
        assertEquals(known, actual);
        assertEquals(known.size(), index.count(key));
        for (int i : new int[]{0, 37, 256, 512, 600}) assertEquals(i, index.position(key, known.get(i)));
        assertEquals("renamed.webp", index.page(key, 600, 1).get(0).name);
    }

    @Test public void cancellationAfterFirstPublishedImageKeepsCacheAndStopsEnumeration() throws Exception {
        AtomicBoolean stop = new AtomicBoolean(false);
        AtomicInteger emitted = new AtomicInteger();
        Cancel cancellation = () -> { if (stop.get()) throw new IOException("cancelled"); };
        Source tree = new Tree() {
            @Override public void list(String dir, Sink sink, Cancel cancel) throws IOException {
                for (int i = 0; i < 200; i++) {
                    cancel.check();
                    emitted.incrementAndGet();
                    sink.accept(file("id" + i, i + ".png"));
                }
            }
        };
        try {
            index.scan(key, tree, cancellation, () -> stop.set(true));
            fail("scan must be cancelled");
        } catch (IOException expected) {
            assertEquals(1, emitted.get());
            assertEquals(1, index.count(key));
            assertFalse(index.isComplete(key));
            assertEquals(Collections.singletonList("id0"), pageIds(0, 20));
        }
        index.scan(key, tree, running, () -> {});
        assertEquals(200, index.count(key));
        assertTrue(index.isComplete(key));
    }

    @Test public void anAlreadyCancelledRefreshCannotInvalidatePreviousGeneration() throws Exception {
        Source tree = new Tree() {
            @Override public void list(String dir, Sink sink, Cancel cancel) throws IOException {
                sink.accept(file("known", "known.png"));
            }
        };
        index.scan(key, tree, running, () -> {});
        Cancel stopped = () -> { throw new IOException("cancelled before start"); };
        try {
            index.scan(key, tree, stopped, () -> {});
            fail("cancelled scan must exit");
        } catch (IOException expected) {
            assertTrue(index.isComplete(key));
            assertEquals(Collections.singletonList("known"), pageIds(0, 1));
        }
    }

    @Test public void transportLossStopsQueuedDirectoryRequestsAndPreservesCachedEntries() throws Exception {
        Source initial = new Tree() {
            @Override public void list(String dir, Sink sink, Cancel cancel) throws IOException {
                sink.accept(file("cached", "known.jpg"));
            }
        };
        index.scan(key, initial, running, () -> {});
        AtomicInteger requests = new AtomicInteger();
        Source offline = new Tree() {
            @Override public void list(String id, Sink sink, Cancel cancel) throws IOException {
                requests.incrementAndGet();
                if (!id.equals(root())) throw new SourceUnavailableException("offline");
                sink.accept(file("recent", "recent.jpeg"));
                sink.accept(file("buffered", "buffered.jpeg"));
                for (int i = 0; i < 1000; i++) sink.accept(dir("child" + i));
            }
        };
        try {
            index.scan(key, offline, running, () -> {});
            fail("offline scan cannot finish");
        } catch (SourceUnavailableException expected) {
            assertEquals(2, requests.get());
            assertFalse(index.isComplete(key));
            assertEquals(Arrays.asList("cached", "recent", "buffered"), pageIds(0, 10));
        }
    }
}
