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
    record Result(String source,String id,Entry unconfirmed,IntentSender consent,boolean failed) {}
    private static final Executor WORK=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private boolean busy;
    private Result pending;
    private Consumer<Result> listener;
    boolean busy(){return busy;}
    void attach(Consumer<Result> next){listener=next;deliver();}
    void detach(){listener=null;}
    void prepare(Catalog catalog,String source,Entry item){
        start(catalog,source,item.id,item,false);
    }
    void start(Catalog catalog,String source,String file,boolean finishSystem){
        start(catalog,source,file,null,finishSystem);
    }
    private void start(Catalog catalog,String source,String file,Entry unconfirmed,boolean finishSystem){
        if(busy() || file==null)return;
        busy=true;
        WORK.execute(()->{
            IntentSender consent=null;
            boolean failed=false;
            try {
                if(unconfirmed!=null)consent=catalog.prepareMediaDelete(source,file);
                else if(finishSystem)catalog.finishSystemDelete(source,file);
                else catalog.deleteConfirmed(source,file);
            } catch(IOException|RuntimeException e){failed=true;}
            Result result=new Result(source,file,unconfirmed,consent,failed);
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
