package dev.picbranch;

import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import dev.picbranch.index.Index.FolderPreview;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Coalesces previews for bound rows independently of the directory's first page. */
final class ExplorerFolderPreviews {
    private static final int MAX_REQUESTS=128;
    private record Cached(String selection,long revision,FolderPreview preview) {}
    private record Read(long revision,Map<String,String> choices,CancellationSignal signal) {}

    private final Catalog catalog;
    private final String source;
    private final Runnable changed;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService reader=Executors.newSingleThreadExecutor();
    private final LruCache<String,Cached> cache=new LruCache<>(MAX_REQUESTS);
    private final Map<String,String> pending=new LinkedHashMap<>();
    private final Runnable read=this::read;
    private Read inFlight;
    private long revision;
    private boolean active,posted;

    ExplorerFolderPreviews(Catalog catalog,String source,Runnable changed){
        this.catalog=catalog;
        this.source=source;
        this.changed=changed;
    }

    FolderPreview get(String folder,String selection){
        Cached known=cache.get(folder);
        boolean sameSelection=known!=null && Objects.equals(selection,known.selection());
        if(active){
            pending.remove(folder);
            if((!sameSelection || known.revision()!=revision) && !reading(folder,selection)){
                pending.put(folder,selection);
                if(pending.size()>MAX_REQUESTS)pending.remove(pending.keySet().iterator().next());
                schedule();
            }
        }
        return sameSelection?known.preview():null;
    }

    private boolean reading(String folder,String selection){
        return inFlight!=null && inFlight.choices().containsKey(folder)
                && Objects.equals(inFlight.choices().get(folder),selection);
    }

    void resume(){active=true;invalidate();}
    void invalidate(){revision++;}

    void pause(){
        active=false;
        main.removeCallbacks(read);posted=false;
        pending.clear();
        if(inFlight!=null){inFlight.signal().cancel();inFlight=null;}
    }

    void close(){pause();reader.shutdownNow();}

    private void schedule(){
        if(!active || posted || inFlight!=null || pending.isEmpty())return;
        posted=true;main.post(read);
    }

    private void read(){
        posted=false;
        if(!active || pending.isEmpty())return;
        Read batch=new Read(revision,new LinkedHashMap<>(pending),new CancellationSignal());
        pending.clear();inFlight=batch;
        reader.execute(()->{
            Map<String,FolderPreview> result;
            try{result=catalog.explorerFolderPreviews(source,batch.choices(),batch.signal());}
            catch(RuntimeException unavailable){result=null;}
            Map<String,FolderPreview> previews=result;
            main.post(()->publish(batch,previews));
        });
    }

    private void publish(Read batch,Map<String,FolderPreview> previews){
        if(batch!=inFlight)return;
        inFlight=null;
        // Complete this read even while scanning. A newer revision queues a follow-up for bound rows.
        for(var request:batch.choices().entrySet()){
            String folder=request.getKey();
            String selection=request.getValue();
            Cached previous=cache.get(folder);
            FolderPreview preview=previews!=null?previews.get(folder)
                    :previous!=null && Objects.equals(previous.selection(),selection)?previous.preview():null;
            cache.put(folder,new Cached(selection,batch.revision(),preview));
        }
        changed.run();
        schedule();
    }
}
