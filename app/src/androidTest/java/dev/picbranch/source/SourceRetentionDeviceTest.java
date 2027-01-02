package dev.picbranch.source;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.PhotoEpochs;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

public final class SourceRetentionDeviceTest {
    @Test public void aReleaseMustBeVerifiedEvenAfterAnException(){
        AtomicInteger flags=new AtomicInteger(3);
        assertFalse(Sources.releaseTree(flags::get,mode->{assertEquals(3,mode);flags.set(1);}));
        assertFalse(Sources.releaseTree(flags::get,mode->{throw new SecurityException();}));
        assertTrue(Sources.releaseTree(flags::get,mode->{flags.set(0);throw new SecurityException();}));
        assertTrue(Sources.releaseTree(flags::get,mode->fail()));
    }

    @Test public void externalPathWithoutWriteGrantDoesNotOfferTransfers(){
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("dev.picbranch.audit",app.getPackageName());
        Sources sources=new Sources(app);
        String key="local."+UUID.randomUUID();
        var records=app.getSharedPreferences("picture-sources",0);
        var tree=android.provider.DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents","primary:"+key);
        try{
            assertTrue(records.edit().putString(key,tree.toString()).commit());
            assertTrue(sources.hasPathIds(key));
            assertFalse(sources.canWriteImport(key));
            assertFalse(sources.canTransfer(key));
        }finally{records.edit().remove(key).commit();}
    }

    @Test public void invalidImportsDoNotPersistAndReimportCannotReuseOldPixels()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("dev.picbranch.audit",app.getPackageName());
        Sources sources=new Sources(app);
        PhotoEpochs epochs=new PhotoEpochs(app);
        String host=UUID.randomUUID()+".invalid";
        var before=sources.keys();
        assertThrows(IOException.class,()->sources.addLocal(null));
        assertThrows(IOException.class,()->sources.addSmb(host,445,"gallery","../other","","reader",new char[0]));
        assertEquals(before,sources.keys());
        String key=sources.addSmb(host,445,"gallery","one","","reader",new char[0]);
        var titles=app.getSharedPreferences("album-presentation",0);
        String title="title."+key;
        try{
            titles.edit().putString(title,"sample").commit();
            long first=epochs.get(key,"one.jpg");
            assertTrue(sources.canReadHomeImport(key));
            assertTrue(sources.canTransfer(key));
            assertEquals(key,sources.addSmb(host,445,"gallery","one","","reader",new char[0]));
            assertEquals(before.size()+1,sources.keys().size());
            assertTrue(sources.forget(key));
            assertFalse(sources.canReadHomeImport(key));
            assertFalse(sources.canTransfer(key));
            assertFalse(sources.canShowImport(key));
            assertFalse(sources.homeReadableKeys().contains(key));
            assertThrows(IOException.class,()->sources.connect(key));
            assertTrue(sources.forget(key));
            assertEquals(key,sources.addSmb(host,445,"gallery","one","","reader",new char[0]));
            assertNotEquals(first,new PhotoEpochs(app).get(key,"one.jpg"));
            assertEquals("sample",titles.getString(title,null));
        }finally{
            sources.forget(key);
            titles.edit().remove(title).commit();
            app.getSharedPreferences("deleted-file-epochs",0).edit().remove("source."+key).commit();
        }
        assertEquals(before,sources.keys());
    }
}
