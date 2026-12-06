package dev.picbranch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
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
