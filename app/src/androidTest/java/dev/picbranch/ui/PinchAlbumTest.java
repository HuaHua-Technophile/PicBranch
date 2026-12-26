package dev.picbranch.ui;

import dev.picbranch.AppLanguage;
import dev.picbranch.R;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.App;
import dev.picbranch.DeviceUi;
import dev.picbranch.FixtureGrantTest;
import java.util.function.Predicate;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Opt in with -e pinch local|smb after the selected real fixture is connected. */
@RunWith(AndroidJUnit4.class)
public final class PinchAlbumTest {
    @org.junit.Rule public final dev.picbranch.DisplayPrefsRule displayPrefs = new dev.picbranch.DisplayPrefsRule();
    @Test public void secondPointerBeforeDragBelongsToImageAndPreservesPage() throws Exception {
        String kind = InstrumentationRegistry.getArguments().getString("pinch","");
        Assume.assumeTrue(kind.equals("smb") || kind.equals("local"));
        Instrumentation ins = InstrumentationRegistry.getInstrumentation();
        Context context = ins.getTargetContext();
        App app = App.get(context);
        Uri tree = DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents",FixtureGrantTest.ID);
        String key = OfflineAlbumTest.existingKey(context,app,kind,tree);
        DeviceUi.foreground();
        Intent launch = new Intent(context,GalleryActivity.class).putExtra("key",key)
            .putExtra("label","验收相册").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try (ActivityScenario<GalleryActivity> screen = ActivityScenario.launch(launch)) {
            await(screen,"Open the first visible image",a -> {
                RecyclerView grid = (RecyclerView)find(a.getWindow().getDecorView(),
                    v -> AppLanguage.text(R.string.pb_reader_photo_grid).equals(v.getContentDescription()));
                if (grid == null || grid.getAdapter().getItemCount() != 192) return false;
                RecyclerView.ViewHolder first = grid.findViewHolderForAdapterPosition(0);
                return first != null && first.itemView.getContentDescription() != null
                    && !AppLanguage.text(R.string.pb_reader_load_photo).contentEquals(first.itemView.getContentDescription())
                    && first.itemView.performClick();
            });
            verifyTouchDelivery(screen,ins);
            Rect bounds = new Rect();
            await(screen,"Decoded photo ready for touch",a -> {
                ZoomImage image = photo(a);
                if (image == null || !a.hasWindowFocus()) return false;
                Drawable d = image.getDrawable();
                if (d == null || Math.max(d.getIntrinsicWidth(),d.getIntrinsicHeight()) <= PhotoRequests.THUMB_SIZE ||
                    !image.getGlobalVisibleRect(bounds)) return false;
                int[] location = new int[2];
                image.getLocationOnScreen(location);
                bounds.set(location[0],location[1],location[0]+image.getWidth(),location[1]+image.getHeight());
                return true;
            });
            gesture(ins,bounds,.12f,.38f);
            await(screen,"Pinch-out zoomed the same page",a -> photo(a) != null && photo(a).snapshot()[0] > 1.5f);
            gesture(ins,bounds,.39f,.09f);
            await(screen,"Pinch-in returned the same page to fit",a -> photo(a) != null && photo(a).snapshot()[0] < 1.15f);
        }
    }

    /** On HyperOS a resumed window can still be in a transition that drops injected touches. */
    private static void verifyTouchDelivery(ActivityScenario<GalleryActivity> screen,Instrumentation ins) {
        await(screen,"Viewer tools ready",a -> {
            ZoomImage image=photo(a);
            if(image==null)return false;
            return image.performClick();
        });
        int[] xy=new int[2];
        java.util.concurrent.atomic.AtomicBoolean delivered=new java.util.concurrent.atomic.AtomicBoolean();
        View[] label={null};
        await(screen,"Visible header",a -> {
            // A nested image replaces the album label with its actual parent directory.
            ZoomImage image=photo(a);
            View header=find(a.getWindow().getDecorView(),v->v instanceof ReaderHeader && v.isShown());
            if(!a.hasWindowFocus() || header==null || image==null || image.getContentDescription()==null)return false;
            String filename=image.getContentDescription().toString();
            label[0]=find(header,v -> v.isShown() && v.isLaidOut()
                    && v instanceof android.widget.TextView name && filename.contentEquals(name.getText()));
            if(label[0]==null || label[0].getWidth()==0) return false;
            label[0].getLocationOnScreen(xy);
            xy[0]+=label[0].getWidth()/2;xy[1]+=label[0].getHeight()/2;
            label[0].setOnTouchListener((v,e)->{
                if(e.getActionMasked()==MotionEvent.ACTION_UP) delivered.set(true);
                return true;
            });
            return true;
        });
        long end=SystemClock.uptimeMillis()+4000;
        while(!delivered.get() && SystemClock.uptimeMillis()<end) {
            long down=SystemClock.uptimeMillis();
            touch(ins,down,MotionEvent.ACTION_DOWN,1,xy[0],xy[1],0);
            touch(ins,down,MotionEvent.ACTION_UP,1,xy[0],xy[1],0);
            if(!delivered.get()) SystemClock.sleep(100);
        }
        screen.onActivity(a->label[0].setOnTouchListener(null));
        assertTrue("Header did not receive device input",delivered.get());
    }

    private static ZoomImage photo(GalleryActivity a) {
        ViewPager2 pager = (ViewPager2)find(a.getWindow().getDecorView(),v -> v instanceof ViewPager2);
        if (pager == null || !pager.isShown() || pager.getCurrentItem() != 0 || pager.getScrollState() != ViewPager2.SCROLL_STATE_IDLE)
            return null;
        RecyclerView inner=(RecyclerView)pager.getChildAt(0);
        RecyclerView.ViewHolder selected = inner.findViewHolderForAdapterPosition(0);
        return selected == null ? null : (ZoomImage)find(selected.itemView,v -> v instanceof ZoomImage);
    }
    private static View find(View root,Predicate<View> match) {
        if (match.test(root)) return root;
        if (root instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)root;
            for (int i=0;i<group.getChildCount();i++) {
                View result=find(group.getChildAt(i),match);
                if (result != null) return result;
            }
        }
        return null;
    }
    private static void await(ActivityScenario<GalleryActivity> screen,String message,Predicate<GalleryActivity> condition) {
        long end = SystemClock.uptimeMillis()+12000;
        boolean[] result={false};
        while (SystemClock.uptimeMillis()<end) {
            screen.onActivity(a -> result[0]=condition.test(a));
            if (result[0]) return;
            SystemClock.sleep(30);
        }
        fail(message);
    }
    private static void gesture(Instrumentation ins,Rect bounds,float start,float end) {
        int span = Math.min(bounds.width(),bounds.height());
        float x=bounds.exactCenterX(), y=bounds.exactCenterY();
        long down = SystemClock.uptimeMillis();
        touch(ins,down,MotionEvent.ACTION_DOWN,1,x,y,span*start);
        SystemClock.sleep(24);
        touch(ins,down,MotionEvent.ACTION_POINTER_DOWN | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),2,x,y,span*start);
        for (int step=1;step<=18;step++) {
            SystemClock.sleep(16);
            touch(ins,down,MotionEvent.ACTION_MOVE,2,x,y,span*(start+(end-start)*step/18f));
        }
        touch(ins,down,MotionEvent.ACTION_POINTER_UP | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT),2,x,y,span*end);
        touch(ins,down,MotionEvent.ACTION_UP,1,x,y,span*end);
        SystemClock.sleep(120);
    }
    private static void touch(Instrumentation ins,long down,int action,int count,float x,float y,float radius) {
        MotionEvent.PointerProperties[] pointers=new MotionEvent.PointerProperties[count];
        MotionEvent.PointerCoords[] coords=new MotionEvent.PointerCoords[count];
        for (int i=0;i<count;i++) {
            MotionEvent.PointerProperties p=new MotionEvent.PointerProperties();
            p.id=i; p.toolType=MotionEvent.TOOL_TYPE_FINGER; pointers[i]=p;
            MotionEvent.PointerCoords c=new MotionEvent.PointerCoords();
            c.x=x+(i==0 ? -radius : radius); c.y=y; c.pressure=1; c.size=.07f; coords[i]=c;
        }
        MotionEvent event=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,count,pointers,coords,
            0,0,1,1,0,0,InputDevice.SOURCE_TOUCHSCREEN,0);
        try { ins.sendPointerSync(event); } finally { event.recycle(); }
    }
}
