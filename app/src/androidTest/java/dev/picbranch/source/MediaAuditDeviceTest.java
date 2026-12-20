package dev.picbranch.source;

import android.content.*;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.provider.MediaStore;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.Entry;
import java.io.ByteArrayOutputStream;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion=30)
public final class MediaAuditDeviceTest {
    private static Context app(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}

    @Test public void extremeDatesAndConflictingExtensionsAgreeOnBothQueryPaths()throws Exception{
        try(SQLiteDatabase db=SQLiteDatabase.create(null)){
            db.execSQL("CREATE TABLE fixture(_id INTEGER,_display_name TEXT,mime_type TEXT,_size INTEGER,date_modified INTEGER,"
                    +"datetaken INTEGER,bucket_id TEXT,relative_path TEXT,volume_name TEXT,media_type INTEGER,is_pending INTEGER,is_trashed INTEGER)");
            Object[][] items={
                {1,"a.mp4","image/jpeg",10,Long.MAX_VALUE/1000+1,null,1},
                {2,"b.jpg","video/mp4",30,2,null,3},
                {3,"c.unknown","image/png",50,3,1000,1},
                {4,"d.jpg","image/jpeg",80,Long.MAX_VALUE/1000,null,1}
            };
            for(var item:items)db.execSQL("INSERT INTO fixture VALUES(?,?,?,?,?,?,'42','Pictures/Audit/','external_primary',?,0,0)",item);
            for(boolean restricted:new boolean[]{false,true}){
                ContentProvider provider=new ContentProvider(){
                    public boolean onCreate(){return true;}
                    public String getType(Uri u){return null;}
                    public Uri insert(Uri u,ContentValues v){throw new AssertionError();}
                    public int delete(Uri u,String s,String[] a){throw new AssertionError();}
                    public int update(Uri u,ContentValues v,String s,String[] a){throw new AssertionError();}
                    public Cursor query(Uri u,String[] p,String s,String[] a,String o){throw new AssertionError();}
                    @Override public Cursor query(Uri u,String[] cols,Bundle args,CancellationSignal cancel){
                        String order=args.getString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER);
                        if(restricted && order.contains("CASE"))throw new IllegalArgumentException();
                        return db.query("fixture",cols,args.getString(ContentResolver.QUERY_ARG_SQL_SELECTION),
                                args.getStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS),null,null,order);
                    }
                };
                ProviderInfo info=new ProviderInfo();info.authority="media";
                provider.attachInfo(app(),info);
                var media=new MediaAlbumSource(ContentResolver.wrap(provider),
                        MediaAlbumSource.key("external_primary","42","Pictures/Audit/"),true);
                for(boolean desc:new boolean[]{true,false}){
                    int[] expected=desc?new int[]{4,2,3,1}:new int[]{3,2,4,1};
                    List<Entry> rows=media.page(0,4,BrowseOrder.TAKEN,desc);
                    assertEquals(4,rows.size());
                    for(int i=0;i<rows.size();i++){
                        Entry e=rows.get(i);
                        assertEquals(expected[i],ContentUris.parseId(Uri.parse(e.id)));
                        assertEquals(expected[i]==2,e.isVideo());
                        assertEquals(expected[i]!=2,e.isImage());
                        assertEquals(i,media.position(e.id,BrowseOrder.TAKEN,desc));
                        if(expected[i]==1)assertEquals(-1,e.modified);
                        if(expected[i]==4)assertEquals(Long.MAX_VALUE/1000*1000,e.modified);
                    }
                    assertEquals(4,media.timeline(BrowseOrder.TAKEN,desc,null,null).count);
                }
            }
        }
    }

    @Test public void reconcileOnlyOwnedMediaStoreItems()throws Exception{
        ContentResolver resolver=app().getContentResolver();
        String folder="Pictures/PicBranch-Exif-"+UUID.randomUUID()+"/";
        Uri volume=MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
        Map<Uri,byte[]> created=new LinkedHashMap<>();
        try{
            for(int i=0;i<2;i++){
                Bitmap b=Bitmap.createBitmap(30+i,40,Bitmap.Config.ARGB_8888);
                b.eraseColor(i==0?0xff663311:0xff227744);
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                try{assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));}finally{b.recycle();}
                ContentValues values=new ContentValues();
                values.put("relative_path",folder);
                values.put("_display_name","sample-"+i+".png");
                values.put("mime_type","image/png");
                values.put("is_pending",1);
                Uri uri=resolver.insert(volume,values);
                assertNotNull(uri);
                created.put(uri,out.toByteArray());
                try(var stream=resolver.openOutputStream(uri)){out.writeTo(stream);}
                values.clear();values.put("is_pending",0);
                assertEquals(1,resolver.update(uri,values,null,null));
            }
            Set<Uri> independent=new HashSet<>();
            try(Cursor c=resolver.query(volume,new String[]{"_id","_size","mime_type"},
                    "relative_path=?",new String[]{folder},null)){
                assertNotNull(c);
                while(c.moveToNext()){
                    Uri uri=ContentUris.withAppendedId(volume,c.getLong(0));
                    assertTrue(created.containsKey(uri));
                    assertTrue(independent.add(uri));
                    assertEquals("image/png",c.getString(2));
                    assertEquals(created.get(uri).length,c.getLong(1));
                }
            }
            assertEquals(created.keySet(),independent);
            var album=new MediaAlbumSource(resolver,ExifFixture.albumKey(resolver,folder));
            assertEquals(2,album.count());
            for(int i=0;i<2;i++){
                Entry e=album.page(i,1,BrowseOrder.NAME,false).get(0);
                Uri uri=Uri.parse(e.id);
                assertTrue(independent.remove(uri));
                assertTrue(e.isImage());
                assertEquals(i,album.position(e.id,BrowseOrder.NAME,false));
                try(var in=album.open(e.id)){
                    for(byte value:created.get(uri))assertEquals(value&255,in.read());
                    assertEquals(-1,in.read());
                }
            }
            assertTrue(independent.isEmpty());
        }finally{
            int deleted=0;
            for(Uri uri:created.keySet())deleted+=resolver.delete(uri,null,null);
            assertEquals(created.size(),deleted);
        }
    }
}
