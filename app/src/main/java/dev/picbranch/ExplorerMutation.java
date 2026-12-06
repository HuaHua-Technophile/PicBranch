package dev.picbranch;

import android.content.Context;
import android.content.IntentSender;
import android.os.Handler;
import android.os.Looper;
import dev.picbranch.core.Entry;
import dev.picbranch.source.MediaAlbumSource;
import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Keeps a directory operation and its result alive across Activity recreation. */
final class ExplorerMutation {
    record Result(String id,String name,Entry unconfirmedDelete,IntentSender consent,Entry deleted,Exception error) {}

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
