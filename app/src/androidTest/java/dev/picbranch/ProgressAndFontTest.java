package dev.picbranch;

import android.content.ContentResolver;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.net.Uri;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.HomePhotoId;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import static org.junit.Assert.*;

public class ProgressAndFontTest {
    @Test public void confirmedDeletionClearsOnlyMatchingFeedBookmarks(){
        Context target=InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("dev.picbranch.audit",target.getPackageName());
        String file="reading-deletion-"+UUID.randomUUID();
        Context isolated=new ContextWrapper(target){
            @Override public Context getApplicationContext(){return this;}
            @Override public SharedPreferences getSharedPreferences(String name,int mode){
                assertEquals("album-reading",name);
                return target.getSharedPreferences(file,mode);
            }
        };
        try{
            String source="smb.sample",id="a/photo.jpg",neighbor="b/photo.jpg";
            ReadingProgress progress=new ReadingProgress(isolated);
            progress.record(source,id,0,2);
            progress.record(Catalog.CUSTOM_FEED,new HomePhotoId(source,id).packed(),0,2);
            String other=new HomePhotoId("smb.other",id).packed();
            progress.record(Catalog.FAVORITES,other,0,2);
            progress.forgetIfCurrent(source,id);
            assertNull(progress.get(source));
            assertNull(progress.get(Catalog.CUSTOM_FEED));
            assertEquals(other,progress.get(Catalog.FAVORITES).id);

            String album="media.album",packed=new HomePhotoId(album,id).packed();
            String unaffected=new HomePhotoId(album,neighbor).packed();
            progress.record(Catalog.SYSTEM_FEED,packed,0,2);
            progress.record(Catalog.FAVORITES,packed,0,2);
            progress.record(Catalog.CUSTOM_FEED,unaffected,1,2);
            progress.forgetIfRemoved(album,Set.of(id),Set.of());
            ReadingProgress reopened=new ReadingProgress(isolated);
            assertNull(reopened.get(Catalog.SYSTEM_FEED));
            assertNull(reopened.get(Catalog.FAVORITES));
            assertEquals(unaffected,reopened.get(Catalog.CUSTOM_FEED).id);

            String targetAlbum="media.destination";
            reopened.record(album,id,1,2);
            reopened.record(targetAlbum,neighbor,0,5);
            reopened.record(Catalog.SYSTEM_FEED,packed,4,9);
            reopened.record(Catalog.FAVORITES,packed,3,6);
            reopened.relocateMedia(album,targetAlbum,id);
            assertNull(reopened.get(album));
            assertEquals(neighbor,reopened.get(targetAlbum).id);
            String moved=new HomePhotoId(targetAlbum,id).packed();
            assertEquals(moved,reopened.get(Catalog.SYSTEM_FEED).id);
            assertEquals(4,reopened.get(Catalog.SYSTEM_FEED).position);
            assertEquals(moved,reopened.get(Catalog.FAVORITES).id);
            assertEquals(unaffected,reopened.get(Catalog.CUSTOM_FEED).id);
        }finally{target.deleteSharedPreferences(file);}
    }

    @Test public void stableBookmarksAndIsolatedCustomFontSurviveReopen() throws Exception {
        Context target=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String prefix="fixture-"+UUID.randomUUID();
        File privateDir=new File(target.getCacheDir(),prefix);assertTrue(privateDir.mkdir());
        Context test=new ContextWrapper(target){
            @Override public Context getApplicationContext(){return this;}
            @Override public File getFilesDir(){return privateDir;}
            @Override public SharedPreferences getSharedPreferences(String name,int mode){return target.getSharedPreferences(prefix+name,mode);}
        };
        try{
            ReadingProgress progress=new ReadingProgress(test);
            progress.record("a","leaf",1,10);progress.record("b","leaf",2,8);
            ReadingProgress reloaded=new ReadingProgress(test);
            assertEquals("2/10张",reloaded.get("a").label(10));
            assertEquals("3/8张",reloaded.get("b").label(0));
            assertEquals(1,reloaded.get("a").position);assertEquals(2,reloaded.get("b").position);
            reloaded.forgetIfCurrent("a","different");assertNotNull(progress.get("a"));
            reloaded.forgetIfCurrent("a","leaf");assertNull(progress.get("a"));assertNotNull(progress.get("b"));
            File system=new File("/system/fonts/Roboto-Regular.ttf");
            if(!system.exists()){
                File[] fonts=new File("/system/fonts").listFiles((d,n)->n.endsWith(".ttf")||n.endsWith(".otf"));
                assertNotNull(fonts);assertTrue(fonts.length>0);system=fonts[0];
            }
            UiFonts.importFont(test,Uri.fromFile(system));
            assertTrue(UiFonts.hasCustom(test));assertEquals("custom",UiFonts.choice(test));
            File invalid=new File(privateDir,"wrong.bin");Files.write(invalid.toPath(),new byte[]{11,33,0,7,9});
            try{UiFonts.importFont(test,Uri.fromFile(invalid));fail("invalid font accepted");}catch(IOException expected){}
            assertTrue(UiFonts.hasCustom(test));
            SharedPreferences fonts=test.getSharedPreferences("interface-font",Context.MODE_PRIVATE);
            String previous=fonts.getString("file",null);
            assertNotNull(previous);
            Uri systemFont=Uri.fromFile(system);
            CountDownLatch reading=new CountDownLatch(1),resumeImport=new CountDownLatch(1);
            Context slow=new ContextWrapper(test){
                @Override public ContentResolver getContentResolver(){
                    reading.countDown();
                    try{assertTrue(resumeImport.await(5,TimeUnit.SECONDS));}
                    catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}
                    return super.getContentResolver();
                }
            };
            long selecting=UiFonts.beginImport();
            FutureTask<Void> importWork=new FutureTask<>(()->{UiFonts.importFont(slow,systemFont,selecting);return null;});
            Thread importer=new Thread(importWork,"font-import-fixture");
            importer.start();
            try{
                assertTrue("导入已经尝试打开文件",reading.await(5,TimeUnit.SECONDS));
                UiFonts.select(test,"serif");
            }finally{
                resumeImport.countDown();
                importer.join(5000);
            }
            importWork.get(5,TimeUnit.SECONDS);
            assertEquals("serif",UiFonts.choice(test));assertEquals(previous,fonts.getString("file",null));
            String[] copies=privateDir.list((dir,name)->name.startsWith("font-"));
            assertArrayEquals(new String[]{previous},copies);

            long resetting=UiFonts.beginImport();
            UiFonts.reset(test);
            UiFonts.importFont(test,Uri.fromFile(system),resetting);
            assertEquals("system",UiFonts.choice(test));assertEquals(previous,fonts.getString("file",null));

            long older=UiFonts.beginImport(), newer=UiFonts.beginImport();
            UiFonts.importFont(test,Uri.fromFile(system),newer);
            String installed=fonts.getString("file",null);
            assertNotEquals(previous,installed);
            UiFonts.importFont(test,Uri.fromFile(system),older);
            assertEquals(installed,fonts.getString("file",null));
            UiFonts.select(test,"system");assertEquals("system",UiFonts.choice(test));
            UiFonts.select(test,"custom");assertEquals("custom",UiFonts.choice(test));
        }finally{
            target.deleteSharedPreferences(prefix+"album-reading");target.deleteSharedPreferences(prefix+"interface-font");
            File[] entries=privateDir.listFiles();if(entries!=null)for(File file:entries)assertTrue(file.delete());
            assertTrue(privateDir.delete());
        }
    }
}
