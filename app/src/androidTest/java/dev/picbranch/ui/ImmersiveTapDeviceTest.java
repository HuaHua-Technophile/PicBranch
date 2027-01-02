package dev.picbranch.ui;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.ViewTreeObserver;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.ReadingProgress;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion=29)
public final class ImmersiveTapDeviceTest {
    @Rule public final DisplayPrefsRule previous=new DisplayPrefsRule();
    private record Turn(long pageMs,long pixelsMs) {}

    @Test public void gridCanMixSequentialAndRandomTurnsWithoutChangingTheMode()throws Exception{
        try(Fixture photos=new Fixture("grid:---pnq---")){
            ReaderOptions options=new ReaderOptions(photos.context);
            options.put("double","none");
            try(var reader=photos.open()){
                ready(reader);
                for(int i=1;i<=2;i++){
                    int target=i;
                    tapCurrent(reader,.5f);
                    GalleryDeviceTest.waitFor(reader,a->GalleryDeviceTest.pager(a).getCurrentItem()==target);
                    ready(reader);
                    assertTrue(options.random());
                }
                tapCurrent(reader,.15f);
                GalleryDeviceTest.waitFor(reader,a->GalleryDeviceTest.pager(a).getCurrentItem()==1);
                assertTrue(options.random());
                options.put("random",false);
                options.put("single","grid:---vnq---");
                reader.onActivity(a->GalleryDeviceTest.pager(a).setCurrentItem(8,false));
                GalleryDeviceTest.waitFor(reader,a->GalleryDeviceTest.pager(a).getCurrentItem()==8
                        && GalleryDeviceTest.readerImage(a)!=null && GalleryDeviceTest.readerImage(a).getDrawable()!=null);
                tapCurrent(reader,.85f);
                GalleryDeviceTest.waitFor(reader,a->GalleryDeviceTest.pager(a).getCurrentItem()<8);
                ready(reader);
                SystemClock.sleep(150);
                tapCurrent(reader,.15f);
                GalleryDeviceTest.waitFor(reader,a->GalleryDeviceTest.pager(a).getCurrentItem()==8);
                assertFalse(options.random());
            }
        }
    }

    @Test public void landscapeTurnRestoresZoomAndNeverWritesImageRotation()throws Exception{
        try(Fixture photos=new Fixture("sides")){
            ReaderOptions options=new ReaderOptions(photos.context);
            options.put("landscapeTurn",1);
            try(var reader=photos.open()){
                ready(reader);
                GalleryDeviceTest.waitFor(reader,a->turn(a)==270);
                reader.onActivity(a->GalleryDeviceTest.readerImage(a).restore(new float[]{2f,0,0}));
                reader.recreate();
                GalleryDeviceTest.waitFor(reader,a->turn(a)==270 && GalleryDeviceTest.readerImage(a).snapshot()[0]>1.9f);
                options.put("landscapeTurn",2);
                reader.recreate();
                GalleryDeviceTest.waitFor(reader,a->turn(a)==90);
                options.put("landscapeTurn",0);
                reader.recreate();
                GalleryDeviceTest.waitFor(reader,a->turn(a)==0);
                assertEquals(0,new dev.picbranch.Prefs(photos.context).rotation(photos.key,"photo-0"));
            }
        }
    }

    private static int turn(GalleryActivity activity){
        ZoomImage image=GalleryDeviceTest.readerImage(activity);
        if(image==null || image.getDrawable()==null)return -1;
        try{
            var angle=ZoomImage.class.getDeclaredField("angle");
            angle.setAccessible(true);
            return angle.getInt(image);
        }catch(ReflectiveOperationException error){throw new AssertionError(error);}
    }

    @Test public void immersivePageTapStartsTheTurnAsSoonAsTheFingerLifts()throws Exception{
        boolean fast=Boolean.parseBoolean(InstrumentationRegistry.getArguments().getString("requireFast","true"));
        try(Fixture photos=new Fixture("sides");ActivityScenario<GalleryActivity> reader=photos.open()){
            ready(reader);
            Turn immersive=measureTurn(reader,true,fast);
            ready(reader);
            reader.onActivity(a->assertTrue(GalleryDeviceTest.readerImage(a).performClick()));
            Turn pageKey=measureTurn(reader,false,true);
            android.util.Log.i("ImmersiveTapTiming","immersionUpToTurnMs="+immersive.pageMs()
                    +" immersionUpToPixelsMs="+immersive.pixelsMs()+" pageKeyToTurnMs="+pageKey.pageMs()
                    +" pageKeyToPixelsMs="+pageKey.pixelsMs()+" doubleTapTimeoutMs="+ViewConfiguration.getDoubleTapTimeout());
        }
    }

    @Test public void centerAndExplicitFullPageConflictsStillRecognizeDoubleZoom()throws Exception{
        for(String single:new String[]{"sides","next"}){
            try(Fixture photos=new Fixture(single);ActivityScenario<GalleryActivity> reader=photos.open()){
                ready(reader);
                ZoomImage[] image={null};
                int[] index={0};
                reader.onActivity(a->{image[0]=GalleryDeviceTest.readerImage(a);index[0]=GalleryDeviceTest.pager(a).getCurrentItem();});
                tap(reader,image[0],.50f,MotionEvent.ACTION_UP);
                SystemClock.sleep(65);
                tap(reader,image[0],.50f,MotionEvent.ACTION_UP);
                reader.onActivity(a->{
                    assertEquals("A double-tap zoom keeps its photo",index[0],GalleryDeviceTest.pager(a).getCurrentItem());
                    assertTrue("Double-tap retained its zoom action",image[0].snapshot()[0]>1.1f);
                });
            }
        }
    }

    @Test public void aCancelledSideTapDoesNotTurnThePage()throws Exception{
        try(Fixture photos=new Fixture("sides");ActivityScenario<GalleryActivity> reader=photos.open()){
            ready(reader);
            int[] index={0};
            ZoomImage[] image={null};
            reader.onActivity(a->{index[0]=GalleryDeviceTest.pager(a).getCurrentItem();image[0]=GalleryDeviceTest.readerImage(a);});
            tap(reader,image[0],.85f,MotionEvent.ACTION_CANCEL);
            long down=SystemClock.uptimeMillis();
            reader.onActivity(a->{
                motion(image[0],down,MotionEvent.ACTION_DOWN,.85f);
                image[0].resetTouchRecognition();
                motion(image[0],down,MotionEvent.ACTION_UP,.15f);
            });
            SystemClock.sleep(ViewConfiguration.getDoubleTapTimeout()+30);
            reader.onActivity(a->assertEquals(index[0],GalleryDeviceTest.pager(a).getCurrentItem()));
        }
    }

    private static void tapCurrent(ActivityScenario<GalleryActivity> reader,float x){
        reader.onActivity(a->{
            ZoomImage image=GalleryDeviceTest.readerImage(a);
            long now=SystemClock.uptimeMillis();
            motion(image,now,MotionEvent.ACTION_DOWN,x);
            motion(image,now,MotionEvent.ACTION_UP,x);
        });
    }

    private static void ready(ActivityScenario<GalleryActivity> reader){
        GalleryDeviceTest.waitFor(reader,a->GalleryDeviceTest.readerImage(a)!=null
                && GalleryDeviceTest.readerImage(a).getDrawable()!=null);
    }

    private static void tap(ActivityScenario<GalleryActivity> reader,ZoomImage image,float x,int ending){
        long down=SystemClock.uptimeMillis();
        reader.onActivity(a->motion(image,down,MotionEvent.ACTION_DOWN,x));
        SystemClock.sleep(45);
        reader.onActivity(a->motion(image,down,ending,x));
    }

    private static void motion(ZoomImage image,long down,int action,float x){
        MotionEvent e=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,image.getWidth()*x,image.getHeight()*.5f,0);
        try{assertTrue(image.dispatchTouchEvent(e));}finally{e.recycle();}
    }

    private static Turn measureTurn(ActivityScenario<GalleryActivity> reader,boolean immersive,boolean fast)throws Exception{
        long[] start={0},duration={-1},pixels={-1};
        int[] before={0};
        ZoomImage[] image={null};
        CountDownLatch changed=new CountDownLatch(1),drawn=new CountDownLatch(1);
        ViewTreeObserver.OnPreDrawListener[] frames={null};
        ViewPager2.OnPageChangeCallback callback=new ViewPager2.OnPageChangeCallback(){
            @Override public void onPageSelected(int position){
                if(position==before[0] || start[0]==0 || duration[0]>=0)return;
                duration[0]=TimeUnit.NANOSECONDS.toMillis(SystemClock.elapsedRealtimeNanos()-start[0]);
                changed.countDown();
            }
        };
        reader.onActivity(a->{
            ViewPager2 pager=GalleryDeviceTest.pager(a);
            before[0]=pager.getCurrentItem();
            image[0]=GalleryDeviceTest.readerImage(a);
            pager.registerOnPageChangeCallback(callback);
            frames[0]=()->{
                if(duration[0]<0 || pixels[0]>=0)return true;
                var list=(RecyclerView)pager.getChildAt(0);
                var holder=list.findViewHolderForAdapterPosition(pager.getCurrentItem());
                ZoomImage visible=GalleryDeviceTest.readerImage(a);
                if(holder!=null && visible!=null && visible.getParent()==holder.itemView && visible.getDrawable()!=null){
                    pixels[0]=TimeUnit.NANOSECONDS.toMillis(SystemClock.elapsedRealtimeNanos()-start[0]);
                    drawn.countDown();
                }
                return true;
            };
            pager.getViewTreeObserver().addOnPreDrawListener(frames[0]);
        });
        long down=SystemClock.uptimeMillis();
        if(immersive){
            reader.onActivity(a->motion(image[0],down,MotionEvent.ACTION_DOWN,.85f));
            SystemClock.sleep(45);
        }
        try{
            reader.onActivity(a->{
                ViewPager2 pager=GalleryDeviceTest.pager(a);
                start[0]=SystemClock.elapsedRealtimeNanos();
                if(immersive)motion(image[0],down,MotionEvent.ACTION_UP,.85f);
                else GalleryDeviceTest.pageKey(a,1);
                if(fast)assertNotEquals("The same event starts the turn",before[0],pager.getCurrentItem());
                else assertEquals("The baseline still waits after UP",before[0],pager.getCurrentItem());
            });
            assertTrue("A photo turn appeared",changed.await(3,TimeUnit.SECONDS));
            assertTrue("The destination photo reached a draw frame",drawn.await(3,TimeUnit.SECONDS));
            if(!fast)assertTrue("The baseline waits for the double-tap decision",duration[0]>=100);
            return new Turn(duration[0],pixels[0]);
        }finally{reader.onActivity(a->{
            ViewPager2 pager=GalleryDeviceTest.pager(a);
            pager.unregisterOnPageChangeCallback(callback);
            pager.getViewTreeObserver().removeOnPreDrawListener(frames[0]);
        });}
    }


    private static final class Fixture implements AutoCloseable {
        final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        final String key="immersive-tap-fixture."+UUID.randomUUID();
        final Index index=new Index(context);
        final ReadingProgress reading=new ReadingProgress(context);

        Fixture(String single)throws Exception{
            ReaderOptions reader=new ReaderOptions(context);
            reader.put("transition","none");
            reader.put("single",single);
            reader.put("double","zoom");
            reader.put("random",true);
            reader.put("film",false);
            reader.put("seek",true);
            byte[] data=UiImageFixture.png(0xff526785,640,480);
            UiImageFixture.install(context,key,new AtomicReference<>(data));
            index.scan(key,new Source(){
                public String root(){return "";}
                public void list(String dir,Sink sink,Cancel cancel)throws java.io.IOException{
                    for(int i=0;i<9;i++)sink.accept(new Entry("photo-"+i,"photo-"+i+".png","image/png",false,data.length,1));
                }
                public InputStream open(String id){throw new AssertionError("Fixture supplies photo contents");}
                public void close(){}
            },()->{},()->{});
        }

        ActivityScenario<GalleryActivity> open()throws Exception{
            DeviceUi.foreground();
            return ActivityScenario.launch(new Intent(context,GalleryActivity.class)
                    .putExtra("key",key).putExtra("label","Tap fixture").putExtra("openId","photo-0")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }

        @Override public void close(){
            reading.clear(key);
            index.clear(key);
            index.close();
        }
    }
}
