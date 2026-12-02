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
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.provider.MediaStore;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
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

    @Test @SdkSuppress(minSdkVersion=34)
    public void partialGrantReductionUsesOneCurrentQueryAndSeparatesVolumesAndPaths() throws Exception {
        AtomicInteger rights=new AtomicInteger(1),lineCount=new AtomicInteger(4),calls=new AtomicInteger();
        ContentResolver resolver=wrap(new Provider(){
            @Override public Cursor query(Uri u,String[] cols,Bundle args,CancellationSignal cancel){
                calls.incrementAndGet();
                Object[][] rows={{9,"a.png","image/png",80,2,"42","Camera","DCIM/Camera/","external_primary"},
                        {8,"b.png","image/png",80,2,"42","Camera","DCIM/Camera/","external_primary"},
                        {7,"c.png","image/png",80,2,"42","Camera","DCIM/Camera/","abcd-1234"},
                        {6,"d.png","image/png",80,2,"42","Camera","Pictures/Camera/","external_primary"}};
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
        lineCount.set(1);
        List<SystemAlbum> shrunk=sources.systemAlbums();
        assertEquals(1,shrunk.size());assertEquals(1,shrunk.get(0).count);assertEquals(2,calls.get());
        rights.set(0);assertTrue(sources.systemAlbums().isEmpty());assertEquals(2,calls.get());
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
    @Test public void oldPlatformPhysicalVolumesKeepIndependentKeys(){
        assertArrayEquals(new String[]{"external_primary","DCIM/Camera"},MediaAlbumSource.legacyLocation(
                "/storage/emulated/0/DCIM/Camera","/storage/emulated/0"));
        assertArrayEquals(new String[]{"1234-abcd","DCIM/Camera"},MediaAlbumSource.legacyLocation(
                "/storage/1234-ABCD/DCIM/Camera","/storage/emulated/0"));
        assertNotEquals(MediaAlbumSource.key("v1","42","DCIM/Camera/"),MediaAlbumSource.key("v2","42","DCIM/Camera/"));
    }
}
