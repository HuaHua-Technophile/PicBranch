package dev.picbranch;

import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import dev.picbranch.source.MediaAlbumSource;
import dev.picbranch.source.Sources;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** The exact MediaStore request, grouped by original album, never a new album scan. */
final class PendingMediaDeletion {
    private static final String ITEMS="shelf.deleteByAlbum", LEGACY="shelf.deleteUris", OWN="shelf.deleteOwned";
    private final Bundle albums=new Bundle();
    private final Set<String> owned=new HashSet<>();

    void add(String source,String id){
        ArrayList<String> ids=albums.getStringArrayList(source);
        if(ids==null)albums.putStringArrayList(source,ids=new ArrayList<>());
        ids.add(id);
    }

    private static Sources.LibraryAccess access(App app,Uri uri){
        var path=uri.getPathSegments();
        if(!"content".equals(uri.getScheme()) || !"media".equals(uri.getAuthority()) ||
                path.size()!=4 || !"media".equals(path.get(2)))return Sources.LibraryAccess.NONE;
        return switch(path.get(1)){
            case "images" -> app.sources().libraryAccess();
            case "video" -> app.sources().videoAccess();
            default -> Sources.LibraryAccess.NONE;
        };
    }

    // Under partial access a re-selection could also make a URI disappear. The app's own
    // MediaStore rows remain readable independently of that selection. Check before launch.
    void addHome(App app,String source,String id){
        add(source,id);
        Uri uri=Uri.parse(id);
        if(access(app,uri)!=Sources.LibraryAccess.PARTIAL || android.os.Build.VERSION.SDK_INT<34)return;
        try(var rows=app.getContentResolver().query(uri,new String[]{MediaStore.MediaColumns.OWNER_PACKAGE_NAME},null,null,null)){
            if(rows!=null && rows.moveToFirst() && app.getPackageName().equals(rows.getString(0)))owned.add(id);
        }catch(RuntimeException failure){Diagnostics.log(Diagnostics.Event.FILE_OP_FAILED,failure);}
    }

    void save(Bundle state){
        // Thousands of different album keys can encode entire paths. Keep the live request
        // intact, but fall back to the former URI-only recovery format for large parcels.
        long bytes=0;
        for(String source:albums.keySet()){
            bytes+=48L+source.length()*2L;
            for(String id:albums.getStringArrayList(source))bytes+=12L+id.length()*2L;
        }
        for(String id:owned)bytes+=12L+id.length()*2L;
        if(bytes>256*1024){
            ArrayList<String> uris=new ArrayList<>();
            for(String source:albums.keySet())uris.addAll(albums.getStringArrayList(source));
            state.putStringArrayList(LEGACY,uris);
            return;
        }
        state.putBundle(ITEMS,albums);
        if(!owned.isEmpty())state.putStringArrayList(OWN,new ArrayList<>(owned));
    }

    static PendingMediaDeletion restore(Bundle state){
        var pending=new PendingMediaDeletion();
        Bundle items=state.getBundle(ITEMS);
        if(items!=null)pending.albums.putAll(items);
        else if(state.getStringArrayList(LEGACY)!=null)pending.albums.putStringArrayList(LEGACY,state.getStringArrayList(LEGACY));
        var owned=state.getStringArrayList(OWN);
        if(owned!=null)pending.owned.addAll(owned);
        return pending;
    }

    // Worker only, after RESULT_OK. A file moved out of an album may still exist.
    // Query the original URI directly. Never issue a second delete.
    void reconcile(App app){
        for(String source:albums.keySet()){
            var ids=albums.getStringArrayList(source);
            if(ids==null || ids.isEmpty())continue;
            if(!LEGACY.equals(source) && !MediaAlbumSource.isMedia(source))continue;
            var removed=new ArrayList<String>();
            for(String id:ids){
                Uri uri=Uri.parse(id);
                var grant=access(app,uri);
                if(grant==Sources.LibraryAccess.NONE || grant==Sources.LibraryAccess.PARTIAL && !owned.contains(id))continue;
                try(var rows=app.getContentResolver().query(uri,new String[]{"_id"},null,null,null)){
                    if(rows==null || rows.moveToFirst())continue;
                    Bundle extras=rows.getExtras();
                    if(extras.getBoolean(DocumentsContract.EXTRA_LOADING) || extras.containsKey(DocumentsContract.EXTRA_ERROR))continue;
                    if(grant==access(app,uri))removed.add(id);
                }catch(RuntimeException failure){Diagnostics.log(Diagnostics.Event.FILE_OP_FAILED,failure);}
            }
            if(!removed.isEmpty())try{
                if(LEGACY.equals(source))
                    PlaylistActions.maintain(()->PlaylistStore.get(app).reconcileMediaDeletion(app,Set.copyOf(removed)));
                else app.catalog().reconcileMediaDeletion(source,removed);
            }catch(IOException | RuntimeException failure){Diagnostics.log(Diagnostics.Event.FILE_OP_FAILED,failure);}
        }
    }
}
