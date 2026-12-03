package dev.picbranch.source;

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
    private final Context context;
    private final SharedPreferences records;
    public enum LibraryAccess { FULL, PARTIAL, NONE }
    private Runnable libraryChanged;
    private ContentObserver observer;
    private long libraryEpoch;
    private List<SystemAlbum> cachedAlbums;

    public Sources(Context context) {
        this.context = context.getApplicationContext();
        this.records = this.context.getSharedPreferences("picture-sources", Context.MODE_PRIVATE);
    }

    public String addLocal(Uri tree) throws IOException {
        return addLocal(tree,Intent.FLAG_GRANT_READ_URI_PERMISSION);
    }

    public String addLocal(Uri tree,int resultFlags) throws IOException {
        if (tree == null || !"content".equals(tree.getScheme()) || !DocumentsContract.isTreeUri(tree)) {
            throw new IOException("请选择文件夹");
        }
        String key = key("local", tree.toString());
        try {
            int modes=Intent.FLAG_GRANT_READ_URI_PERMISSION|(resultFlags&Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            context.getContentResolver().takePersistableUriPermission(tree,modes);
        } catch (SecurityException | IllegalArgumentException e) {
            throw new IOException("无法保留文件夹授权，请重新选择");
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
        if (record == null) throw new IOException("找不到已保存的位置");
        if (key.startsWith("local.")) return new LocalSource(context.getContentResolver(), Uri.parse(record));
        SmbEndpoint endpoint = CredentialVault.unseal(key, record);
        return new SmbSource(endpoint, SmbSource.config().build());
    }

    public List<String> keys() {
        List<String> keys = new ArrayList<>(records.getAll().keySet());
        Collections.sort(keys);
        return keys;
    }

    public String label(String key) {
        if(MediaAlbumSource.isMedia(key)){
            try{return media(key).label();}catch(IOException invalid){return "系统相册";}
        }
        String record = records.getString(key, null);
        if (record == null) return "未知位置";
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
            return "共享（需重新输入凭据）";
        }
    }

    /** User-facing location. Third-party document IDs and SMB credentials can contain private data. */
    public String location(String key) {
        if(MediaAlbumSource.isMedia(key)){
            try{return media(key).displayLocation();}catch(IOException invalid){return "系统相册";}
        }
        String record=records.getString(key,null);
        if(record==null)return "未知位置";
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
        return "本地文件夹";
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
        if (!records.edit().putString(key, value).commit()) throw new IOException("无法保存位置");
    }

    public static String[] libraryPermissions() {
        if(Build.VERSION.SDK_INT>=34)return new String[]{"android.permission.READ_MEDIA_IMAGES","android.permission.READ_MEDIA_VISUAL_USER_SELECTED"};
        if(Build.VERSION.SDK_INT>=33)return new String[]{"android.permission.READ_MEDIA_IMAGES"};
        return new String[]{"android.permission.READ_EXTERNAL_STORAGE"};
    }

    public LibraryAccess libraryAccess() {
        String read=Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_IMAGES":"android.permission.READ_EXTERNAL_STORAGE";
        if(context.checkSelfPermission(read)==PackageManager.PERMISSION_GRANTED)return LibraryAccess.FULL;
        if(Build.VERSION.SDK_INT>=34&&context.checkSelfPermission("android.permission.READ_MEDIA_VISUAL_USER_SELECTED")
                ==PackageManager.PERMISSION_GRANTED)return LibraryAccess.PARTIAL;
        return LibraryAccess.NONE;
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
        LibraryAccess access=libraryAccess();
        if(access==LibraryAccess.NONE){invalidateSystemAlbums();return Collections.emptyList();}
        observeMedia();
        long started;
        synchronized(this){
            if(access==LibraryAccess.FULL && observer!=null && cachedAlbums!=null)return cachedAlbums;
            cachedAlbums=null;started=libraryEpoch;
        }
        List<SystemAlbum> albums=Collections.unmodifiableList(MediaAlbumSource.albums(context.getContentResolver(),null));
        LibraryAccess now=libraryAccess();
        if(now!=access){
            invalidateSystemAlbums();
            if(now==LibraryAccess.NONE)return Collections.emptyList();
            albums=Collections.unmodifiableList(MediaAlbumSource.albums(context.getContentResolver(),null));
            return now==libraryAccess()?albums:Collections.emptyList();
        }
        synchronized(this){
            if(access==LibraryAccess.FULL && libraryAccess()==LibraryAccess.FULL && observer!=null && libraryEpoch==started)cachedAlbums=albums;
        }
        return albums;
    }
    public MediaAlbumSource media(String key) throws IOException {return new MediaAlbumSource(context.getContentResolver(),key);}
    public IntentSender deleteConfirmed(String key,String id) throws IOException {
        if(MediaAlbumSource.isMedia(key))return media(key).deleteConfirmed(id);
        try(Source source=connect(key)){source.deleteFile(id);}
        return null;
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
        IntentSender result=media(key).renamePhoto(id,name,approved);
        if(result==null)invalidateSystemAlbums();
        return result;
    }
    public IntentSender deleteMediaAlbum(String key) throws IOException {
        if(Build.VERSION.SDK_INT<30 || libraryAccess()!=LibraryAccess.FULL)
            throw new IOException("批量删除需要完整照片权限");
        return media(key).deleteAlbum();
    }
    public void finishSystemDelete(String key,String id) throws IOException {
        if(!MediaAlbumSource.isMedia(key))throw new IOException("不是系统相册请求");
        media(key).finishDelete(id);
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
