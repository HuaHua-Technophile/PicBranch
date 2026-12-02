package dev.picbranch;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.net.Uri;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class ProgressAndFontTest {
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
            UiFonts.select(test,"system");assertEquals("system",UiFonts.choice(test));
            UiFonts.select(test,"custom");assertEquals("custom",UiFonts.choice(test));
        }finally{
            target.deleteSharedPreferences(prefix+"album-reading");target.deleteSharedPreferences(prefix+"interface-font");
            File[] entries=privateDir.listFiles();if(entries!=null)for(File file:entries)assertTrue(file.delete());
            assertTrue(privateDir.delete());
        }
    }
}
