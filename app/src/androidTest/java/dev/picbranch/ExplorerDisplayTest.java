package dev.picbranch;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.BrowseOrder;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public final class ExplorerDisplayTest {
    @Test public void globalDefaultsResetShelfAndViewsWhileKeepingAlbumMemory(){
        Context base=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String prefix="settings-defaults-"+UUID.randomUUID();
        Set<String> scopes=new HashSet<>();
        Context isolated=new ContextWrapper(base){
            @Override public Context getApplicationContext(){return this;}
            @Override public File getFilesDir(){return new File(base.getCacheDir(),prefix);}
            @Override public SharedPreferences getSharedPreferences(String name,int mode){
                scopes.add(prefix+name);
                return base.getSharedPreferences(prefix+name,mode);
            }
        };
        try{
            Prefs prefs=new Prefs(isolated);
            prefs.setHome("directories");prefs.setExplorerGrid("list");prefs.setHomeColumns(4);
            prefs.setHomeNavigationLabels(false);
            ExplorerDisplay explorer=new ExplorerDisplay(isolated);
            assertFalse(prefs.homeShade());
            assertFalse(explorer.thumbnailShade());
            prefs.setHomeShade(true);
            assertFalse(explorer.thumbnailShade());
            explorer.setThumbnailShade(true);
            explorer.save(Set.of(),18,11,true);
            assertTrue(new ExplorerDisplay(isolated).thumbnailShade());
            assertTrue(new Prefs(isolated).homeShade());
            assertEquals(ExplorerDisplay.FolderMarker.ICON,explorer.folderMarker());
            explorer.save(explorer.fieldLayout(true),explorer.fieldLayout(false),explorer.fonts(),true,
                    explorer.thumbnailColumns(),explorer.density(),explorer.thumbnailRatio(),explorer.thumbnailOverlay(),
                    explorer.savedSpacing(),explorer.thumbnailTitleLines(),ExplorerDisplay.FolderMarker.TEXT);
            explorer.save(Set.of(),18,11,true);
            assertEquals(ExplorerDisplay.FolderMarker.TEXT,new ExplorerDisplay(isolated).folderMarker());
            TextEffect.save(isolated,TextEffect.DEFAULT.withLevel(TextEffect.Level.STRONG));
            AlbumPresentation album=new AlbumPresentation(isolated);
            album.sortShelf(true,BrowseOrder.NAME,false);
            album.sortShelf(false,BrowseOrder.SIZE,true);
            album.sort("album",BrowseOrder.NAME,false);
            album.setTitle("album",null,"我的画册");
            album.setCover("album",null,"cover");album.hide("album",true);
            prefs.setRotation("album","cover",90);
            ReadingProgress progress=new ReadingProgress(isolated);
            progress.record("album","cover",2,7);

            SettingsDefaults.resetAll(isolated,new HomeBackground(isolated));

            assertEquals("albums",prefs.home());assertEquals("grid",prefs.explorerGrid());
            assertEquals(2,prefs.homeColumns());assertFalse(explorer.includeVideos());
            assertTrue(prefs.homeNavigationLabels());
            assertFalse(prefs.homeShade());
            assertFalse(explorer.thumbnailShade());
            assertEquals(ExplorerDisplay.DEFAULT_FIELDS,explorer.fields(true));
            assertEquals(ExplorerDisplay.FolderMarker.ICON,explorer.folderMarker());
            assertEquals(TextEffect.DEFAULT,TextEffect.current(isolated));
            assertEquals(BrowseOrder.TAKEN,album.shelfOrder(true).field());
            assertEquals(BrowseOrder.TAKEN,album.shelfOrder(false).field());
            assertEquals(BrowseOrder.NAME,album.order("album"));assertFalse(album.descending("album"));
            assertEquals("我的画册",album.title("album",null,"画册"));
            assertEquals("cover",album.cover("album",null));assertTrue(album.hidden("album"));
            assertEquals(90,prefs.rotation("album","cover"));assertEquals("cover",progress.get("album").id);
        }finally{for(String scope:scopes)base.deleteSharedPreferences(scope);}
    }

    @Test public void migratesBothExplorerTextStrengthsOnlyOnce(){
        Context base=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String prefix="text-effect-migration-"+UUID.randomUUID();
        Set<String> scopes=new HashSet<>();
        Context isolated=new ContextWrapper(base){
            @Override public Context getApplicationContext(){return this;}
            @Override public SharedPreferences getSharedPreferences(String name,int mode){
                scopes.add(prefix+name);
                return base.getSharedPreferences(prefix+name,mode);
            }
        };
        try{
            SharedPreferences legacy=isolated.getSharedPreferences("explorer-display",Context.MODE_PRIVATE);
            legacy.edit().putString("thumbnailTextEffect","OUTLINE").putString("thumbnailShadowStrength","FINE")
                    .putString("thumbnailOutlineStrength","STRONG").apply();
            TextEffect migrated=new TextEffect(TextEffect.Mode.OUTLINE,TextEffect.Level.FINE,TextEffect.Level.STRONG);
            assertEquals(migrated,TextEffect.current(isolated));

            legacy.edit().clear().apply();
            assertEquals(migrated,TextEffect.current(isolated));

            TextEffect.save(isolated,TextEffect.DEFAULT);
            legacy.edit().putString("thumbnailTextEffect","OUTLINE").putString("thumbnailOutlineStrength","FINE").apply();
            assertEquals(TextEffect.DEFAULT,TextEffect.current(isolated));
        }finally{for(String scope:scopes)base.deleteSharedPreferences(scope);}
    }

    @Test public void migratesSharedSizesIntoFourIndependentModes(){
        Context base=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String name="mode-fonts-"+UUID.randomUUID();
        Context context=new ContextWrapper(base){
            @Override public Context getApplicationContext(){return this;}
            @Override public SharedPreferences getSharedPreferences(String ignored,int mode){return base.getSharedPreferences(name,mode);}
        };
        try{
            var saved=context.getSharedPreferences(name,0);
            saved.edit().putInt("homeTitleSp",18).putInt("homeDetailSp",15).putInt("titleSize",14).putInt("detailSize",11).apply();
            Prefs home=new Prefs(context);
            ExplorerDisplay explorer=new ExplorerDisplay(context);
            assertEquals(new DisplayFonts.Size(18,15),home.homeFonts().thumbnails());
            assertEquals(home.homeFonts().thumbnails(),home.homeFonts().list());
            assertEquals(new DisplayFonts.Size(14,11),explorer.fonts().list());
            assertEquals(explorer.fonts().list(),explorer.fonts().thumbnails());
            home.setHomeFonts(false,new DisplayFonts.Size(22,18));
            assertEquals(new DisplayFonts.Size(18,15),home.homeFonts().thumbnails());
            home.setHomeFonts(true,new DisplayFonts.Size(12,10));
            var fonts=new DisplayFonts(new DisplayFonts.Size(18,11),new DisplayFonts.Size(15,12));
            explorer.save(explorer.fields(true),fonts,false,3,DisplayDensity.STANDARD,ThumbnailRatio.SQUARE,true,null,
                    explorer.fieldOrder(true),1);
            assertEquals(new DisplayFonts(new DisplayFonts.Size(12,10),new DisplayFonts.Size(22,18)),new Prefs(context).homeFonts());
            assertEquals(fonts,new ExplorerDisplay(context).fonts());
            home.resetHomeDisplay();
            assertEquals(DisplayFonts.DEFAULT,home.homeFonts());
            assertEquals(fonts,explorer.fonts());
        }finally{base.deleteSharedPreferences(name);}
    }

    @Test public void historyDatePickerShowsTwoDigitsButKeepsTheSelectedYear(){
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        instrumentation.runOnMainSync(()->{
            java.time.LocalDate selected=java.time.LocalDate.of(2026,2,28);
            HistoryDatePicker picker=new HistoryDatePicker(instrumentation.getTargetContext(),selected,
                    java.time.LocalDate.of(1926,1,1),java.time.LocalDate.of(2026,2,28));
            var row=(android.widget.LinearLayout)picker.getChildAt(1);
            android.widget.NumberPicker year=null;
            for(int i=0;i<row.getChildCount();i++)if(row.getChildAt(i) instanceof android.widget.NumberPicker value
                    && value.getMinValue()==1926)year=value;
            assertNotNull(year);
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
                    ExplorerDisplay.Field.LOCATION,ExplorerDisplay.Field.NAME),new ArrayList<>(defaults.fields(true)));
            assertEquals(ExplorerDisplay.DEFAULT_FIELD_ORDER,defaults.fieldOrder(true));
            assertTrue(defaults.fields(true).contains(ExplorerDisplay.Field.NAME));
            assertFalse(defaults.fields(true).contains(ExplorerDisplay.Field.EXTENSION));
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
            defaults.save(defaults.fields(true),15,12,false,3,DisplayDensity.ROOMY);
            assertEquals(ThumbnailSpacing.NONE,defaults.thumbnailSpacing());
            List<ExplorerDisplay.Field> reordered=DisplayFieldOrder.decode(ExplorerDisplay.DEFAULT_FIELD_ORDER,"LOCATION,SIZE");
            defaults.save(defaults.fields(true),15,12,false,3,DisplayDensity.STANDARD,ThumbnailRatio.PORTRAIT,true,
                    ThumbnailSpacing.EXTRA_NARROW,reordered,3);
            assertEquals(List.of(ExplorerDisplay.Field.LOCATION,ExplorerDisplay.Field.SIZE,
                    ExplorerDisplay.Field.MODIFIED,ExplorerDisplay.Field.NAME),defaults.visibleFieldOrder(true));
            defaults.save(Set.of(),19,14,true);

            var changed=new ExplorerDisplay(isolated);
            assertTrue(changed.fields(true).isEmpty());
            assertEquals(reordered,changed.fieldOrder(true));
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

            isolated.getSharedPreferences("explorer-display",Context.MODE_PRIVATE).edit().clear()
                    .putInt("fields",1|2|4|256).putString("fieldOrder","TYPE,LOCATION,EXTENSION,SIZE")
                    .putBoolean("showFileName",false).apply();
            assertEquals(Set.of(ExplorerDisplay.Field.EXTENSION,ExplorerDisplay.Field.SIZE,ExplorerDisplay.Field.LOCATION),changed.fields(true));
            assertEquals(List.of(ExplorerDisplay.Field.LOCATION,ExplorerDisplay.Field.SIZE,ExplorerDisplay.Field.NAME),
                    changed.visibleFieldOrder(true));
            assertEquals(ExplorerDisplay.Field.NAME,changed.fieldOrder(true).get(changed.fieldOrder(true).size()-1));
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
