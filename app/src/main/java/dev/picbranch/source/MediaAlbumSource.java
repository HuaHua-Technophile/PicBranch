package dev.picbranch.source;

import dev.picbranch.core.LocalizedIOException;

import dev.picbranch.R;

import static dev.picbranch.AppLanguage.text;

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
import dev.picbranch.core.PhotoTimeline;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.core.PhotoSearch;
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
import java.util.Collection;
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
    private static final long MAX_SECONDS=Long.MAX_VALUE/1000;
    private static final String VALID_MODIFIED="date_modified>0 AND date_modified<="+MAX_SECONDS;
    private static final String PHOTO_TIME="CASE WHEN datetaken>0 THEN datetaken WHEN "+VALID_MODIFIED
            +" THEN date_modified*1000 ELSE 0 END";
    private static final String IMAGES="mime_type IN ('image/jpeg','image/png','image/gif','image/bmp',"
            +"'image/x-ms-bmp','image/webp','image/heic','image/heif','image/avif')";
    private static final String VISUAL_MEDIA="((media_type="+MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE+" AND "+IMAGES
            +") OR (media_type="+MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO+" AND mime_type LIKE 'video/%'))";
    private final ContentResolver resolver;
    private final String volume, bucket, directory;
    private final Uri collection;
    private final boolean includeVideos;
    private final boolean library;
    private final List<MediaAlbumSource> hiddenAlbums;

    MediaAlbumSource(ContentResolver resolver, String key) throws IOException {
        this(resolver,key,false);
    }

    MediaAlbumSource(ContentResolver resolver,String key,boolean includeVideos) throws IOException {
        this.resolver=resolver;
        this.includeVideos=includeVideos;
        library=false;
        hiddenAlbums=List.of();
        try {
            String decoded=new String(Base64.getUrlDecoder().decode(key.substring(6)),StandardCharsets.UTF_8);
            String[] parts=decoded.split("\u0000",-1);
            if (parts.length!=3 || parts[0].isEmpty() || parts[0].contains("/")) throw new IllegalArgumentException();
            volume=parts[0];bucket=parts[1];directory=parts[2];
        } catch (RuntimeException invalid) { throw new LocalizedIOException(R.string.pb_source_album_id_invalid); }
        collection=includeVideos?MediaStore.Files.getContentUri(collectionVolume(volume)):imageCollection(volume);
    }

    static MediaAlbumSource library(ContentResolver resolver,List<String> hidden)throws IOException{
        return new MediaAlbumSource(resolver,hidden,false);
    }

    MediaAlbumSource(ContentResolver resolver,List<String> hidden,boolean videos)throws IOException{
        this.resolver=resolver;
        includeVideos=videos;
        library=true;
        volume="external";
        bucket=directory="";
        collection=videos?MediaStore.Files.getContentUri("external"):MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
        hiddenAlbums=new ArrayList<>(hidden.size());
        for(String key:hidden){
            try{hiddenAlbums.add(new MediaAlbumSource(resolver,key));}
            catch(LocalizedIOException invalid){/* Ignore old invalid presentation preferences. */}
        }
    }

    public static boolean isMedia(String key) {return key!=null && key.startsWith("media.");}
    public static String key(String volume,String bucket,String directory) {
        String value=volume+'\0'+bucket+'\0'+directory;
        return "media."+Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
    private static String name(String path) {
        String trimmed=path.endsWith("/")?path.substring(0,path.length()-1):path;
        return trimmed.substring(trimmed.lastIndexOf('/')+1);
    }
    String label() {String value=name(directory);return value.isEmpty()?text(R.string.pb_home_system):value;}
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
        if(library){
            boolean volumes=Build.VERSION.SDK_INT>=29;
            String dir=str(c,7),vol=volumes?str(c,8):"external",relative=dir;
            if(!volumes){
                int slash=dir.lastIndexOf('/');
                dir=slash<0?"":dir.substring(0,slash);
                String[] location=legacyLocation(dir,android.os.Environment.getExternalStorageDirectory().getAbsolutePath());
                vol=location[0];relative=location[1];
            }
            if(vol.isEmpty())vol="external";
            String album=key(vol,str(c,6),dir);
            Entry photo=entry(c,vol,includeVideos);
            String label=name(relative);
            return photo.withIdentity(new HomePhotoId(album,photo.id).packed())
                    .inDirectory(null,label.isEmpty()?null:label)
                    .withRelativeFolder(relative.endsWith("/")?relative.substring(0,relative.length()-1):relative);
        }
        return entry(c,volume,includeVideos);
    }

    private String[] photoColumns(){
        if(!library)return CAPTURE_ITEMS;
        return Build.VERSION.SDK_INT>=29
                ?new String[]{ID,NAME,MIME,SIZE,MODIFIED,"datetaken",BUCKET,REL,VOLUME}
                :new String[]{ID,NAME,MIME,SIZE,MODIFIED,"datetaken",BUCKET,DATA};
    }
    private static Entry entry(Cursor c,String volume,boolean includeVideos) {
        String mime=str(c,2);
        Uri typed=includeVideos && videoMime(mime)?videoCollection(volume):imageCollection(volume);
        Entry item=new Entry(ContentUris.withAppendedId(typed,c.getLong(0)).toString(),str(c,1),mime,
                false,c.isNull(3)?-1:c.getLong(3),timestamp(c,4,1000)).asSystemMedia();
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
        long value=c.isNull(column)?-1:c.getLong(column);
        return value>0 && value<=Long.MAX_VALUE/factor?value*factor:-1;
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
            if(c==null)throw new LocalizedIOException(R.string.pb_source_album_unreadable);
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
                        last=new Summary(k,title,vol,relative,
                                entry(c,vol,includeVideos));
                        found.put(k,last);
                    }
                    lastVolume=vol;lastBucket=b;lastDir=dir;
                }
                if(includeVideos && videoMime(last.cover.mime) && !videoMime(str(c,2)))
                    last.cover=entry(c,vol,true);
                last.include(c,addedColumn,takenColumn);
            }
        } catch(RuntimeException denied) {throw new LocalizedIOException(R.string.pb_source_album_permissions);}
        List<SystemAlbum> albums=new ArrayList<>(found.size());
        for(Summary s:found.values())albums.add(new SystemAlbum(s.key,s.label,s.volume,s.directory,s.count,s.videos,s.cover,
                new AlbumStats(s.bytes,s.modified,-1,-1,-1,s.added,s.taken)));
        albums.sort(Comparator.comparing(SystemAlbum::label,String.CASE_INSENSITIVE_ORDER)
                .thenComparing(a->a.volume).thenComparing(a->a.key));
        return albums;
    }

    private String albumSelection(List<String> args) {
        StringBuilder sql=new StringBuilder(visibleSelection(includeVideos));
        if(library){
            for(MediaAlbumSource hidden:hiddenAlbums){
                sql.append(" AND NOT (1");
                if(Build.VERSION.SDK_INT>=29){sql.append(" AND COALESCE(volume_name,'')=?");args.add(hidden.volume);}
                hidden.appendAlbumScope(sql,args);
                sql.append(')');
            }
        }else appendAlbumScope(sql,args);
        return sql.toString();
    }

    private void appendAlbumScope(StringBuilder sql,List<String> args){
        if(bucket.isEmpty())sql.append(" AND (bucket_id IS NULL OR bucket_id='')");
        else {sql.append(" AND COALESCE(bucket_id,'')=?");args.add(bucket);}
        if(Build.VERSION.SDK_INT>=29){
            if(directory.isEmpty())sql.append(" AND (relative_path IS NULL OR relative_path='')");
            else {sql.append(" AND COALESCE(relative_path,'')=?");args.add(directory);}
        } else if(!directory.isEmpty()){
            String escaped=directory.replace("\\","\\\\").replace("%","\\%").replace("_","\\_")+"/";
            sql.append(" AND _data LIKE ? ESCAPE '\\' AND _data NOT LIKE ? ESCAPE '\\'");
            args.add(escaped+"%"); args.add(escaped+"%/%");
        }
    }

    private String volumeTie(){return library && Build.VERSION.SDK_INT>=29?",volume_name ASC":"";}

    private String pixelFilter(PhotoSearch pattern){
        if(pattern==null || !pattern.sized())return "";
        var pixels=pattern.pixels();
        // MediaStore indexes raw dimensions and rotation separately. Avoid CASE on strict providers.
        return (includeVideos?" AND media_type="+MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE:"")
                +" AND (((orientation IS NULL OR orientation NOT IN (90,270)) AND "+pixels.sql("width","height")+")"
                +" OR (orientation IN (90,270) AND "+pixels.sql("height","width")+"))";
    }

    private Cursor query(String[] projection,String condition,String arg,int offset,int limit) throws IOException {
        return query(projection,condition,arg,offset,limit,ID+" DESC");
    }
    private Cursor query(String[] projection,String condition,String arg,int offset,int limit,String order) throws IOException {
        return query(projection,condition,arg,offset,limit,order,null,null);
    }
    private Cursor query(String[] projection,String condition,String arg,int offset,int limit,String order,PhotoSearch pattern,
                         CancellationSignal signal) throws IOException {
        List<String> args=new ArrayList<>();
        String selection=albumSelection(args)+pixelFilter(pattern);
        if(condition!=null){
            selection+=" AND "+condition;
            if(arg!=null)args.add(arg);
        }
        if(pattern!=null && pattern.like()!=null){
            selection+=" AND "+NAME+" LIKE ? ESCAPE '\\'";
            args.add(pattern.like());
        }
        if(pattern!=null && pattern.dated()){
            // MediaStore DATE_TAKEN uses milliseconds, DATE_MODIFIED uses seconds.
            // Some providers reject CASE expressions. Filter each stream using plain column predicates.
            selection+=" AND ((datetaken>=? AND datetaken<?) OR ((datetaken IS NULL OR datetaken<=0)"
                    +" AND date_modified>=? AND date_modified<?))";
            args.add(Long.toString(pattern.from()));
            args.add(Long.toString(pattern.until()));
            args.add(Long.toString((pattern.from()+999)/1000));
            args.add(Long.toString((pattern.until()+999)/1000));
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
            if(c==null)throw new LocalizedIOException(R.string.pb_source_album_no_response);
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
                    if(c==null)throw new LocalizedIOException(R.string.pb_source_album_no_response);
                    c.moveToPosition(offset-1);
                }
            }
            return c;
        } catch(RuntimeException failure) {
            if(c!=null)c.close();
            throw queryFailure(failure,R.string.pb_source_album_permissions,signal);
        }
    }
    private static void check(CancellationSignal signal){
        if(signal!=null)signal.throwIfCanceled();
    }
    private static IOException queryFailure(RuntimeException failure,int message,CancellationSignal signal){
        if(failure instanceof OperationCanceledException cancelled)throw cancelled;
        check(signal);
        return new LocalizedIOException(message,failure);
    }
    public int count() throws IOException {
        return count(null);
    }
    public int count(String search) throws IOException {
        return count(search,null);
    }
    public int count(String search,CancellationSignal signal) throws IOException {
        PhotoSearch pattern=PhotoSearch.parse(search);
        CancellationSignal cancellation=signal;
        try(Cursor c=query(new String[]{ID},null,null,0,-1,ID+" DESC",pattern,cancellation)){
            return c.getCount();
        }catch(RuntimeException changed){throw queryFailure(changed,R.string.pb_source_album_changed,cancellation);}
    }
    public List<Entry> page(int offset,int limit) throws IOException {
        return page(offset,limit,BrowseOrder.DEFAULT,true);
    }
    private String order(BrowseOrder order,boolean desc){
        String column;
        switch(order){
            case SIZE: column=SIZE;break;
            case MODIFIED: column=MODIFIED;break;
            case ADDED: column="date_added";break;
            case TAKEN: return "("+PHOTO_TIME+"<=0),"+PHOTO_TIME+(desc?" DESC":" ASC")+","+ID+" DESC"+volumeTie();
            default: return ID+(desc?" DESC":" ASC")+volumeTie();
        }
        return column+(desc?" DESC":" ASC")+","+ID+" DESC"+volumeTie();
    }
    public List<Entry> page(int offset,int limit,BrowseOrder sort,boolean desc) throws IOException {
        return page(offset,limit,sort,desc,null);
    }
    public List<Entry> page(int offset,int limit,BrowseOrder sort,boolean desc,String search) throws IOException {
        return page(offset,limit,sort,desc,search,null);
    }
    public List<Entry> page(int offset,int limit,BrowseOrder sort,boolean desc,String search,CancellationSignal signal) throws IOException {
        PhotoSearch pattern=PhotoSearch.parse(search);
        CancellationSignal cancellation=signal;
        if(offset<0||limit<0)throw new IllegalArgumentException("无效分页");
        if(limit==0)return Collections.emptyList();
        if(sort==BrowseOrder.NAME){
            try(Cursor rows=nameCursor(pattern,signal)){
                List<Named> order=names(rows,desc,signal,Cursor::getPosition);
                if(offset>=order.size())return Collections.emptyList();
                Entry[] page=new Entry[Math.min(limit,order.size()-offset)];
                // Visit each cursor window in provider order, even when filenames are shuffled.
                var positions=new java.util.TreeMap<Integer,Integer>();
                for(int i=0;i<page.length;i++)positions.put((int)order.get(offset+i).value(),i);
                for(var position:positions.entrySet()){
                    check(signal);
                    if(!rows.moveToPosition(position.getKey()))throw new LocalizedIOException(R.string.pb_source_album_changed);
                    page[position.getValue()]=entry(rows);
                }
                check(signal);
                return Arrays.asList(page);
            }catch(RuntimeException changed){throw queryFailure(changed,R.string.pb_source_album_changed,signal);}
        }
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
    private List<Entry> pageWithOrder(int offset,int limit,String order,PhotoSearch pattern,CancellationSignal signal) throws IOException {
        List<Entry> list=new ArrayList<>(Math.min(96,limit));
        try(Cursor c=query(photoColumns(),null,null,offset,limit,order,pattern,signal)){
            while(list.size()<limit&&c.moveToNext())list.add(entry(c));
            check(signal);
        }catch(RuntimeException changed){throw queryFailure(changed,R.string.pb_source_album_changed,signal);}
        return list;
    }
    // MediaStore cannot sort numeric runs. Sort lightweight keys before paging, preserving ID/volume ties.
    private record Named(String key,long value) {}
    private Cursor nameCursor(PhotoSearch pattern,CancellationSignal signal)throws IOException{
        return query(photoColumns(),null,null,0,-1,ID+" DESC"+volumeTie(),pattern,signal);
    }
    private static List<Named> names(Cursor rows,boolean desc,CancellationSignal signal,
                                     java.util.function.ToLongFunction<Cursor> value){
        List<Named> result=new ArrayList<>(rows.getCount());
        while(rows.moveToNext()){
            if((rows.getPosition()&63)==0)check(signal);
            result.add(new Named(BrowseOrder.nameKey(str(rows,1)),value.applyAsLong(rows)));
        }
        Comparator<Named> byName=Comparator.comparing(Named::key);
        result.sort(desc?byName.reversed():byName);
        check(signal);
        return result;
    }
    private int namePosition(String id,long wanted,boolean desc,PhotoSearch pattern,CancellationSignal signal)throws IOException{
        try(Cursor rows=nameCursor(pattern,signal)){
            while(rows.moveToNext()){
                if((rows.getPosition()&63)==0)check(signal);
                if(rows.getLong(0)==wanted && id.equals(entry(rows).id))break;
            }
            check(signal);
            if(rows.isAfterLast())return -1;
            int target=rows.getPosition(),rank=0;
            String key=BrowseOrder.nameKey(str(rows,1));
            // Count predecessors in the same cursor. Equal names keep provider order in both directions.
            rows.moveToPosition(-1);
            while(rows.moveToNext()){
                int position=rows.getPosition();
                if((position&63)==0)check(signal);
                int comparison=BrowseOrder.nameKey(str(rows,1)).compareTo(key);
                if(desc)comparison=-comparison;
                if(comparison<0 || comparison==0 && position<target)rank++;
            }
            check(signal);
            return rank;
        }catch(RuntimeException changed){throw queryFailure(changed,R.string.pb_source_album_changed,signal);}
    }

    /** Reuse the exact feed filter, ordering and capture fallback without materializing entries. */
    public PhotoTimeline timeline(BrowseOrder sort,boolean desc,String search,CancellationSignal signal)throws IOException{
        PhotoSearch pattern=PhotoSearch.parse(search);
        PhotoTimeline.Builder days=new PhotoTimeline.Builder(java.time.ZoneId.systemDefault());
        if(sort==BrowseOrder.NAME){
            try(Cursor rows=query(new String[]{MODIFIED,NAME,"datetaken"},null,null,0,-1,ID+" DESC"+volumeTie(),pattern,signal)){
                for(Named item:names(rows,desc,signal,c->PhotoTimeline.timestamp(sort,timestamp(c,2,1),timestamp(c,0,1000))))
                    days.add(item.value());
                check(signal);
                return days.build();
            }catch(RuntimeException changed){throw queryFailure(changed,R.string.pb_source_album_changed,signal);}
        }
        Cursor timestamps;
        try{
            timestamps=query(new String[]{MODIFIED,"datetaken"},null,null,0,-1,order(sort,desc),pattern,signal);
        }catch(IOException unsupported){
            check(signal);
            if(sort!=BrowseOrder.TAKEN)throw unsupported;
            visitInCaptureOrder(desc,pattern,signal,(row,index)->{
                days.add(captureTime(row,5));
                return true;
            });
            return days.build();
        }
        try(Cursor c=timestamps){
            while(c.moveToNext()){
                if((c.getPosition()&63)==0)check(signal);
                long taken=timestamp(c,1,1);
                days.add(PhotoTimeline.timestamp(sort,taken,timestamp(c,0,1000)));
            }
            check(signal);
            return days.build();
        }catch(RuntimeException changed){throw queryFailure(changed,R.string.pb_source_album_changed,signal);}
    }

    private interface PhotoVisitor { boolean visit(Cursor row,int index); }
    private void visitInCaptureOrder(boolean desc,PhotoSearch pattern,CancellationSignal signal,PhotoVisitor visitor)throws IOException{
        // Merge the two dated streams if a media provider only accepts column names in ORDER BY.
        String direction=desc?" DESC":" ASC";
        String missing="(datetaken IS NULL OR datetaken<=0)";
        int index=0;
        try(Cursor captured=query(photoColumns(),"datetaken>0",null,0,-1,"datetaken"+direction+","+ID+" DESC"+volumeTie(),pattern,signal);
            Cursor fallback=query(photoColumns(),missing+" AND "+VALID_MODIFIED,null,0,-1,MODIFIED+direction+","+ID+" DESC"+volumeTie(),pattern,signal)){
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
        try(Cursor unknown=query(photoColumns(),missing+" AND (date_modified IS NULL OR date_modified<=0 OR date_modified>"+MAX_SECONDS+")",
                null,0,-1,ID+" DESC"+volumeTie(),pattern,signal)){
            while(unknown.moveToNext()){
                if((index&63)==0)check(signal);
                if(!visitor.visit(unknown,index++))return;
            }
        }
    }
    private boolean first(Cursor a,Cursor b,boolean desc){
        long left=captureTime(a,5),right=captureTime(b,5);
        if(left==right){
            int id=Long.compare(a.getLong(0),b.getLong(0));
            return id==0 && library && Build.VERSION.SDK_INT>=29?str(a,8).compareTo(str(b,8))<0:id>0;
        }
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
        } catch(RuntimeException bad){throw new LocalizedIOException(R.string.pb_source_wrong_volume);}
    }
    /** Looks up a single image under this album's current MediaStore scope. */
    public Entry lookup(String id) throws IOException {
        return lookup(id,null,null);
    }
    private Entry lookup(String id,PhotoSearch pattern,CancellationSignal signal) throws IOException {
        long n=rowId(id);
        try(Cursor c=query(ITEM,ID+"=?",Long.toString(n),0,-1,ID+" DESC",pattern,signal)){
            if(!c.moveToFirst())return null;
            Entry item=entry(c);
            return item.id.equals(id)?item:null;
        }catch(RuntimeException changed){throw queryFailure(changed,R.string.pb_source_photo_changed,signal);}
    }
    Uri videoUri(String id) throws IOException {
        Entry item=lookup(id);
        if(item==null || !videoMime(item.mime))throw new LocalizedIOException(R.string.pb_source_video_no_access);
        return Uri.parse(item.id);
    }
    public int position(String id) throws IOException {
        return position(id,BrowseOrder.DEFAULT,true,null,null);
    }
    public int position(String id,BrowseOrder sort,boolean desc) throws IOException {
        return position(id,sort,desc,null);
    }
    public int position(String id,BrowseOrder sort,boolean desc,String search) throws IOException {
        return position(id,sort,desc,search,null);
    }
    public int position(String id,BrowseOrder sort,boolean desc,String search,CancellationSignal signal) throws IOException {
        PhotoSearch pattern=PhotoSearch.parse(search);
        CancellationSignal cancellation=signal;
        if(library)return libraryPosition(id,sort,desc,pattern,cancellation);
        if(sort==BrowseOrder.DEFAULT && desc){
            if(lookup(id,pattern,cancellation)==null)return -1;
            try(Cursor c=query(new String[]{ID},ID+">?",Long.toString(rowId(id)),0,-1,ID+" DESC",pattern,cancellation)){
                return c.getCount();
            }catch(RuntimeException changed){throw queryFailure(changed,R.string.pb_source_album_changed,cancellation);}
        }
        long wanted=rowId(id);
        if(sort==BrowseOrder.NAME)return namePosition(id,wanted,desc,pattern,cancellation);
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
        }catch(RuntimeException changed){throw queryFailure(changed,R.string.pb_source_album_changed,cancellation);}
    }

    public List<Entry> favorites(java.util.Set<String> wanted,CancellationSignal signal) throws IOException {
        return favorites(wanted,signal,null);
    }
    /** Filter by row number in bounded batches, then match the full volume and album identity. */
    public List<Entry> favorites(java.util.Set<String> wanted,CancellationSignal signal,PhotoSearch pattern) throws IOException {
        if(!library || wanted.isEmpty())return List.of();
        var ids=new java.util.LinkedHashSet<Long>();
        for(String token:wanted){
            HomePhotoId item=HomePhotoId.unpack(token);
            if(item==null)continue;
            try{ids.add(ContentUris.parseId(Uri.parse(item.id())));}
            catch(NumberFormatException | UnsupportedOperationException malformed){ /* stale identity */ }
        }
        List<Entry> result=new ArrayList<>();
        var iterator=ids.iterator();
        while(iterator.hasNext()){
            check(signal);
            var batch=new java.util.StringJoiner(",",ID+" IN (",")");
            for(int i=0;i<300 && iterator.hasNext();i++)batch.add(Long.toString(iterator.next()));
            // The combined feed applies text and date predicates after merging imported media.
            try(Cursor rows=query(photoColumns(),batch.toString()+pixelFilter(pattern),null,0,-1,ID+" DESC",null,signal)){
                while(rows.moveToNext()){
                    Entry photo=entry(rows);
                    if(wanted.contains(photo.id))result.add(photo);
                }
            }
        }
        return result;
    }

    private int libraryPosition(String id,BrowseOrder sort,boolean desc,PhotoSearch pattern,CancellationSignal signal)throws IOException{
        HomePhotoId photo=HomePhotoId.unpack(id);
        if(photo==null)return -1;
        long wanted;
        try{wanted=ContentUris.parseId(Uri.parse(photo.id()));}
        catch(NumberFormatException | UnsupportedOperationException malformed){return -1;}
        if(wanted<0)return -1;
        if(sort==BrowseOrder.NAME)return namePosition(id,wanted,desc,pattern,signal);
        // Row IDs can recur on other volumes. Build and compare the full identity only on a match.
        try(Cursor c=query(photoColumns(),null,null,0,-1,order(sort,desc),pattern,signal)){
            while(c.moveToNext()){
                if((c.getPosition()&63)==0)check(signal);
                if(c.getLong(0)==wanted && id.equals(entry(c).id))return c.getPosition();
            }
            return -1;
        }catch(IOException unsupported){
            if(sort!=BrowseOrder.TAKEN)throw unsupported;
            int[] found={-1};
            visitInCaptureOrder(desc,pattern,signal,(row,index)->{
                if(row.getLong(0)!=wanted || !id.equals(entry(row).id))return true;
                found[0]=index;
                return false;
            });
            return found[0];
        }catch(RuntimeException changed){throw queryFailure(changed,R.string.pb_source_album_changed,signal);}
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
        if(!dir.isEmpty())throw new LocalizedIOException(R.string.pb_source_album_path_invalid);
        try(Cursor c=query(ITEM,null,null,0,-1)){
            while(c.moveToNext()){cancel.check();sink.accept(entry(c));}
        }
    }
    @Override public InputStream open(String id) throws IOException {
        if(lookup(id)==null)throw new LocalizedIOException(R.string.pb_source_photo_no_access);
        try{
            InputStream in=resolver.openInputStream(Uri.parse(id));
            if(in==null)throw new LocalizedIOException(R.string.pb_source_photo_open);
            return in;
        }catch(SecurityException|IllegalArgumentException|java.io.FileNotFoundException e){throw new LocalizedIOException(R.string.pb_source_photo_open);}
    }
    public Uri checkedUri(Entry selected)throws IOException{
        Entry actual=lookup(selected.id);
        if(selected.directory || actual==null || !actual.name.equals(selected.name) || !actual.mime.equals(selected.mime)
                || actual.size!=selected.size || actual.modified!=selected.modified)
            throw new LocalizedIOException(R.string.pb_source_photo_changed);
        return Uri.parse(actual.id);
    }

    // The system permission dialog can outlive the Activity. Never rebuild its target from a later selection.
    public static Bundle saveSelection(Entry entry){
        if(entry==null)return null;
        Bundle item=new Bundle();
        item.putString("id",entry.id);item.putString("name",entry.name);item.putString("mime",entry.mime);
        item.putLong("size",entry.size);item.putLong("modified",entry.modified);
        return item;
    }
    public static Entry restoreSelection(Bundle item){
        return item==null?null:new Entry(item.getString("id"),item.getString("name"),item.getString("mime"),
                false,item.getLong("size"),item.getLong("modified")).asSystemMedia();
    }

    IntentSender prepareDelete(Entry selected) throws IOException {
        Uri item=checkedUri(selected);
        try {
            if(Build.VERSION.SDK_INT>=30)return MediaStore.createDeleteRequest(resolver,Collections.singleton(item)).getIntentSender();
            // Android 10 checks writes on the item URI before processing an empty update.
            // Match no rows and send no values so this permission check cannot change the file.
            if(Build.VERSION.SDK_INT==29)resolver.update(item,new ContentValues(),ID+"=?",new String[]{"-1"});
            return null;
        } catch(SecurityException denied) {
            if(Build.VERSION.SDK_INT==29 && denied instanceof RecoverableSecurityException)
                return ((RecoverableSecurityException)denied).getUserAction().getActionIntent().getIntentSender();
            throw new LocalizedIOException(R.string.pb_source_photo_delete_permission);
        } catch(IllegalArgumentException unavailable){throw new LocalizedIOException(R.string.pb_source_delete_rejected);}
    }
    void deleteConfirmed(Entry selected) throws IOException {
        if(Build.VERSION.SDK_INT>=30)throw new LocalizedIOException(R.string.pb_source_delete_confirm);
        Uri item=checkedUri(selected);
        try{
            if(resolver.delete(item,null,null)!=1)throw new LocalizedIOException(R.string.pb_source_photo_not_deleted);
        }catch(SecurityException denied){throw new LocalizedIOException(R.string.pb_source_photo_delete_permission);}
        catch(IllegalArgumentException unavailable){throw new LocalizedIOException(R.string.pb_source_delete_rejected);}
    }
    void finishDelete(Entry selected) throws IOException {
        if(Build.VERSION.SDK_INT==29)deleteConfirmed(selected);
        if(lookup(selected.id)!=null)throw new LocalizedIOException(R.string.pb_source_photo_still_present);
    }
    static final int MAX_DELETE_REQUEST=2000;
    void appendAlbumPhotos(Collection<Uri> photos,java.util.function.Consumer<Uri> added) throws IOException {
        boolean found=false;
        try(Cursor c=query(new String[]{ID},null,null,0,MAX_DELETE_REQUEST+1)){
            while(c.moveToNext()){
                if(photos.size()==MAX_DELETE_REQUEST)throw new LocalizedIOException(R.string.pb_selection_batch_limit);
                Uri uri=ContentUris.withAppendedId(collection,c.getLong(0));
                if(photos.add(uri))added.accept(uri);
                found=true;
            }
        }
        if(!found)throw new LocalizedIOException(R.string.pb_source_album_nothing_to_delete);
    }
    @android.annotation.TargetApi(30)
    static IntentSender requestSelectedDeletion(ContentResolver resolver,Collection<Uri> photos) throws IOException {
        if(photos.isEmpty())throw new LocalizedIOException(R.string.pb_source_album_nothing_to_delete);
        if(photos.size()>MAX_DELETE_REQUEST)throw new LocalizedIOException(R.string.pb_selection_batch_limit);
        try{
            return MediaStore.createDeleteRequest(resolver,photos).getIntentSender();
        }catch(SecurityException denied){
            throw new LocalizedIOException(R.string.pb_source_photo_delete_permission);
        }catch(IllegalArgumentException unavailable){
            throw new LocalizedIOException(R.string.pb_source_delete_rejected);
        }
    }
    IntentSender renamePhoto(Entry selected,String name,boolean approved) throws IOException {
        Uri item=checkedUri(selected);
        ContentValues values=new ContentValues();
        values.put(NAME,name);
        try{
            if(resolver.update(item,values,null,null)!=1)throw new LocalizedIOException(R.string.pb_source_photo_not_renamed);
            return null;
        }catch(SecurityException denied){
            if(!approved && Build.VERSION.SDK_INT>=30)
                return MediaStore.createWriteRequest(resolver,Collections.singleton(item)).getIntentSender();
            if(!approved && Build.VERSION.SDK_INT==29 && denied instanceof RecoverableSecurityException)
                return ((RecoverableSecurityException)denied).getUserAction().getActionIntent().getIntentSender();
            throw new LocalizedIOException(R.string.pb_source_photo_write_permission);
        }catch(IllegalArgumentException failure){throw new LocalizedIOException(R.string.pb_source_photo_name_rejected);}
    }
    @Override public void close(){}
}
