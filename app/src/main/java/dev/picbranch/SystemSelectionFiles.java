package dev.picbranch;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.IntentSender;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import androidx.annotation.RequiresApi;
import dev.picbranch.core.Entry;
import dev.picbranch.core.LocalizedIOException;
import dev.picbranch.source.Sources;
import dev.picbranch.source.SystemAlbum;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/** Updates selected row URIs with MediaStore and writes copies through pending inserts. */
@RequiresApi(30)
final class SystemSelectionFiles {
    private static final String NAME=MediaStore.MediaColumns.DISPLAY_NAME;
    private static final String PATH=MediaStore.MediaColumns.RELATIVE_PATH;
    private final Sources sources;
    private final ContentResolver resolver;

    SystemSelectionFiles(Context context){
        sources=App.get(context).sources();
        resolver=context.getContentResolver();
    }

    List<SystemAlbum> destinations(String source,List<Entry> entries) throws IOException{
        Uri first=Uri.parse(entries.get(0).id);
        String volume=MediaStore.getVolumeName(first);
        boolean videos=entries.get(0).isVideo();
        if(entries.stream().anyMatch(entry->entry.isVideo()!=videos
                || !volume.equals(MediaStore.getVolumeName(Uri.parse(entry.id)))))return List.of();
        List<SystemAlbum> choices=new ArrayList<>();
        for(SystemAlbum album:sources.systemAlbums()){
            if(!source.equals(album.key) && volume.equals(album.volume) && validPath(album.directory,videos))
                choices.add(album);
        }
        return choices;
    }

    IntentSender authorize(ExplorerMutation.Change change)throws IOException{
        List<Uri> uris=targets(change);
        return MediaStore.createWriteRequest(resolver,uris).getIntentSender();
    }

    void apply(ExplorerMutation.Change change,Consumer<Entry> completed)throws IOException{
        List<Uri> originals=targets(change);
        for(int index=0;index<originals.size();index++){
            Entry entry=change.entries().get(index);
            Uri original=originals.get(index);
            validate(change.source(),entry);
            String name=desiredName(change,index);
            String path=desiredPath(change,original);
            verifyVacant(original,name,path);
            if(change.kind()==ExplorerMutation.Batch.COPY){
                copy(entry,original,path);
                completed.accept(entry);
            }else{
                ContentValues values=new ContentValues();
                if(change.kind()==ExplorerMutation.Batch.RENAME)values.put(NAME,name);
                else values.put(PATH,path);
                if(resolver.update(original,values,null,null)!=1)
                    throw new LocalizedIOException(R.string.pb_error_file_operation);
                completed.accept(entry);
                verifyResult(original,name,path);
            }
        }
    }

    private List<Uri> targets(ExplorerMutation.Change change)throws IOException{
        if(change.entries().isEmpty() || change.entries().size()>2000)
            throw new LocalizedIOException(R.string.pb_selection_batch_limit);
        List<Uri> uris=new ArrayList<>();
        Set<String> destinations=new HashSet<>();
        for(int index=0;index<change.entries().size();index++){
            Entry entry=change.entries().get(index);
            Uri uri=validate(change.source(),entry);
            String name=desiredName(change,index),path=desiredPath(change,uri);
            if(change.kind()!=ExplorerMutation.Batch.RENAME && !validPath(path,entry.isVideo()))
                throw new LocalizedIOException(R.string.pb_source_move_unavailable);
            if(!destinations.add(MediaStore.getVolumeName(uri)+"\n"+path+"\n"+name.toLowerCase(Locale.ROOT)))
                throw new LocalizedIOException(R.string.pb_source_move_conflict,name);
            verifyVacant(uri,name,path);
            uris.add(uri);
        }
        return uris;
    }

    private Uri validate(String album,Entry entry)throws IOException{
        Entry actual=sources.explorerMedia(album,entry.isVideo()).lookup(entry.id);
        if(actual==null || !actual.name.equals(entry.name) || !actual.mime.equals(entry.mime)
                || actual.size!=entry.size || actual.modified!=entry.modified)
            throw new LocalizedIOException(R.string.pb_source_photo_changed);
        return Uri.parse(actual.id);
    }

    private String desiredName(ExplorerMutation.Change change,int index){
        return change.kind()==ExplorerMutation.Batch.RENAME?change.names().get(index):change.entries().get(index).name;
    }

    private String desiredPath(ExplorerMutation.Change change,Uri original)throws IOException{
        return change.kind()==ExplorerMutation.Batch.RENAME?location(original)[1]:change.destination();
    }

    private String[] location(Uri uri)throws IOException{
        try(Cursor rows=resolver.query(uri,new String[]{NAME,PATH},null,null,null)){
            if(rows!=null && rows.moveToFirst())return new String[]{rows.getString(0),rows.isNull(1)?"":rows.getString(1)};
        }
        throw new LocalizedIOException(R.string.pb_source_photo_no_access);
    }

    private static boolean validPath(String path,boolean videos){
        if(path==null || path.isEmpty() || !path.endsWith("/") || path.indexOf('\\')>=0)return false;
        String[] parts=path.split("/");
        if(parts.length==0)return false;
        for(String part:parts)if(part.isEmpty() || part.startsWith("."))return false;
        return "DCIM".equalsIgnoreCase(parts[0])
                || (videos?"Movies":"Pictures").equalsIgnoreCase(parts[0]);
    }

    private void verifyVacant(Uri original,String name,String path)throws IOException{
        String volume=MediaStore.getVolumeName(original);
        boolean video=original.getPathSegments().contains("video");
        Uri collection=video?MediaStore.Video.Media.getContentUri(volume):MediaStore.Images.Media.getContentUri(volume);
        try(Cursor rows=resolver.query(collection,new String[]{MediaStore.MediaColumns._ID,NAME},
                PATH+"=?",new String[]{path},null)){
            if(rows==null)throw new LocalizedIOException(R.string.pb_source_album_unreadable);
            while(rows.moveToNext()){
                if(name.equalsIgnoreCase(rows.getString(1))
                        && !Uri.withAppendedPath(collection,Long.toString(rows.getLong(0))).equals(original))
                    throw new LocalizedIOException(R.string.pb_source_move_conflict,name);
            }
        }
    }

    private void verifyResult(Uri uri,String name,String path)throws IOException{
        String[] actual=location(uri);
        if(!name.equals(actual[0]) || !path.equals(actual[1]))
            throw new LocalizedIOException(R.string.pb_selection_system_result_changed);
    }

    private void copy(Entry entry,Uri original,String path)throws IOException{
        String volume=MediaStore.getVolumeName(original);
        Uri collection=entry.isVideo()?MediaStore.Video.Media.getContentUri(volume):MediaStore.Images.Media.getContentUri(volume);
        ContentValues draft=new ContentValues();
        draft.put(NAME,entry.name);
        draft.put(PATH,path);
        draft.put(MediaStore.MediaColumns.MIME_TYPE,entry.mime);
        draft.put(MediaStore.MediaColumns.IS_PENDING,1);
        Uri created=resolver.insert(collection,draft);
        if(created==null)throw new LocalizedIOException(R.string.pb_error_file_operation);
        boolean committed=false;
        try{
            verifyResult(created,entry.name,path);
            try(InputStream input=resolver.openInputStream(original); OutputStream output=resolver.openOutputStream(created,"w")){
                if(input==null || output==null)throw new LocalizedIOException(R.string.pb_error_file_operation);
                long written=0;
                byte[] block=new byte[64*1024];
                for(int count;(count=input.read(block))!=-1;){
                    output.write(block,0,count);
                    written+=count;
                }
                if(entry.size>=0 && entry.size!=written)
                    throw new LocalizedIOException(R.string.pb_source_photo_changed);
            }
            ContentValues visible=new ContentValues();
            visible.put(MediaStore.MediaColumns.IS_PENDING,0);
            if(resolver.update(created,visible,null,null)!=1)
                throw new LocalizedIOException(R.string.pb_error_file_operation);
            committed=true;
        }finally{
            if(!committed)try{resolver.delete(created,null,null);}catch(RuntimeException ignored){/* The draft still belongs to this app. */}
        }
    }
}
