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
    @Test public void historyDatePickerShowsTwoDigitsButKeepsTheSelectedYear(){
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        instrumentation.runOnMainSync(()->{
            java.time.LocalDate selected=java.time.LocalDate.of(2026,2,28);
            HistoryDatePicker picker=new HistoryDatePicker(instrumentation.getTargetContext(),selected,
                    java.time.LocalDate.of(1926,1,1),java.time.LocalDate.of(2026,2,28));
            var col=(android.widget.LinearLayout)picker.getChildAt(0);
            var year=(android.widget.NumberPicker)col.getChildAt(1);
            assertEquals(2026,year.getValue());
            assertFalse(year.getWrapSelectorWheel());
            assertEquals(selected,picker.selected());
            for(int i=0;i<year.getChildCount();i++)if(year.getChildAt(i) instanceof android.widget.EditText text){
                assertEquals(2,text.getText().length());
                return;
            }
            org.junit.Assert.fail("No displayed year in the picker");
        });
    }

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
            assertEquals(List.of(ExplorerDisplay.Field.SIZE,ExplorerDisplay.Field.MODIFIED,
                    ExplorerDisplay.Field.LOCATION,ExplorerDisplay.Field.NAME),new ArrayList<>(defaults.fields()));
            assertEquals(ExplorerDisplay.DEFAULT_FIELD_ORDER,defaults.fieldOrder());
            assertTrue(defaults.fields().contains(ExplorerDisplay.Field.NAME));
            assertFalse(defaults.fields().contains(ExplorerDisplay.Field.EXTENSION));
            assertEquals(15,defaults.titleSp());
            assertEquals(12,defaults.detailSp());
            assertFalse(defaults.includeVideos());
            assertEquals(ThumbnailRatio.SQUARE,defaults.thumbnailRatio());
            assertEquals(ThumbnailSpacing.NONE,defaults.thumbnailSpacing());
            assertEquals(1,defaults.thumbnailTitleLines());
            assertEquals(13,ExplorerDisplay.thumbnailTextSp(defaults.titleSp()));
            assertEquals(10,ExplorerDisplay.thumbnailTextSp(defaults.detailSp()));
            Prefs home=new Prefs(isolated);
            assertEquals(1,home.homeThumbnailTitleLines());
            home.setHomeThumbnailTitleLines(2);
            assertEquals(1,defaults.thumbnailTitleLines());
            home.setHomeShape(ThumbnailRatio.CLASSIC);
            home.setHomeDensity(DisplayDensity.COMPACT);
            assertEquals(ThumbnailSpacing.STANDARD,home.homeThumbnailSpacing());
            defaults.save(defaults.fields(),15,12,false,3,DisplayDensity.ROOMY);
            assertEquals(ThumbnailSpacing.NONE,defaults.thumbnailSpacing());
            List<ExplorerDisplay.Field> reordered=DisplayFieldOrder.decode(ExplorerDisplay.DEFAULT_FIELD_ORDER,"LOCATION,SIZE");
            defaults.save(defaults.fields(),15,12,false,3,DisplayDensity.STANDARD,ThumbnailRatio.PORTRAIT,true,
                    ThumbnailSpacing.EXTRA_NARROW,reordered,3);
            assertEquals(List.of(ExplorerDisplay.Field.LOCATION,ExplorerDisplay.Field.SIZE,
                    ExplorerDisplay.Field.MODIFIED,ExplorerDisplay.Field.NAME),defaults.visibleFieldOrder(defaults.fields()));
            defaults.save(Set.of(),19,14,true);

            var changed=new ExplorerDisplay(isolated);
            assertTrue(changed.fields().isEmpty());
            assertEquals(reordered,changed.fieldOrder());
            assertEquals(19,changed.titleSp());
            assertEquals(14,changed.detailSp());
            assertEquals(ThumbnailRatio.PORTRAIT,changed.thumbnailRatio());
            assertEquals(ThumbnailSpacing.EXTRA_NARROW,changed.thumbnailSpacing());
            assertEquals(3,changed.thumbnailTitleLines());
            assertEquals(2,home.homeThumbnailTitleLines());
            assertEquals(ThumbnailRatio.CLASSIC,home.homeShape());
            assertTrue(changed.includeVideos());
            home.resetHomeDisplay();
            assertEquals(1,home.homeThumbnailTitleLines());
            assertEquals(3,changed.thumbnailTitleLines());

            isolated.getSharedPreferences("explorer-display",Context.MODE_PRIVATE).edit()
                    .putInt("fields",1|2|4|256).putString("fieldOrder","TYPE,LOCATION,EXTENSION,SIZE")
                    .putBoolean("showFileName",false).apply();
            assertEquals(Set.of(ExplorerDisplay.Field.EXTENSION,ExplorerDisplay.Field.SIZE,ExplorerDisplay.Field.LOCATION),changed.fields());
            assertEquals(List.of(ExplorerDisplay.Field.LOCATION,ExplorerDisplay.Field.SIZE,ExplorerDisplay.Field.NAME),
                    changed.visibleFieldOrder(changed.fields()));
            assertEquals(ExplorerDisplay.Field.NAME,changed.fieldOrder().get(changed.fieldOrder().size()-1));
        }finally{
            base.deleteSharedPreferences(store);
        }
    }

    @Test public void extensionIsPartOfTheFileTitleOnlyWhenSelected(){
        assertEquals("相册.预览",ExplorerRows.fileTitle("相册.预览.webp",".webp",true,false));
        assertEquals("相册.预览.webp",ExplorerRows.fileTitle("相册.预览.webp",".webp",true,true));
        assertEquals(".webp",ExplorerRows.fileTitle("相册.预览.webp",".webp",false,true));
        assertEquals("",ExplorerRows.fileTitle("相册.预览.webp",".webp",false,false));
        var hidden=new dev.picbranch.core.Entry("dot",".nomedia","",false,0,0);
        var folder=new dev.picbranch.core.Entry("dir","收藏.v2","",true,0,0);
        assertEquals("",ExplorerRows.extension(hidden));
        assertEquals("",ExplorerRows.extension(folder));
    }
}
