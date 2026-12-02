package dev.picbranch.ui;

import android.os.Handler;
import android.os.Looper;
import dev.picbranch.Catalog;
import dev.picbranch.core.Entry;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Main-thread, bounded shared window for both adapters. All database operations run on the reader. */
public final class PageWindow {
    public interface Loaded { void accept(int first, int size); }
    public interface Source { List<Entry> read(int first,int limit); }
    public static final int BLOCK = 64;
    private static final int MAX_PAGES = 12;
    private final LinkedHashMap<Integer, List<Entry>> pages = new LinkedHashMap<>(16, 0.75f, true);
    private final Map<Integer, Fetch> pending = new HashMap<>();
    private final ThreadPoolExecutor reader = new ThreadPoolExecutor(1, 1, 10, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Source source;
    private final Loaded loaded;
    private boolean closed;
    private int epoch;
    int count;

    PageWindow(Catalog catalog, String key, Loaded loaded) {
        this((first,limit)->catalog.page(key,first,limit),loaded);
    }
    public PageWindow(Source source,Loaded loaded){
        this.source=source;this.loaded=loaded;
    }
    public int size(){return count;}
    public void replace(int total,int first,List<Entry> primed){
        invalidate();count=total;
        if(!primed.isEmpty())pages.put(first/BLOCK,primed);
    }

    public Entry peek(int index) {
        if (index < 0 || index >= count) return null;
        List<Entry> row = pages.get(index / BLOCK);
        return row == null || index % BLOCK >= row.size() ? null : row.get(index % BLOCK);
    }

    public Entry get(int index) {
        Entry known = peek(index);
        if (closed || known != null || index < 0 || index >= count) return known;
        int block = index / BLOCK;
        if (!pending.containsKey(block)) {
            // Discard the oldest request the user flung past, leaving one slot for the latest viewport.
            if (reader.getQueue().size() >= MAX_PAGES) {
                Runnable obsolete = reader.getQueue().poll();
                if (obsolete instanceof Fetch) {
                    Fetch old = (Fetch)obsolete;
                    pending.remove(old.block);
                }
            }
            Fetch fetch = new Fetch(block, epoch);
            pending.put(block, fetch);
            reader.execute(fetch);
        }
        return null;
    }

    private final class Fetch implements Runnable {
        final int block, version;
        Fetch(int block, int version) { this.block = block; this.version = version; }
        @Override public void run() {
            int offset = block * BLOCK;
            List<Entry> entries;
            try { entries=source.read(offset,BLOCK); }
            catch (RuntimeException revoked) { entries=java.util.Collections.emptyList(); }
            List<Entry> result=entries;
            main.post(() -> {
                if (closed || epoch != version || pending.remove(block) != this) return;
                pages.put(block, result);
                if (pages.size() > MAX_PAGES) pages.remove(pages.keySet().iterator().next());
                int valid = Math.min(result.size(), count - offset);
                if (valid > 0) loaded.accept(offset, valid);
            });
        }
    }

    void invalidate() {
        epoch++;
        pages.clear();
        pending.clear();
        reader.getQueue().clear();
    }

    public void close() { closed = true; invalidate(); reader.shutdownNow(); }
}
