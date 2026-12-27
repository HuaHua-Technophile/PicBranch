package dev.picbranch.ui;

import android.os.Handler;
import android.os.Looper;
import android.os.CancellationSignal;
import dev.picbranch.core.Entry;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Main-thread, bounded shared window for both adapters. All database operations run on the reader. */
public final class PageWindow {
    public interface Loaded { void accept(int first, int size); }
    public interface Source { List<Entry> read(int first,int limit); }
    public interface CancellableSource { List<Entry> read(int first,int limit,CancellationSignal signal); }
    public static final int BLOCK = 64;
    private static final int MAX_PAGES = 12;
    private final LinkedHashMap<Integer, List<Entry>> pages = new LinkedHashMap<>(16, 0.75f, true);
    private final Map<Integer, Fetch> pending = new HashMap<>();
    private final LinkedHashSet<Integer> failed = new LinkedHashSet<>();
    private final ThreadPoolExecutor reader = new ThreadPoolExecutor(1, 1, 10, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
    private final Handler main = new Handler(Looper.getMainLooper());
    private final CancellableSource source;
    private final Loaded loaded;
    private final Runnable loadFailed;
    private boolean closed,paused;
    private RangeRead rangeRead;
    private int epoch;
    int count;

    public PageWindow(Source source,Loaded loaded){
        this((first,limit,signal)->source.read(first,limit),loaded);
    }
    public PageWindow(CancellableSource source,Loaded loaded){
        this(source,loaded,null);
    }
    PageWindow(CancellableSource source,Loaded loaded,Runnable loadFailed){
        this.source=source;this.loaded=loaded;this.loadFailed=loadFailed;
    }
    public int size(){return count;}
    public void replace(int total,int first,List<Entry> primed){
        invalidate();count=total;
        if(!primed.isEmpty())pages.put(first/BLOCK,primed);
    }

    /** Compare the primed page before replacement, including fields used by row actions. */
    public boolean matchesPrimed(int total,int first,List<Entry> next){
        if(total!=count)return false;
        if(total==0)return next.isEmpty();
        List<Entry> previous=pages.get(first/BLOCK);
        if(previous==null || previous.size()!=next.size())return false;
        for(int i=0;i<previous.size();i++)if(!sameEntry(previous.get(i),next.get(i)))return false;
        return true;
    }

    private static boolean sameEntry(Entry old,Entry next){
        return Objects.equals(old.id,next.id) && Objects.equals(old.name,next.name) && Objects.equals(old.mime,next.mime)
                && Objects.equals(old.parentId,next.parentId) && Objects.equals(old.parentName,next.parentName)
                && Objects.equals(old.relativeFolder,next.relativeFolder) && old.directory==next.directory
                && old.size==next.size && old.modified==next.modified && old.taken==next.taken
                && old.created==next.created && old.accessed==next.accessed && old.changed==next.changed;
    }

    public Entry peek(int index) {
        if (index < 0 || index >= count) return null;
        List<Entry> row = pages.get(index / BLOCK);
        return row == null || index % BLOCK >= row.size() ? null : row.get(index % BLOCK);
    }

    public Entry get(int index) {
        Entry known = peek(index);
        if (closed || paused || known != null || index < 0 || index >= count || failed(index)) return known;
        fetch(index/BLOCK);
        return null;
    }

    public interface RangeFilter { boolean accepts(int index,Entry entry); }

    /** Read a full group in bounded batches. Yield to pending viewport reads between batches.
     * A null result signals an incomplete, changed or inaccessible range. */
    public void readRange(int first,int length,RangeFilter filter,java.util.function.Consumer<List<Entry>> complete){
        cancelRange();
        if(closed || paused || first<0 || length<=0 || length>count-first){complete.accept(null);return;}
        rangeRead=new RangeRead(first,length,filter,complete);
        reader.execute(rangeRead);
    }

    private final class RangeRead implements Runnable {
        private static final int CHUNK=8*BLOCK;
        final CancellationSignal token=new CancellationSignal();
        final int first,length;
        final RangeFilter filter;
        final java.util.function.Consumer<List<Entry>> complete;
        final java.util.ArrayList<Entry> result;
        final java.util.HashSet<String> identities=new java.util.HashSet<>();
        RangeRead(int first,int length,RangeFilter filter,java.util.function.Consumer<List<Entry>> complete){
            this.first=first;this.length=length;this.filter=filter;this.complete=complete;
            result=new java.util.ArrayList<>(Math.min(length,CHUNK));
        }
        @Override public void run(){
            try{
                token.throwIfCanceled();
                int offset=first+result.size(),amount=Math.min(CHUNK,length-result.size());
                List<Entry> rows=source.read(offset,amount,token);
                if(rows==null || rows.size()!=amount){report(null);return;}
                for(Entry row:rows){
                    token.throwIfCanceled();
                    if(row==null || row.id==null || !identities.add(row.id) || !filter.accepts(result.size(),row)){
                        report(null);return;
                    }
                    result.add(row);
                }
                if(result.size()==length)report(result);
                else if(!token.isCanceled())reader.execute(this);
            }catch(RuntimeException inaccessible){report(null);}
        }
        private void report(List<Entry> snapshot){
            main.post(()->{
                if(rangeRead!=this || token.isCanceled())return;
                rangeRead=null;
                // Compare at most MAX_PAGES * BLOCK cached identities, including newly bound rows.
                if(snapshot!=null)for(var page:pages.entrySet()){
                    int index=page.getKey()*BLOCK-first;
                    for(Entry entry:page.getValue()){
                        if(index>=0 && index<length && !sameEntry(entry,snapshot.get(index))){complete.accept(null);return;}
                        index++;
                    }
                }
                complete.accept(snapshot);
            });
        }
    }

    public void cancelRange(){
        if(rangeRead!=null){
            rangeRead.token.cancel();
            reader.getQueue().remove(rangeRead);
            rangeRead=null;
        }
    }

    private void fetch(int block){
        if (!pending.containsKey(block)) {
            // Discard the oldest request the user flung past, leaving one slot for the latest viewport.
            if (reader.getQueue().size() >= MAX_PAGES) {
                for(Runnable obsolete:reader.getQueue()){
                    if(!(obsolete instanceof Fetch old) || !reader.getQueue().remove(old))continue;
                    pending.remove(old.block,old);
                    old.signal.cancel();
                    break;
                }
            }
            Fetch fetch = new Fetch(block, epoch);
            pending.put(block, fetch);
            reader.execute(fetch);
        }
    }

    boolean failed(int index){
        if(loadFailed==null || index<0 || index>=count)return false;
        int block=index/BLOCK;
        if(pending.containsKey(block))return false;
        List<Entry> cached=pages.get(block);
        return cached==null?failed.contains(block):index%BLOCK>=cached.size();
    }

    void retry(int index){
        if(!closed && !paused && failed(index)){
            int block=index/BLOCK;
            failed.remove(block);
            fetch(block);
        }
    }

    private final class Fetch implements Runnable {
        final int block, version;
        final CancellationSignal signal=new CancellationSignal();
        Fetch(int block, int version) { this.block = block; this.version = version; }
        @Override public void run() {
            int offset = block * BLOCK;
            List<Entry> entries;
            try { signal.throwIfCanceled();entries=source.read(offset,BLOCK,signal); }
            catch (RuntimeException revoked) { entries=java.util.Collections.emptyList(); }
            List<Entry> result=entries;
            main.post(() -> {
                if (closed || epoch != version || !pending.remove(block,this)) return;
                int valid = Math.min(result.size(), count - offset);
                if(valid<=0 && offset<count && loadFailed!=null){
                    failed.add(block);
                    if(failed.size()>MAX_PAGES)failed.remove(failed.iterator().next());
                    loadFailed.run();
                    return;
                }
                pages.put(block, result);
                if (pages.size() > MAX_PAGES) pages.remove(pages.keySet().iterator().next());
                if (valid > 0) loaded.accept(offset, valid);
                if(loadFailed!=null && valid<Math.min(BLOCK,count-offset))loadFailed.run();
            });
        }
    }

    private void cancelReads(){
        cancelRange();
        epoch++;
        // The current read may still hold a SQLite connection after its runnable leaves the queue.
        for(Fetch fetch:pending.values())fetch.signal.cancel();
        pending.clear();
        reader.getQueue().clear();
    }

    void invalidate() {
        cancelReads();
        pages.clear();
        failed.clear();
    }

    public void pauseReads(){paused=true;cancelReads();}

    public void resumeReads(){paused=false;}

    public void close() { closed = true; invalidate(); reader.shutdownNow(); }
}
