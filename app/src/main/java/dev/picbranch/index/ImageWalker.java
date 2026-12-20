package dev.picbranch.index;

import dev.picbranch.core.LocalizedIOException;

import dev.picbranch.R;

import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Breadth-first commit order is stable even when later directories finish before earlier ones. */
final class ImageWalker {
    @FunctionalInterface interface RootListed { void complete() throws IOException; }
    private final Source source;
    private final Cancel cancel;
    private final Sink images,folders,otherFiles;
    private final Set<String> scheduled=new HashSet<>();
    private final ArrayDeque<Entry> pending=new ArrayDeque<>();
    private final String root;
    private boolean incomplete;

    private ImageWalker(Source source,Cancel cancel,Sink images,Sink folders,Sink otherFiles) {
        this.source=source;this.cancel=cancel;this.images=images;this.folders=folders;this.otherFiles=otherFiles;
        root=source.root();scheduled.add(root);
    }

    static void walk(Source source,Cancel cancel,Sink image) throws IOException {
        walk(source,cancel,image,dir->{},1);
    }
    static void walk(Source source,Cancel cancel,Sink image,Sink folder) throws IOException {
        walk(source,cancel,image,folder,1);
    }
    static void walk(Source source,Cancel cancel,Sink image,Sink folder,int threads) throws IOException {
        walk(source,cancel,image,folder,null,threads);
    }
    static void walk(Source source,Cancel cancel,Sink image,Sink folder,Sink otherFiles,int threads) throws IOException {
        walk(source,cancel,image,folder,otherFiles,()->{},threads);
    }
    static void walk(Source source,Cancel cancel,Sink image,Sink folder,Sink otherFiles,RootListed rootListed,
                     int threads) throws IOException {
        walk(source,cancel,image,folder,otherFiles,rootListed,threads,CHILD_IDLE_NANOS);
    }

    static void walk(Source source,Cancel cancel,Sink image,Sink folder,Sink otherFiles,RootListed rootListed,
                     int threads,long idleNanos) throws IOException {
        if(threads<1||threads>4)throw new IllegalArgumentException("扫描并行度必须为 1–4");
        ImageWalker walker=new ImageWalker(source,cancel,image,folder,otherFiles);
        // A root-only album should stream immediately without starting a worker pool.
        walker.scanDirect(new Entry(walker.root,"","",true,-1,-1));
        try{rootListed.complete();}
        catch(IOException|RuntimeException failure){throw new IndexWriteFailed(failure);}
        if(threads==1){
            while(!walker.pending.isEmpty())walker.scanDirect(walker.pending.removeFirst());
        }else if(!walker.pending.isEmpty())walker.scanParallel(threads,idleNanos);
        cancel.check();
        if(walker.incomplete)throw new LocalizedIOException(R.string.pb_source_scan_partial);
    }
    private void scanDirect(Entry dir) throws IOException {
        cancel.check();
        try{source.list(dir.id,e->accept(dir,e),cancel);}
        catch(IOException io){failed(io);}
    }
    private void failed(IOException io) throws IOException {
        cancel.check();
        if(io instanceof IndexWriteFailed || io instanceof SourceUnavailableException)throw io;
        incomplete=true;
    }
    private void accept(Entry dir,Entry item) throws IOException {
        cancel.check();
        if(item.directory && !scheduled.add(item.id))return;
        if(!item.directory && !item.isImage() && otherFiles==null)return;
        boolean atRoot=root.equals(dir.id);
        Entry located=item.inDirectory(atRoot?null:dir.id,atRoot?null:dir.name);
        try{
            if(item.directory){folders.accept(located);pending.addLast(located);}
            else if(item.isImage())images.accept(located);
            else otherFiles.accept(located);
        }catch(IOException|RuntimeException failure){throw new IndexWriteFailed(failure);}
    }

    private static final Object END=new Object();
    // Bound the head-of-line stall without changing breadth-first commit order.
    private static final long CHILD_IDLE_NANOS=TimeUnit.SECONDS.toNanos(45);
    private final class Listing implements Runnable {
        final Entry directory;
        final ArrayBlockingQueue<Object> stream=new ArrayBlockingQueue<>(64);
        Future<?> future;
        volatile boolean expired,started;
        Listing(Entry directory){this.directory=directory;}
        void send(Object value) throws InterruptedIOException {
            if(expired)throw new InterruptedIOException();
            try {stream.put(value);}
            catch(InterruptedException stop){Thread.currentThread().interrupt();throw new InterruptedIOException("扫描已取消");}
        }
        @Override public void run(){
            try{
                started=true;
                source.list(directory.id,this::send,()->{
                    if(expired || Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                    cancel.check();
                });
                send(END);
            }catch(IOException|RuntimeException failure){
                if(!Thread.currentThread().isInterrupted()){
                    try{send(failure);}catch(InterruptedIOException ignored){/* Coordinator has stopped. */}
                }
            }
        }
        void drain(long idleNanos) throws IOException {
            long waiting=System.nanoTime();
            while(true){
                cancel.check();
                Object result;
                try {
                    result=stream.poll(80,TimeUnit.MILLISECONDS);
                    if(result==null){
                        if(future.isDone()&&stream.isEmpty()){
                            future.get();
                            throw new InterruptedIOException("目录读取已停止");
                        }
                        if(System.nanoTime()-waiting>=idleNanos){
                            // A partial scan may publish accessible siblings, but never runs stale-row cleanup.
                            expired=true;
                            future.cancel(true);
                            if(!started)throw new LocalizedIOException(R.string.pb_source_scan_partial);
                            incomplete=true;
                            return;
                        }
                        continue;
                    }
                }catch(InterruptedException stop){
                    Thread.currentThread().interrupt();throw new InterruptedIOException("扫描已取消");
                }catch(ExecutionException failed){
                    if(failed.getCause() instanceof Error)throw (Error)failed.getCause();
                    throw new LocalizedIOException(R.string.pb_source_folder_read,failed.getCause());
                }
                if(result==END)return;
                if(result instanceof IOException){failed((IOException)result);return;}
                if(result instanceof RuntimeException)throw (RuntimeException)result;
                accept(directory,(Entry)result);
                waiting=System.nanoTime();
            }
        }
    }
    private void scanParallel(int threads,long idleNanos) throws IOException {
        ExecutorService readers=Executors.newFixedThreadPool(threads,r->{
            Thread t=new Thread(r,"PicBranch-directory-reader");t.setDaemon(true);return t;
        });
        ArrayDeque<Listing> active=new ArrayDeque<>();
        try{
            while(!pending.isEmpty()||!active.isEmpty()){
                cancel.check();
                // A worker that finishes a small sibling can fetch the next one while
                // an earlier directory is still listing. Buffer at most two waves.
                while(active.size()<2*threads && !pending.isEmpty()){
                    Listing listing=new Listing(pending.removeFirst());
                    listing.future=readers.submit(listing);
                    active.addLast(listing);
                }
                active.removeFirst().drain(idleNanos);
            }
        }finally{readers.shutdownNow();}
    }

    static final class IndexWriteFailed extends IOException {
        IndexWriteFailed(Throwable cause) { super("写入图片索引失败", cause); }
    }
}
