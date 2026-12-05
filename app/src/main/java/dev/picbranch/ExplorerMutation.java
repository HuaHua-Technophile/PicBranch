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
    record Result(String id,String name,Entry unconfirmedDelete,IntentSender consent,String error) {}

    private static final Executor WORKER=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final App app;
    private final AlbumPresentation presentation;
    private Consumer<Result> receiver;
    private boolean busy;
    private Result pending;

    ExplorerMutation(Context context){
        app=App.get(context);
        presentation=new AlbumPresentation(context.getApplicationContext());
    }

    boolean busy(){return busy;}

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
        busy=false;
        receiver.accept(result);
    }

    private Result perform(String source,Entry entry,String name,boolean approved,boolean prepareDelete){
        Catalog catalog=app.catalog();
        IntentSender consent=null;
        String error=null;
        try{
            if(prepareDelete){
                consent=catalog.prepareMediaDelete(source,entry.id);
                return new Result(entry.id,null,consent==null?entry:null,consent,null);
            }else if(name==null){
                if(entry.directory)catalog.deleteFolder(source,entry);
                else if(approved)catalog.finishSystemDelete(source,entry.id);
                else catalog.deleteConfirmed(source,entry.id);
                if(!entry.directory)presentation.carryCover(source,entry.id,null);
            }else if(MediaAlbumSource.isMedia(source)){
                consent=catalog.renameMedia(source,entry.id,name,approved);
            }else{
                String renamed=catalog.renameIndexed(source,entry,name);
                if(entry.directory)presentation.carryFolder(source,entry.id,renamed,app.sources().hasPathIds(source));
                else presentation.carryCover(source,entry.id,renamed);
            }
        }catch(IOException failure){
            error=failure.getMessage()==null?"操作失败，请检查来源权限或连接":failure.getMessage();
        }catch(RuntimeException failure){
            error="操作失败，请检查来源权限或连接";
        }
        return new Result(entry.id,name,null,consent,error);
    }
}
