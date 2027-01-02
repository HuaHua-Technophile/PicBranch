package dev.picbranch.source;

import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.OperationCanceledException;
import android.provider.MediaStore;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.core.LocalizedIOException;
import dev.picbranch.core.PhotoSearch;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class MediaProjectionDeviceTest {
    private abstract static class Provider extends ContentProvider {
        public boolean onCreate(){return true;}
        public String getType(Uri u){return null;}
        public Uri insert(Uri u,ContentValues v){throw new AssertionError();}
        public int delete(Uri u,String s,String[] a){throw new AssertionError();}
        public int update(Uri u,ContentValues v,String s,String[] a){throw new AssertionError();}
        public Cursor query(Uri u,String[] p,String s,String[] a,String o){throw new AssertionError();}
    }
    private static ContentResolver wrap(Provider provider){
        ProviderInfo info=new ProviderInfo();info.authority="media";
        Context context=ApplicationProvider.getApplicationContext();
        provider.attachInfo(context,info);return ContentResolver.wrap(provider);
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void sameUriReplacementBlocksDeleteAndRenameAfterConsent()throws Exception{
        Object[] original={17,"original.jpg","image/jpeg",123L,456L};
        Object[] current=original.clone();
        AtomicInteger writes=new AtomicInteger();
        ContentResolver resolver=wrap(new Provider(){
            @Override public Cursor query(Uri uri,String[] projection,Bundle args,CancellationSignal cancel){
                MatrixCursor rows=new MatrixCursor(projection);
                rows.addRow(current);
                return rows;
            }
            @Override public int update(Uri uri,ContentValues values,String where,String[] args){
                writes.incrementAndGet();return 1;
            }
            @Override public int delete(Uri uri,String where,String[] args){
                writes.incrementAndGet();return 1;
            }
        });
        var album=new MediaAlbumSource(resolver,MediaAlbumSource.key("external_primary","42","Camera/"));
        String id="content://media/external_primary/images/media/17";
        var saved=MediaAlbumSource.saveSelection(album.lookup(id));
        var selected=MediaAlbumSource.restoreSelection(saved);
        assertEquals(Uri.parse(id),album.checkedUri(selected));
        var video=new dev.picbranch.core.Entry("video","old.jpg","video/mp4",false,123,456).asSystemMedia();
        assertTrue(MediaAlbumSource.restoreSelection(MediaAlbumSource.saveSelection(video)).isVideo());
        Object[] changed={17,"another.jpg","image/png",124L,457L};
        for(int i=1;i<changed.length;i++){
            current[i]=changed[i];
            assertThrows(LocalizedIOException.class,()->album.prepareDelete(selected));
            assertThrows(LocalizedIOException.class,()->album.renamePhoto(selected,"new.jpg",true));
            if(android.os.Build.VERSION.SDK_INT==29)
                assertThrows(LocalizedIOException.class,()->album.finishDelete(selected));
            current[i]=original[i];
        }
        assertEquals(0,writes.get());
        assertNull(album.renamePhoto(selected,"new.jpg",true));
        assertEquals(1,writes.get());
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void numericNamesAreSortedBeforeMediaPaging()throws Exception{
        ContentResolver resolver=wrap(new Provider(){
            @Override public Cursor query(Uri u,String[] fields,Bundle args,CancellationSignal cancel){
                assertFalse(args.containsKey(ContentResolver.QUERY_ARG_LIMIT));
                MatrixCursor rows=new MatrixCursor(fields);
                for(int n:new int[]{100,28,9,3})rows.addRow(new Object[]{n,n==9?"a_3.JPG":"A_"+n+".jpg","image/jpeg",3,1,86400000L*n});
                return rows;
            }
        });
        MediaAlbumSource album=new MediaAlbumSource(resolver,MediaAlbumSource.key("external_primary","7","Pictures/"));
        for(boolean desc:new boolean[]{false,true}){
            int i=0;
            for(int n:desc?new int[]{100,28,9,3}:new int[]{9,3,28,100}){
                var item=album.page(i,1,BrowseOrder.NAME,desc).get(0);
                assertEquals("content://media/external_primary/images/media/"+n,item.id);
                assertEquals(i++,album.position(item.id,BrowseOrder.NAME,desc));
            }
        }
    }

    @Test @SdkSuppress(minSdkVersion=34)
    public void partialGrantReductionUsesOneCurrentQueryAndSeparatesVolumesAndPaths() throws Exception {
        AtomicInteger rights=new AtomicInteger(1),lineCount=new AtomicInteger(4),calls=new AtomicInteger();
        ContentResolver resolver=wrap(new Provider(){
            @Override public Cursor query(Uri u,String[] cols,Bundle args,CancellationSignal cancel){
                calls.incrementAndGet();
                Object[][] rows={{9,"a.png","image/png",80,2,"42","Camera","DCIM/Camera/","external_primary",8,null},
                        {8,"b.png","image/png",120,4,"42","Camera","DCIM/Camera/","external_primary",6,1500},
                        {7,"c.png","image/png",500,9,"42","Camera","DCIM/Camera/","abcd-1234",10,6000},
                        {6,"d.png","image/png",80,2,"42","Camera","Pictures/Camera/","external_primary",null,null}};
                MatrixCursor c=new MatrixCursor(cols);
                for(int i=0;i<lineCount.get();i++)c.addRow(rows[i]);return c;
            }
        });
        Context original=ApplicationProvider.getApplicationContext();
        Context scoped=new ContextWrapper(original){
            public Context getApplicationContext(){return this;}
            public ContentResolver getContentResolver(){return resolver;}
            public int checkSelfPermission(String permission){
                return rights.get()==2 || (rights.get()==1&&permission.endsWith("VISUAL_USER_SELECTED"))
                        ?PackageManager.PERMISSION_GRANTED:PackageManager.PERMISSION_DENIED;
            }
        };
        Sources sources=new Sources(scoped);
        assertEquals(Sources.LibraryAccess.PARTIAL,sources.libraryAccess());
        List<SystemAlbum> initial=sources.systemAlbums();
        assertEquals(3,initial.size());assertEquals(1,calls.get());
        SystemAlbum primary=initial.stream().filter(a->a.count==2).findFirst().get();
        assertEquals("DCIM/Camera/",primary.directory);assertEquals("external_primary",primary.volume);
        assertEquals("content://media/external_primary/images/media/9",primary.cover.id);
        assertEquals(200,primary.stats.bytes());
        assertEquals(4000,primary.stats.modified());
        assertEquals(8000,primary.stats.added());
        assertEquals(2000,primary.stats.taken());
        lineCount.set(1);
        List<SystemAlbum> shrunk=sources.systemAlbums();
        assertEquals(1,shrunk.size());assertEquals(1,shrunk.get(0).count);assertEquals(2,calls.get());
        assertEquals(80,shrunk.get(0).stats.bytes());
        assertEquals(2000,shrunk.get(0).stats.taken());
        rights.set(0);assertTrue(sources.systemAlbums().isEmpty());assertEquals(2,calls.get());
    }
    @Test @SdkSuppress(minSdkVersion=29)
    public void timeSortKeepsItsDirectionWhenProviderRejectsExpressions() throws Exception {
        ContentResolver resolver=wrap(new Provider(){
            @Override public Cursor query(Uri u,String[] fields,Bundle args,CancellationSignal cancel){
                String order=args.getString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER);
                if(order.contains("CASE"))throw new IllegalArgumentException("Only column orders allowed");
                String filter=args.getString(ContentResolver.QUERY_ARG_SQL_SELECTION);
                MatrixCursor c=new MatrixCursor(fields);
                if(filter.contains(" AND datetaken>0")){
                    Object[] old={9,"old.jpg","image/jpeg",3,70,1000};
                    Object[] recent={7,"new.jpg","image/jpeg",3,1,9000};
                    boolean descending=order.startsWith("datetaken DESC");
                    c.addRow(descending?recent:old);c.addRow(descending?old:recent);
                }else if(filter.contains("date_modified>0"))c.addRow(new Object[]{8,"no-exif.jpg","image/jpeg",3,3,null});
                else c.addRow(new Object[]{6,"unknown.jpg","image/jpeg",3,null,null});
                return c;
            }
        });
        MediaAlbumSource source=new MediaAlbumSource(resolver,MediaAlbumSource.key("external_primary","7","Pictures/"));
        List<dev.picbranch.core.Entry> ordered=source.page(0,4,BrowseOrder.TAKEN,true);
        assertEquals("new.jpg",ordered.get(0).name);
        assertEquals("no-exif.jpg",ordered.get(1).name);
        assertEquals("old.jpg",ordered.get(2).name);
        assertEquals("unknown.jpg",ordered.get(3).name);
        assertEquals("old.jpg",source.page(0,1,BrowseOrder.TAKEN,false).get(0).name);
        assertEquals("unknown.jpg",source.page(3,1,BrowseOrder.TAKEN,false).get(0).name);
        assertEquals(2,source.position(ordered.get(0).id,BrowseOrder.TAKEN,false));
    }
    @Test @SdkSuppress(minSdkVersion=29)
    public void libraryAnchorUsesTheFullIdentityAcrossVolumesAndCaptureFallback() throws Exception {
        Object[] other={7,"c.JPG","image/jpeg",3,1,9000,"7","Pictures/","abcd-1234"};
        Object[] earlier={8,"B.jpg","image/jpeg",3,1,8000,"7","Pictures/","external_primary"};
        Object[] target={7,"C.jpg","image/jpeg",3,1,7000,"7","Pictures/","external_primary"};
        ContentResolver resolver=wrap(new Provider(){
            @Override public Cursor query(Uri u,String[] fields,Bundle args,CancellationSignal cancel){
                String order=args.getString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER);
                if(order.contains("CASE"))throw new IllegalArgumentException("Only column orders allowed");
                String selection=args.getString(ContentResolver.QUERY_ARG_SQL_SELECTION);
                MatrixCursor rows=new MatrixCursor(fields);
                if(!selection.contains("datetaken IS NULL")){
                    rows.addRow(other);
                    rows.addRow(earlier);
                    rows.addRow(target);
                }
                return rows;
            }
        });
        MediaAlbumSource source=MediaAlbumSource.library(resolver,List.of());
        String uri="content://media/external_primary/images/media/7";
        String album=MediaAlbumSource.key("external_primary","7","Pictures/");
        String id=new HomePhotoId(album,uri).packed();
        assertEquals(2,source.position(id,BrowseOrder.NAME,false));
        assertEquals(1,source.position(id,BrowseOrder.NAME,true));
        assertEquals(2,source.position(id,BrowseOrder.TAKEN,true));
        String moved=MediaAlbumSource.key("external_primary","7","DCIM/");
        assertEquals(-1,source.position(new HomePhotoId(moved,uri).packed(),BrowseOrder.NAME,false));
        assertEquals(-1,source.position(new HomePhotoId(album,"invalid:7").packed(),BrowseOrder.NAME,false));
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void lookupReadsOneIdUnderTheAlbumFilter() throws Exception {
        AtomicInteger calls=new AtomicInteger();
        ContentResolver resolver=wrap(new Provider(){
            @Override public Cursor query(Uri u,String[] fields,Bundle args,CancellationSignal cancel){
                calls.incrementAndGet();
                assertEquals("external_primary",u.getPathSegments().get(0));
                assertTrue(args.getString(ContentResolver.QUERY_ARG_SQL_SELECTION).contains("COALESCE(relative_path,'')=? AND _id=?"));
                assertArrayEquals(new String[]{"7","Pictures/","42"},args.getStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS));
                MatrixCursor c=new MatrixCursor(fields);
                c.addRow(new Object[]{42,"cover.jpg","image/jpeg",3,70});
                return c;
            }
        });
        MediaAlbumSource source=new MediaAlbumSource(resolver,MediaAlbumSource.key("external_primary","7","Pictures/"));
        assertEquals("cover.jpg",source.lookup("content://media/external_primary/images/media/42").name);
        assertThrows(java.io.IOException.class,()->source.lookup("content://media/other/images/media/42"));
        assertEquals(1,calls.get());
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void legacyAndModernPaginationOffsetsAreAppliedExactlyOnce() throws Exception {
        AtomicInteger calls=new AtomicInteger();boolean[] honor={true};
        ContentResolver resolver=wrap(new Provider(){
            @Override public Cursor query(Uri u,String[] cols,Bundle args,CancellationSignal cancel){
                calls.incrementAndGet();MatrixCursor c=new MatrixCursor(cols);
                int start=0,end=6;
                if(honor[0] && args.containsKey(ContentResolver.QUERY_ARG_LIMIT)){
                    start=args.getInt(ContentResolver.QUERY_ARG_OFFSET);end=Math.min(end,start+args.getInt(ContentResolver.QUERY_ARG_LIMIT));
                    Bundle extras=new Bundle();extras.putStringArray(ContentResolver.EXTRA_HONORED_ARGS,
                            new String[]{ContentResolver.QUERY_ARG_LIMIT,ContentResolver.QUERY_ARG_OFFSET});c.setExtras(extras);
                }
                for(int i=start;i<end;i++)c.addRow(new Object[]{i});return c;
            }
        });
        for(int mode=0;mode<3;mode++){
            calls.set(0);honor[0]=mode!=2;
            try(Cursor c=MediaAlbumSource.pageCursor(resolver,MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    new String[]{"_id"},new Bundle(),2,2,mode!=0)){
                assertTrue(c.moveToNext());assertEquals(2,c.getInt(0));assertTrue(c.moveToNext());assertEquals(3,c.getInt(0));
            }
            assertEquals(mode==2?2:1,calls.get());
        }
    }
    @Test @SdkSuppress(minSdkVersion=33)
    public void videoPermissionIsOnlyPartOfTheExplicitMixedRequest(){
        String videos=android.Manifest.permission.READ_MEDIA_VIDEO;
        assertFalse(List.of(Sources.libraryPermissions()).contains(videos));
        assertTrue(List.of(Sources.libraryPermissions(true)).contains(videos));
    }

    @Test @SdkSuppress(minSdkVersion=30)
    public void mixedPagesAndPositionsUseTypedUrisInsideTheirOwnAlbum() throws Exception {
        ContentResolver resolver=wrap(new Provider(){
            @Override public Cursor query(Uri u,String[] columns,Bundle args,CancellationSignal cancel){
                boolean mixed=u.getLastPathSegment().equals("file");
                String filter=args.getString(ContentResolver.QUERY_ARG_SQL_SELECTION);
                String[] selection=args.getStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS);
                assertTrue(filter.contains("COALESCE(bucket_id,'')=? AND COALESCE(relative_path,'')=?"));
                assertEquals("42",selection[0]);
                assertEquals("DCIM/Camera/",selection[1]);
                assertEquals(mixed,filter.contains("video/%"));
                MatrixCursor rows=new MatrixCursor(columns);
                List<Integer> visible=new java.util.ArrayList<>(mixed?List.of(9,10):List.of(9));
                if(selection.length==3)visible.removeIf(id->!Integer.toString(id).equals(selection[2]));
                int offset=Math.min(visible.size(),args.getInt(ContentResolver.QUERY_ARG_OFFSET,0));
                int limit=args.getInt(ContentResolver.QUERY_ARG_LIMIT,visible.size());
                for(int i=offset;i<Math.min(offset+limit,visible.size());i++){
                    int id=visible.get(i);
                    boolean video=id==10;
                    MatrixCursor.RowBuilder row=rows.newRow();
                    for(String column:columns)row.add(switch(column){
                        case "_id" -> id;
                        case "_display_name" -> video?"b.mp4":"a.jpg";
                        case "mime_type" -> video?"video/mp4":"image/jpeg";
                        case "datetaken" -> 1000L;
                        default -> 42L;
                    });
                }
                Bundle extras=new Bundle();
                extras.putStringArray(ContentResolver.EXTRA_HONORED_ARGS,new String[]{
                        ContentResolver.QUERY_ARG_LIMIT,ContentResolver.QUERY_ARG_OFFSET});
                rows.setExtras(extras);
                return rows;
            }
        });
        String key=MediaAlbumSource.key("external_primary","42","DCIM/Camera/");
        MediaAlbumSource mixed=new MediaAlbumSource(resolver,key,true);
        List<dev.picbranch.core.Entry> page=mixed.page(0,2,BrowseOrder.NAME,false);
        String image="content://media/external_primary/images/media/9",video="content://media/external_primary/video/media/10";
        assertEquals(List.of(image,video),page.stream().map(e->e.id).collect(java.util.stream.Collectors.toList()));
        assertTrue(page.get(1).isVideo());
        assertEquals(2,mixed.count());
        assertEquals(video,mixed.page(1,1,BrowseOrder.NAME,false).get(0).id);
        assertEquals(1,mixed.position(video,BrowseOrder.NAME,false));
        assertEquals(Uri.parse(video),mixed.videoUri(video));
        assertThrows(java.io.IOException.class,()->mixed.videoUri(image));
        assertThrows(java.io.IOException.class,()->mixed.videoUri("content://media/abcd-1234/video/media/10"));
        assertThrows(java.io.IOException.class,()->mixed.videoUri("content://media/external_primary/video/media/22"));
        assertEquals(-1,mixed.position("content://media/external_primary/images/media/10",BrowseOrder.NAME,false));
        MediaAlbumSource photos=new MediaAlbumSource(resolver,key);
        assertEquals(1,photos.count());
        assertEquals(image,photos.page(0,2,BrowseOrder.NAME,false).get(0).id);
    }

    @Test @SdkSuppress(minSdkVersion=30)
    public void resolutionUsesDisplayAxesAndKeepsMediaScopeAcrossPagesAndFavorites()throws Exception{
        String albumKey=MediaAlbumSource.key("external_primary","42","Camera/");
        String hidden=MediaAlbumSource.key("external_primary","43","Hidden/");
        String query=PhotoSearch.withPixels("@2025 cat",new PhotoSearch.Pixels(1080,1200,1800,1920));
        try(SQLiteDatabase db=SQLiteDatabase.create(null)){
            db.execSQL("CREATE TABLE fixture(_id INTEGER,_display_name TEXT,width INTEGER,height INTEGER,orientation INTEGER,"
                    +"mime_type TEXT DEFAULT 'image/jpeg',media_type INTEGER DEFAULT 1,_size INTEGER DEFAULT 80,"
                    +"date_modified INTEGER DEFAULT 1750000000,datetaken INTEGER,bucket_id TEXT DEFAULT '42',"
                    +"relative_path TEXT DEFAULT 'Camera/',volume_name TEXT DEFAULT 'external_primary',"
                    +"is_pending INTEGER DEFAULT 0,is_trashed INTEGER DEFAULT 0)");
            db.execSQL("INSERT INTO fixture(_id,_display_name,width,height,orientation) VALUES "
                    +"(1,'cat_100.jpg',1080,1800,NULL),(2,'cat_28.jpg',1920,1200,90),(3,'cat_3.jpg',1800,1080,270),"
                    +"(4,'cat_4.jpg',1920,1080,180),(5,'cat_5.jpg',1079,1920,0),(6,'cat_6.jpg',1080,NULL,0),"
                    +"(7,'cat_7.mp4',1080,1920,0),(8,'cat_8.jpg',1080,1920,90),(9,'cat_9.jpg',1080,1920,0),"
                    +"(10,'cat_10.jpg',1080,1920,0),(11,'cat_11.jpg',1080,1920,0),(12,'dog.jpg',1080,1920,0)");
            db.execSQL("UPDATE fixture SET media_type=3,mime_type='video/mp4' WHERE _id=7");
            db.execSQL("UPDATE fixture SET bucket_id='43',relative_path='Hidden/' WHERE _id=9");
            db.execSQL("UPDATE fixture SET is_pending=1 WHERE _id=10");
            db.execSQL("UPDATE fixture SET date_modified=1 WHERE _id=11");
            ContentResolver resolver=wrap(new Provider(){
                @Override public Cursor query(Uri u,String[] columns,Bundle args,CancellationSignal cancel){
                    return db.query("fixture",columns,args.getString(ContentResolver.QUERY_ARG_SQL_SELECTION),
                            args.getStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS),null,null,
                            args.getString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER));
                }
            });
            var library=new MediaAlbumSource(resolver,List.of(hidden),true);
            var mixed=new MediaAlbumSource(resolver,albumKey,true);
            assertEquals(8,mixed.count(PhotoSearch.withPixels("@2025 cat",new PhotoSearch.Pixels(0,0,0,0))));
            assertEquals(3,mixed.count(PhotoSearch.withPixels("@2025 cat",new PhotoSearch.Pixels(1200,0,0,0))));
            assertEquals(2,mixed.count(PhotoSearch.withPixels("@2025 cat",new PhotoSearch.Pixels(0,0,1920,0))));
            for(var source:List.of(mixed,library,new MediaAlbumSource(resolver,albumKey))){
                assertEquals(3,source.count(query));
                for(var sort:List.of(BrowseOrder.NAME,BrowseOrder.TAKEN,BrowseOrder.DEFAULT)){
                    boolean descending=sort!=BrowseOrder.NAME;
                    assertEquals(3,source.timeline(sort,descending,query,null).count);
                    for(int i=0;i<3;i++){
                        var photo=source.page(i,1,sort,descending,query).get(0);
                        assertEquals(List.of("cat_3.jpg","cat_28.jpg","cat_100.jpg").get(i),photo.name);
                        assertEquals(i,source.position(photo.id,sort,descending,query));
                    }
                }
            }
            String uri="content://media/external_primary/images/media/";
            assertEquals(0,mixed.position(uri+"1",BrowseOrder.NAME,true,query));
            assertEquals(-1,mixed.position(uri+"4",BrowseOrder.NAME,true,query));
            assertEquals(-1,mixed.position(uri+"4",BrowseOrder.DEFAULT,true,query));
            String wanted=new HomePhotoId(albumKey,uri+"2").packed();
            var marks=java.util.Set.of(wanted,new HomePhotoId(albumKey,uri+"4").packed(),new HomePhotoId(hidden,uri+"9").packed());
            assertEquals(2,library.favorites(marks,null).size());
            var filtered=library.favorites(marks,null,PhotoSearch.parse(query));
            assertEquals(1,filtered.size());
            assertEquals(wanted,filtered.get(0).id);
        }
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void dateFilterMatchesMediaStoreEvenWhenCaseOrderingIsRejected()throws Exception{
        String query="@2024-02-29 海_";
        var date=dev.picbranch.core.PhotoSearch.parse(query);
        try(SQLiteDatabase db=SQLiteDatabase.create(null)){
            db.execSQL("CREATE TABLE fixture(_id INTEGER,_display_name TEXT,mime_type TEXT,_size INTEGER,date_modified INTEGER,"
                    +"datetaken INTEGER,bucket_id TEXT,relative_path TEXT,volume_name TEXT,media_type INTEGER,is_pending INTEGER,is_trashed INTEGER)");
            long floor=date.from()/1000;
            Object[][] items={
                    {10,"海_1.jpg","image/jpeg",80,floor-1,date.from(),"42","DCIM/Camera/","external_primary",1,0,0},
                    {11,"海_2.jpg","image/jpeg",80,floor,date.until(),"42","DCIM/Camera/","external_primary",1,0,0},
                    {12,"海_3.mp4","video/mp4",90,date.until()/1000-1,null,"42","DCIM/Camera/","external_primary",3,0,0},
                    {13,"海x4.jpg","image/jpeg",80,floor,0,"42","DCIM/Camera/","external_primary",1,0,0},
                    {14,"海_5.jpg","image/jpeg",80,floor,-1,"42","DCIM/Other/","external_primary",1,0,0},
                    {15,"海_6.jpg","image/jpeg",80,null,null,"42","DCIM/Camera/","external_primary",1,0,0}
            };
            for(Object[] item:items)db.execSQL("INSERT INTO fixture VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",item);
            for(boolean restricted:new boolean[]{false,true}){
                ContentResolver resolver=wrap(new Provider(){
                    @Override public Cursor query(Uri u,String[] columns,Bundle args,CancellationSignal cancel){
                        String sort=args.getString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER);
                        if(restricted && sort.contains("CASE"))throw new IllegalArgumentException("Only column orders allowed");
                        String filter=args.getString(ContentResolver.QUERY_ARG_SQL_SELECTION);
                        String[] bound=args.getStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS);
                        return db.query("fixture",columns,filter,bound,null,null,sort);
                    }
                });
                var album=new MediaAlbumSource(resolver,MediaAlbumSource.key("external_primary","42","DCIM/Camera/"),true);
                var library=new MediaAlbumSource(resolver,List.of(),true);
                assertEquals(2,album.count(query));
                assertEquals(4,album.count("@2024"));
                assertEquals(0,album.count("@2023"));
                assertEquals(3,library.count(query));
                for(var source:List.of(album,library)){
                    int n=source.count(query);
                    assertEquals(n,source.timeline(BrowseOrder.TAKEN,true,query,null).count);
                    for(int i=0;i<n;i++){
                        var item=source.page(i,1,BrowseOrder.TAKEN,true,query,null).get(0);
                        assertEquals(i,source.position(item.id,BrowseOrder.TAKEN,true,query,null));
                    }
                }
                assertTrue(album.page(0,1,BrowseOrder.TAKEN,true,query,null).get(0).isVideo());
                assertEquals("海_1.jpg",album.page(1,1,BrowseOrder.TAKEN,true,query,null).get(0).name);
            }
        }
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void filteredMediaPagesAndRanksStayInTheirAlbumDuringTimeSortFallback()throws Exception{
        try(SQLiteDatabase db=SQLiteDatabase.create(null)){
            db.execSQL("CREATE TABLE fixture(_id INTEGER,_display_name TEXT,mime_type TEXT,_size INTEGER,date_modified INTEGER,"
                    +"datetaken INTEGER,bucket_id TEXT,relative_path TEXT,volume_name TEXT,media_type INTEGER,is_pending INTEGER,is_trashed INTEGER)");
            Object[][] items={
                    {9,"Plan_50%.jpg","image/jpeg",80,2,1000,"42","DCIM/Camera/","external_primary",1,0,0},
                    {10,"Plan_50%.mp4","video/mp4",180,3,null,"42","DCIM/Camera/","external_primary",3,0,0},
                    {11,"PlanX500.jpg","image/jpeg",80,2,9000,"42","DCIM/Camera/","external_primary",1,0,0},
                    {12,"Plan_50%.jpg","image/jpeg",80,2,9000,"43","DCIM/Camera/","external_primary",1,0,0},
                    {13,"Plan_50%.jpg","image/jpeg",80,2,9000,"42","Pictures/Camera/","external_primary",1,0,0},
                    {14,"Plan_50%.jpg","image/jpeg",80,2,9000,"42","DCIM/Camera/","abcd-1234",1,0,0},
                    {15,"Plan_50%.jpg","image/jpeg",80,2,9000,"42","DCIM/Camera/","external_primary",1,1,0}
            };
            for(Object[] item:items)db.execSQL("INSERT INTO fixture VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",item);
            ContentResolver resolver=wrap(new Provider(){
                @Override public Cursor query(Uri u,String[] columns,Bundle args,CancellationSignal cancel){
                    String sort=args.getString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER);
                    if(sort.contains("CASE"))throw new IllegalArgumentException("Only column orders allowed");
                    String filter=args.getString(ContentResolver.QUERY_ARG_SQL_SELECTION);
                    assertTrue(filter.contains("COALESCE(bucket_id,'')=? AND COALESCE(relative_path,'')=?"));
                    assertTrue(filter.contains("_display_name LIKE ? ESCAPE '\\'"));
                    String[] values=args.getStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS);
                    assertEquals("%plan\\_50\\%%",values[values.length-1]);
                    List<String> bound=new java.util.ArrayList<>(java.util.Arrays.asList(values));
                    bound.add(u.getPathSegments().get(0));
                    return db.query("fixture",columns,filter+" AND volume_name=?",
                            bound.toArray(new String[0]),null,null,sort);
                }
            });
            String key=MediaAlbumSource.key("external_primary","42","DCIM/Camera/");
            MediaAlbumSource mixed=new MediaAlbumSource(resolver,key,true);
            String query="plan_50%";
            String image="content://media/external_primary/images/media/9";
            String video="content://media/external_primary/video/media/10";
            assertEquals(2,mixed.count(query));
            assertEquals(video,mixed.page(0,1,BrowseOrder.TAKEN,true,query).get(0).id);
            assertEquals(image,mixed.page(1,1,BrowseOrder.TAKEN,true,query).get(0).id);
            assertEquals(1,mixed.position(image,BrowseOrder.TAKEN,true,query));
            assertEquals(1,mixed.position(image,BrowseOrder.DEFAULT,true,query));
            assertEquals(-1,mixed.position("content://media/external_primary/images/media/11",BrowseOrder.TAKEN,true,query));
            MediaAlbumSource photos=new MediaAlbumSource(resolver,key);
            assertEquals(1,photos.count(query));
            assertEquals(image,photos.page(0,1,BrowseOrder.TAKEN,true,query).get(0).id);
        }
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void canceledSearchDoesNotStartTheTimeSortFallback()throws Exception{
        AtomicInteger calls=new AtomicInteger();
        CancellationSignal running=new CancellationSignal();
        ContentResolver resolver=wrap(new Provider(){
            @Override public Cursor query(Uri u,String[] columns,Bundle args,CancellationSignal signal){
                calls.incrementAndGet();
                assertNotNull(signal);
                assertTrue(args.getString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER).contains("CASE"));
                running.cancel();
                throw new IllegalArgumentException("排序表达式不受支持");
            }
        });
        MediaAlbumSource source=new MediaAlbumSource(resolver,MediaAlbumSource.key("external_primary","42","DCIM/Camera/"));
        CancellationSignal obsolete=new CancellationSignal();
        obsolete.cancel();
        assertThrows(OperationCanceledException.class,()->source.count("样片",obsolete));
        assertThrows(OperationCanceledException.class,()->source.page(0,1,BrowseOrder.TAKEN,true,"样片",obsolete));
        assertThrows(OperationCanceledException.class,()->source.position("content://media/external_primary/images/media/9",
                BrowseOrder.TAKEN,true,"样片",obsolete));
        assertEquals(0,calls.get());
        assertThrows(OperationCanceledException.class,()->source.page(0,1,BrowseOrder.TAKEN,true,"样片",running));
        assertEquals(1,calls.get());
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void mixedShelfKeepsVideoOnlyBucketsAndPrefersAnImageCover() throws Exception {
        ContentResolver resolver=wrap(new Provider(){
            @Override public Cursor query(Uri u,String[] cols,Bundle args,CancellationSignal cancel){
                assertEquals("file",u.getLastPathSegment());
                MatrixCursor rows=new MatrixCursor(cols);
                rows.addRow(new Object[]{10,"b.mp4","video/mp4",80,2,"42","Camera","DCIM/Camera/","external_primary",8,null});
                rows.addRow(new Object[]{9,"a.jpg","image/jpeg",80,2,"42","Camera","DCIM/Camera/","external_primary",8,null});
                rows.addRow(new Object[]{8,"c.mp4","video/mp4",180,4,"13","Movies","Movies/","external_primary",9,null});
                return rows;
            }
        });
        List<SystemAlbum> result=MediaAlbumSource.albums(resolver,null,true);
        assertEquals(2,result.size());
        assertEquals(1,result.get(0).count);
        assertEquals(1,result.get(0).videoCount);
        assertEquals("a.jpg",result.get(0).cover.name);
        assertEquals(0,result.get(1).count);
        assertEquals(1,result.get(1).videoCount);
        assertEquals("content://media/external_primary/video/media/8",result.get(1).cover.id);
    }

    @Test public void oldPlatformPhysicalVolumesKeepIndependentKeys(){
        assertArrayEquals(new String[]{"external_primary","DCIM/Camera"},MediaAlbumSource.legacyLocation(
                "/storage/emulated/0/DCIM/Camera","/storage/emulated/0"));
        assertArrayEquals(new String[]{"1234-abcd","DCIM/Camera"},MediaAlbumSource.legacyLocation(
                "/storage/1234-ABCD/DCIM/Camera","/storage/emulated/0"));
        assertNotEquals(MediaAlbumSource.key("v1","42","DCIM/Camera/"),MediaAlbumSource.key("v2","42","DCIM/Camera/"));
    }
}
