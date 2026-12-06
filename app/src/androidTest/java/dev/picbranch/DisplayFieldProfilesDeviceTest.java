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
            Context context=normalFont(instrumentation.getTargetContext());
            float density=context.getResources().getDisplayMetrics().density;
            int width=Math.round(320*density);
            int squareDp=DisplayDensity.STANDARD.squareDp;
            int square=Math.round(squareDp*density);
            LinearLayout row=new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            var thumb=new ListRowThumbnail(context,10);
            row.addView(thumb,0,0);
            thumb.fitRow(row,squareDp);
            ImageView photo=new ImageView(context);
            GradientDrawable wide=new GradientDrawable();
            wide.setSize(square*9,square*3);
            photo.setImageDrawable(wide);
            thumb.addView(photo,-1,-1);
            LinearLayout labels=new LinearLayout(context);
            labels.setOrientation(LinearLayout.VERTICAL);
            TextView title=new TextView(context);
            title.setText("Earth Atlas");
            title.setTextSize(12);
            TextView details=new TextView(context);
            details.setText("First photograph\n01 Lakes");
            details.setTextSize(10);
            labels.addView(title);
            labels.addView(details);
            row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));

            layoutRow(row,width);
            assertThumbnail(row,thumb,photo,square,square);
            assertEquals(10*density,((GradientDrawable)thumb.getBackground()).getCornerRadius(),.01f);

            details.setVisibility(View.GONE);
            layoutRow(row,width);
            assertThumbnail(row,thumb,photo,square,square);

            details.setVisibility(View.VISIBLE);
            details.setText("First photograph\n01 Lakes\nFrom Orbit\nImage details\nPhoto size\nModified date");
            layoutRow(row,width);
            assertTrue(labels.getHeight()>square);
            assertThumbnail(row,thumb,photo,square,labels.getHeight());

            details.setVisibility(View.GONE);
            title.setTextSize(72);
            layoutRow(row,width);
            assertTrue(labels.getHeight()>square);
            assertThumbnail(row,thumb,photo,square,labels.getHeight());

            title.setTextSize(12);
            details.setText("First photograph\n01 Lakes");
            details.setVisibility(View.VISIBLE);
            layoutRow(row,width);
            assertThumbnail(row,thumb,photo,square,square);

            for(DisplayDensity densityOption:DisplayDensity.values()){
                thumb.fitRow(row,densityOption.squareDp);
                layoutRow(row,width);
                int side=Math.round(densityOption.squareDp*density);
                assertThumbnail(row,thumb,photo,side,side);
            }
        });
    }

    @Test public void detailedPreviewsLeaveRoomForACompleteSquareBeforeShowingARow(){
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        instrumentation.runOnMainSync(()->{
            Context context=normalFont(instrumentation.getTargetContext());
            float density=context.getResources().getDisplayMetrics().density;
            int previewWidth=Math.round(320*density);
            int square=Math.round(DisplayDensity.STANDARD.squareDp*density);
            for(boolean home:new boolean[]{true,false}){
                var preview=new DisplaySample<TextView>(context,false,false,home,index->{
                    TextView labels=new TextView(context);
                    labels.setTextSize(12);
                    return labels;
                });
                preview.layoutList(DisplayDensity.STANDARD);
                preview.bind((index,label)->label.setText("Earth Atlas"));
                layoutRow(preview,previewWidth);
                LinearLayout row=(LinearLayout)preview.getChildAt(0);
                ListRowThumbnail thumbnail=(ListRowThumbnail)row.getChildAt(0);
                ImageView image=(ImageView)thumbnail.getChildAt(0);
                assertThumbnail(row,thumbnail,image,square,square);

                preview.bind((index,label)->label.setText("Earth Atlas\n01 Lakes\nPhoto size\nLocation\nDate\nDescription"));
                layoutRow(preview,previewWidth);
                int textHeight=row.getChildAt(1).getHeight();
                assertTrue(textHeight>square);
                assertThumbnail(row,thumbnail,image,square,textHeight);

                preview.measure(View.MeasureSpec.makeMeasureSpec(previewWidth,View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(square-1,View.MeasureSpec.AT_MOST));
                preview.layout(0,0,previewWidth,preview.getMeasuredHeight());
                assertEquals("空间不足以容纳方形封面时不展示残缺行",0,row.getHeight());
            }
        });
    }

    @Test public void explorerPreviewUsesExactlyOneGapBetweenCompleteListRows(){
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        instrumentation.runOnMainSync(()->{
            Context context=normalFont(instrumentation.getTargetContext());
            SharedPreferences presentation=context.getSharedPreferences("interface-presentation",Context.MODE_PRIVATE);
            String oldSpacing=presentation.getString("spacing",null);
            float density=context.getResources().getDisplayMetrics().density;
            int width=Math.round(320*density);
            try{
                UiSpacing.set(context,UiSpacing.STANDARD);
                var preview=new DisplaySample<TextView>(context,false,false,false,index->new TextView(context));
                for(DisplayDensity option:new DisplayDensity[]{DisplayDensity.STANDARD,DisplayDensity.COMPACT,
                        DisplayDensity.ROOMY,DisplayDensity.STANDARD}){
                    int square=Math.round(option.squareDp*density);
                    int gap=Math.round((3+option.ordinal()*3)*density);
                    preview.layoutList(option);
                    preview.bind((index,labels)->{
                        labels.setText("");
                        labels.setMinimumHeight(0);
                    });
                    layoutRow(preview,width);
                    View first=preview.getChildAt(0),second=preview.getChildAt(1);
                    assertEquals(square,first.getHeight());
                    assertEquals(square,second.getHeight());
                    assertListPreviewGap(preview,first,second,gap);

                    preview.bind((index,labels)->{
                        if(index!=0)return;
                        labels.setTextSize(20);
                        labels.setText("Earth Atlas\nPhoto details\n01 Lakes");
                        labels.setMinimumHeight(Math.round(92*density));
                    });
                    layoutRow(preview,width);
                    assertTrue(first.getHeight()>square);
                    assertEquals(square,second.getHeight());
                    assertListPreviewGap(preview,first,second,gap);

                    int limit=first.getHeight()+second.getHeight()+gap-1;
                    preview.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(limit,View.MeasureSpec.AT_MOST));
                    preview.layout(0,0,width,preview.getMeasuredHeight());
                    assertTrue(first.getHeight()>square);
                    assertEquals(0,second.getHeight());
                    assertEquals(first.getBottom(),preview.getHeight());
                }
            }finally{
                SharedPreferences.Editor restore=presentation.edit();
                if(oldSpacing==null)restore.remove("spacing");
                else restore.putString("spacing",oldSpacing);
                restore.apply();
            }
        });
    }

    private static void assertListPreviewGap(View preview,View first,View second,int gap){
        assertEquals(0,first.getTop());
        assertEquals(gap,second.getTop()-first.getBottom());
        assertEquals(second.getBottom(),preview.getHeight());
    }

    private static Context normalFont(Context base){
        Configuration config=new Configuration(base.getResources().getConfiguration());
        config.fontScale=1f;
        return base.createConfigurationContext(config);
    }

    private static void assertThumbnail(LinearLayout row,ListRowThumbnail thumbnail,ImageView photo,int width,int height){
        assertEquals(height,row.getHeight());
        int start=row.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?row.getWidth()-thumbnail.getRight():thumbnail.getLeft();
        assertEquals(0,start);
        assertEquals(0,thumbnail.getTop());
        assertEquals(width,thumbnail.getWidth());
        assertEquals(width,photo.getWidth());
        assertEquals(height,thumbnail.getHeight());
        assertEquals(height,photo.getHeight());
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
