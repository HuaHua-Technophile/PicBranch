package dev.picbranch;

import static org.junit.Assert.*;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.graphics.Bitmap;
import android.net.Uri;
import android.provider.MediaStore;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.Entry;
import dev.picbranch.core.LocalizedIOException;
import dev.picbranch.source.MediaAlbumSource;
import dev.picbranch.source.Sources;
import dev.picbranch.source.SystemAlbum;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion=34)
public final class SystemSelectionFilesTest {
    private static final Uri PHOTOS=MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
    private static final String PATH=MediaStore.MediaColumns.RELATIVE_PATH;
    private static final String NAME=MediaStore.MediaColumns.DISPLAY_NAME;

    @Test public void longAlbumKeysDoNotOverflowSavedDeleteRequest(){
        PendingMediaDeletion request=new PendingMediaDeletion();
        var expected=new java.util.HashSet<String>();
        for(int i=0;i<2000;i++){
            String id="content://media/external_primary/images/media/"+i;
            request.add(MediaAlbumSource.key("external_primary",String.valueOf(i),
                    "Pictures/"+"nested/".repeat(40)+i+"/"),id);
            expected.add(id);
        }
        var state=new android.os.Bundle();
        request.save(state);
        android.os.Parcel parcel=android.os.Parcel.obtain();
        try{
            parcel.writeBundle(state);
            assertTrue(parcel.dataSize()<256*1024);
            parcel.setDataPosition(0);
            var restored=parcel.readBundle(getClass().getClassLoader());
            assertEquals(expected,new java.util.HashSet<>(restored.getStringArrayList("shelf.deleteUris")));
        }finally{parcel.recycle();}
    }

    @Test public void renamesCopiesAndMovesOnlyTheSelectedOwnedFiles() throws Exception{
        DeviceUi.foreground();
        var instrument=InstrumentationRegistry.getInstrumentation();
        var context=instrument.getTargetContext();
        var resolver=context.getContentResolver();
        Sources sources=App.get(context).sources();
        String token="PB-Files-"+UUID.randomUUID();
        String source="Pictures/"+token+"-a/",destination="Pictures/"+token+"-b/",target="Pictures/"+token+"-c/";
        PlaylistStore playlists=PlaylistStore.get(context);
        Prefs prefs=new Prefs(context);
        boolean remember=prefs.rememberRotation();
        List<String> rotationKeys=new ArrayList<>(),rotationIds=new ArrayList<>();
        long saved=0;
        boolean adopted=false;
        try{
            Uri first=add(resolver,source,"one.png"),second=add(resolver,source,"two.png");
            Uri neighbour=add(resolver,source,"keep.png");
            add(resolver,destination,"existing.png");
            add(resolver,target,"existing.png");
            if(sources.libraryAccess()==Sources.LibraryAccess.NONE){
                instrument.getUiAutomation().adoptShellPermissionIdentity(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
                adopted=true;
            }
            sources.invalidateSystemAlbums();
            String key=sources.systemAlbums().stream().filter(album->source.equals(album.directory))
                    .map(album->album.key).findFirst().orElseThrow();
            String targetKey=sources.systemAlbums().stream().filter(album->target.equals(album.directory))
                    .map(album->album.key).findFirst().orElseThrow();
            rotationKeys.addAll(List.of(key,targetKey));
            rotationIds.addAll(List.of(first.toString(),second.toString()));
            prefs.setRememberRotation(true);
            prefs.setRotation(key,first.toString(),90);
            prefs.setRotation(targetKey,second.toString(),180);
            prefs.mark(key,first.toString(),true);
            SystemSelectionFiles files=new SystemSelectionFiles(context);
            List<Entry> originals=read(sources,key,first,second);
            saved=playlists.create(token,SelectionPlayback.tracks(key,originals));
            for(var kind:List.of(ExplorerMutation.Batch.COPY,ExplorerMutation.Batch.MOVE)){
                var self=new ExplorerMutation.Change(kind,key,originals,source,List.of());
                var rejected=assertThrows(LocalizedIOException.class,
                        ()->files.apply(self,item->fail("Same-folder operation completed")));
                assertEquals(R.string.pb_source_move_conflict,rejected.resource());
            }
            assertEquals(List.of("keep.png","one.png","two.png"),names(resolver,source));
            var rename=new ExplorerMutation.Change(ExplorerMutation.Batch.RENAME,key,originals,null,
                    List.of("sample-01.png","sample-02.png"));
            assertNotNull(files.authorize(rename));
            List<Entry> completed=new ArrayList<>();
            files.apply(rename,completed::add);
            awaitMaintenance();
            assertEquals("sample-02.png",playlists.tracks(saved).get(1).entry().name);
            assertEquals(2,completed.size());
            assertEquals(List.of("keep.png","sample-01.png","sample-02.png"),names(resolver,source));

            assertTrue(files.destinations(key,read(sources,key,first,second)).stream()
                    .map(album->album.directory).anyMatch(destination::equals));
            var copy=new ExplorerMutation.Change(ExplorerMutation.Batch.COPY,key,read(sources,key,first,second),
                    destination,List.of());
            completed.clear();
            files.apply(copy,completed::add);
            awaitMaintenance();
            assertEquals(2,playlists.tracks(saved).size());
            assertEquals(key,playlists.tracks(saved).get(0).source());
            assertEquals(2,completed.size());
            assertEquals(List.of("existing.png","sample-01.png","sample-02.png"),names(resolver,destination));
            assertEquals(90,prefs.rotation(key,first.toString()));
            assertEquals(List.of("keep.png","sample-01.png","sample-02.png"),names(resolver,source));
            assertThrows(LocalizedIOException.class,()->files.apply(copy,entry->fail("Duplicate copy completed")));

            Uri collision=add(resolver,target,"sample-02.png");
            for(var kind:List.of(ExplorerMutation.Batch.COPY,ExplorerMutation.Batch.MOVE)){
                var conflict=new ExplorerMutation.Change(kind,key,read(sources,key,first,second),target,List.of());
                var rejected=assertThrows(LocalizedIOException.class,
                        ()->files.apply(conflict,item->fail("First item written before conflict check")));
                assertEquals(R.string.pb_source_move_conflict,rejected.resource());
            }
            assertEquals(List.of("existing.png","sample-02.png"),names(resolver,target));
            assertEquals(90,prefs.rotation(key,first.toString()));
            assertEquals(180,prefs.rotation(targetKey,second.toString()));
            assertTrue(prefs.marked(key,first.toString()));
            assertFalse(prefs.marked(targetKey,first.toString()));
            assertEquals(List.of("keep.png","sample-01.png","sample-02.png"),names(resolver,source));
            assertEquals(1,resolver.delete(collision,null,null));

            var move=new ExplorerMutation.Change(ExplorerMutation.Batch.MOVE,key,read(sources,key,first,second),
                    target,List.of());
            completed.clear();
            files.apply(move,completed::add);
            awaitMaintenance();
            sources.invalidateSystemAlbums();
            String moved=sources.systemAlbums().stream().filter(album->target.equals(album.directory))
                    .map(album->album.key).findFirst().orElseThrow();
            assertEquals(moved,playlists.tracks(saved).get(0).source());
            assertEquals(targetKey,moved);
            assertEquals(0,prefs.rotation(key,first.toString()));
            assertEquals(90,prefs.rotation(moved,first.toString()));
            assertEquals(0,prefs.rotation(moved,second.toString()));
            assertFalse(prefs.marked(key,first.toString()));
            assertTrue(prefs.marked(moved,first.toString()));
            assertFalse(prefs.marked(moved,second.toString()));
            assertEquals(2,SelectionPlayback.readable(context,playlists.tracks(saved)).size());
            assertEquals(2,completed.size());
            assertEquals(List.of("existing.png","sample-01.png","sample-02.png"),names(resolver,target));
            assertEquals(List.of("keep.png"),names(resolver,source));
            assertNotNull(sources.explorerMedia(key,false).lookup(neighbour.toString()));
            var request=new PendingMediaDeletion();
            request.addHome(App.get(context),moved,first.toString());
            request.addHome(App.get(context),moved,second.toString());
            var state=new android.os.Bundle();
            request.save(state);
            PendingMediaDeletion restored;
            android.os.Parcel parcel=android.os.Parcel.obtain();
            try{
                parcel.writeBundle(state);
                parcel.setDataPosition(0);
                restored=PendingMediaDeletion.restore(parcel.readBundle(getClass().getClassLoader()));
            }finally{parcel.recycle();}
            prefs.setRotation(moved,second.toString(),180);
            assertEquals(1,resolver.delete(first,null,null));
            if(sources.libraryAccess()==Sources.LibraryAccess.PARTIAL){
                // A full-grant request restored after access narrows has no recorded ownership.
                PendingMediaDeletion narrowed=new PendingMediaDeletion();
                narrowed.add(moved,first.toString());
                narrowed.reconcile(App.get(context));
                assertEquals(90,prefs.rotation(moved,first.toString()));
                assertTrue(prefs.marked(moved,first.toString()));
            }
            playlists.reconcileMediaDeletion(context,java.util.Set.of(first.toString(),second.toString()));
            assertEquals(1,playlists.tracks(saved).size());
            assertEquals(second.toString(),playlists.tracks(saved).get(0).entry().id);
            restored.reconcile(App.get(context));
            awaitMaintenance();
            assertEquals(0,prefs.rotation(moved,first.toString()));
            assertFalse(prefs.marked(moved,first.toString()));
            assertEquals(180,prefs.rotation(moved,second.toString()));
            assertEquals(1,playlists.tracks(saved).size());
        }finally{
            for(String key:rotationKeys){
                prefs.clearRotations(key,rotationIds);
                prefs.clearMarks(key,rotationIds);
            }
            prefs.setRememberRotation(remember);
            if(saved!=0)playlists.delete(saved);
            for(String path:List.of(source,destination,target)){
                List<Uri> generated=new ArrayList<>();
                try(var rows=resolver.query(PHOTOS,new String[]{"_id"},PATH+"=?",new String[]{path},null)){
                    while(rows!=null && rows.moveToNext())generated.add(Uri.withAppendedPath(PHOTOS,rows.getString(0)));
                }
                for(Uri item:generated)resolver.delete(item,null,null);
            }
            if(adopted)instrument.getUiAutomation().dropShellPermissionIdentity();
        }
    }

    private static void awaitMaintenance()throws Exception{
        var ready=new java.util.concurrent.CountDownLatch(1);
        PlaylistActions.maintain(ready::countDown);
        assertTrue(ready.await(10,java.util.concurrent.TimeUnit.SECONDS));
    }

    private static Uri add(ContentResolver resolver,String directory,String name)throws Exception{
        ContentValues values=new ContentValues();
        values.put(NAME,name);values.put(PATH,directory);values.put(MediaStore.MediaColumns.MIME_TYPE,"image/png");
        values.put(MediaStore.MediaColumns.IS_PENDING,1);
        Uri uri=resolver.insert(PHOTOS,values);
        assertNotNull(uri);
        Bitmap bitmap=Bitmap.createBitmap(32,24,Bitmap.Config.ARGB_8888);
        try(OutputStream output=resolver.openOutputStream(uri,"w")){
            bitmap.eraseColor(0xff326285);
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,output));
        }finally{bitmap.recycle();}
        values.clear();values.put(MediaStore.MediaColumns.IS_PENDING,0);
        assertEquals(1,resolver.update(uri,values,null,null));
        return uri;
    }

    private static List<Entry> read(Sources sources,String album,Uri first,Uri second)throws Exception{
        var media=sources.explorerMedia(album,false);
        return List.of(media.lookup(first.toString()),media.lookup(second.toString()));
    }

    private static List<String> names(ContentResolver resolver,String directory){
        List<String> names=new ArrayList<>();
        try(var rows=resolver.query(PHOTOS,new String[]{NAME},PATH+"=?",new String[]{directory},NAME)){
            assertNotNull(rows);
            while(rows.moveToNext())names.add(rows.getString(0));
        }
        return names;
    }
}
