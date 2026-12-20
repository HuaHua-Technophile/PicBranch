package dev.picbranch.ui;

import android.net.Uri;
import androidx.test.filters.SdkSuppress;
import java.io.*;
import java.nio.file.Files;
import org.junit.Test;
import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion=30)
public final class PhotoExifRecoveryTest {
    /** Run once normally or with separate arm/check instrumentation processes. No public files. */
    @Test public void interruptedMarkerRequiresAnActiveSource()throws Exception{
        var runner=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation();
        var app=dev.picbranch.App.get(runner.getTargetContext());
        assertEquals("dev.picbranch.audit",app.getPackageName());
        String phase=androidx.test.platform.app.InstrumentationRegistry.getArguments()
                .getString("recoveryPhase","both");
        var state=app.getSharedPreferences("recovery-fixture",0);
        if(!phase.equals("check")){
            assertFalse(state.contains("name"));
            String key=app.sources().addSmb("127.0.0.1",18445,"GALLERY",
                    "temporary-"+java.util.UUID.randomUUID(),"","fixture",new char[0]);
            File original=File.createTempFile("exif-recovery-",".img",app.getNoBackupFilesDir());
            byte[] bytes=UiImageFixture.png(0xffabcdef,12,12);
            Files.write(original.toPath(),bytes);
            PhotoExifRecovery.arm(original,key,"fixture.png","image/png",
                    PhotoExifRecovery.hash(new ByteArrayInputStream(bytes)));
            assertTrue(state.edit().putString("name",original.getName()).putString("source",key)
                    .putInt("pid",android.os.Process.myPid()).commit());
            if(phase.equals("arm"))return;
        }
        String name=state.getString("name",""),key=state.getString("source","");
        assertTrue(name.matches("exif-recovery-[0-9]+[.]img") && key.startsWith("smb."));
        var original=new File(app.getNoBackupFilesDir(),name);
        try{
            if(phase.equals("check"))assertNotEquals(state.getInt("pid",-1),android.os.Process.myPid());
            assertNotNull(PhotoExifRecovery.pending(app));
            assertTrue(app.sources().forget(key));
            assertNull(PhotoExifRecovery.pending(app));
            assertTrue(original.isFile());
        }finally{
            app.sources().forget(key);
            Files.deleteIfExists(new File(original.getPath()+".pending").toPath());
            Files.deleteIfExists(original.toPath());
            state.edit().clear().commit();
        }
    }

    @Test public void interruptedEditIsRecoveredOnlyOnDemandAndNeverOverwrites()throws Exception{
        try(var sample=new PhotoExifFlowTest.Sample()){
            assertEquals("dev.picbranch.audit",sample.app.getPackageName());
            sample.prepare();
            assertNull(PhotoExifRecovery.pending(sample.app));
            File backup=File.createTempFile("exif-recovery-", ".img",sample.app.getNoBackupFilesDir());
            Uri exported=null;
            try{
                Files.write(backup.toPath(),sample.original);
                byte[] expected=PhotoExifRecovery.hash(new ByteArrayInputStream(sample.original));
                PhotoExifRecovery.arm(backup,sample.key,sample.target.toString(),"image/png",expected);
                var reopened=PhotoExifRecovery.pending(sample.app);
                assertNotNull(reopened);
                byte[] replacement=UiImageFixture.png(0xff134599,480,320);
                try(OutputStream out=sample.resolver.openOutputStream(sample.target,"wt")){
                    assertNotNull(out);
                    out.write(replacement);
                }
                Files.write(backup.toPath(),sample.other);
                assertThrows(IOException.class,()->reopened.export(sample.app));
                assertTrue(backup.exists());
                assertArrayEquals(replacement,sample.read(sample.target));
                Files.write(backup.toPath(),sample.original);
                exported=reopened.export(sample.app);
                assertNotEquals(sample.target,exported);
                assertArrayEquals(sample.original,sample.read(exported));
                assertArrayEquals(replacement,sample.read(sample.target));
                sample.verifyPair();
                assertFalse(backup.exists());
                assertNull(PhotoExifRecovery.pending(sample.app));
                assertThrows(IOException.class,()->reopened.export(sample.app));
            }finally{
                Files.deleteIfExists(new File(backup.getPath()+".pending").toPath());
                Files.deleteIfExists(backup.toPath());
                if(exported!=null)assertEquals(1,sample.resolver.delete(exported,null,null));
            }
        }
    }
}
