package dev.picbranch.ui;

import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.AppLanguage;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.R;
import dev.picbranch.ReadingProgress;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.*;

/** Exercises real catalogue paging and Glide with an isolated source of known latency. */
@SdkSuppress(minSdkVersion=29)
public final class ShufflePrefetchDeviceTest {
    @Rule public final DisplayPrefsRule previous=new DisplayPrefsRule();
    private static final int ITEMS=1025;

    @Test public void upcomingRandomPhotoStartsReadingBeforeTheTap() throws Exception {
        var instrument=InstrumentationRegistry.getInstrumentation();
        Context context=instrument.getTargetContext();
        boolean requireWarm=Boolean.parseBoolean(InstrumentationRegistry.getArguments().getString("requireWarm","true"));
        String key="shuffle-prefetch-fixture."+UUID.randomUUID();
        ReaderOptions options=new ReaderOptions(context);
        options.put("random",true);
        options.put("transition","none");
        options.put("film",false);
        options.put("seek",false);
        byte[] data=UiImageFixture.png(0xff437d8d,1024,768);
        var firstRead=new ConcurrentHashMap<String,Long>();
        UiImageFixture.install(context,key,id->{
            firstRead.putIfAbsent(id,SystemClock.elapsedRealtimeNanos());
            SystemClock.sleep(100);
            return new ByteArrayInputStream(data);
        });
        ReadingProgress marks=new ReadingProgress(context);
        try(Index index=new Index(context)){
            index.scan(key,new Source(){
                public String root(){return "";}
                public void list(String folder,Sink sink,Cancel cancel)throws java.io.IOException{
                    for(int i=0;i<ITEMS;i++)sink.accept(new Entry("photo-"+i,"photo-"+i+".png","image/png",false,data.length,1));
                }
                public InputStream open(String id){throw new AssertionError("The private fixture supplies contents");}
                public void close(){}
            },()->{},()->{});
            DeviceUi.foreground();
            Intent launch=new Intent(context,GalleryActivity.class).putExtra("key",key)
                    .putExtra("label","Shuffle fixture").putExtra("openId","photo-0").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try(ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(launch)){
                GalleryDeviceTest.waitFor(screen,a->marks.get(key)!=null && GalleryDeviceTest.readerImage(a)!=null
                        && GalleryDeviceTest.readerImage(a).getDrawable()!=null);
                screen.onActivity(a->assertTrue(GalleryDeviceTest.readerImage(a).performClick()));
                Set<String> seen=new HashSet<>();
                seen.add("photo-0");
                ArrayList<Long> times=new ArrayList<>();
                int warmed=0;
                for(int i=0;i<4;i++){
                    SystemClock.sleep(325);
                    int before=marks.get(key).position;
                    long[] tap={0},painted={0};
                    CountDownLatch visible=new CountDownLatch(1);
                    ViewTreeObserver.OnPreDrawListener[] listener={null};
                    screen.onActivity(a->{
                        View root=a.getWindow().getDecorView();
                        listener[0]=()->{
                            ZoomImage image=GalleryDeviceTest.readerImage(a);
                            if(tap[0]>0 && GalleryDeviceTest.pager(a).getCurrentItem()!=before
                                    && image!=null && image.getDrawable()!=null && image.isShown()){
                                painted[0]=SystemClock.elapsedRealtimeNanos();
                                visible.countDown();
                                root.getViewTreeObserver().removeOnPreDrawListener(listener[0]);
                            }
                            return true;
                        };
                        root.getViewTreeObserver().addOnPreDrawListener(listener[0]);
                        View next=find(root,AppLanguage.text(R.string.pb_settings_next_image));
                        assertNotNull(next);
                        tap[0]=SystemClock.elapsedRealtimeNanos();
                        assertTrue(next.performClick());
                    });
                    assertTrue("The new photo is drawn",visible.await(5,TimeUnit.SECONDS));
                    GalleryDeviceTest.waitFor(screen,a->marks.get(key)!=null && before!=marks.get(key).position);
                    String id=marks.get(key).id;
                    assertTrue("The same photo cannot repeat within the round",seen.add(id));
                    Long readStarted=firstRead.get(id);
                    assertNotNull(readStarted);
                    if(readStarted<tap[0])warmed++;
                    times.add(TimeUnit.NANOSECONDS.toMillis(painted[0]-tap[0]));
                }
                android.util.Log.i("ShuffleLatency","photos="+ITEMS+" holdMs=325 readDelayMs=100"
                        +" prepared="+warmed+"/4 firstImageMs="+times);
                if(requireWarm)assertTrue("At least three selected photos started reading before the taps",warmed>=3);
            }finally{
                marks.clear(key);
                index.clear(key);
            }
        }
    }

    private static View find(View view,String label){
        if(view.isShown() && (label.contentEquals(String.valueOf(view.getContentDescription()))
                || view instanceof TextView title && label.contentEquals(title.getText())))return view;
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){
            View match=find(group.getChildAt(i),label);
            if(match!=null)return match;
        }
        return null;
    }
}
