package dev.picbranch;

import android.content.Context;
import android.content.IntentSender;
import android.os.Build;
import android.os.Bundle;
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
    record BatchResult(Batch kind,List<Entry> attempted,List<Entry> completed,Entry failure,
                       IntentSender consent,Exception error,Change pendingChange) {
        BatchResult { attempted=List.copyOf(attempted);completed=List.copyOf(completed); }
        String message(){
            boolean all=completed.size()==attempted.size() && error==null;
            return AppLanguage.text(all?kind.complete:kind.partial,completed.size(),attempted.size());
        }
    }
    enum Batch {
        DELETE(R.string.pb_selection_deleting,R.string.pb_selection_deleted,R.string.pb_selection_delete_partial),
        PREPARE_MEDIA_DELETE(0,R.string.pb_selection_deleted,R.string.pb_selection_delete_partial),
        FINISH_MEDIA_DELETE(R.string.pb_selection_deleting,R.string.pb_selection_deleted,R.string.pb_selection_delete_partial),
        MOVE(R.string.pb_selection_moving,R.string.pb_selection_moved,R.string.pb_selection_move_partial),
        COPY(R.string.pb_selection_copying,R.string.pb_selection_copied,R.string.pb_selection_copy_partial),
        RENAME(R.string.pb_selection_renaming,R.string.pb_selection_renamed,R.string.pb_selection_rename_partial);

        final int progress,complete,partial;
        Batch(int progress,int complete,int partial){
            this.progress=progress;this.complete=complete;this.partial=partial;
        }
    }

    record Change(Batch kind,String source,List<Entry> entries,String destination,List<String> names) {
        Change { entries=List.copyOf(entries);names=List.copyOf(names); }

        Bundle save(){
            Bundle saved=new Bundle();
            saved.putString("kind",kind.name());
            saved.putString("source",source);
            saved.putString("destination",destination);
            saved.putStringArrayList("names",new ArrayList<>(names));
            ArrayList<Bundle> items=new ArrayList<>();
            for(Entry entry:entries){
                Bundle item=new Bundle();
                item.putString("id",entry.id);item.putString("name",entry.name);item.putString("mime",entry.mime);
                item.putLong("size",entry.size);item.putLong("modified",entry.modified);
                items.add(item);
            }
            saved.putParcelableArrayList("entries",items);
            return saved;
        }

        @SuppressWarnings("deprecation")
        static Change restore(Bundle saved){
            if(saved==null)return null;
            List<Bundle> items=saved.getParcelableArrayList("entries");
            List<Entry> entries=new ArrayList<>();
            for(Bundle item:items)entries.add(new Entry(item.getString("id"),item.getString("name"),item.getString("mime"),
                    false,item.getLong("size"),item.getLong("modified")));
            return new Change(Batch.valueOf(saved.getString("kind")),saved.getString("source"),entries,
                    saved.getString("destination"),saved.getStringArrayList("names"));
        }
    }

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

    void submitBatchDelete(String source,List<Entry> entries){submitChange(new Change(Batch.DELETE,source,entries,null,List.of()),false);}

    void prepareBatchMediaDelete(String source,List<Entry> entries){submitChange(new Change(Batch.PREPARE_MEDIA_DELETE,source,entries,null,List.of()),false);}

    void finishBatchMediaDelete(String source,List<Entry> entries){submitChange(new Change(Batch.FINISH_MEDIA_DELETE,source,entries,null,List.of()),false);}

    void submitChange(Change change,boolean allowed){
        if(busy || change.entries().isEmpty())return;
        busy=true;
        WORKER.execute(()->{
            BatchResult result=performBatch(change,allowed);
            main.post(()->{
                pending=new Result(null,null,null,null,null,null,result);
                deliver();
            });
        });
    }

    private BatchResult performBatch(Change change,boolean allowed){
        String source=change.source();
        List<Entry> entries=change.entries();
        Batch operation=change.kind();
        Catalog catalog=app.catalog();
        List<Entry> completed=new ArrayList<>();
        Entry failure=null;
        Exception error=null;
        IntentSender consent=null;
        Change pendingChange=null;
        try{
            switch(operation){
                case PREPARE_MEDIA_DELETE -> consent=app.sources().prepareSelectedMediaDelete(source,entries);
                case MOVE, COPY, RENAME -> {
                    if(MediaAlbumSource.isMedia(source)){
                        if(Build.VERSION.SDK_INT<30)throw new LocalizedIOException(R.string.pb_source_photo_write_permission);
                        SystemSelectionFiles media=new SystemSelectionFiles(app);
                        if(!allowed && operation!=Batch.COPY){
                            consent=media.authorize(change);
                            pendingChange=change;
                        }else{
                            try{media.apply(change,completed::add);}
                            finally{app.sources().invalidateSystemAlbums();}
                        }
                    }else{
                        java.util.function.BiConsumer<Entry,String> moved=(entry,newId)->{
                            completed.add(entry);
                            presentation.carryCover(source,entry.id,newId);
                        };
                        if(operation==Batch.MOVE)catalog.moveIndexedFiles(source,entries,change.destination(),moved);
                        else if(operation==Batch.COPY)catalog.copyIndexedFiles(source,entries,change.destination(),
                                (entry,copied)->completed.add(entry));
                        else catalog.renameIndexedFiles(source,entries,change.names(),moved);
                    }
                }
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
                            Diagnostics.log(Diagnostics.Event.FILE_OP_FAILED,itemError);
                            if(error==null){failure=entry;error=itemError;}
                        }
                    }
                    catalog.reconcileMediaDeletion(source,completed.stream().map(entry->entry.id).collect(
                            java.util.stream.Collectors.toList()));
                }
            }
        }catch(IOException | RuntimeException batchError){
            Diagnostics.log(Diagnostics.Event.FILE_OP_FAILED,batchError);
            if(error==null)error=batchError;
            if(operation==Batch.DELETE){
                boolean indexPending=batchError instanceof LocalizedIOException localized
                        && localized.resource()==R.string.pb_source_delete_index_pending;
                if(indexPending && !completed.isEmpty())failure=completed.get(completed.size()-1);
                else if(completed.size()<entries.size())failure=entries.get(completed.size());
            }
        }
        return new BatchResult(operation,entries,completed,failure,consent,error,pendingChange);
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
            Diagnostics.log(Diagnostics.Event.FILE_OP_FAILED,failure);
            error=failure;
        }
        return new Result(entry.id,name,null,consent,deleted,error);
    }
}
