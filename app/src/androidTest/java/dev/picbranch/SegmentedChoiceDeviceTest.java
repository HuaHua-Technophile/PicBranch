package dev.picbranch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.RadioButton;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.function.Consumer;
import org.junit.Test;

public final class SegmentedChoiceDeviceTest {
    @Test public void restoreIsSilentAndAUserChoiceUpdatesOneCheckedOption()throws Exception{
        onUi(context->{
            RadioButton first=new RadioButton(context),second=new RadioButton(context),third=new RadioButton(context);
            third.setChecked(true);
            int id=View.generateViewId();
            second.setId(id);
            second.setContentDescription("Details");
            List<Integer> choices=new ArrayList<>();
            SegmentedChoice group=new SegmentedChoice(context,choices::add,first,second,third);
            assertSame(second,group.findViewById(id));
            assertTrue(first.isChecked());
            assertFalse(third.isChecked());

            group.select(2,false);
            assertEquals(2,group.selectedIndex());
            assertFalse(first.isSelected());
            assertTrue(third.isSelected());
            assertTrue(third.isChecked());
            assertTrue(choices.isEmpty());

            assertTrue(second.performClick());
            assertTrue(second.performClick());
            assertEquals(1,group.selectedIndex());
            assertTrue(second.isChecked());
            assertFalse(third.isChecked());
            assertEquals(List.of(1),choices);
            assertEquals("Details",second.getContentDescription());
            AccessibilityNodeInfo item=second.createAccessibilityNodeInfo();
            assertEquals(RadioButton.class.getName(),item.getClassName());
            assertTrue(item.isCheckable());
            assertTrue(item.isChecked());

            group.setEnabled(false);
            first.performClick();
            assertFalse(first.isChecked());
            assertTrue(second.isChecked());
            assertFalse(first.createAccessibilityNodeInfo().isEnabled());
            group.setEnabled(true);
            first.performClick();
            third.performClick();
            assertEquals(List.of(1,0,2),choices);
            assertTrue(third.isChecked());
            assertFalse(first.isChecked());
        });
    }

    @Test public void compactPairHasNonoverlappingTouchTargetsInBothDirections()throws Exception{
        onUi(context->{
            ChromeIconButton grid=new ChromeIconButton(context,R.drawable.ic_home_grid,"Grid",()->{});
            ChromeIconButton list=new ChromeIconButton(context,R.drawable.ic_home_list,"List",()->{});
            SegmentedChoice group=new SegmentedChoice(context,index->{},grid,list);
            int touch=dp(context,48);
            layout(group,2*touch);
            assertEquals(touch,grid.getWidth());
            assertEquals(touch,list.getWidth());
            assertEquals(touch,grid.getHeight());
            assertEquals(touch,list.getHeight());
            assertEquals(grid.getRight(),list.getLeft());

            group.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            layout(group,2*touch);
            assertEquals(list.getRight(),grid.getLeft());
            assertEquals(0,list.getLeft());
        });
    }

    @Test public void toolbarPressUsesTheWholeSelectionAndKeepsItsRimThin()throws Exception{
        onUi(context->{
            var grid=new ChromeIconButton(context,R.drawable.ic_home_grid,"Grid",()->{});
            var list=new ChromeIconButton(context,R.drawable.ic_home_list,"List",()->{});
            var group=new SegmentedChoice(context,index->{},grid,list);
            int touch=dp(context,48),middle=touch/2;
            layout(group,2*touch);
            assertNull("Toolbar rendering owns the press highlight",grid.getBackground());
            assertNull(list.getBackground());

            var plate=field(group,"selectionPlate",SelectionPlate.class);
            int edge=(int)field(plate,"bounds",RectF.class).left;
            int inside=edge+dp(context,2);
            assertCoveredRim(plate,2*touch,touch,edge,middle);
            // Just over 1 dp in, the pixel already contains only the translucent fill.
            int inner=Color.alpha(platePixel(plate,2*touch,touch,edge+(int)Math.ceil(context.getResources().getDisplayMetrics().density),middle));
            assertTrue("Toolbar rim is limited to 1 dp",inner>0 && inner<100);

            int selectedBand=pixel(group,inside,middle);
            int outside=pixel(group,edge-1,middle);
            int unselectedBand=pixel(group,touch+inside,middle);
            grid.setPressed(true);
            assertNotEquals("A press reaches the side of the plate, beyond the old ripple's bounds",
                    selectedBand,pixel(group,inside,middle));
            assertEquals("Press colors stay inside the selected contour",outside,pixel(group,edge-1,middle));
            grid.setPressed(false);
            assertEquals(selectedBand,pixel(group,inside,middle));

            list.setPressed(true);
            assertEquals("An unselected segment doesn't add a second fill outside the selected contour",
                    unselectedBand,pixel(group,touch+inside,middle));
            assertEquals(selectedBand,pixel(group,inside,middle));
            assertEquals(0,group.selectedIndex());
            list.setPressed(false);
            assertTrue(list.performClick());
            assertEquals(1,group.selectedIndex());
        });
    }

    @Test public void toolbarUsesAThinnerRimAndATopHighlightWithoutChangingItsFootprint()throws Exception{
        onUi(context->{
            var preferences=context.getSharedPreferences("appearance",Context.MODE_PRIVATE);
            String original=preferences.getString("mode",null);
            try{
                for(String mode:List.of("light","dark","black")){
                    Appearance.mode(context,mode);
                    var config=new Configuration(context.getResources().getConfiguration());
                    config.uiMode=(config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                            | (mode.equals("light")?Configuration.UI_MODE_NIGHT_NO:Configuration.UI_MODE_NIGHT_YES);
                    Context themed=context.createConfigurationContext(config);
                    var toolbar=new SegmentedChoice(themed,index->{},
                            new ChromeIconButton(themed,R.drawable.ic_home_grid,"Grid",()->{}),
                            new ChromeIconButton(themed,R.drawable.ic_home_list,"List",()->{}));
                    var settings=new SegmentedChoice(themed,index->{},new View(themed),new View(themed));
                    int target=dp(themed,48);
                    layout(toolbar,2*target);
                    layout(settings,2*target);
                    float density=themed.getResources().getDisplayMetrics().density;
                    var rim=field(toolbar,"toolbarRim",Object.class);
                    assertTrue("Toolbar rim is thinner than 1 dp",field(rim,"border",Paint.class).getStrokeWidth()<density);
                    assertNull("Text choices retain their own track",field(settings,"toolbarRim",Object.class));
                    int edge=2*target-dp(themed,1)-1,y=target/2;
                    assertTrue(mode+" thin edge remains visible",Color.alpha(pixel(toolbar,edge,y))
                            >Color.alpha(pixel(toolbar,edge-dp(themed,2),y)));
                    int x=3*target/2,band=dp(themed,4)+Math.round(1.3f*density);
                    assertTrue(mode+" has a highlight inside the upper edge",Color.alpha(pixel(toolbar,x,band))
                            >Color.alpha(pixel(settings,x,band))+8);
                    assertEquals(settings.option(0).getWidth(),toolbar.option(0).getWidth());
                    assertEquals(settings.option(0).getHeight(),toolbar.option(0).getHeight());
                    assertEquals(0,Color.alpha(pixel(toolbar,edge+1,y)));
                }
            }finally{
                var restore=preferences.edit();
                if(original==null)restore.remove("mode");else restore.putString("mode",original);
                restore.apply();
            }
        });
    }

    @Test public void narrowLabelsWrapAndKeepSingleSelectionSemantics()throws Exception{
        onUi(context->{
            RadioButton first=label(context,"縮略図と詳細情報"),second=label(context,"Long translated choice"),third=label(context,"Auto");
            SegmentedChoice group=new SegmentedChoice(context,index->{},first,second,third);
            int touch=dp(context,48);
            layout(group,2*touch);
            assertEquals(first.getBottom(),third.getTop());
            assertTrue(second.getLineCount()>1);
            assertTrue(first.getHeight()>=touch);
            assertTrue(third.getHeight()>=touch);
            assertTrue(third.getWidth()>=touch);
            assertEquals(first.getRight(),second.getLeft());

            var collection=group.createAccessibilityNodeInfo().getCollectionInfo();
            assertEquals(2,collection.getRowCount());
            assertEquals(2,collection.getColumnCount());
            assertEquals(AccessibilityNodeInfo.CollectionInfo.SELECTION_MODE_SINGLE,collection.getSelectionMode());
            group.select(2,false);
            var cell=third.createAccessibilityNodeInfo().getCollectionItemInfo();
            assertEquals(1,cell.getRowIndex());
            assertEquals(0,cell.getColumnIndex());
            assertTrue(cell.isSelected());
        });
    }

    @Test public void displayModeUsesTheSettingsRippleWithinEachOptionContour()throws Exception{
        onUi(context->{
            List<Boolean> choices=new ArrayList<>();
            DisplayModePanel panel=new DisplayModePanel(context,true,choices::add);
            var group=field(panel,"modes",SegmentedChoice.class);
            layout(group,dp(context,236));
            pixel(group,group.getWidth()/2,group.getHeight()/2);

            var track=field(group,"track",GradientDrawable.class);
            var plate=field(group,"selectionPlate",SelectionPlate.class);
            var bounds=field(plate,"bounds",RectF.class);
            int radius=field(plate,"radius",Integer.class);
            float gap=track.getCornerRadius()-radius;
            assertEquals(gap,bounds.left-track.getBounds().left,0f);
            assertEquals(gap,bounds.top-track.getBounds().top,0f);
            assertEquals(gap,track.getBounds().bottom-bounds.bottom,0f);
            for(int i=0;i<group.getChildCount();i++){
                View option=group.option(i);
                var ripple=(RippleDrawable)((InsetDrawable)option.getBackground()).getDrawable();
                assertEquals(radius,((GradientDrawable)ripple.findDrawableByLayerId(android.R.id.mask)).getCornerRadius(),0f);
                assertEquals(bounds.left,ripple.getBounds().left,0f);
                assertEquals(bounds.top,ripple.getBounds().top,0f);
                assertEquals(option.getWidth()-bounds.left,ripple.getBounds().right,0f);
                assertEquals(option.getHeight()-bounds.top,ripple.getBounds().bottom,0f);
                option.setPressed(true);
                assertTrue(java.util.Arrays.stream(ripple.getState()).anyMatch(state->state==android.R.attr.state_pressed));
                assertEquals(0,group.selectedIndex());
                assertTrue(choices.isEmpty());
                option.setPressed(false);
                assertFalse(java.util.Arrays.stream(ripple.getState()).anyMatch(state->state==android.R.attr.state_pressed));
            }
            assertTrue(group.option(1).performClick());
            assertEquals(1,group.selectedIndex());
            assertEquals(List.of(false),choices);
        });
    }

    @Test public void horizontalScrollMeasuresNaturalLabelWidths()throws Exception{
        onUi(context->{
            RadioButton first=label(context,"Small"),second=label(context,"Long translated choice");
            first.setSingleLine(true);
            second.setSingleLine(true);
            SegmentedChoice group=new SegmentedChoice(context,index->{},first,second);
            group.measure(0,0);
            assertTrue(second.getMeasuredWidth()>first.getMeasuredWidth());
            assertEquals(group.getMeasuredWidth(),first.getMeasuredWidth()+second.getMeasuredWidth());
            assertTrue(first.getMeasuredWidth()>=dp(context,48));
            assertEquals(1,second.getLineCount());
        });
    }

    @Test public void detachedSelectionAndResizePlaceTheAccentUnderTheCurrentOption()throws Exception{
        onUi(context->{
            View first=new View(context),second=new View(context);
            SegmentedChoice group=new SegmentedChoice(context,index->{},first,second);
            int touch=dp(context,48);
            layout(group,2*touch);
            int y=touch/2;
            int leftBefore=pixel(group,touch/2,y),rightBefore=pixel(group,3*touch/2,y);

            group.select(1,true);
            assertNotEquals(leftBefore,pixel(group,touch/2,y));
            assertNotEquals(rightBefore,pixel(group,3*touch/2,y));

            SegmentedChoice expected=new SegmentedChoice(context,index->{},new View(context),new View(context));
            expected.select(1,false);
            layout(expected,4*touch);
            layout(group,4*touch);
            assertEquals(pixel(expected,touch,y),pixel(group,touch,y));
            assertEquals(pixel(expected,3*touch,y),pixel(group,3*touch,y));
        });
    }

    @Test public void translucentFillCoversTheOuterHalfOfTheRimInBothThemes()throws Exception{
        onUi(context->{
            var preferences=context.getSharedPreferences("appearance",Context.MODE_PRIVATE);
            String original=preferences.getString("mode",null);
            try{
                for(boolean light:new boolean[]{true,false}){
                    Appearance.mode(context,light?"light":"dark");
                    var config=new Configuration(context.getResources().getConfiguration());
                    config.uiMode=(config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK)
                            | (light?Configuration.UI_MODE_NIGHT_NO:Configuration.UI_MODE_NIGHT_YES);
                    Context themed=context.createConfigurationContext(config);
                    var host=new FrameLayout(themed);
                    var option=new View(themed);
                    int size=dp(themed,48);
                    host.addView(option,new FrameLayout.LayoutParams(size,size));
                    layout(host,size);
                    var plate=new SelectionPlate(host,3,10);
                    plate.layout(option);
                    assertCoveredRim(plate,size,size,dp(themed,3),size/2);
                    int centerAlpha=Color.alpha(platePixel(plate,size,size,size/2,size/2));
                    assertTrue("The middle of the plate stays translucent",centerAlpha>0 && centerAlpha<100);
                }
            }finally{
                var restore=preferences.edit();
                if(original==null)restore.remove("mode");else restore.putString("mode",original);
                restore.apply();
            }
        });
    }

    @Test public void hiddenToolbarsSettleWithoutWaitingForAnotherFrame()throws Exception{
        onUi(context->{
            var host=new FrameLayout(context){
                @Override public boolean isAttachedToWindow(){return true;}
                @Override public boolean isShown(){return getVisibility()==View.VISIBLE;}
            };
            var add=new View(context);
            int width=dp(context,48);
            host.addView(add,new FrameLayout.LayoutParams(width,width));
            layout(host,width);
            var row=ToolbarContentMotion.row(host);
            row.capture(1);
            host.setVisibility(View.INVISIBLE);
            host.getViewTreeObserver().dispatchOnPreDraw();
            assertNull(field(row,"previous",Bitmap.class));
            var header=new HeaderActionMotion(host,new View[0],add,new View(context),new View[0],
                    new View(context),new View(context));
            header.select(HomeNavigation.SYSTEM,1,false);
            header.select(HomeNavigation.CUSTOM,1,true);
            assertEquals(View.VISIBLE,add.getVisibility());
            assertEquals(1f,add.getAlpha(),0f);
            assertTrue(add.isClickable());
        });
    }

    @Test public void retargetingAPartlyMovedPlateKeepsItsFillAndRimTogether()throws Exception{
        onUi(context->{
            var host=new FrameLayout(context){
                @Override public boolean isAttachedToWindow(){return true;}
                @Override public boolean isShown(){return true;}
            };
            int width=dp(context,48),inset=dp(context,3);
            View[] options={new View(context),new View(context),new View(context)};
            for(int i=0;i<options.length;i++){
                var position=new FrameLayout.LayoutParams(width,width);
                position.leftMargin=i*width;
                host.addView(options[i],position);
            }
            layout(host,3*width);
            var plate=new SelectionPlate(host,3,10);
            plate.layout(options[0]);
            plate.select(options[2],true);
            if(ValueAnimator.areAnimatorsEnabled()){
                field(plate,"animation",ValueAnimator.class).setCurrentFraction(.23f);
                RectF bounds=field(plate,"bounds",RectF.class);
                assertTrue(bounds.left>inset);
                assertTrue(bounds.left<2*width+inset);
                assertCoveredRim(plate,3*width,width,bounds.left,width/2);
                var moved=(FrameLayout.LayoutParams)options[2].getLayoutParams();
                moved.leftMargin+=inset;
                options[2].setLayoutParams(moved);
                layout(host,3*width+inset);
                RectF beforeResize=new RectF(bounds);
                plate.layout(options[2]);
                assertEquals(beforeResize,bounds);
                field(plate,"animation",ValueAnimator.class).setCurrentFraction(.32f);
                RectF before=new RectF(bounds);
                plate.select(options[1],true);
                assertEquals(before,bounds);
                field(plate,"animation",ValueAnimator.class).setCurrentFraction(.45f);
                assertCoveredRim(plate,host.getWidth(),width,bounds.left,width/2);
                plate.select(options[1],false);
                assertNull(field(plate,"animation",ValueAnimator.class));
                assertEquals(width+inset,bounds.left,0f);
            }else assertCoveredRim(plate,3*width,width,2*width+inset,width/2);
            plate.select(null,true);
            assertEquals(0,Color.alpha(platePixel(plate,3*width,width,width+inset,width/2)));
            plate.detach();
        });
    }

    @Test public void compactSearchAnnouncesBoundsAndClearsThem()throws Exception{
        onUi(context->{
            var search=new TopSearch(context,q->{},()->{});
            search.enableDates(true);
            search.open("","@px:1080,1080,0,0",false);
            layout(search,dp(context,180));
            View filters=search.findViewById(R.id.pb_search_date);
            assertEquals(View.GONE,search.findViewById(R.id.pb_search_pixels).getVisibility());
            assertTrue(filters.getContentDescription().toString().contains("1080 × "));
            search.open("","",false);
            assertEquals(AppLanguage.text(R.string.pb_search_filters),filters.getContentDescription());
            layout(search,dp(context,360));
            assertEquals(AppLanguage.text(R.string.pb_search_date),filters.getContentDescription());
        });
    }

    @Test public void diagramsWrapCaptionsBeforeAddingRows()throws Exception{
        onUi(context->{
            var body=new android.widget.LinearLayout(context);
            body.setOrientation(android.widget.LinearLayout.VERTICAL);
            var group=InlineChoice.add(body,null,new String[]{"Paged","Vertical scrolling","Horizontal scrolling"},
                    0,i->SettingsIllustrations.readerFlow(context,"pages"),i->{});
            layout(body,dp(context,330));
            assertEquals(group.getChildAt(0).getTop(),group.getChildAt(2).getTop());
            assertEquals(2,((RadioButton)group.getChildAt(2)).getLineCount());
            layout(body,dp(context,220));
            assertTrue(group.getChildAt(2).getTop()>group.getChildAt(0).getTop());
            for(int i=0;i<3;i++)assertTrue(group.getChildAt(i).getWidth()>=dp(context,79));
            ((RadioButton)group.getChildAt(2)).setText("UnbreakableLongLabel");
            layout(body,dp(context,330));
            assertTrue(group.getChildAt(2).getTop()>group.getChildAt(0).getTop());
        });
    }

    private static void assertCoveredRim(SelectionPlate plate,int width,int height,float start,int middle){
        int alpha=Color.alpha(platePixel(plate,width,height,(int)Math.ceil(start),middle));
        // The accent's alpha alone is 216. The outer pixel includes the fill beneath it.
        assertTrue("Fill extends under the visible rim",alpha>216);
        assertEquals(0,Color.alpha(platePixel(plate,width,height,(int)Math.floor(start)-1,middle)));
    }

    private static int platePixel(SelectionPlate plate,int width,int height,int x,int y){
        Bitmap pixels=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        plate.draw(new Canvas(pixels));
        int color=pixels.getPixel(x,y);
        pixels.recycle();
        return color;
    }

    private static <T> T field(Object owner,String name,Class<T> type){
        try{
            var field=owner.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(owner));
        }catch(ReflectiveOperationException failure){throw new AssertionError(failure);}
    }

    private static RadioButton label(Context context,String title){
        RadioButton button=new RadioButton(context);
        button.setButtonDrawable(null);
        button.setTextSize(22);
        button.setText(title);
        return button;
    }

    private static void onUi(Consumer<Context> work)throws Exception{
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        FutureTask<Void> task=new FutureTask<>(()->{work.accept(instrumentation.getTargetContext());return null;});
        instrumentation.runOnMainSync(task);
        task.get();
    }

    private static void layout(View view,int width){
        view.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),0);
        view.layout(0,0,view.getMeasuredWidth(),view.getMeasuredHeight());
    }

    private static int dp(Context context,int value){return Math.round(value*context.getResources().getDisplayMetrics().density);}

    private static int pixel(View view,int x,int y){
        Bitmap pixels=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(pixels));
        int color=pixels.getPixel(x,y);
        pixels.recycle();
        return color;
    }
}
