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
        start(catalog,source,item,true,false);
    }
    void start(Catalog catalog,String source,Entry selected,boolean prepare,boolean finishSystem){
        if(busy() || selected==null)return;
        busy=true;
        WORK.execute(()->{
            IntentSender consent=null;
            Exception error=null;
            try {
                if(prepare)consent=catalog.prepareMediaDelete(source,selected);
                else if(finishSystem)catalog.finishSystemDelete(source,selected);
                else if(!source.startsWith("media."))catalog.deleteIndexedFile(source,selected);
                else catalog.deleteConfirmed(source,selected);
            } catch(IOException|RuntimeException e){error=e;}
            Result result=new Result(source,selected.id,prepare?selected:null,consent,error);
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
