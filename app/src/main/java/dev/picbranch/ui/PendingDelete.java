package dev.picbranch.ui;

import android.content.IntentSender;
import android.os.Handler;
import android.os.Looper;
import dev.picbranch.Catalog;
import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** Hand an already-confirmed worker result to the current activity, including after rotation. */
final class PendingDelete {
    interface Listener { void finished(String key,String id,IntentSender confirmation,boolean failed); }
    private static final Executor WORK=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private String key,id;
    private boolean busy,ready,failed;
    private IntentSender sender;
    private Listener listener;
    boolean busy(){return busy || ready;}
    void attach(Listener l){listener=l;deliver();}
    void detach(){listener=null;}
    void start(Catalog catalog,String source,String file,boolean finishSystem){
        if(busy() || file==null)return;
        key=source;id=file;busy=true;
        WORK.execute(()->{
            IntentSender answer=null;boolean error=false;
            try {
                if(finishSystem)catalog.finishSystemDelete(source,file);
                else answer=catalog.deleteConfirmed(source,file);
            } catch(IOException|RuntimeException e){error=true;}
            IntentSender result=answer;boolean failure=error;
            main.post(()->{busy=false;ready=true;sender=result;failed=failure;deliver();});
        });
    }
    private void deliver(){
        if(!ready || listener==null)return;
        ready=false;listener.finished(key,id,sender,failed);sender=null;
    }
}
