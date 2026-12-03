package dev.picbranch.index;

import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Breadth-first commit order is stable even when later directories finish before earlier ones. */
final class ImageWalker {
    private final Source source;
    private final Cancel cancel;
    private final Sink images,folders;
    private final Set<String> scheduled=new HashSet<>();
    private final ArrayDeque<Entry> pending=new ArrayDeque<>();
    private final String root;
    private boolean incomplete;

    private ImageWalker(Source source,Cancel cancel,Sink images,Sink folders) {
        this.source=source;this.cancel=cancel;this.images=images;this.folders=folders;
        root=source.root();scheduled.add(root);
    }

    static void walk(Source source,Cancel cancel,Sink image) throws IOException {
        walk(source,cancel,image,dir->{},1);
    }
    static void walk(Source source,Cancel cancel,Sink image,Sink folder) throws IOException {
        walk(source,cancel,image,folder,1);
    }
    static void walk(Source source,Cancel cancel,Sink image,Sink folder,int threads) throws IOException {
        if(threads<1||threads>4)throw new IllegalArgumentException("扫描并行度必须为 1–4");
        ImageWalker walker=new ImageWalker(source,cancel,image,folder);
        // A root-only album should stream immediately without starting a worker pool.
        walker.scanDirect(new Entry(walker.root,"","",true,-1,-1));
        if(threads==1){
            while(!walker.pending.isEmpty())walker.scanDirect(walker.pending.removeFirst());
        }else if(!walker.pending.isEmpty())walker.scanParallel(threads);
        cancel.check();
        if(walker.incomplete)throw new IOException("部分目录未能读完，已保留缓存");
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
        if(!item.directory && !isImage(item))return;
        boolean atRoot=root.equals(dir.id);
        Entry located=new Entry(item.id,item.name,item.mime,item.directory,item.size,item.modified,
                atRoot?null:dir.id,atRoot?null:dir.name,item.created,item.accessed,item.changed);
        try{
            if(item.directory){folders.accept(located);pending.addLast(located);}
            else images.accept(located);
        }catch(IOException|RuntimeException failure){throw new IndexWriteFailed(failure);}
    }

    private static final Object END=new Object();
    private final class Listing implements Runnable {
        final Entry directory;
        final ArrayBlockingQueue<Object> stream=new ArrayBlockingQueue<>(64);
        Future<?> future;
        Listing(Entry directory){this.directory=directory;}
        void send(Object value) throws InterruptedIOException {
            try {stream.put(value);}
            catch(InterruptedException stop){Thread.currentThread().interrupt();throw new InterruptedIOException("扫描已取消");}
        }
        @Override public void run(){
            try{
                source.list(directory.id,this::send,cancel);
                send(END);
            }catch(IOException|RuntimeException failure){
                if(!Thread.currentThread().isInterrupted()){
                    try{send(failure);}catch(InterruptedIOException ignored){/* Coordinator has stopped. */}
                }
            }
        }
        void drain() throws IOException {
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
                        continue;
                    }
                }catch(InterruptedException stop){
                    Thread.currentThread().interrupt();throw new InterruptedIOException("扫描已取消");
                }catch(ExecutionException failed){
                    if(failed.getCause() instanceof Error)throw (Error)failed.getCause();
                    throw new IOException("目录读取失败",failed.getCause());
                }
                if(result==END)return;
                if(result instanceof IOException){failed((IOException)result);return;}
                if(result instanceof RuntimeException)throw (RuntimeException)result;
                accept(directory,(Entry)result);
            }
        }
    }
    private void scanParallel(int threads) throws IOException {
        ExecutorService readers=Executors.newFixedThreadPool(threads,r->{
            Thread t=new Thread(r,"PicBranch-directory-reader");t.setDaemon(true);return t;
        });
        ArrayDeque<Listing> active=new ArrayDeque<>();
        try{
            while(!pending.isEmpty()||!active.isEmpty()){
                cancel.check();
                while(active.size()<threads && !pending.isEmpty()){
                    Listing listing=new Listing(pending.removeFirst());
                    listing.future=readers.submit(listing);
                    active.addLast(listing);
                }
                active.removeFirst().drain();
            }
        }finally{readers.shutdownNow();}
    }

    private static boolean isImage(Entry entry) {
        String name = entry.name;
        int dot = name.lastIndexOf('.');
        // Providers may label SVG/TIFF image/* while the SMB listing has no MIME.
        // Apply the identical extension policy to both. A trusted image MIME is
        // also useful for an extensionless document where the provider supplies it.
        if (dot < 0) {
            String mime = entry.mime == null ? "" : entry.mime.toLowerCase(Locale.ROOT);
            switch (mime) {
                case "image/jpeg": case "image/png": case "image/gif": case "image/webp":
                case "image/bmp": case "image/x-ms-bmp": case "image/heif": case "image/heic":
                case "image/avif": return true;
                default: return false;
            }
        }
        switch (name.substring(dot + 1).toLowerCase(Locale.ROOT)) {
            case "jpg": case "jpeg": case "jpe": case "png": case "webp": case "gif":
            case "bmp": case "heif": case "heic": case "avif": return true;
            default: return false;
        }
    }

    static final class IndexWriteFailed extends IOException {
        IndexWriteFailed(Throwable cause) { super("写入图片索引失败", cause); }
    }
}
