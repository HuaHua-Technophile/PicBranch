package dev.picbranch;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import dev.picbranch.core.Entry;
import dev.picbranch.ui.SelectionPreview;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;

final class SelectionPhotos {
    private static final java.util.concurrent.ExecutorService WORK=Executors.newSingleThreadExecutor();
    private SelectionPhotos(){}

    static void add(List<SelectionBar.Action> actions,BranchActivity host,String key,List<Entry> entries,BooleanSupplier current){
        if(entries.isEmpty() || entries.stream().anyMatch(e->!e.isImage()))return;
        actions.add(0,new SelectionBar.Action(R.drawable.ic_settings_zoom,R.string.selection_preview,()->{
            if(current.getAsBoolean())host.trackTemporary(SelectionPreview.open(host,key,entries));
        }));
        actions.add(new SelectionBar.Action(R.drawable.ic_reader_send,R.string.pb_reader_send,()->{
            if(!current.getAsBoolean())return;
            if(entries.size()>256){
                Toast.makeText(host,R.string.selection_share_failed,Toast.LENGTH_LONG).show();return;
            }
            var tracks=SelectionPlayback.tracks(key,entries);
            if(tracks.size()==entries.size())share(host,tracks,current);
            else Toast.makeText(host,R.string.selection_share_failed,Toast.LENGTH_LONG).show();
        }));
    }

    static Intent chooser(App app,List<File> copies,List<SelectionPlayback.Track> tracks){
        if(copies.isEmpty() || copies.size()!=tracks.size())throw new IllegalArgumentException();
        if(copies.size()==1)return ReaderShareProvider.chooser(app,tracks.get(0).entry(),copies.get(0));
        ArrayList<Uri> uris=new ArrayList<>();
        for(File copy:copies)uris.add(ReaderShareProvider.getUriForFile(app,app.getPackageName()+".reader.share",copy));
        ClipData data=ClipData.newRawUri(null,uris.get(0));
        for(int i=1;i<uris.size();i++)data.addItem(new ClipData.Item(uris.get(i)));
        Intent send=new Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/*")
                .putParcelableArrayListExtra(Intent.EXTRA_STREAM,uris)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(data);
        return Intent.createChooser(send,app.getString(R.string.pb_reader_send));
    }

    private static void check(App app,List<SelectionPlayback.Track> tracks)throws IOException{
        var readable=SelectionPlayback.readable(app,tracks);
        if(readable.size()!=tracks.size())throw new IOException();
        for(int i=0;i<tracks.size();i++){
            if(!tracks.get(i).samePhoto(readable.get(i)))throw new IOException();
        }
    }

    private static void share(BranchActivity host,List<SelectionPlayback.Track> tracks,BooleanSupplier current){
        App app=App.get(host);
        var dialog=Appearance.dialog(host).setTitle(R.string.pb_reader_send)
                .setMessage(host.getString(R.string.pb_reader_page_counter,0,tracks.size()))
                .setNegativeButton(R.string.pb_action_cancel,null).show();
        host.trackTemporary(dialog);
        var task=WORK.submit(()->{
            var copies=new ArrayList<File>();
            try{
                ReaderShareProvider.checkCapacity(app,tracks);
                check(app,tracks);
                // Keep at most one source open, preserving the selection order across albums.
                while(copies.size()<tracks.size()){
                    if(Thread.currentThread().isInterrupted())throw new IOException();
                    String key=tracks.get(copies.size()).source();
                    try(var source=app.sources().connect(key)){
                        while(copies.size()<tracks.size() && key.equals(tracks.get(copies.size()).source())){
                            if(Thread.currentThread().isInterrupted())throw new IOException();
                            copies.add(ReaderShareProvider.copy(app,source,tracks.get(copies.size()).entry()));
                            int count=copies.size();
                            host.runOnUiThread(()->{
                                if(dialog.isShowing())dialog.setMessage(host.getString(R.string.pb_reader_page_counter,count,tracks.size()));
                            });
                        }
                    }
                }
                check(app,tracks);
                for(int i=0;i<copies.size();i++){
                    long size=tracks.get(i).entry().size,actual=copies.get(i).length();
                    if(actual==0 || size>0 && actual!=size)throw new IOException();
                }
                Intent send=chooser(app,copies,tracks);
                host.runOnUiThread(()->{
                    boolean active=dialog.isShowing();
                    dialog.dismiss();
                    if(!active){copies.forEach(ReaderShareProvider::discard);return;}
                    // Dismissal and window focus are separate events on some Android builds.
                    long epoch=host.foregroundEpoch();
                    var main=new android.os.Handler(android.os.Looper.getMainLooper());
                    main.post(new Runnable(){
                        final long deadline=android.os.SystemClock.uptimeMillis()+1500;
                        @Override public void run(){
                            if(!host.isFinishing() && !host.isDestroyed() && host.foregroundEpoch()==epoch
                                    && current.getAsBoolean()){
                                if(host.hasWindowFocus()){
                                    try{host.startActivity(send);return;}
                                    catch(RuntimeException failed){
                                        Toast.makeText(app,R.string.selection_share_failed,Toast.LENGTH_LONG).show();
                                    }
                                }else if(android.os.SystemClock.uptimeMillis()<deadline){
                                    main.postDelayed(this,40);
                                    return;
                                }
                            }
                            copies.forEach(ReaderShareProvider::discard);
                        }
                    });
                });
            }catch(IOException|RuntimeException unavailable){
                copies.forEach(ReaderShareProvider::discard);
                host.runOnUiThread(()->{
                    if(dialog.isShowing()){
                        dialog.dismiss();
                        Toast.makeText(app,R.string.selection_share_failed,Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
        dialog.setOnDismissListener(d->task.cancel(true));
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v->{
            task.cancel(true);
            dialog.dismiss();
        });
    }
}
