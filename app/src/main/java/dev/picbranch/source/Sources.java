package dev.picbranch.source;

import dev.picbranch.core.LocalizedIOException;

import dev.picbranch.R;

import static dev.picbranch.AppLanguage.text;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.content.UriPermission;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.database.ContentObserver;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.DocumentsContract;
import dev.picbranch.ExplorerDisplay;
import dev.picbranch.core.Source;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Source records belong to this app's private storage. SMB records include an authenticated envelope. */
public final class Sources {
    private static final String DAVX5_WEBDAV_AUTHORITY="at.bitfire.davdroid.provider.webdav";
    private final Context context;
    private final SharedPreferences records;
    private final ExplorerDisplay explorerDisplay;
    public enum LibraryAccess { FULL, PARTIAL, NONE }
    private Runnable libraryChanged;
    private ContentObserver observer;
    private long libraryEpoch;
    private List<SystemAlbum> cachedAlbums;
    private boolean cachedIncludesVideos;

    public Sources(Context context) {
        this.context = context.getApplicationContext();
        this.records = this.context.getSharedPreferences("picture-sources", Context.MODE_PRIVATE);
        this.explorerDisplay=new ExplorerDisplay(this.context);
    }

    public String addLocal(Uri tree) throws IOException {
        return addLocal(tree,Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }

    public String addLocal(Uri tree,int resultFlags) throws IOException {
        if (tree == null || !"content".equals(tree.getScheme()) || !DocumentsContract.isTreeUri(tree)) {
            throw new LocalizedIOException(R.string.pb_source_require_folder);
        }
        String key = key("local", tree.toString());
        try {
            int modes=Intent.FLAG_GRANT_READ_URI_PERMISSION|(resultFlags&Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            context.getContentResolver().takePersistableUriPermission(tree,modes);
        } catch (SecurityException | IllegalArgumentException e) {
            throw new LocalizedIOException(R.string.pb_source_persist_permission);
        }
        save(key, tree.toString());
        return key;
    }

    public String addSmb(String host, int port, String share, String subdir, String domain,
                         String user, char[] password) throws IOException {
        try (SmbEndpoint endpoint = new SmbEndpoint(host, port, share, subdir, domain, user, password)) {
            String key = key("smb", endpoint.host, Integer.toString(port), endpoint.share.toLowerCase(Locale.ROOT),
                    endpoint.base, endpoint.domain.toLowerCase(Locale.ROOT), endpoint.username.toLowerCase(Locale.ROOT));
            save(key, CredentialVault.seal(key, endpoint));
            return key;
        }
    }

    public Source connect(String key) throws IOException {
        if(MediaAlbumSource.isMedia(key))return media(key);
        String record = records.getString(key, null);
        if (record == null) throw new LocalizedIOException(R.string.pb_source_location_missing);
        if (key.startsWith("local.")) return new LocalSource(context.getContentResolver(), Uri.parse(record));
        SmbEndpoint endpoint = CredentialVault.unseal(key, record);
        return new SmbSource(endpoint, SmbSource.config().build());
    }

    public Uri videoUri(String key,String id) throws IOException {
        if(MediaAlbumSource.isMedia(key)){
            if(videoAccess()==LibraryAccess.NONE)throw new LocalizedIOException(R.string.pb_source_video_permission);
            return new MediaAlbumSource(context.getContentResolver(),key,true).videoUri(id);
        }
        String record=records.getString(key,null);
        if(record==null || !key.startsWith("local."))throw new LocalizedIOException(R.string.pb_source_video_missing);
        return DocumentsContract.buildDocumentUriUsingTree(Uri.parse(record),id);
    }

    public android.media.MediaDataSource openSmbVideo(String key,String id) throws IOException {
        if(!key.startsWith("smb."))throw new LocalizedIOException(R.string.pb_source_video_unsupported);
        SmbSource source=(SmbSource)connect(key);
        try{return source.openVideo(id);}
        catch(IOException | RuntimeException failure){
            source.close();
            throw failure;
        }
    }

    public List<String> keys() {
        List<String> keys = new ArrayList<>(records.getAll().keySet());
        Collections.sort(keys);
        return keys;
    }

    /** Type for the custom album list. A document provider may hide the actual storage protocol. */
    public String importedTypeLabel(String key){
        if(key.startsWith("smb."))return text(R.string.pb_source_smb);
        if(!key.startsWith("local."))return null;
        String record=records.getString(key,null);
        if(record==null)return null;
        String authority=Uri.parse(record).getAuthority();
        if(authority==null)return null;
        return switch(authority){
            case DAVX5_WEBDAV_AUTHORITY -> "WebDAV";
            case "com.android.externalstorage.documents", "com.android.providers.downloads.documents",
                 "com.android.providers.media.documents" -> text(R.string.pb_source_local);
            default -> null;
        };
    }

    public String label(String key) {
        if(MediaAlbumSource.isMedia(key)){
            try{return media(key).label();}catch(IOException invalid){return text(R.string.pb_home_system);}
        }
        String record = records.getString(key, null);
        if (record == null) return text(R.string.pb_source_unknown);
        if (key.startsWith("local.")) {
            Uri tree=Uri.parse(record);
            String document=DocumentsContract.getTreeDocumentId(tree);
            if ("com.android.externalstorage.documents".equals(tree.getAuthority())) {
                int last=Math.max(document.lastIndexOf('/'),document.lastIndexOf(':'));
                return last+1<document.length()?document.substring(last+1):document;
            }
            Uri root=DocumentsContract.buildDocumentUriUsingTree(tree,document);
            try(android.database.Cursor c=context.getContentResolver().query(root,new String[]{
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME},null,null,null)){
                if(c!=null && c.moveToFirst() && !c.isNull(0))return c.getString(0);
            }catch(RuntimeException unavailable){ /* A saved location can be temporarily offline. */ }
            return providerLabel(tree);
        }
        try (SmbEndpoint endpoint = CredentialVault.unseal(key, record)) {
            String path = endpoint.share + (endpoint.base.isEmpty() ? "" : "/" + endpoint.base);
            return endpoint.host + (endpoint.port == 445 ? "" : ":" + endpoint.port) + "/" + path;
        } catch (IOException e) {
            return text(R.string.pb_source_sign_in_again);
        }
    }

    /** User-facing location. Third-party document IDs and SMB credentials can contain private data. */
    public String location(String key) {
        if(MediaAlbumSource.isMedia(key)){
            try{return media(key).displayLocation();}catch(IOException invalid){return text(R.string.pb_home_system);}
        }
        String record=records.getString(key,null);
        if(record==null)return text(R.string.pb_source_unknown);
        if(!key.startsWith("local."))return label(key);
        Uri tree=Uri.parse(record);
        if("com.android.externalstorage.documents".equals(tree.getAuthority()))
            return DocumentsContract.getTreeDocumentId(tree);
        return providerLabel(tree);
    }
    private String providerLabel(Uri tree) {
        PackageManager pm=context.getPackageManager();
        android.content.pm.ProviderInfo provider=pm.resolveContentProvider(tree.getAuthority(),0);
        if(provider!=null){
            CharSequence label=provider.loadLabel(pm);
            if(label!=null && label.length()>0)return label.toString();
        }
        return text(R.string.pb_source_local);
    }

    public void forget(String key) {
        String record = records.getString(key, null);
        if (record == null) return;
        records.edit().remove(key).apply();
        if (key.startsWith("local.")) {
            try {
                Uri tree=Uri.parse(record);
                for(UriPermission grant:context.getContentResolver().getPersistedUriPermissions()) {
                    if(tree.equals(grant.getUri())){
                        int modes=(grant.isReadPermission()?Intent.FLAG_GRANT_READ_URI_PERMISSION:0)
                                |(grant.isWritePermission()?Intent.FLAG_GRANT_WRITE_URI_PERMISSION:0);
                        if(modes!=0)context.getContentResolver().releasePersistableUriPermission(tree,modes);
                        break;
                    }
                }
            } catch (SecurityException ignored) { /* A provider or user may have revoked the grant already. */ }
        }
    }

    private void save(String key, String value) throws IOException {
        if (!records.edit().putString(key, value).commit()) throw new LocalizedIOException(R.string.pb_source_location_save);
    }

    public static String[] libraryPermissions() {return libraryPermissions(false);}

    public static String[] libraryPermissions(boolean videos) {
        if(Build.VERSION.SDK_INT>=34)return videos
                ?new String[]{Manifest.permission.READ_MEDIA_IMAGES,Manifest.permission.READ_MEDIA_VIDEO,Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED}
                :new String[]{Manifest.permission.READ_MEDIA_IMAGES,Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED};
        if(Build.VERSION.SDK_INT>=33)return videos
                ?new String[]{Manifest.permission.READ_MEDIA_IMAGES,Manifest.permission.READ_MEDIA_VIDEO}
                :new String[]{Manifest.permission.READ_MEDIA_IMAGES};
        return new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
    }

    public LibraryAccess libraryAccess() {
        return mediaAccess(Manifest.permission.READ_MEDIA_IMAGES);
    }
    public LibraryAccess videoAccess() {
        return mediaAccess(Manifest.permission.READ_MEDIA_VIDEO);
    }
    private LibraryAccess mediaAccess(String permission) {
        String read=Build.VERSION.SDK_INT>=33?permission:Manifest.permission.READ_EXTERNAL_STORAGE;
        if(context.checkSelfPermission(read)==PackageManager.PERMISSION_GRANTED)return LibraryAccess.FULL;
        if(Build.VERSION.SDK_INT>=34&&context.checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                ==PackageManager.PERMISSION_GRANTED)return LibraryAccess.PARTIAL;
        return LibraryAccess.NONE;
    }
    public boolean showSystemVideos(){return explorerDisplay.includeVideos();}
    public LibraryAccess explorerLibraryAccess(){
        LibraryAccess photos=libraryAccess();
        if(!showSystemVideos())return photos;
        LibraryAccess videos=videoAccess();
        return photos==videos?photos:LibraryAccess.PARTIAL;
    }

    private record AlbumGrant(LibraryAccess photos,LibraryAccess videos) {
        boolean allowed(){return photos!=LibraryAccess.NONE || videos!=LibraryAccess.NONE;}
        boolean includeVideos(){return videos!=LibraryAccess.NONE;}
        boolean cacheable(){return photos==LibraryAccess.FULL && videos!=LibraryAccess.PARTIAL;}
    }
    private AlbumGrant albumGrant(){
        return new AlbumGrant(libraryAccess(),showSystemVideos()?videoAccess():LibraryAccess.NONE);
    }

    public synchronized void onMediaChanged(Runnable listener) {libraryChanged=listener;}
    public synchronized void invalidateSystemAlbums(){cachedAlbums=null;libraryEpoch++;}
    private synchronized void observeMedia() {
        if(observer!=null||libraryChanged==null)return;
        ContentObserver watch=new ContentObserver(new Handler(Looper.getMainLooper())){
            @Override public void onChange(boolean selfChange){
                Runnable listener;
                synchronized(Sources.this){invalidateSystemAlbums();listener=libraryChanged;}
                if(listener!=null)listener.run();
            }
        };
        try {
            context.getContentResolver().registerContentObserver(Uri.parse("content://media"),true,watch);
            observer=watch;
        } catch(SecurityException denied){ /* Query on every request until an observer can be installed. */ }
    }
    public List<SystemAlbum> systemAlbums() throws IOException {
        AlbumGrant access=albumGrant();
        if(!access.allowed()){invalidateSystemAlbums();return Collections.emptyList();}
        observeMedia();
        long started;
        synchronized(this){
            if(access.cacheable() && observer!=null && cachedAlbums!=null && cachedIncludesVideos==access.includeVideos())
                return cachedAlbums;
            cachedAlbums=null;started=libraryEpoch;
        }
        List<SystemAlbum> albums=readSystemAlbums(access);
        AlbumGrant now=albumGrant();
        if(!now.equals(access)){
            invalidateSystemAlbums();
            if(!now.allowed())return Collections.emptyList();
            albums=readSystemAlbums(now);
            return now.equals(albumGrant())?albums:Collections.emptyList();
        }
        synchronized(this){
            if(access.cacheable() && access.equals(albumGrant()) && observer!=null && libraryEpoch==started){
                cachedIncludesVideos=access.includeVideos();
                cachedAlbums=albums;
            }
        }
        return albums;
    }
    private List<SystemAlbum> readSystemAlbums(AlbumGrant access)throws IOException {
        return Collections.unmodifiableList(MediaAlbumSource.albums(context.getContentResolver(),null,access.includeVideos()));
    }
    public MediaAlbumSource media(String key) throws IOException {return new MediaAlbumSource(context.getContentResolver(),key);}
    public MediaAlbumSource explorerMedia(String key,boolean includeVideos) throws IOException {
        boolean videos=includeVideos && videoAccess()!=LibraryAccess.NONE;
        if(!videos && libraryAccess()==LibraryAccess.NONE)throw new LocalizedIOException(R.string.pb_source_album_access);
        return new MediaAlbumSource(context.getContentResolver(),key,videos);
    }
    private MediaAlbumSource mediaForItem(String key,String id)throws IOException {
        List<String> path=Uri.parse(id).getPathSegments();
        return explorerMedia(key,path.size()==4 && "video".equals(path.get(1)));
    }
    public IntentSender prepareMediaDelete(String key,String id) throws IOException {
        if(!MediaAlbumSource.isMedia(key) || id==null)throw new LocalizedIOException(R.string.pb_source_album_required);
        return mediaForItem(key,id).prepareDelete(id);
    }
    public void deleteConfirmed(String key,String id) throws IOException {
        if(MediaAlbumSource.isMedia(key)){
            mediaForItem(key,id).deleteConfirmed(id);
            return;
        }
        try(Source source=connect(key)){source.deleteFile(id);}
    }
    public void deleteFolder(String key,String id) throws IOException {
        try(Source source=connect(key)){source.deleteFolder(id);}
    }
    public String renameIndexed(String key,String id,String name,boolean directory) throws IOException {
        try(Source source=connect(key)){return source.rename(id,name,directory);}
    }
    public boolean hasPathIds(String key){
        if(key.startsWith("smb."))return true;
        String record=key.startsWith("local.")?records.getString(key,null):null;
        return record!=null && "com.android.externalstorage.documents".equals(Uri.parse(record).getAuthority());
    }
    public IntentSender renameMedia(String key,String id,String name,boolean approved) throws IOException {
        IntentSender result=mediaForItem(key,id).renamePhoto(id,name,approved);
        if(result==null)invalidateSystemAlbums();
        return result;
    }
    public IntentSender deleteMediaAlbum(String key) throws IOException {
        if(Build.VERSION.SDK_INT<30 || libraryAccess()!=LibraryAccess.FULL)
            throw new LocalizedIOException(R.string.pb_source_batch_delete_permission);
        return media(key).deleteAlbum();
    }
    public void finishSystemDelete(String key,String id) throws IOException {
        if(!MediaAlbumSource.isMedia(key))throw new LocalizedIOException(R.string.pb_source_album_required);
        mediaForItem(key,id).finishDelete(id);
    }

    private static String key(String kind, String... parts) {
        try {
            MessageDigest hash = MessageDigest.getInstance("SHA-256");
            for (String part : parts) {
                byte[] bytes = part.getBytes(StandardCharsets.UTF_8);
                hash.update(ByteBuffer.allocate(4).putInt(bytes.length).array());
                hash.update(bytes);
            }
            return kind + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(hash.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }
}
