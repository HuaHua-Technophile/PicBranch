package dev.picbranch.ui;

import android.graphics.Bitmap;
import android.view.View;
import android.widget.Toast;
import dev.picbranch.R;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Decode a document once; the undo history holds only pixels, never the URI or a new grant. */
final class MarkupImport {
    private static final ThreadPoolExecutor WORKER=new ThreadPoolExecutor(0,1,10,TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(2),r->new Thread(r,"Sticker import"));

    static void pick(EditorActivity host,View owner,Consumer<Bitmap> callback){
        host.pickDocument("image/*",uri->{
            if(!owner.isAttachedToWindow() || host.isFinishing() || host.isDestroyed()) return;
            if(uri==null){callback.accept(null);return;}
            host.importing(true);
            try {
                WORKER.execute(()->{
                    Bitmap image=null;
                    try {
                        if(!"content".equals(uri.getScheme())) throw new IOException();
                        try(InputStream stream=host.getContentResolver().openInputStream(uri)){
                            if(stream==null) throw new IOException();
                            EditorSource source=EditorSource.read(new FilterInputStream(stream) {
                                private int remaining=16*1024*1024;
                                @Override public int read(byte[] b,int off,int len) throws IOException {
                                    int n=super.read(b,off,Math.min(len,remaining+1));
                                    if(n>remaining)throw new IOException();
                                    if(n>0)remaining-=n;
                                    return n;
                                }
                            });
                            image=source.decode(host.getApplicationContext(),1024);
                        }
                    } catch(Exception | OutOfMemoryError ignored) { /* No URI in diagnostics. */ }
                    Bitmap result=image;
                    host.runOnUiThread(()->deliver(host,owner,callback,result));
                });
            } catch(RejectedExecutionException busy) {
                deliver(host,owner,callback,null);
            }
        });
    }

    private static void deliver(EditorActivity host,View owner,Consumer<Bitmap> callback,Bitmap image){
        if(!owner.isAttachedToWindow() || host.isFinishing() || host.isDestroyed())return;
        host.importing(false);
        if(image==null) Toast.makeText(host,R.string.ed_failed,Toast.LENGTH_SHORT).show();
        callback.accept(image);
    }
}
