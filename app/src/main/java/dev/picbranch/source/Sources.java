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
import dev.picbranch.PhotoEpochs;
import dev.picbranch.Diagnostics;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.core.Source;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Source records belong to this app's private storage. SMB records include an authenticated envelope. */
public final class Sources {
    private static final String DAVX5_WEBDAV_AUTHORITY="at.bitfire.davdroid.provider.webdav";
    private final Context context;
    private final SharedPreferences records;
    private final Object importWrites=new Object();
    private final ExplorerDisplay explorerDisplay;
    public enum LibraryAccess { FULL, PARTIAL, NONE }
    private Runnable libraryChanged;
    private volatile Consumer<String> importChanged=key->{};
    private volatile Consumer<String> importRemoved=key->{};
    private ContentObserver observer;
    private long libraryEpoch;
    private List<SystemAlbum> cachedAlbums;
    private boolean cachedIncludesVideos;
    private final Map<String,HomeNetworkImport> cachedHomeImports=new HashMap<>();
    private record HomeNetworkImport(String record,String area,String prefix,String label) {}

    /** Keep the native identity domain separate from the user-visible label. */
    public record HomeImport(String key,String area,String prefix,String label) {}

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
        var resolver=context.getContentResolver();
        int modes=Intent.FLAG_GRANT_READ_URI_PERMISSION|(resultFlags&Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        boolean replacing;
        synchronized(importWrites){
            int previous;
            try {
                previous=persistedModes(tree);
                resolver.takePersistableUriPermission(tree,modes);
                int actual=persistedModes(tree);
                if((actual&modes)!=modes){
                    int added=actual & modes & ~previous;
                    if(added!=0)resolver.releasePersistableUriPermission(tree,added);
                    throw new LocalizedIOException(R.string.pb_source_persist_permission);
                }
            } catch (SecurityException | IllegalArgumentException e) {
                throw new LocalizedIOException(R.string.pb_source_persist_permission);
            }
            replacing=saveTree(records,key,tree.toString(),previous,modes,
                    added->resolver.releasePersistableUriPermission(tree,added));
        }
        if(replacing){
            new PhotoEpochs(context).refreshPixels(key);
            importChanged.accept(key);
        }
        return key;
    }

    private int persistedModes(Uri tree){
        int modes=0;
        for(UriPermission grant:context.getContentResolver().getPersistedUriPermissions()){
            if(!tree.equals(grant.getUri()))continue;
            if(grant.isReadPermission())modes|=Intent.FLAG_GRANT_READ_URI_PERMISSION;
            if(grant.isWritePermission())modes|=Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
        }
        return modes;
    }

    static boolean saveTree(SharedPreferences records,String key,String value,int previous,int modes,
                            IntConsumer release) throws IOException {
        try {
            return save(records,key,value);
        } catch (IOException | RuntimeException failure) {
            int added=modes & ~previous;
            if(added!=0){
                try {release.accept(added);}
                catch(RuntimeException revoked){failure.addSuppressed(revoked);}
            }
            throw failure;
        }
    }

    /** User-initiated imports must authenticate and read the selected directory before replacing a record. */
    public String addVerifiedSmb(String host,int port,String share,String subdir,String domain,
                                 String user,char[] password) throws IOException {
        return addSmb(new SmbEndpoint(host,port,share,subdir,domain,user,password),true);
    }

    /** Offline fixture setup. Opening an existing album never requires a new network probe. */
    public String addSmb(String host, int port, String share, String subdir, String domain,
                         String user, char[] password) throws IOException {
        return addSmb(new SmbEndpoint(host,port,share,subdir,domain,user,password),false);
    }

    private String addSmb(SmbEndpoint endpoint,boolean verify) throws IOException {
        try (endpoint) {
            String key = key("smb", endpoint.host, Integer.toString(endpoint.port), endpoint.share.toLowerCase(Locale.ROOT),
                    endpoint.base, endpoint.domain.toLowerCase(Locale.ROOT), endpoint.username.toLowerCase(Locale.ROOT));
            String previous=importRecord(key);
            String sealed;
            if(verify){
                try(SmbSource candidate=new SmbSource(endpoint,SmbSource.config().build())){
                    candidate.verifyRoot();
                    sealed=CredentialVault.seal(key,endpoint);
                }
            }else sealed=CredentialVault.seal(key,endpoint);
            synchronized(importWrites){
                // A slow probe cannot resurrect a removed album or overwrite a more recent password.
                if(!Objects.equals(previous,records.getString(key,null)))
                    throw new LocalizedIOException(R.string.pb_source_location_save);
                save(records,key,sealed);
            }
            if(previous!=null){
                if(verify)new PhotoEpochs(context).refreshPixels(key);
                importChanged.accept(key);
            }
            return key;
        }
    }

    private String importRecord(String key){
        synchronized(importWrites){return records.getString(key,null);}
    }

    public Source connect(String key) throws IOException {
        if(MediaAlbumSource.isMedia(key))return media(key);
        String record = importRecord(key);
        if (record == null) throw new LocalizedIOException(R.string.pb_source_location_missing);
        if (key.startsWith("local.")) return new LocalSource(context.getContentResolver(), readableTree(record));
        SmbEndpoint endpoint = CredentialVault.unseal(key, record);
        return new SmbSource(endpoint, SmbSource.config().build());
    }

    @FunctionalInterface public interface ShareRead {void read(InputStream in)throws IOException;}

    /** Only the completed, revalidated copy may leave the private cache. */
    public static void readForShare(Source source,Entry entry,ShareRead copy)throws IOException{
        if(!entry.isImage())throw new LocalizedIOException(R.string.pb_source_selected_item_changed);
        if(source instanceof SmbSource smb){
            smb.readForShare(entry,copy);
            return;
        }
        if(source instanceof LocalSource local)local.checkShareItem(entry);
        try(InputStream in=source.open(entry.id)){copy.read(in);}
        if(source instanceof LocalSource local)local.checkShareItem(entry);
    }

    public Uri videoUri(String key,String id) throws IOException {
        if(MediaAlbumSource.isMedia(key)){
            if(videoAccess()==LibraryAccess.NONE)throw new LocalizedIOException(R.string.pb_source_video_permission);
            return new MediaAlbumSource(context.getContentResolver(),key,true).videoUri(id);
        }
        String record=records.getString(key,null);
        if(record==null || !key.startsWith("local."))throw new LocalizedIOException(R.string.pb_source_video_missing);
        return DocumentsContract.buildDocumentUriUsingTree(readableTree(record),id);
    }

    private Uri readableTree(String record)throws IOException {
        Uri tree=Uri.parse(record);
        if(!canReadHomeTree(tree,homeReadGrants()))throw new LocalizedIOException(R.string.pb_source_folder_permissions);
        return tree;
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

    /** Only currently granted/imported sources may contribute their cached index rows. */
    public List<HomeImport> homeImports(){
        Set<Uri> permissions=homeReadGrants();
        List<String> keys=keys();
        List<HomeImport> result=new ArrayList<>(keys.size());
        var titles=context.getSharedPreferences("album-presentation",Context.MODE_PRIVATE);
        for(String key:keys){
            String record=records.getString(key,null);
            if(record==null)continue;
            if(key.startsWith("local.")){
                Uri tree=Uri.parse(record);
                String authority=tree.getAuthority();
                if(!canReadHomeTree(tree,permissions))continue;
                String fallback;
                if("com.android.externalstorage.documents".equals(authority)){
                    String document=DocumentsContract.getTreeDocumentId(tree);
                    int last=Math.max(document.lastIndexOf('/'),document.lastIndexOf(':'));
                    fallback=last+1<document.length()?document.substring(last+1):document;
                }else fallback=providerLabel(tree);
                result.add(new HomeImport(key,"saf/"+authority,"",titles.getString("title."+key,fallback)));
            }else if(key.startsWith("smb.")){
                HomeNetworkImport network=homeNetworkImport(key,record);
                if(network!=null)result.add(new HomeImport(key,network.area(),network.prefix(),
                        titles.getString("title."+key,network.label())));
            }
        }
        return result;
    }

    private synchronized HomeNetworkImport homeNetworkImport(String key,String record){
        HomeNetworkImport cached=cachedHomeImports.get(key);
        if(cached!=null && cached.record().equals(record))return cached;
        try(SmbEndpoint endpoint=CredentialVault.unseal(key,record)){
            String location=endpoint.host+(endpoint.port==445?"":":"+endpoint.port)+"/"+endpoint.share;
            // Conservatively preserve SMB path casing. Two different spellings need not be aliases.
            String prefix=endpoint.base.isEmpty()?"":endpoint.base+"/";
            HomeNetworkImport value=new HomeNetworkImport(record,
                    "smb/"+endpoint.host+"/"+endpoint.port+"/"+endpoint.share,prefix,
                    location+(prefix.isEmpty()?"":"/"+endpoint.base));
            cachedHomeImports.put(key,value);
            return value;
        }catch(IOException unavailable){return null;}
    }

    public boolean canReadHomeImport(String key){
        String record=records.getString(key,null);
        if(record==null)return false;
        if(key.startsWith("local."))return canReadHomeTree(Uri.parse(record),homeReadGrants());
        return key.startsWith("smb.") && homeNetworkImport(key,record)!=null;
    }

    /** Check local grants without probing a remote provider or opening an SMB session. */
    public boolean canShowImport(String key){
        if(key.startsWith("local.") || key.startsWith("smb."))return canReadHomeImport(key);
        return true;
    }

    public record SafRoot(String key,String rootId,boolean insideDeletedDirectory) {
        /** Only for a verified external-storage provider. Ambiguous IDs must retain their records. */
        public boolean movedOutside(String oldId,String newId){
            return externalStorageContains(rootId,oldId,false) && !externalStorageContains(rootId,newId,true);
        }
    }

    /** Document IDs identify the same object across tree grants of one provider. */
    public List<SafRoot> otherSafRoots(String key,String document,boolean directory){
        String record=key.startsWith("local.")?records.getString(key,null):null;
        if(record==null)return List.of();
        String authority=Uri.parse(record).getAuthority();
        if(authority==null)return List.of();
        boolean fileSystem="com.android.externalstorage.documents".equals(authority);
        Set<Uri> permissions=homeReadGrants();
        var result=new ArrayList<SafRoot>();
        for(String other:keys()){
            if(other.equals(key) || !other.startsWith("local."))continue;
            String saved=records.getString(other,null);
            if(saved==null)continue;
            Uri tree=Uri.parse(saved);
            if(!authority.equals(tree.getAuthority()) || !canReadHomeTree(tree,permissions))continue;
            String root=DocumentsContract.getTreeDocumentId(tree);
            if(fileSystem && !externalStorageContains(root,document,true)
                    && !(directory && externalStorageContains(document,root,true)))continue;
            boolean inside=directory && (root.equals(document) || fileSystem && externalStorageContains(document,root,false));
            result.add(new SafRoot(other,root,inside));
        }
        return result;
    }

    /** Non-image file rows store an inferred type if the provider only supplies a generic MIME. */
    public static String indexedFileMime(Entry entry){
        String type=entry.mime;
        if(type!=null && !type.isEmpty() && !"application/octet-stream".equals(type))return type;
        int dot=entry.name.lastIndexOf('.');
        if(dot>=0){
            String extension=entry.name.substring(dot+1).toLowerCase(Locale.ROOT);
            String inferred=android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
            if(inferred!=null)return inferred;
        }
        return entry.isVideo()?"video/*":"application/octet-stream";
    }

    // Only Android's ExternalStorageProvider defines its IDs as volume:path/to/item.
    static boolean externalStorageContains(String root,String document,boolean includePossible){
        int volumeEnd=root.indexOf(':'),documentVolumeEnd=document.indexOf(':');
        if(volumeEnd<=0 || documentVolumeEnd<=0)return includePossible;
        if(volumeEnd!=documentVolumeEnd || !root.regionMatches(includePossible,0,document,0,volumeEnd))return false;
        String path=root.substring(volumeEnd+1),target=document.substring(documentVolumeEnd+1);
        if(!canonicalStoragePath(path) || !canonicalStoragePath(target))return includePossible;
        return path.isEmpty() || target.length()>=path.length()
                && (target.length()==path.length() || target.charAt(path.length())=='/')
                && path.regionMatches(includePossible,0,target,0,path.length());
    }

    private static boolean canonicalStoragePath(String path){
        if(path.isEmpty())return true;
        for(String segment:path.split("/",-1))
            if(segment.isEmpty() || segment.equals(".") || segment.equals(".."))return false;
        return true;
    }

    /** Snapshot only the access grants, suitable for invalidating foreground photo windows. */
    public List<String> homeReadableKeys(){
        Set<Uri> permissions=homeReadGrants();
        List<String> readable=new ArrayList<>();
        for(String key:keys()){
            String record=records.getString(key,null);
            if(record!=null && (key.startsWith("smb.") && homeNetworkImport(key,record)!=null
                    || key.startsWith("local.") && canReadHomeTree(Uri.parse(record),permissions)))
                readable.add(key);
        }
        return readable;
    }

    private Set<Uri> homeReadGrants(){
        var permissions=new HashSet<Uri>();
        try{
            for(UriPermission grant:context.getContentResolver().getPersistedUriPermissions())
                if(grant.isReadPermission())permissions.add(grant.getUri());
        }catch(SecurityException unavailable){return Set.of();}
        return permissions;
    }

    private boolean canReadHomeTree(Uri tree,Set<Uri> permissions){
        String authority=tree.getAuthority();
        if(authority==null || !DocumentsContract.isTreeUri(tree))return false;
        if(permissions.contains(tree))return true;
        var provider=context.getPackageManager().resolveContentProvider(authority,0);
        return provider!=null && provider.applicationInfo.uid==context.getApplicationInfo().uid;
    }

    public MediaAlbumSource homeSystemPhotos()throws IOException{return favoriteMedia(false);}
    public MediaAlbumSource favoriteMedia(boolean videos)throws IOException{
        if(libraryAccess()==LibraryAccess.NONE && (!videos || videoAccess()==LibraryAccess.NONE))throw new LocalizedIOException(R.string.pb_source_album_access);
        observeMedia();
        List<String> hidden=new ArrayList<>();
        for(var option:context.getSharedPreferences("album-presentation",Context.MODE_PRIVATE).getAll().entrySet())
            if(option.getKey().startsWith("hide.media.") && Boolean.TRUE.equals(option.getValue()))
                hidden.add(option.getKey().substring(5));
        return new MediaAlbumSource(context.getContentResolver(),hidden,videos);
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

    public void onImportChanged(Consumer<String> listener){importChanged=listener;}

    public void onImportRemoved(Consumer<String> listener){importRemoved=listener;}

    /** An already revoked permission is success only if the OS also reports it gone. */
    static boolean releaseTree(IntSupplier read,IntConsumer release){
        int modes=read.getAsInt();
        if(modes==0)return true;
        try{release.accept(modes);}
        catch(SecurityException | IllegalArgumentException revoked){/* Read back before deciding. */}
        return read.getAsInt()==0;
    }

    /** Keep a retryable record if a grant is still active or persistence failed. */
    public boolean forget(String key) {
        boolean removed=false;
        try{
            synchronized(importWrites){
                String record=records.getString(key,null);
                if(record==null)return true;
                if(key.startsWith("local.")){
                    Uri tree=Uri.parse(record);
                    if(!releaseTree(()->persistedModes(tree),
                            modes->context.getContentResolver().releasePersistableUriPermission(tree,modes)))
                        throw new LocalizedIOException(R.string.pb_source_persist_permission);
                }
                if(!new PhotoEpochs(context).retireSource(key))throw new IOException();
                save(records,key,null);
                removed=true;
            }
        }catch(IOException | RuntimeException failure){
            Diagnostics.log(Diagnostics.Event.FILE_OP_FAILED,failure);
        }
        // A partial failure can revoke a grant even if its record could not be removed.
        synchronized(this){cachedHomeImports.remove(key);}
        if(removed)importRemoved.accept(key);
        importChanged.accept(key);
        return removed;
    }

    static boolean save(SharedPreferences records,String key,String value) throws IOException {
        String previous=records.getString(key,null);
        try{
            var editor=records.edit();
            if(value==null)editor.remove(key);else editor.putString(key,value);
            if(!editor.commit())
                throw new LocalizedIOException(R.string.pb_source_location_save);
            return previous!=null;
        }catch(IOException | RuntimeException failure){
            // Android publishes the new value to memory even on a failed disk write.
            try{
                var restore=records.edit();
                if(previous==null)restore.remove(key);else restore.putString(key,previous);
                if(!restore.commit())failure.addSuppressed(new LocalizedIOException(R.string.pb_source_location_save));
            }catch(RuntimeException rollback){failure.addSuppressed(rollback);}
            throw failure;
        }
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
    /** Resolve one still-imported, writable document. Never accept arbitrary content URIs. */
    public ExifTarget exifTarget(String key,String id)throws IOException{
        if(key==null || id==null || id.isEmpty())throw new IOException();
        if(MediaAlbumSource.isMedia(key)){
            Entry image=media(key).lookup(id);
            if(image==null || !image.isImage())throw new IOException();
            return new ExifTarget(this,context,key,id,Uri.parse(image.id),true);
        }
        if(!canOfferHomeDelete(key))throw new IOException();
        if(key.startsWith("smb."))return new ExifTarget(this,context,key,id,null,false);
        if(!key.startsWith("local.") || !canOfferMove(key))throw new IOException();
        String record=importRecord(key);
        if(record==null)throw new IOException();
        Uri tree=readableTree(record);
        if((persistedModes(tree)&Intent.FLAG_GRANT_WRITE_URI_PERMISSION)==0)throw new IOException();
        try(LocalSource local=new LocalSource(context.getContentResolver(),tree)){
            return new ExifTarget(this,context,key,id,local.exifUri(id),false);
        }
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
        throw new LocalizedIOException(R.string.pb_source_album_required);
    }
    public String renameIndexed(String key,Entry item,String name) throws IOException {
        try(Source source=connect(key)){return source.renameSelected(item,name);}
    }
    public boolean canOfferMove(String key){
        if(!key.startsWith("local.") && !key.startsWith("smb."))return false;
        String record=records.getString(key,null);
        return record!=null && (key.startsWith("smb.")
                || "com.android.externalstorage.documents".equals(Uri.parse(record).getAuthority()));
    }
    public boolean canOfferCopy(String key){
        return canOfferMove(key) && canOfferHomeDelete(key);
    }
    public boolean atMoveDestination(String key,Entry file,String destination){
        if(!canOfferMove(key) || file.directory)return false;
        if(key.startsWith("smb.")){
            int slash=file.id.lastIndexOf('/');
            return file.id.substring(0,Math.max(0,slash)).equalsIgnoreCase(destination==null?"":destination);
        }
        String record=records.getString(key,null);
        if(record==null)return false;
        String root=DocumentsContract.getTreeDocumentId(Uri.parse(record));
        try{return LocalSource.moveParent(root,file).equals(destination==null?root:destination);}
        catch(IOException unavailable){return false;}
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
        return deleteMediaAlbums(List.of(key));
    }
    public IntentSender deleteMediaAlbums(List<String> keys) throws IOException {
        return deleteMediaAlbums(keys,new ArrayList<>());
    }
    public IntentSender deleteMediaAlbums(List<String> keys,List<String> requested) throws IOException {
        List<String> uris=new ArrayList<>();
        IntentSender sender=prepareAlbumDeletion(keys,(key,id)->uris.add(id));
        requested.addAll(uris);
        return sender;
    }
    public IntentSender prepareAlbumDeletion(List<String> keys,java.util.function.BiConsumer<String,String> added) throws IOException {
        if(Build.VERSION.SDK_INT<30 || libraryAccess()!=LibraryAccess.FULL)
            throw new LocalizedIOException(R.string.pb_source_batch_delete_permission);
        Set<Uri> photos=new LinkedHashSet<>();
        for(String key:new LinkedHashSet<>(keys))media(key).appendAlbumPhotos(photos,uri->added.accept(key,uri.toString()));
        return MediaAlbumSource.requestSelectedDeletion(context.getContentResolver(),photos);
    }

    public IntentSender prepareSelectedMediaDelete(String albumKey,List<Entry> items) throws IOException {
        if(!MediaAlbumSource.isMedia(albumKey))throw new LocalizedIOException(R.string.pb_source_album_required);
        return prepareMediaDeleteBatch(albumKey,items);
    }
    public IntentSender prepareSelectedHomeMediaDelete(List<Entry> items) throws IOException {
        return prepareMediaDeleteBatch(null,items);
    }
    public boolean canOfferHomeDelete(String key){
        String record=records.getString(key,null);
        if(record==null)return false;
        if(key.startsWith("smb."))return true;
        if(!key.startsWith("local."))return false;
        try{return (persistedModes(Uri.parse(record)) & Intent.FLAG_GRANT_WRITE_URI_PERMISSION)!=0;}
        catch(SecurityException denied){return false;}
    }
    private IntentSender prepareMediaDeleteBatch(String albumKey,List<Entry> items) throws IOException {
        if(Build.VERSION.SDK_INT<30)throw new LocalizedIOException(R.string.pb_source_photo_delete_permission);
        if(items.size()>MediaAlbumSource.MAX_DELETE_REQUEST)
            throw new LocalizedIOException(R.string.pb_selection_batch_limit);
        Set<Uri> uris=new LinkedHashSet<>();
        Map<String,MediaAlbumSource> images=new HashMap<>(),videos=new HashMap<>();
        for(Entry item:items){
            HomePhotoId feed=albumKey==null?HomePhotoId.unpack(item.id):null;
            String key=albumKey!=null?albumKey:feed==null?null:feed.source();
            String id=feed==null?item.id:feed.id();
            if(!MediaAlbumSource.isMedia(key) || item.directory)
                throw new LocalizedIOException(R.string.pb_source_photo_no_access);
            List<String> path=Uri.parse(id).getPathSegments();
            boolean video=path.size()==4 && "video".equals(path.get(1));
            Map<String,MediaAlbumSource> sources=video?videos:images;
            MediaAlbumSource source=sources.get(key);
            if(source==null){
                source=explorerMedia(key,video);
                sources.put(key,source);
            }
            Entry actual=source.lookup(id);
            if(actual==null || !actual.name.equals(item.name) || !actual.mime.equals(item.mime)
                    || actual.size!=item.size || actual.modified!=item.modified)
                throw new LocalizedIOException(R.string.pb_source_photo_changed);
            uris.add(Uri.parse(id));
        }
        return MediaAlbumSource.requestSelectedDeletion(context.getContentResolver(),uris);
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
