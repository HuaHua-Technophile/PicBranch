package dev.picbranch.ui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.view.View;
import android.view.ViewGroup;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.App;
import dev.picbranch.Catalog;
import dev.picbranch.DeviceUi;
import dev.picbranch.FixtureGrantTest;
import dev.picbranch.core.Entry;
import java.util.HashMap;
import java.util.Map;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Opt in using -e readerCaption local|smb after the disposable 192-image fixture has been indexed. */
@RunWith(AndroidJUnit4.class)
public final class ActualCaptionTest {
    @Test public void selectedRealImageSuppliesItsPathHeaderBytesAndOrdinal() throws Exception {
        String kind=InstrumentationRegistry.getArguments().getString("readerCaption","");
        Assume.assumeTrue(kind.equals("local") || kind.equals("smb"));
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        DeviceUi.foreground();App app=App.get(c);
        Uri tree=DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents",FixtureGrantTest.ID);
        String key=OfflineAlbumTest.existingKey(c,app,kind,tree);
        Catalog catalog=app.catalog();
        assertEquals(192,catalog.indexedCount(key));
        Entry chosen=catalog.page(key,2,1).get(0);
        String root="模板实测",path=root+"/"+catalog.displayPath(key,chosen.id);
        assertFalse(path.equals(root+"/"));assertTrue(chosen.size>0);
        String format="${folder}${sep}${file} / ${pathname} / ${width}x${height},${filesize} [${page}/${total}]";
        String expected=ReaderCaption.fill(format,">",chosen.parentName==null?root:chosen.parentName,chosen.name,path,
            3,192,640,480,chosen.size);
        SharedPreferences store=c.getSharedPreferences("reader-controls",Context.MODE_PRIVATE);
        Map<String,?> before=new HashMap<>(store.getAll());
        try{
            store.edit().putBoolean("caption",true).putBoolean("film",false).putBoolean("seek",false)
                .putString("flow","pages").putInt("template",7).putString("custom",format).putString("sep",">").commit();
            Intent launch=new Intent(c,GalleryActivity.class).putExtra("key",key).putExtra("label",root)
                .putExtra("openId",chosen.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try(ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(launch)){
                GalleryDeviceTest.waitFor(screen,a->text(a.getWindow().getDecorView(),expected));
                screen.recreate();
                GalleryDeviceTest.waitFor(screen,a->text(a.getWindow().getDecorView(),expected));
            }
        }finally {
            SharedPreferences.Editor edit=store.edit();
            for(String k:new String[]{"caption","film","seek","flow","template","custom","sep"}){
                Object v=before.get(k);
                if(v instanceof Boolean)edit.putBoolean(k,(boolean)v);
                else if(v instanceof Integer)edit.putInt(k,(int)v);
                else if(v instanceof String)edit.putString(k,(String)v);
                else edit.remove(k);
            }
            edit.commit();
        }
    }
    private static boolean text(View v,String expected){
        if(v instanceof ReaderCaptionView caption && v.isShown() && caption.getLayout()!=null
                && !caption.isLayoutRequested() && expected.contentEquals(v.getContentDescription())){
            assertNull(v.getBackground());
            assertEquals(1,caption.getLineCount());
            return true;
        }
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)if(text(g.getChildAt(i),expected))return true;
        }
        return false;
    }
}
