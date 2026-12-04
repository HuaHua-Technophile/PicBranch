package dev.picbranch;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class ExplorerDisplayTest {
    @Test public void firstOpenUsesDefaultsAndAllFieldsCanBeHidden() {
        Context base=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String store="explorer-display-test-"+UUID.randomUUID();
        Context isolated=new ContextWrapper(base){
            @Override public Context getApplicationContext(){return this;}
            @Override public SharedPreferences getSharedPreferences(String name,int mode){
                return base.getSharedPreferences(store,mode);
            }
        };
        try{
            var defaults=new ExplorerDisplay(isolated);
            assertEquals(List.of(ExplorerDisplay.Field.TYPE,ExplorerDisplay.Field.SIZE,
                    ExplorerDisplay.Field.MODIFIED,ExplorerDisplay.Field.LOCATION),new ArrayList<>(defaults.fields()));
            assertEquals(ExplorerDisplay.DEFAULT_FIELD_ORDER,defaults.fieldOrder());
            assertEquals(15,defaults.titleSp());
            assertEquals(12,defaults.detailSp());
            assertFalse(defaults.includeVideos());
            assertEquals(ThumbnailRatio.SQUARE,defaults.thumbnailRatio());
            assertEquals(ThumbnailSpacing.NONE,defaults.thumbnailSpacing());
            assertEquals(13,ExplorerDisplay.thumbnailTextSp(defaults.titleSp()));
            assertEquals(10,ExplorerDisplay.thumbnailTextSp(defaults.detailSp()));
            Prefs home=new Prefs(isolated);
            home.setHomeShape(ThumbnailRatio.CLASSIC);
            List<ExplorerDisplay.Field> reordered=DisplayFieldOrder.decode(ExplorerDisplay.DEFAULT_FIELD_ORDER,"LOCATION,SIZE");
            defaults.save(defaults.fields(),15,12,false,3,DisplayDensity.STANDARD,ThumbnailRatio.PORTRAIT,true,
                    ThumbnailSpacing.EXTRA_NARROW,reordered);
            assertEquals(List.of(ExplorerDisplay.Field.LOCATION,ExplorerDisplay.Field.SIZE,ExplorerDisplay.Field.TYPE,
                    ExplorerDisplay.Field.MODIFIED),defaults.visibleFieldOrder());
            defaults.save(Set.of(),19,14,true);

            var changed=new ExplorerDisplay(isolated);
            assertTrue(changed.fields().isEmpty());
            assertEquals(reordered,changed.fieldOrder());
            assertEquals(19,changed.titleSp());
            assertEquals(14,changed.detailSp());
            assertEquals(ThumbnailRatio.PORTRAIT,changed.thumbnailRatio());
            assertEquals(ThumbnailSpacing.EXTRA_NARROW,changed.thumbnailSpacing());
            assertEquals(ThumbnailRatio.CLASSIC,home.homeShape());
            assertTrue(changed.includeVideos());
        }finally{
            base.deleteSharedPreferences(store);
        }
    }
}
