package dev.picbranch.ui;

import android.content.IntentSender;
import android.os.Handler;
import android.os.Looper;
import dev.picbranch.Catalog;
import dev.picbranch.core.Entry;
import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Deliver a deletion request or result to the current activity, including after rotation. */
final class PendingDelete {
    record Result(String source,String id,Entry unconfirmed,IntentSender consent,Exception error) {}
    private static final Executor WORK=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private boolean busy;
    private Result pending;
    private Consumer<Result> listener;
    boolean busy(){return busy;}
    void attach(Consumer<Result> next){listener=next;deliver();}
    void detach(){listener=null;}
    void prepare(Catalog catalog,String source,Entry item){
        start(catalog,source,item.id,item,false,null);
    }
    void start(Catalog catalog,String source,String file,boolean finishSystem){
        start(catalog,source,file,null,finishSystem,null);
    }
    void deleteIndexed(Catalog catalog,String source,Entry selected){
        start(catalog,source,selected.id,null,false,selected);
    }
    private void start(Catalog catalog,String source,String file,Entry unconfirmed,boolean finishSystem,Entry selected){
        if(busy() || file==null)return;
        busy=true;
        WORK.execute(()->{
            IntentSender consent=null;
            Exception error=null;
            try {
                if(unconfirmed!=null)consent=catalog.prepareMediaDelete(source,file);
                else if(finishSystem)catalog.finishSystemDelete(source,file);
                else if(selected!=null)catalog.deleteIndexedFile(source,selected);
                else catalog.deleteConfirmed(source,file);
            } catch(IOException|RuntimeException e){error=e;}
            Result result=new Result(source,file,unconfirmed,consent,error);
            main.post(()->{pending=result;deliver();});
        });
    }
    private void deliver(){
        if(pending==null || listener==null)return;
        Result result=pending;
        pending=null;busy=false;
        listener.accept(result);
    }
}
