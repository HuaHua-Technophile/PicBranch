package dev.picbranch;

import android.content.Context;
import android.content.IntentSender;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import dev.picbranch.core.Entry;
import dev.picbranch.core.LocalizedIOException;
import dev.picbranch.source.MediaAlbumSource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Keeps a directory operation and its result alive across Activity recreation. */
final class ExplorerMutation {
    record Result(String id,String name,Entry unconfirmedDelete,IntentSender consent,Entry deleted,Exception error,
                  BatchResult batch) {
        Result(String id,String name,Entry unconfirmedDelete,IntentSender consent,Entry deleted,Exception error){
            this(id,name,unconfirmedDelete,consent,deleted,error,null);
        }
    }
    record BatchResult(boolean moving,List<Entry> attempted,List<Entry> completed,Entry failure,
                       IntentSender consent,Exception error) {
        BatchResult { attempted=List.copyOf(attempted);completed=List.copyOf(completed); }
    }
    private enum Batch { DELETE, PREPARE_MEDIA_DELETE, FINISH_MEDIA_DELETE, MOVE }

    private static final Executor WORKER=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final App app;
    private final AlbumPresentation presentation;
    private Consumer<Result> receiver;
    private boolean busy;
    private Entry deleting;
    private Result pending;

    ExplorerMutation(Context context){
        app=App.get(context);
        presentation=new AlbumPresentation(context.getApplicationContext());
    }

    boolean busy(){return busy;}
    Entry deleting(){return deleting;}

    void receiver(Consumer<Result> next){
        receiver=next;
        deliver();
    }

    void prepareDelete(String source,Entry entry){
        submit(source,entry,null,false,true);
    }

    void submit(String source,Entry entry,String name,boolean approved){
        submit(source,entry,name,approved,false);
    }

    void submitBatchDelete(String source,List<Entry> entries){submitBatch(source,entries,null,Batch.DELETE);}

    void prepareBatchMediaDelete(String source,List<Entry> entries){submitBatch(source,entries,null,Batch.PREPARE_MEDIA_DELETE);}

    void finishBatchMediaDelete(String source,List<Entry> entries){submitBatch(source,entries,null,Batch.FINISH_MEDIA_DELETE);}

    void submitMove(String source,List<Entry> entries,String destination){submitBatch(source,entries,destination,Batch.MOVE);}

    private void submitBatch(String source,List<Entry> entries,String destination,Batch operation){
        if(busy || entries.isEmpty())return;
        List<Entry> snapshot=List.copyOf(entries);
        busy=true;
        WORKER.execute(()->{
            BatchResult result=performBatch(source,snapshot,destination,operation);
            main.post(()->{
                pending=new Result(null,null,null,null,null,null,result);
                deliver();
            });
        });
    }

    private BatchResult performBatch(String source,List<Entry> entries,String destination,Batch operation){
        Catalog catalog=app.catalog();
        List<Entry> completed=new ArrayList<>();
        Entry failure=null;
        Exception error=null;
        IntentSender consent=null;
        try{
            switch(operation){
                case PREPARE_MEDIA_DELETE -> consent=app.sources().prepareSelectedMediaDelete(source,entries);
                case MOVE -> catalog.moveIndexedFiles(source,entries,destination,(entry,moved)->{
                    completed.add(entry);
                    presentation.carryCover(source,entry.id,moved);
                });
                case DELETE -> catalog.deleteIndexedBatch(source,entries,entry->{
                    completed.add(entry);
                    if(!entry.directory)presentation.carryCover(source,entry.id,null);
                });
                case FINISH_MEDIA_DELETE -> {
                    if(!MediaAlbumSource.isMedia(source) || Build.VERSION.SDK_INT<30)
                        throw new LocalizedIOException(R.string.pb_source_batch_delete_permission);
                    for(Entry entry:entries){
                        try{
                            app.sources().finishSystemDelete(source,entry.id);
                            completed.add(entry);
                            if(!entry.directory)presentation.carryCover(source,entry.id,null);
                        }catch(IOException | RuntimeException itemError){
                            if(error==null){failure=entry;error=itemError;}
                        }
                    }
                    catalog.reconcileMediaDeletion(source,completed.stream().map(entry->entry.id).collect(
                            java.util.stream.Collectors.toList()));
                }
            }
        }catch(IOException | RuntimeException batchError){
            if(error==null)error=batchError;
            if(operation==Batch.DELETE){
                boolean indexPending=batchError instanceof LocalizedIOException localized
                        && localized.resource()==R.string.pb_source_delete_index_pending;
                if(indexPending && !completed.isEmpty())failure=completed.get(completed.size()-1);
                else if(completed.size()<entries.size())failure=entries.get(completed.size());
            }
        }
        return new BatchResult(operation==Batch.MOVE,entries,completed,failure,consent,error);
    }

    private void submit(String source,Entry entry,String name,boolean approved,boolean prepareDelete){
        if(busy)return;
        busy=true;
        deleting=name==null && !prepareDelete && !MediaAlbumSource.isMedia(source)?entry:null;
        WORKER.execute(()->{
            Result result=perform(source,entry,name,approved,prepareDelete);
            main.post(()->{
                pending=result;
                deliver();
            });
        });
    }

    private void deliver(){
        if(receiver==null || pending==null)return;
        Result result=pending;
        pending=null;
        deleting=null;
        busy=false;
        receiver.accept(result);
    }

    private Result perform(String source,Entry entry,String name,boolean approved,boolean prepareDelete){
        Catalog catalog=app.catalog();
        boolean custom=!MediaAlbumSource.isMedia(source);
        IntentSender consent=null;
        Entry deleted=null;
        Exception error=null;
        try{
            if(prepareDelete){
                consent=catalog.prepareMediaDelete(source,entry.id);
                return new Result(entry.id,null,consent==null?entry:null,consent,null,null);
            }else if(name==null){
                if(entry.directory)catalog.deleteFolder(source,entry);
                else if(custom)catalog.deleteIndexedFile(source,entry);
                else if(approved)catalog.finishSystemDelete(source,entry.id);
                else catalog.deleteConfirmed(source,entry.id);
                if(!entry.directory)presentation.carryCover(source,entry.id,null);
                if(custom)deleted=entry;
            }else if(!custom){
                consent=catalog.renameMedia(source,entry.id,name,approved);
            }else{
                String renamed=catalog.renameIndexed(source,entry,name);
                if(entry.directory)presentation.carryFolder(source,entry.id,renamed,app.sources().hasPathIds(source));
                else presentation.carryCover(source,entry.id,renamed);
            }
        }catch(IOException | RuntimeException failure){
            error=failure;
        }
        return new Result(entry.id,name,null,consent,deleted,error);
    }
}
