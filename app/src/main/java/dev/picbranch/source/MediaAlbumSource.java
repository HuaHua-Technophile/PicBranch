package dev.picbranch.source;

import android.app.RecoverableSecurityException;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.IntentSender;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.OperationCanceledException;
import android.provider.MediaStore;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.AlbumStats;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.Entry;
import dev.picbranch.core.NameSearch;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** MediaStore owns this index. Every page comes from the provider under the caller's current grant. */
public final class MediaAlbumSource implements Source {
    private static final String ID="_id", NAME="_display_name", MIME="mime_type", SIZE="_size",
            MODIFIED="date_modified", BUCKET="bucket_id", TITLE="bucket_display_name", REL="relative_path",
            DATA="_data", VOLUME="volume_name";
    private static final String[] ITEM={ID,NAME,MIME,SIZE,MODIFIED};
    private static final String[] CAPTURE_ITEMS={ID,NAME,MIME,SIZE,MODIFIED,"datetaken"};
    private static final String PHOTO_TIME="CASE WHEN datetaken>0 THEN datetaken WHEN date_modified>0 THEN date_modified*1000 ELSE 0 END";
    private static final String IMAGES="mime_type IN ('image/jpeg','image/png','image/gif','image/bmp',"
            +"'image/x-ms-bmp','image/webp','image/heic','image/heif','image/avif')";
    private static final String VISUAL_MEDIA="((media_type="+MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE+" AND "+IMAGES
            +") OR (media_type="+MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO+" AND mime_type LIKE 'video/%'))";
    private final ContentResolver resolver;
    private final String volume, bucket, directory;
    private final Uri collection;
    private final boolean includeVideos;

    MediaAlbumSource(ContentResolver resolver, String key) throws IOException {
        this(resolver,key,false);
    }

    MediaAlbumSource(ContentResolver resolver,String key,boolean includeVideos) throws IOException {
        this.resolver=resolver;
        this.includeVideos=includeVideos;
        try {
            String decoded=new String(Base64.getUrlDecoder().decode(key.substring(6)),StandardCharsets.UTF_8);
            String[] parts=decoded.split("\u0000",-1);
            if (parts.length!=3 || parts[0].isEmpty() || parts[0].contains("/")) throw new IllegalArgumentException();
            volume=parts[0];bucket=parts[1];directory=parts[2];
        } catch (RuntimeException invalid) { throw new IOException("系统相册标识无效"); }
        collection=includeVideos?MediaStore.Files.getContentUri(collectionVolume(volume)):imageCollection(volume);
    }

    public static boolean isMedia(String key) {return key!=null && key.startsWith("media.");}
    static String key(String volume,String bucket,String directory) {
        String value=volume+'\0'+bucket+'\0'+directory;
        return "media."+Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
    private static String name(String path) {
        String trimmed=path.endsWith("/")?path.substring(0,path.length()-1):path;
        return trimmed.substring(trimmed.lastIndexOf('/')+1);
    }
    String label() {String value=name(directory);return value.isEmpty()?"系统相册":value;}
    String displayLocation() {
        String path=Build.VERSION.SDK_INT>=29 ? directory :
                legacyLocation(directory,android.os.Environment.getExternalStorageDirectory().getAbsolutePath())[1];
        return path.isEmpty() ? volume : volume+" / "+path;
    }
    private static String visibleSelection(boolean includeVideos) {
        return (includeVideos?VISUAL_MEDIA:IMAGES)+(Build.VERSION.SDK_INT>=29?" AND is_pending=0":"")
                +(Build.VERSION.SDK_INT>=30?" AND is_trashed=0":"");
    }
    private static String str(Cursor c,int i) {return c.isNull(i)?"":c.getString(i);}
    private static String collectionVolume(String volume){return Build.VERSION.SDK_INT>=29?volume:"external";}
    private static Uri imageCollection(String volume){return MediaStore.Images.Media.getContentUri(collectionVolume(volume));}
    private static Uri videoCollection(String volume){return MediaStore.Video.Media.getContentUri(collectionVolume(volume));}
    private static boolean videoMime(String mime){return mime.startsWith("video/");}
    private Entry entry(Cursor c){
        return entry(c,volume,includeVideos);
    }
    private static Entry entry(Cursor c,String volume,boolean includeVideos) {
        String mime=str(c,2);
        Uri typed=includeVideos && videoMime(mime)?videoCollection(volume):imageCollection(volume);
        Entry item=new Entry(ContentUris.withAppendedId(typed,c.getLong(0)).toString(),str(c,1),mime,
                false,c.isNull(3)?-1:c.getLong(3),c.isNull(4)?-1:c.getLong(4)*1000L);
        int taken=c.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN);
        return taken<0?item:item.withTaken(timestamp(c,taken,1));
    }

    private static final class Summary {
        final String key,label,volume,directory;
        Entry cover;
        int count,videos;
        long bytes=-1,modified=-1,added=-1,taken=-1;
        Summary(String key,String label,String volume,String directory,Entry cover) {
            this.key=key;this.label=label;this.volume=volume;this.directory=directory;this.cover=cover;
        }
        void include(Cursor c,int addedColumn,int takenColumn){
            if(videoMime(str(c,2)))videos++;
            else count++;
            if(!c.isNull(3) && c.getLong(3)>=0){
                long size=c.getLong(3), known=Math.max(0,bytes);
                bytes=known>Long.MAX_VALUE-size?Long.MAX_VALUE:known+size;
            }
            modified=Math.max(modified,timestamp(c,4,1000));
            added=Math.max(added,timestamp(c,addedColumn,1000));
            taken=Math.max(taken,captureTime(c,takenColumn));
        }
    }
    private static long timestamp(Cursor c,int column,int factor){
        return !c.isNull(column) && c.getLong(column)>0?c.getLong(column)*factor:-1;
    }
    private static long captureTime(Cursor c,int column){
        long recorded=timestamp(c,column,1);
        return recorded>0?recorded:timestamp(c,4,1000);
    }
    static String[] legacyLocation(String directory,String primary) {
        if(directory.equals(primary)||directory.startsWith(primary+"/")){
            return new String[]{"external_primary",directory.equals(primary)?"":directory.substring(primary.length()+1)};
        }
        for(String mount:new String[]{"/storage/","/mnt/media_rw/"})if(directory.startsWith(mount)){
            int end=directory.indexOf('/',mount.length());
            String vol=directory.substring(mount.length(),end<0?directory.length():end);
            if(!vol.isEmpty()&&!vol.equals("emulated")&&!vol.equals("self"))
                return new String[]{vol.toLowerCase(Locale.ROOT),end<0?"":directory.substring(end+1)};
        }
        return new String[]{"external",directory};
    }
    static List<SystemAlbum> albums(ContentResolver resolver,String testPath) throws IOException {
        return albums(resolver,testPath,false);
    }
    static List<SystemAlbum> albums(ContentResolver resolver,String testPath,boolean includeVideos) throws IOException {
        boolean volumes=Build.VERSION.SDK_INT>=29;
        String primary=volumes?"":android.os.Environment.getExternalStorageDirectory().getAbsolutePath();
        List<String> cols=new ArrayList<>(Arrays.asList(ITEM));
        cols.add(BUCKET);cols.add(TITLE);cols.add(volumes?REL:DATA);
        if(volumes)cols.add(VOLUME);
        int addedColumn=cols.size();cols.add(MediaStore.Images.Media.DATE_ADDED);
        int takenColumn=cols.size();cols.add(MediaStore.Images.Media.DATE_TAKEN);
        String selection=visibleSelection(includeVideos);
        String[] args=null;
        if(testPath!=null) {selection+=" AND relative_path=?";args=new String[]{testPath};}
        Map<String,Summary> found=new LinkedHashMap<>();
        Uri base=includeVideos?MediaStore.Files.getContentUri("external"):MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        try (Cursor c=resolver.query(base,cols.toArray(new String[0]),
                selection,args,ID+" DESC")) {
            if(c==null)throw new IOException("无法读取系统相册");
            // Consecutive rows often share the same album. Avoid encoding the same key per image.
            String lastVolume=null,lastBucket=null,lastDir=null;
            Summary last=null;
            while(c.moveToNext()) {
                String b=str(c,5),dir=str(c,7),vol=volumes?str(c,8):"external",relative=dir;
                if(!volumes){
                    int slash=dir.lastIndexOf('/');dir=slash<0?"":dir.substring(0,slash);
                    String[] location=legacyLocation(dir,primary);vol=location[0];relative=location[1];
                }
                if(vol.isEmpty())continue;
                if(last==null||!vol.equals(lastVolume)||!b.equals(lastBucket)||!dir.equals(lastDir)){
                    String k=key(vol,b,dir);
                    last=found.get(k);
                    if(last==null){
                        String title=str(c,6);
                        if(title.isEmpty())title=name(dir);
                        last=new Summary(k,title.isEmpty()?"系统相册":title,vol,relative,
                                entry(c,vol,includeVideos));
                        found.put(k,last);
                    }
                    lastVolume=vol;lastBucket=b;lastDir=dir;
                }
                if(includeVideos && videoMime(last.cover.mime) && !videoMime(str(c,2)))
                    last.cover=entry(c,vol,true);
                last.include(c,addedColumn,takenColumn);
            }
        } catch(RuntimeException denied) {throw new IOException("无法读取系统相册，请检查照片权限");}
        List<SystemAlbum> albums=new ArrayList<>(found.size());
        for(Summary s:found.values())albums.add(new SystemAlbum(s.key,s.label,s.volume,s.directory,s.count,s.videos,s.cover,
                new AlbumStats(s.bytes,s.modified,-1,-1,-1,s.added,s.taken)));
        albums.sort(Comparator.comparing((SystemAlbum a)->a.label,String.CASE_INSENSITIVE_ORDER)
                .thenComparing(a->a.volume).thenComparing(a->a.key));
        return albums;
    }

    private String albumSelection(List<String> args) {
        StringBuilder sql=new StringBuilder(visibleSelection(includeVideos));
        if(bucket.isEmpty())sql.append(" AND (bucket_id IS NULL OR bucket_id='')");
        else {sql.append(" AND bucket_id=?");args.add(bucket);}
        if(Build.VERSION.SDK_INT>=29){
            if(directory.isEmpty())sql.append(" AND (relative_path IS NULL OR relative_path='')");
            else {sql.append(" AND relative_path=?");args.add(directory);}
        } else if(!directory.isEmpty()){
            String escaped=directory.replace("\\","\\\\").replace("%","\\%").replace("_","\\_")+"/";
            sql.append(" AND _data LIKE ? ESCAPE '\\' AND _data NOT LIKE ? ESCAPE '\\'");
            args.add(escaped+"%"); args.add(escaped+"%/%");
        }
        return sql.toString();
    }

    private Cursor query(String[] projection,String condition,String arg,int offset,int limit) throws IOException {
        return query(projection,condition,arg,offset,limit,ID+" DESC");
    }
    private Cursor query(String[] projection,String condition,String arg,int offset,int limit,String order) throws IOException {
        return query(projection,condition,arg,offset,limit,order,null,null);
    }
    private Cursor query(String[] projection,String condition,String arg,int offset,int limit,String order,String pattern,
                         CancellationSignal signal) throws IOException {
        List<String> args=new ArrayList<>();
        String selection=albumSelection(args);
        if(condition!=null){
            selection+=" AND "+condition;
            if(arg!=null)args.add(arg);
        }
        if(pattern!=null){
            selection+=" AND "+NAME+" LIKE ? ESCAPE '\\'";
            args.add(pattern);
        }
        Bundle params=new Bundle();
        params.putString(ContentResolver.QUERY_ARG_SQL_SELECTION,selection);
        params.putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,args.toArray(new String[0]));
        params.putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER,order);
        return pageCursor(resolver,collection,projection,params,offset,limit,Build.VERSION.SDK_INT>=30,signal);
    }
    static Cursor pageCursor(ContentResolver resolver,Uri collection,String[] projection,Bundle params,
                             int offset,int limit,boolean supportsPaging)throws IOException{
        return pageCursor(resolver,collection,projection,params,offset,limit,supportsPaging,null);
    }
    private static Cursor pageCursor(ContentResolver resolver,Uri collection,String[] projection,Bundle params,
                                     int offset,int limit,boolean supportsPaging,CancellationSignal signal)throws IOException{
        if(limit>=0 && supportsPaging) {
            params.putInt(ContentResolver.QUERY_ARG_LIMIT,limit);
            params.putInt(ContentResolver.QUERY_ARG_OFFSET,offset);
        }
        Cursor c=null;
        try {
            check(signal);
            c=resolver.query(collection,projection,params,signal);
            check(signal);
            if(c==null)throw new IOException("系统相册无响应");
            if(offset>0 && limit>=0 && !supportsPaging){
                c.moveToPosition(offset-1);
            }else if(offset>0 && limit>=0){
                String[] honored=c.getExtras().getStringArray(ContentResolver.EXTRA_HONORED_ARGS);
                if(honored==null||!Arrays.asList(honored).contains(ContentResolver.QUERY_ARG_OFFSET)){
                    c.close();
                    params.remove(ContentResolver.QUERY_ARG_LIMIT);
                    params.remove(ContentResolver.QUERY_ARG_OFFSET);
                    c=null;
                    check(signal);
                    c=resolver.query(collection,projection,params,signal);
                    check(signal);
                    if(c==null)throw new IOException("系统相册无响应");
                    c.moveToPosition(offset-1);
                }
            }
            return c;
        } catch(RuntimeException failure) {
            if(c!=null)c.close();
            throw queryFailure(failure,"无法读取系统相册，请检查照片权限",signal);
        }
    }
    private static void check(CancellationSignal signal){
        if(signal!=null)signal.throwIfCanceled();
    }
    private static IOException queryFailure(RuntimeException failure,String message,CancellationSignal signal){
        if(failure instanceof OperationCanceledException cancelled)throw cancelled;
        check(signal);
        return new IOException(message);
    }
    public int count() throws IOException {
        return count(null);
    }
    public int count(String search) throws IOException {
        return count(search,null);
    }
    public int count(String search,CancellationSignal signal) throws IOException {
        String pattern=NameSearch.likePattern(search);
        CancellationSignal cancellation=pattern==null?null:signal;
        try(Cursor c=query(new String[]{ID},null,null,0,-1,ID+" DESC",pattern,cancellation)){
            return c.getCount();
        }catch(RuntimeException changed){throw queryFailure(changed,"系统相册已变化，请刷新",cancellation);}
    }
    public List<Entry> page(int offset,int limit) throws IOException {
        return pageWithOrder(offset,limit,ID+" DESC",null,null);
    }
    private String order(BrowseOrder order,boolean desc){
        String column;
        switch(order){
            case NAME: column=NAME;break;
            case SIZE: column=SIZE;break;
            case MODIFIED: column=MODIFIED;break;
            case ADDED: column="date_added";break;
            case TAKEN: return "("+PHOTO_TIME+"<=0),"+PHOTO_TIME+(desc?" DESC":" ASC")+","+ID+" DESC";
            default: return ID+(desc?" DESC":" ASC");
        }
        return column+(desc?" DESC":" ASC")+","+ID+" DESC";
    }
    public List<Entry> page(int offset,int limit,BrowseOrder sort,boolean desc) throws IOException {
        return page(offset,limit,sort,desc,null);
    }
    public List<Entry> page(int offset,int limit,BrowseOrder sort,boolean desc,String search) throws IOException {
        return page(offset,limit,sort,desc,search,null);
    }
    public List<Entry> page(int offset,int limit,BrowseOrder sort,boolean desc,String search,CancellationSignal signal) throws IOException {
        String pattern=NameSearch.likePattern(search);
        CancellationSignal cancellation=pattern==null?null:signal;
        if(sort!=BrowseOrder.TAKEN)return pageWithOrder(offset,limit,order(sort,desc),pattern,cancellation);
        try{return pageWithOrder(offset,limit,order(sort,desc),pattern,cancellation);}
        catch(IOException unsupported){
            check(cancellation);
            List<Entry> page=new ArrayList<>(Math.min(96,limit));
            visitInCaptureOrder(desc,pattern,cancellation,(row,index)->{
                if(index>=offset)page.add(entry(row));
                return page.size()<limit;
            });
            return page;
        }
    }
    private List<Entry> pageWithOrder(int offset,int limit,String order,String pattern,CancellationSignal signal) throws IOException {
        if(offset<0||limit<0)throw new IllegalArgumentException("无效分页");
        if(limit==0)return Collections.emptyList();
        List<Entry> list=new ArrayList<>(Math.min(96,limit));
        try(Cursor c=query(CAPTURE_ITEMS,null,null,offset,limit,order,pattern,signal)){
            while(list.size()<limit&&c.moveToNext())list.add(entry(c));
            check(signal);
        }catch(RuntimeException changed){throw queryFailure(changed,"系统相册已变化，请刷新",signal);}
        return list;
    }
    private interface PhotoVisitor { boolean visit(Cursor row,int index); }
    private void visitInCaptureOrder(boolean desc,String pattern,CancellationSignal signal,PhotoVisitor visitor)throws IOException{
        // Merge the two dated streams if a media provider only accepts column names in ORDER BY.
        String direction=desc?" DESC":" ASC";
        String missing="(datetaken IS NULL OR datetaken<=0)";
        int index=0;
        try(Cursor captured=query(CAPTURE_ITEMS,"datetaken>0",null,0,-1,"datetaken"+direction+","+ID+" DESC",pattern,signal);
            Cursor fallback=query(CAPTURE_ITEMS,missing+" AND date_modified>0",null,0,-1,MODIFIED+direction+","+ID+" DESC",pattern,signal)){
            boolean haveCaptured=captured.moveToNext(),haveFallback=fallback.moveToNext();
            while(haveCaptured || haveFallback){
                if((index&63)==0)check(signal);
                boolean takeCaptured=haveCaptured && (!haveFallback || first(captured,fallback,desc));
                if(takeCaptured){
                    if(!visitor.visit(captured,index++))return;
                    haveCaptured=captured.moveToNext();
                }else{
                    if(!visitor.visit(fallback,index++))return;
                    haveFallback=fallback.moveToNext();
                }
            }
        }
        try(Cursor unknown=query(CAPTURE_ITEMS,missing+" AND (date_modified IS NULL OR date_modified<=0)",
                null,0,-1,ID+" DESC",pattern,signal)){
            while(unknown.moveToNext()){
                if((index&63)==0)check(signal);
                if(!visitor.visit(unknown,index++))return;
            }
        }
    }
    private static boolean first(Cursor a,Cursor b,boolean desc){
        long left=captureTime(a,5),right=captureTime(b,5);
        if(left==right)return a.getLong(0)>b.getLong(0);
        return desc?left>right:left<right;
    }
    private long rowId(String id) throws IOException {
        try {
            Uri item=Uri.parse(id);
            long n=ContentUris.parseId(item);
            boolean photo=ContentUris.withAppendedId(imageCollection(volume),n).equals(item);
            boolean video=includeVideos && ContentUris.withAppendedId(videoCollection(volume),n).equals(item);
            if(n<0 || (!photo && !video))throw new IllegalArgumentException();
            return n;
        } catch(RuntimeException bad){throw new IOException("媒体文件不属于此媒体卷");}
    }
    /** Looks up a single image under this album's current MediaStore scope. */
    public Entry lookup(String id) throws IOException {
        return lookup(id,null,null);
    }
    private Entry lookup(String id,String pattern,CancellationSignal signal) throws IOException {
        long n=rowId(id);
        try(Cursor c=query(ITEM,ID+"=?",Long.toString(n),0,-1,ID+" DESC",pattern,signal)){
            if(!c.moveToFirst())return null;
            Entry item=entry(c);
            return item.id.equals(id)?item:null;
        }catch(RuntimeException changed){throw queryFailure(changed,"照片已变化或无权查看",signal);}
    }
    Uri videoUri(String id) throws IOException {
        Entry item=lookup(id);
        if(item==null || !videoMime(item.mime))throw new IOException("视频不在当前授权的相册内");
        return Uri.parse(item.id);
    }
    public int position(String id) throws IOException {
        Entry item=lookup(id);
        if(item==null)return -1;
        try(Cursor c=query(new String[]{ID},ID+">?",Long.toString(rowId(id)),0,-1)){return c.getCount();}
        catch(RuntimeException changed){throw new IOException("系统相册已变化，请刷新");}
    }
    public int position(String id,BrowseOrder sort,boolean desc) throws IOException {
        return position(id,sort,desc,null);
    }
    public int position(String id,BrowseOrder sort,boolean desc,String search) throws IOException {
        return position(id,sort,desc,search,null);
    }
    public int position(String id,BrowseOrder sort,boolean desc,String search,CancellationSignal signal) throws IOException {
        String pattern=NameSearch.likePattern(search);
        CancellationSignal cancellation=pattern==null?null:signal;
        if(sort==BrowseOrder.DEFAULT && desc){
            if(pattern==null)return position(id);
            if(lookup(id,pattern,cancellation)==null)return -1;
            try(Cursor c=query(new String[]{ID},ID+">?",Long.toString(rowId(id)),0,-1,ID+" DESC",pattern,cancellation)){
                return c.getCount();
            }catch(RuntimeException changed){throw queryFailure(changed,"系统相册已变化，请刷新",cancellation);}
        }
        long wanted=rowId(id);
        if(includeVideos && lookup(id,pattern,cancellation)==null)return -1;
        try(Cursor c=query(new String[]{ID},null,null,0,-1,order(sort,desc),pattern,cancellation)){
            while(c.moveToNext()){
                if((c.getPosition()&63)==0)check(cancellation);
                if(c.getLong(0)==wanted)return c.getPosition();
            }
            return -1;
        }catch(IOException unsupported){
            if(sort!=BrowseOrder.TAKEN)throw unsupported;
            check(cancellation);
            int[] found={-1};
            visitInCaptureOrder(desc,pattern,cancellation,(row,index)->{
                if(row.getLong(0)!=wanted)return true;
                found[0]=index;
                return false;
            });
            return found[0];
        }catch(RuntimeException changed){throw queryFailure(changed,"系统相册已变化，请刷新",cancellation);}
    }
    public String displayPath(String id) throws IOException {
        Entry item=lookup(id);
        if(item==null)return "";
        String path=directory;
        if(Build.VERSION.SDK_INT<29)path=legacyLocation(path,android.os.Environment.getExternalStorageDirectory().getAbsolutePath())[1];
        return path.isEmpty()?item.name:path+(path.endsWith("/")?"":"/")+item.name;
    }
    @Override public String root(){return "";}
    @Override public void list(String dir,Sink sink,Cancel cancel) throws IOException {
        if(!dir.isEmpty())throw new IOException("相册目录无效");
        try(Cursor c=query(ITEM,null,null,0,-1)){
            while(c.moveToNext()){cancel.check();sink.accept(entry(c));}
        }
    }
    @Override public InputStream open(String id) throws IOException {
        if(lookup(id)==null)throw new IOException("照片不在当前授权的相册内");
        try{
            InputStream in=resolver.openInputStream(Uri.parse(id));
            if(in==null)throw new IOException("无法打开照片");
            return in;
        }catch(SecurityException|IllegalArgumentException|java.io.FileNotFoundException e){throw new IOException("无法打开照片");}
    }
    IntentSender prepareDelete(String id) throws IOException {
        if(lookup(id)==null)throw new IOException("照片不在当前授权的相册内");
        Uri item=Uri.parse(id);
        try {
            if(Build.VERSION.SDK_INT>=30)return MediaStore.createDeleteRequest(resolver,Collections.singleton(item)).getIntentSender();
            // Android 10 checks writes on the item URI before processing an empty update.
            // Match no rows and send no values so this permission check cannot change the file.
            if(Build.VERSION.SDK_INT==29)resolver.update(item,new ContentValues(),ID+"=?",new String[]{"-1"});
            return null;
        } catch(SecurityException denied) {
            if(Build.VERSION.SDK_INT==29 && denied instanceof RecoverableSecurityException)
                return ((RecoverableSecurityException)denied).getUserAction().getActionIntent().getIntentSender();
            throw new IOException("需要照片删除授权");
        } catch(IllegalArgumentException unavailable){throw new IOException("系统未接受删除请求");}
    }
    void deleteConfirmed(String id) throws IOException {
        if(Build.VERSION.SDK_INT>=30)throw new IOException("需要系统删除确认");
        if(lookup(id)==null)throw new IOException("照片不在当前授权的相册内");
        try{
            if(resolver.delete(Uri.parse(id),null,null)!=1)throw new IOException("系统未删除该照片");
        }catch(SecurityException denied){throw new IOException("需要照片删除授权");}
        catch(IllegalArgumentException unavailable){throw new IOException("系统未接受删除请求");}
    }
    void finishDelete(String id) throws IOException {
        rowId(id);
        if(Build.VERSION.SDK_INT==29)deleteConfirmed(id);
        if(lookup(id)!=null)throw new IOException("该照片仍在相册中");
    }
    @android.annotation.TargetApi(30)
    IntentSender deleteAlbum() throws IOException {
        List<Uri> photos=new ArrayList<>();
        try(Cursor c=query(new String[]{ID},null,null,0,2001)){
            while(c.moveToNext()){
                if(photos.size()==2000)throw new IOException("此相册超过 2000 张，请分批删除");
                photos.add(ContentUris.withAppendedId(collection,c.getLong(0)));
            }
        }
        if(photos.isEmpty())throw new IOException("此相册已没有可删除的照片");
        return MediaStore.createDeleteRequest(resolver,photos).getIntentSender();
    }
    IntentSender renamePhoto(String id,String name,boolean approved) throws IOException {
        if(lookup(id)==null)throw new IOException("照片不在当前授权的相册内");
        Uri item=Uri.parse(id);
        ContentValues values=new ContentValues();
        values.put(NAME,name);
        try{
            if(resolver.update(item,values,null,null)!=1)throw new IOException("系统未重命名该照片");
            return null;
        }catch(SecurityException denied){
            if(!approved && Build.VERSION.SDK_INT>=30)
                return MediaStore.createWriteRequest(resolver,Collections.singleton(item)).getIntentSender();
            if(!approved && Build.VERSION.SDK_INT==29 && denied instanceof RecoverableSecurityException)
                return ((RecoverableSecurityException)denied).getUserAction().getActionIntent().getIntentSender();
            throw new IOException("需要照片写入授权");
        }catch(IllegalArgumentException failure){throw new IOException("系统未接受新文件名");}
    }
    @Override public void close(){}
}
