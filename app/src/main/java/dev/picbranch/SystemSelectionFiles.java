package dev.picbranch;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.IntentSender;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;
import androidx.annotation.RequiresApi;
import dev.picbranch.core.Entry;
import dev.picbranch.core.FileCopy;
import dev.picbranch.core.LocalizedIOException;
import dev.picbranch.source.Sources;
import dev.picbranch.source.MediaAlbumSource;
import dev.picbranch.source.SystemAlbum;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/** Updates selected row URIs with MediaStore and writes copies through pending inserts. */
@RequiresApi(30)
final class SystemSelectionFiles {
    private static final String NAME=MediaStore.MediaColumns.DISPLAY_NAME;
    private static final String PATH=MediaStore.MediaColumns.RELATIVE_PATH;
    private final Sources sources;
    private final Prefs prefs;
    private final ViewingHistory history;
    private final ReadingProgress reading;
    private final PlaylistStore playlists;
    private final ContentResolver resolver;

    SystemSelectionFiles(Context context){
        sources=App.get(context).sources();
        prefs=new Prefs(context);
        history=App.get(context).history();
        reading=new ReadingProgress(context);
        playlists=PlaylistStore.get(context);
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
            // Repeat the check just before each write. A consent dialog or earlier copies
            // can leave ample time for a second app to add a conflicting file.
            NameChecks current=new NameChecks();
            current.reserve(name,ContentUris.parseId(original),change.kind()==ExplorerMutation.Batch.RENAME);
            verifyVacant(folder(original,path),current);
            if(change.kind()==ExplorerMutation.Batch.COPY){
                copy(change.source(),entry,original,path);
                completed.accept(entry);
            }else{
                ContentValues values=new ContentValues();
                if(change.kind()==ExplorerMutation.Batch.RENAME)values.put(NAME,name);
                else values.put(PATH,path);
                if(resolver.update(original,values,null,null)!=1)
                    throw new LocalizedIOException(R.string.pb_error_file_operation);
                String bucket=verifyResult(original,name,path);
                String source=change.source();
                if(change.kind()==ExplorerMutation.Batch.RENAME){
                    PlaylistActions.maintain(()->playlists.renamed(source,entry,entry.id,name));
                    history.relocate(source,entry.id,entry.id,name);
                }else{
                    String target=MediaAlbumSource.key(MediaStore.getVolumeName(original),bucket,path);
                    prefs.moveRotation(source,entry.id,target,entry.id);
                    prefs.moveMark(source,entry.id,target,entry.id);
                    reading.relocateMedia(source,target,entry.id);
                    history.relocateMedia(source,target,entry.id,name,sources.label(target));
                    PlaylistActions.maintain(()->playlists.relocated(source,entry.id,target,entry.id,name));
                }
                completed.accept(entry);
            }
        }
    }

    private List<Uri> targets(ExplorerMutation.Change change)throws IOException{
        if(change.entries().isEmpty() || change.entries().size()>2000)
            throw new LocalizedIOException(R.string.pb_selection_batch_limit);
        List<Uri> uris=new ArrayList<>();
        Map<Folder,NameChecks> destinations=new LinkedHashMap<>();
        for(int index=0;index<change.entries().size();index++){
            Entry entry=change.entries().get(index);
            Uri uri=validate(change.source(),entry);
            String name=desiredName(change,index),path=desiredPath(change,uri);
            if(change.kind()!=ExplorerMutation.Batch.RENAME && !validPath(path,entry.isVideo()))
                throw new LocalizedIOException(R.string.pb_source_move_unavailable);
            // validate() constrains all rows to one album. Compare that folder even if
            // scoped storage filters a Files query or the target differs only in case.
            if(index==0 && change.kind()!=ExplorerMutation.Batch.RENAME && path.equalsIgnoreCase(location(uri)[1]))
                throw new LocalizedIOException(R.string.pb_source_move_conflict,name);
            destinations.computeIfAbsent(folder(uri,path),ignored->new NameChecks())
                    .reserve(name,ContentUris.parseId(uri),change.kind()==ExplorerMutation.Batch.RENAME);
            uris.add(uri);
        }
        // Scan each destination only once per preflight, even for thousands of items.
        for(var target:destinations.entrySet())verifyVacant(target.getKey(),target.getValue());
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
        try(Cursor rows=resolver.query(uri,new String[]{NAME,PATH,MediaStore.MediaColumns.BUCKET_ID},null,null,null)){
            if(rows!=null && rows.moveToFirst())return new String[]{rows.getString(0),rows.isNull(1)?"":rows.getString(1),
                    rows.isNull(2)?"":rows.getString(2)};
        }
        throw new LocalizedIOException(R.string.pb_source_photo_no_access);
    }

    static boolean validPath(String path,boolean videos){
        if(path==null || path.isEmpty() || !path.endsWith("/") || path.contains("//") || path.indexOf('\\')>=0)return false;
        String[] parts=path.split("/");
        if(parts.length==0)return false;
        for(String part:parts)if(part.isEmpty() || part.startsWith("."))return false;
        return "DCIM".equalsIgnoreCase(parts[0])
                || (videos?"Movies":"Pictures").equalsIgnoreCase(parts[0]);
    }

    private record Folder(Uri collection,String path) {}

    private static Folder folder(Uri original,String path){
        // Pictures and videos share a namespace on disk, including mixed rename batches.
        return new Folder(MediaStore.Files.getContentUri(MediaStore.getVolumeName(original)),path);
    }

    static final class NameChecks {
        private final Map<String,Long> allowed=new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        void reserve(String name,long original,boolean rename)throws IOException{
            if(allowed.putIfAbsent(name,rename?original:-1L)!=null)
                throw new LocalizedIOException(R.string.pb_source_move_conflict,name);
        }

        void check(String name,long id)throws IOException{
            if(name==null)return;
            Long owner=allowed.get(name);
            if(owner==null || owner>=0 && owner==id)return;
            throw new LocalizedIOException(R.string.pb_source_move_conflict,name);
        }
    }

    private void verifyVacant(Folder folder,NameChecks checks)throws IOException{
        try(Cursor rows=resolver.query(folder.collection(),new String[]{MediaStore.MediaColumns._ID,NAME},
                PATH+"=?",new String[]{folder.path()},null)){
            if(rows==null)throw new LocalizedIOException(R.string.pb_source_album_unreadable);
            while(rows.moveToNext())checks.check(rows.getString(1),rows.getLong(0));
        }
    }

    private String verifyResult(Uri uri,String name,String path)throws IOException{
        String[] actual=location(uri);
        if(!name.equals(actual[0]) || !path.equals(actual[1]))
            throw new LocalizedIOException(R.string.pb_selection_system_result_changed);
        return actual[2];
    }

    private void copy(String source,Entry entry,Uri original,String path)throws IOException{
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
                FileCopy.transfer(input,output,entry.size);
            }
            validate(source,entry);
            ContentValues visible=new ContentValues();
            visible.put(MediaStore.MediaColumns.IS_PENDING,0);
            if(resolver.update(created,visible,null,null)!=1)
                throw new LocalizedIOException(R.string.pb_error_file_operation);
            committed=true;
            verifyResult(created,entry.name,path);
        }catch(IOException | RuntimeException failure){
            // A published file may have been renamed or edited. Never delete it on a failed readback.
            if(!committed){
                try{
                    if(resolver.delete(created,MediaStore.MediaColumns.IS_PENDING+"=?",new String[]{"1"})!=1)
                        throw new IOException("Pending copy could not be removed");
                }catch(IOException | RuntimeException cleanup){
                    failure.addSuppressed(cleanup);
                    throw new LocalizedIOException(R.string.pb_source_copy_uncertain,failure);
                }
            }
            throw failure;
        }
    }
}
