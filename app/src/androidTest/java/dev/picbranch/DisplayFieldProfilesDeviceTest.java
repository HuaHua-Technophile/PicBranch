package dev.picbranch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.ExplorerDisplay.Field;
import dev.picbranch.Prefs.HomeField;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.Test;

public final class DisplayFieldProfilesDeviceTest {
    @Test public void homeLocationDefaultsToVisibleOnlyInDetails(){
        try(var fixture=new IsolatedPreferences()){
            Prefs home=new Prefs(fixture);
            assertFalse(home.homeShows(HomeField.LOCATION,true));
            assertTrue(home.homeShows(HomeField.LOCATION,false));
            home.setHomeShows(HomeField.LOCATION,true,true);
            home.setHomeShows(HomeField.LOCATION,false,false);
            assertTrue(home.homeShows(HomeField.LOCATION,true));
            assertFalse(home.homeShows(HomeField.LOCATION,false));
            home.resetHomeDisplay();
            assertFalse(home.homeShows(HomeField.LOCATION,true));
            assertTrue(home.homeShows(HomeField.LOCATION,false));
        }
    }

    @Test public void homeCopiesExplicitLegacyFieldsThenEditsTheChosenMode(){
        try(var fixture=new IsolatedPreferences()){
            fixture.getSharedPreferences("display-preferences",0).edit()
                    .putBoolean("homeShowLocation",false).putBoolean("homeShowLast",true)
                    .putString("homeFieldOrder","LOCATION,NAME").apply();
            Prefs home=new Prefs(fixture);
            assertFalse(home.homeShows(HomeField.LOCATION,false));
            assertEquals(HomeField.LOCATION,home.homeFieldOrder(true).get(0));
            assertEquals(home.homeFieldOrder(true),home.homeFieldOrder(false));
            assertTrue(home.homeShowLast(true));
            assertTrue(home.homeShowLast(false));

            home.setHomeShows(HomeField.LOCATION,false,true);
            home.setHomeShowLast(false,false);
            List<HomeField> order=HomeField.orderFrom("NAME,LOCATION");
            home.setHomeFieldOrder(false,order);

            Prefs restored=new Prefs(fixture);
            assertFalse(restored.homeShows(HomeField.LOCATION,true));
            assertTrue(restored.homeShows(HomeField.LOCATION,false));
            assertTrue(restored.homeShowLast(true));
            assertFalse(restored.homeShowLast(false));
            assertEquals(HomeField.LOCATION,restored.homeFieldOrder(true).get(0));
            assertEquals(order,restored.homeFieldOrder(false));
        }
    }

    @Test public void explorerCopiesLegacyNameAndExtensionIntoTwoSeparateLayouts(){
        try(var fixture=new IsolatedPreferences()){
            fixture.getSharedPreferences("explorer-display",0).edit().putInt("fields",2|4|256)
                    .putBoolean("showFileName",false).putString("fieldOrder","LOCATION,SIZE,NAME").apply();
            ExplorerDisplay explorer=new ExplorerDisplay(fixture);
            assertEquals(Set.of(Field.EXTENSION,Field.SIZE,Field.LOCATION),explorer.fields(true));
            assertEquals(explorer.fieldLayout(true),explorer.fieldLayout(false));
            var details=explorer.fieldLayout(false);
            var thumbnails=new ExplorerDisplay.FieldLayout(Set.of(Field.NAME,Field.TAKEN,Field.MODIFIED),
                    DisplayFieldOrder.decode(ExplorerDisplay.DEFAULT_FIELD_ORDER,"NAME,TAKEN,MODIFIED"));
            saveLayouts(explorer,thumbnails,details);

            ExplorerDisplay restored=new ExplorerDisplay(fixture);
            assertEquals(thumbnails,restored.fieldLayout(true));
            assertEquals(details,restored.fieldLayout(false));
            assertEquals(List.of(Field.NAME,Field.TAKEN,Field.MODIFIED),restored.visibleFieldOrder(true));
            assertEquals(List.of(Field.LOCATION,Field.SIZE,Field.NAME),restored.visibleFieldOrder(false));

            var hiddenDetails=new ExplorerDisplay.FieldLayout(Set.of(),details.order());
            saveLayouts(restored,restored.fieldLayout(true),hiddenDetails);
            assertEquals(thumbnails,new ExplorerDisplay(fixture).fieldLayout(true));
            assertTrue(new ExplorerDisplay(fixture).fields(false).isEmpty());
        }
    }

    private static void saveLayouts(ExplorerDisplay display,ExplorerDisplay.FieldLayout grid,ExplorerDisplay.FieldLayout list){
        display.save(grid,list,display.fonts(),display.includeVideos(),display.thumbnailColumns(),display.density(),
                display.thumbnailRatio(),display.thumbnailOverlay(),display.savedSpacing(),display.thumbnailTitleLines());
    }

    @Test public void thumbnailFillsAHeightDrivenByTheTextButKeepsItsWidth(){
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        instrumentation.runOnMainSync(()->{
            Context base=instrumentation.getTargetContext();
            Configuration config=new Configuration(base.getResources().getConfiguration());
            config.fontScale=1f;
            Context context=base.createConfigurationContext(config);
            float density=context.getResources().getDisplayMetrics().density;
            int width=Math.round(320*density),photoWidth=Math.round(50*density),rowMin=Math.round(60*density);
            LinearLayout row=new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setMinimumHeight(rowMin);
            var thumb=new ListRowThumbnail(context,10);
            row.addView(thumb,photoWidth,LinearLayout.LayoutParams.MATCH_PARENT);
            ImageView photo=new ImageView(context);
            GradientDrawable wide=new GradientDrawable();
            wide.setSize(photoWidth*9,rowMin*3);
            photo.setImageDrawable(wide);
            thumb.addView(photo,-1,-1);
            TextView names=new TextView(context);
            names.setText("Earth Atlas\nFirst photograph\n01 Lakes");
            names.setTextSize(10);
            row.addView(names,new LinearLayout.LayoutParams(0,-2,1));

            layoutRow(row,width);
            assertEquals(0,thumb.getLeft());
            assertEquals(0,thumb.getTop());
            assertEquals(photoWidth,thumb.getWidth());
            assertEquals(rowMin,row.getHeight());
            assertEquals(row.getHeight(),photo.getHeight());
            assertEquals(10*density,((GradientDrawable)thumb.getBackground()).getCornerRadius(),.01f);

            names.setTextSize(26);
            layoutRow(row,width);
            assertTrue(row.getHeight()>rowMin);
            assertEquals(0,thumb.getLeft());
            assertEquals(0,thumb.getTop());
            assertEquals(photoWidth,thumb.getWidth());
            assertEquals(row.getHeight(),thumb.getHeight());
            assertEquals(row.getHeight(),photo.getHeight());
        });
    }

    private static void layoutRow(View row,int width){
        row.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        row.layout(0,0,width,row.getMeasuredHeight());
    }

    private static final class IsolatedPreferences extends ContextWrapper implements AutoCloseable {
        private final String prefix="display-profile-"+UUID.randomUUID();
        private final Set<String> stores=new HashSet<>();

        IsolatedPreferences(){super(InstrumentationRegistry.getInstrumentation().getTargetContext());}
        @Override public Context getApplicationContext(){return this;}
        @Override public SharedPreferences getSharedPreferences(String name,int mode){
            String isolated=prefix+name;
            stores.add(isolated);
            return super.getSharedPreferences(isolated,mode);
        }
        @Override public void close(){for(String store:stores)super.deleteSharedPreferences(store);}
    }
}
