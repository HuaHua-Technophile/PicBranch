package dev.picbranch;

import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import androidx.core.content.FileProvider;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Source;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Only a random, read-only copy is shared, never a tree URI or SMB location. */
public final class ReaderShareProvider extends FileProvider {
    private static final ScheduledExecutorService CLEANER=Executors.newSingleThreadScheduledExecutor();
    private static final long RETENTION=TimeUnit.HOURS.toMillis(1);

    static void cleanExpired(App app){
        CLEANER.execute(()->{
            File[] files=new File(app.getCacheDir(),"outgoing-images").listFiles();
            if(files==null)return;
            long now=System.currentTimeMillis();
            for(File file:files)expire(file,Math.max(0,now-file.lastModified()));
        });
    }

    static void discard(File file){expire(file,RETENTION);}

    private static void expire(File file,long age){
        CLEANER.schedule(()->file.delete(),Math.max(0,RETENTION-age),TimeUnit.MILLISECONDS);
    }

    private static final long MAX_BYTES=512L*1024*1024;

    static void transfer(InputStream in,OutputStream out,long expected,long limit) throws IOException {
        if(expected>limit)throw new IOException();
        byte[] buffer=new byte[65536];
        long count=0;
        for(int read;(read=in.read(buffer))!=-1;){
            if(read==0 || Thread.currentThread().isInterrupted())throw new IOException();
            count+=read;
            if(count>limit || expected>0 && count>expected)throw new IOException();
            out.write(buffer,0,read);
        }
        if(count==0 || expected>0 && count!=expected)throw new IOException();
    }

    // Retain existing grants until expiry. Never evict a file while its recipient is reading.
    static long remaining(File folder,long limit)throws IOException{
        return remaining(folder,limit,256);
    }

    static long remaining(File folder,long limit,int slots)throws IOException{
        File[] files=folder.listFiles();
        if(files==null)throw new IOException();
        if(files.length>=slots)return 0;
        for(File file:files){
            long bytes=file.length();
            if(bytes>=limit)return 0;
            limit-=bytes;
        }
        return limit;
    }

    static synchronized void checkCapacity(App app,java.util.List<SelectionPlayback.Track> tracks)throws IOException{
        File folder=new File(app.getCacheDir(),"outgoing-images");
        if(!folder.mkdirs() && !folder.isDirectory())throw new IOException();
        long free=remaining(folder,2*MAX_BYTES,257-tracks.size());
        if(free<=0)throw new IOException();
        for(var track:tracks){
            long size=track.entry().size;
            if(size>MAX_BYTES || size>free)throw new IOException();
            free-=Math.max(0,size);
        }
    }

    static File copy(App app,String key,Entry entry) throws IOException {
        File result=null;
        try(Source source=app.sources().connect(key)){
            result=copy(app,source,entry);
            return result;
        }catch(IOException|RuntimeException failure){
            if(result!=null)discard(result);
            throw failure;
        }
    }

    static synchronized File copy(App app,Source source,Entry entry) throws IOException {
        File folder=new File(app.getCacheDir(),"outgoing-images");
        if(!folder.mkdirs() && !folder.isDirectory())throw new IOException();
        long limit=Math.min(MAX_BYTES,remaining(folder,2*MAX_BYTES));
        if(limit<=0 || entry.size>limit)throw new IOException();
        File copy=File.createTempFile("photo-",suffix(entry.name),folder);
        try(FileOutputStream out=new FileOutputStream(copy)){
            dev.picbranch.source.Sources.readForShare(source,entry,in->transfer(in,out,entry.size,limit));
        }catch(IOException | RuntimeException failure){
            expire(copy,RETENTION);
            throw failure;
        }
        expire(copy,0);
        return copy;
    }

    static String suffix(String name){
        int dot=name.lastIndexOf('.');
        String suffix=dot<0?"":name.substring(dot);
        return suffix.matches("[.][A-Za-z0-9]{1,10}")?suffix:".img";
    }

    static Intent chooser(App app,Entry entry,File file){
        Uri uri=getUriForFile(app,app.getPackageName()+".reader.share",file);
        String type=entry.mime!=null && entry.mime.matches("image/[a-zA-Z0-9.+_-]+")?entry.mime:"image/*";
        Intent send=new Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM,uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newRawUri(null,uri));
        return Intent.createChooser(send,AppLanguage.text(R.string.pb_reader_send));
    }
}
