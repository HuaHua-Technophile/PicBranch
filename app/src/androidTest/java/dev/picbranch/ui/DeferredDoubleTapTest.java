package dev.picbranch.ui;

import android.content.Intent;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.Prefs;
import dev.picbranch.ReadingProgress;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

public final class DeferredDoubleTapTest {
    @Rule public final DisplayPrefsRule isolation=new DisplayPrefsRule();

    private static void send(ZoomImage image,long down,long time,int action,float dx){
        MotionEvent event=MotionEvent.obtain(down,time,action,image.getWidth()/2f+dx,image.getHeight()/2f,0);
        try{image.onTouchEvent(event);}finally{event.recycle();}
    }

    private static long doublePress(ZoomImage image){
        image.resetTouchRecognition();
        long now=SystemClock.uptimeMillis();
        send(image,now-100,now-100,MotionEvent.ACTION_DOWN,0);
        send(image,now-100,now-85,MotionEvent.ACTION_UP,0);
        send(image,now,now,MotionEvent.ACTION_DOWN,0);
        return now;
    }

    private static void boundaryTap(ZoomImage image,boolean vertical,boolean crossOnRelease){
        image.resetTouchRecognition();
        long now=SystemClock.uptimeMillis();
        // Two physical pixels apart: well within double tap and drag tolerances, but in different cells.
        for(int i=0;i<4;i++){
            float offset=i<(crossOnRelease?3:2)?-1f:1f;
            float x=vertical?image.getWidth()/2f:image.getWidth()/3f+offset;
            float y=vertical?image.getHeight()/3f+offset:image.getHeight()/2f;
            long down=i<2?now-100:now;
            int action=i%2==0?MotionEvent.ACTION_DOWN:MotionEvent.ACTION_UP;
            MotionEvent event=MotionEvent.obtain(down,down+10*(i%2),action,x,y,0);
            try{image.onTouchEvent(event);}finally{event.recycle();}
        }
    }

    private static void secondFinger(ZoomImage image,long start){
        var positions=new MotionEvent.PointerCoords[]{new MotionEvent.PointerCoords(),new MotionEvent.PointerCoords()};
        var ids=new MotionEvent.PointerProperties[]{new MotionEvent.PointerProperties(),new MotionEvent.PointerProperties()};
        for(int i=0;i<2;i++){
            ids[i].id=i;ids[i].toolType=MotionEvent.TOOL_TYPE_FINGER;
            positions[i].x=image.getWidth()/2f+20*i;
            positions[i].y=image.getHeight()/2f;
            positions[i].pressure=1;
        }
        for(int action:new int[]{MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_POINTER_UP}){
            var event=MotionEvent.obtain(start,start+(action==MotionEvent.ACTION_POINTER_DOWN?4:7),
                    action | (1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),2,ids,positions,0,0,1,1,0,0,
                    android.view.InputDevice.SOURCE_TOUCHSCREEN,0);
            try{image.onTouchEvent(event);}finally{event.recycle();}
        }
    }

    private static Object details(GalleryActivity activity){return dialog(activity,"exifDialog");}

    private static Object dialog(GalleryActivity activity,String name){
        try{
            var field=GalleryActivity.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(activity);
        }catch(ReflectiveOperationException failure){throw new AssertionError(failure);}
    }

    @Test public void favoriteAndDetailsRequireAnUncancelledSecondRelease()throws Exception {
        var context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("dev.picbranch.audit",context.getPackageName());
        int display=DeviceUi.verifiedDisplay();
        String key="tap-confirm-"+UUID.randomUUID(),id="photo";
        var options=new ReaderOptions(context);
        options.put("single","none");
        options.put("double","grid:fffffffff");
        Prefs prefs=new Prefs(context);
        byte[] bytes=UiImageFixture.png(0xff468071,360,240);
        UiImageFixture.install(context,key,new AtomicReference<>(bytes));
        try(Index index=new Index(context)){
            try{
                index.scan(key,new Source(){
                    public String root(){return "root";}
                    public void list(String path,Sink sink,Cancel cancel)throws java.io.IOException{
                        sink.accept(new Entry(id,"photo.png","image/png",false,bytes.length,1));
                    }
                    public InputStream open(String path){return new java.io.ByteArrayInputStream(bytes);}
                    public void close(){}
                },()->{},()->{});
                DeviceUi.foreground();
                try(var screen=ActivityScenario.<GalleryActivity>launch(new Intent(context,GalleryActivity.class)
                        .putExtra("key",key).putExtra("openId",id).putExtra("label","Tap")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
                    GalleryDeviceTest.waitFor(screen,a->{
                        var mark=new ReadingProgress(context).get(key);
                        return a.hasWindowFocus() && mark!=null && id.equals(mark.id)
                                && GalleryDeviceTest.readerImage(a)!=null;
                    });
                    screen.onActivity(a->{
                        ZoomImage image=GalleryDeviceTest.readerImage(a);
                        assertEquals(display,image.getDisplay().getDisplayId());
                        assertTrue(image.hasWindowFocus());
                        options.put("double","grid:-i-f-----");
                        for(boolean release:new boolean[]{false,true}){
                            boundaryTap(image,false,release);
                            assertFalse("Crossed from favorite into none",prefs.marked(key,id));
                            boundaryTap(image,true,release);
                            assertNull("Crossed from info into none",details(a));
                        }
                        options.put("double","grid:fffffffff");
                        boundaryTap(image,false,false);
                        assertFalse("Same action in a different cell",prefs.marked(key,id));
                        long t=doublePress(image);
                        assertFalse(prefs.marked(key,id));
                        send(image,t,t+8,MotionEvent.ACTION_CANCEL,0);
                        assertFalse(prefs.marked(key,id));
                        t=doublePress(image);
                        send(image,t,t+4,MotionEvent.ACTION_MOVE,ViewConfiguration.get(a).getScaledTouchSlop()+2);
                        send(image,t,t+8,MotionEvent.ACTION_UP,0);
                        assertFalse(prefs.marked(key,id));
                        t=doublePress(image);
                        secondFinger(image,t);
                        send(image,t,t+10,MotionEvent.ACTION_UP,0);
                        assertFalse(prefs.marked(key,id));
                        t=doublePress(image);
                        send(image,t,t+ViewConfiguration.getLongPressTimeout()+2,MotionEvent.ACTION_UP,0);
                        assertFalse(prefs.marked(key,id));
                        t=doublePress(image);
                        assertFalse(prefs.marked(key,id));
                        send(image,t,t+10,MotionEvent.ACTION_UP,0);
                        assertTrue(prefs.marked(key,id));
                        options.put("double","grid:----d----");
                        t=doublePress(image);
                        assertNull(dialog(a,"deleteDialog"));
                        send(image,t,t+12,MotionEvent.ACTION_CANCEL,0);
                        assertNull(dialog(a,"deleteDialog"));
                        t=doublePress(image);
                        send(image,t,t+12,MotionEvent.ACTION_UP,0);
                        var confirmation=(android.app.AlertDialog)dialog(a,"deleteDialog");
                        assertTrue(confirmation.isShowing());
                        assertTrue(((android.widget.TextView)confirmation.findViewById(android.R.id.message))
                                .getText().toString().contains("photo.png"));
                        confirmation.cancel();
                        assertFalse(confirmation.isShowing());
                        assertTrue(prefs.marked(key,id));
                        options.put("double","grid:iiiiiiiii");
                        t=doublePress(image);
                        assertNull(details(a));
                        send(image,t,t+12,MotionEvent.ACTION_CANCEL,0);
                        assertNull(details(a));
                        t=doublePress(image);
                        assertNull(details(a));
                        send(image,t,t+12,MotionEvent.ACTION_UP,0);
                        assertNotNull(details(a));
                    });
                }
            }finally{
                prefs.mark(key,id,false);
                new ReadingProgress(context).clear(key);
                index.clear(key);
            }
        }
    }
}
