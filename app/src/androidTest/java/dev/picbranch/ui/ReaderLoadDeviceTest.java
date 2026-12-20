package dev.picbranch.ui;

import dev.picbranch.AppLanguage;
import dev.picbranch.R;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.HistoryTestData;
import dev.picbranch.ReadingProgress;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion=29)
public final class ReaderLoadDeviceTest {
    @Rule public final DisplayPrefsRule prefs=new DisplayPrefsRule();
    private final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final String key="reader-feedback."+UUID.randomUUID();

    @Test public void staleNonemptyPageCanRetryWithoutCatalogChange()throws Exception{
        DeviceUi.foreground();
        byte[] data=UiImageFixture.png(0xff38617e,200,240);
        UiImageFixture.install(context,key,()->new ByteArrayInputStream(data));
        try(Index index=new Index(context)){
            seed(index,2,data.length);
            Intent launch=intent();
            launch.removeExtra("openId");
            try(ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(launch)){
                GalleryDeviceTest.waitFor(screen,a->{
                    var grid=GalleryDeviceTest.grid(a);
                    var state=dev.picbranch.App.get(context).catalog().state(key);
                    return state!=null && !state.scanning && a.hasWindowFocus()
                            && grid!=null && grid.getAdapter().getItemCount()==2;
                });
                var catalog=dev.picbranch.App.get(context).catalog();
                long revision=catalog.state(key).revision;
                screen.onActivity(a->{
                    // Inject a page from the previous order after the index has already settled.
                    // The actual position lookup and the retry both use the unmodified index.
                    try{
                        var rowsField=GalleryActivity.class.getDeclaredField("rows");
                        rowsField.setAccessible(true);
                        PageWindow rows=(PageWindow)rowsField.get(a);
                        rows.replace(2,0,java.util.List.of(
                                new Entry("stale-1","wrong1.png","image/png",false,data.length,1),
                                new Entry("stale-2","wrong2.png","image/png",false,data.length,2)));
                        var id=GalleryActivity.class.getDeclaredField("requestedId");
                        id.setAccessible(true);
                        id.set(a,"photo-1");
                        for(String method:new String[]{"refreshChrome","findRequested"}){
                            var action=GalleryActivity.class.getDeclaredMethod(method);
                            action.setAccessible(true);
                            action.invoke(a);
                        }
                    }catch(ReflectiveOperationException failure){throw new AssertionError(failure);}
                });
                String retry=AppLanguage.text(R.string.pb_reader_retry_photo);
                GalleryDeviceTest.waitFor(screen,a->control(a,retry)!=null);
                screen.onActivity(a->{
                    assertFalse(loaded(a,"wrong1.png") || loaded(a,"wrong2.png"));
                    assertTrue(control(a,retry).performClick());
                });
                GalleryDeviceTest.waitFor(screen,a->loaded(a,"样片 1.png") && control(a,retry)==null);
                assertEquals(revision,catalog.state(key).revision);
            }finally{clear(index,2);}
        }
    }

    @Test public void delayedSourceShowsFeedbackAndRetryStaysAboveOpenTools()throws Exception{
        DeviceUi.foreground();
        ReaderOptions reader=new ReaderOptions(context);
        reader.put("film",true);
        reader.put("seek",true);
        byte[] data=UiImageFixture.png(0xff418267,240,200);
        CountDownLatch unblock=new CountDownLatch(1);
        AtomicBoolean recovered=new AtomicBoolean();
        UiImageFixture.install(context,key,()->{
            if(recovered.get())return new ByteArrayInputStream(data);
            try{unblock.await(8,TimeUnit.SECONDS);}
            catch(InterruptedException stop){Thread.currentThread().interrupt();}
            throw new IOException("offline test fixture");
        });
        try(Index index=new Index(context)){
            seed(index,1,data.length);
            try(ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(intent())){
                GalleryDeviceTest.waitFor(screen,a->control(a,AppLanguage.text(R.string.pb_reader_photo_loading))!=null);
                screen.onActivity(a->{
                    View loading=control(a,AppLanguage.text(R.string.pb_reader_photo_loading));
                    assertEquals(loading.getResources().getDisplayMetrics().density,loading.getElevation(),.01f);
                    assertTrue(GalleryDeviceTest.readerImage(a).performClick());
                });
                unblock.countDown();
                GalleryDeviceTest.waitFor(screen,a->control(a,AppLanguage.text(R.string.pb_reader_retry_photo))!=null
                        && control(a,AppLanguage.text(R.string.pb_reader_send))!=null);
                int[] originalHeight={0};
                screen.onActivity(a->{
                    View content=readerContent(a);
                    originalHeight[0]=content.getLayoutParams().height;
                    resizeReader(a,Math.round(335*a.getResources().getDisplayMetrics().density));
                });
                GalleryDeviceTest.waitFor(screen,a->{
                    int maximum=Math.round(335*a.getResources().getDisplayMetrics().density);
                    View retry=control(a,AppLanguage.text(R.string.pb_reader_retry_photo)),send=control(a,AppLanguage.text(R.string.pb_reader_send));
                    if(readerContent(a).getHeight()>maximum || retry==null || send==null)return false;
                    View navigation=(View)find(a.getWindow().getDecorView(),v->v instanceof ReaderPageControls).getParent();
                    android.graphics.Rect retryBounds=new android.graphics.Rect(),barBounds=new android.graphics.Rect();
                    return retry.getGlobalVisibleRect(retryBounds) && navigation.getGlobalVisibleRect(barBounds)
                            && retryBounds.bottom<=barBounds.top;
                });
                screen.onActivity(a->resizeReader(a,originalHeight[0]));
                long pressed=SystemClock.uptimeMillis();
                screen.onActivity(a->sendTouch(a,pressed,MotionEvent.ACTION_DOWN));
                GalleryDeviceTest.waitFor(screen,a->control(a,AppLanguage.text(R.string.pb_reader_retry_photo))==null);
                screen.onActivity(a->sendTouch(a,pressed,MotionEvent.ACTION_CANCEL));
                GalleryDeviceTest.waitFor(screen,a->control(a,AppLanguage.text(R.string.pb_reader_retry_photo))!=null);
                screen.onActivity(a->{
                    View retry=control(a,AppLanguage.text(R.string.pb_reader_retry_photo));
                    assertEquals(retry.getResources().getDisplayMetrics().density,retry.getElevation(),.01f);
                    android.graphics.Rect retryBounds=new android.graphics.Rect();
                    assertTrue(retry.getGlobalVisibleRect(retryBounds));
                    int height=a.getWindow().getDecorView().getHeight();
                    assertTrue("重试显示在图片区域中央",Math.abs(retryBounds.centerY()-height/2)<height/5);
                    assertTrue(retryBounds.height()>=Math.round(48*a.getResources().getDisplayMetrics().density));
                    recovered.set(true);
                    assertTrue(retry.performClick());
                });
                GalleryDeviceTest.waitFor(screen,a->loaded(a,"样片 1.png")
                        && control(a,AppLanguage.text(R.string.pb_reader_retry_photo))==null && control(a,AppLanguage.text(R.string.pb_reader_photo_loading))==null);
            }finally{unblock.countDown();clear(index,1);}
        }
    }

    @Test public void shuffleKeepsTheOutgoingPhotoWhileTheTargetIsLoadingAndCanRetry()throws Exception{
        DeviceUi.foreground();
        ReaderOptions reader=new ReaderOptions(context);
        reader.put("random",true);
        reader.put("flow","pages");
        reader.put("transition","slide");
        byte[] first=UiImageFixture.png(0xff418267,240,200);
        byte[] second=UiImageFixture.png(0xff834267,240,200);
        CountDownLatch unblock=new CountDownLatch(1);
        AtomicBoolean recovered=new AtomicBoolean();
        UiImageFixture.install(context,key,id->{
            if(id.equals("photo-1"))return new ByteArrayInputStream(first);
            if(recovered.get())return new ByteArrayInputStream(second);
            try{unblock.await(8,TimeUnit.SECONDS);}
            catch(InterruptedException stop){Thread.currentThread().interrupt();}
            throw new IOException("offline test fixture");
        });
        try(Index index=new Index(context)){
            seed(index,2,first.length);
            try(ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(intent())){
                GalleryDeviceTest.waitFor(screen,a->loaded(a,"样片 1.png") && a.hasWindowFocus());
                screen.onActivity(a->assertTrue(GalleryDeviceTest.readerImage(a).performClick()));
                GalleryDeviceTest.waitFor(screen,a->{
                    View send=control(a,AppLanguage.text(R.string.pb_reader_send));
                    return send!=null && a.hasWindowFocus();
                });
                screen.onActivity(a->GalleryDeviceTest.pageKey(a,1));
                GalleryDeviceTest.waitFor(screen,a->control(a,AppLanguage.text(R.string.pb_reader_photo_loading))!=null);
                screen.onActivity(a->{
                    assertTrue(loaded(a,"样片 1.png"));
                    assertEquals("photo-1",new ReadingProgress(context).get(key).id);
                });
                unblock.countDown();
                GalleryDeviceTest.waitFor(screen,a->control(a,AppLanguage.text(R.string.pb_reader_retry_photo))!=null);
                screen.onActivity(a->{
                    assertFalse(loaded(a,"样片 1.png"));
                    recovered.set(true);
                    assertTrue(control(a,AppLanguage.text(R.string.pb_reader_retry_photo)).performClick());
                });
                GalleryDeviceTest.waitFor(screen,a->{
                    ReadingProgress.Mark mark=new ReadingProgress(context).get(key);
                    return loaded(a,"样片 2.png") && mark!=null && "photo-2".equals(mark.id);
                });
            }finally{unblock.countDown();clear(index,2);}
        }
    }

    @Test public void deletePressCannotOperateOnAnImageSelectedBeforeRelease()throws Exception{
        DeviceUi.foreground();
        byte[] data=UiImageFixture.png(0xff38617e,200,240);
        UiImageFixture.install(context,key,()->new ByteArrayInputStream(data));
        try(Index index=new Index(context)){
            seed(index,2,data.length);
            try(ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(intent())){
                GalleryDeviceTest.waitFor(screen,a->loaded(a,"样片 1.png") && GalleryDeviceTest.readerImage(a)!=null);
                screen.onActivity(a->assertTrue(GalleryDeviceTest.readerImage(a).performClick()));
                GalleryDeviceTest.waitFor(screen,a->control(a,AppLanguage.text(R.string.pb_reader_delete))!=null);
                long down=SystemClock.uptimeMillis();
                screen.onActivity(a->{
                    deleteTouch(a,down,MotionEvent.ACTION_DOWN);
                    GalleryDeviceTest.pager(a).setCurrentItem(1,false);
                });
                GalleryDeviceTest.waitFor(screen,a->loaded(a,"样片 2.png"));
                screen.onActivity(a->deleteTouch(a,down,MotionEvent.ACTION_UP));
                SystemClock.sleep(180);
                screen.onActivity(a->{
                    assertNull(dialogText(AppLanguage.text(R.string.pb_reader_delete_title)));
                    assertTrue(control(a,AppLanguage.text(R.string.pb_reader_delete)).performClick());
                });
                GalleryDeviceTest.waitFor(screen,a->dialogText(AppLanguage.text(R.string.pb_reader_delete_title))!=null);
                screen.onActivity(a->assertTrue(dialogText(AppLanguage.text(R.string.pb_action_cancel)).performClick()));
                GalleryDeviceTest.waitFor(screen,a->dialogText(AppLanguage.text(R.string.pb_reader_delete_title))==null);
            }finally{clear(index,2);}
        }
    }

    private static void deleteTouch(GalleryActivity activity,long down,int action){
        View button=control(activity,AppLanguage.text(R.string.pb_reader_delete));
        MotionEvent event=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,
                button.getWidth()/2f,button.getHeight()/2f,0);
        try{assertTrue(button.dispatchTouchEvent(event));}finally{event.recycle();}
    }

    private Intent intent(){
        return new Intent(context,GalleryActivity.class).putExtra("key",key).putExtra("label","样片画册")
                .putExtra("openId","photo-1").putExtra("fromExplorer",true);
    }

    private void clear(Index index,int count){
        index.clear(key);
        new ReadingProgress(context).clear(key);
        for(int i=1;i<=count;i++)HistoryTestData.removeVisit(context,key,"photo-"+i);
    }

    private static void sendTouch(GalleryActivity a,long pressed,int action){
        View photo=find(a.getWindow().getDecorView(),v->v instanceof ZoomImage && v.isShown());
        assertNotNull(photo);
        MotionEvent touch=MotionEvent.obtain(pressed,SystemClock.uptimeMillis(),action,photo.getWidth()*.2f,photo.getHeight()*.4f,0);
        try{photo.dispatchTouchEvent(touch);}finally{touch.recycle();}
    }

    private static View readerContent(GalleryActivity a){
        return ((ViewGroup)a.findViewById(android.R.id.content)).getChildAt(0);
    }

    private static void resizeReader(GalleryActivity a,int height){
        View content=readerContent(a);
        ViewGroup.LayoutParams size=content.getLayoutParams();
        size.height=height;
        content.setLayoutParams(size);
    }

    private void seed(Index index,int count,int bytes)throws IOException{
        index.scan(key,new Source(){
            @Override public String root(){return "root";}
            @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                for(int i=1;i<=count;i++)sink.accept(new Entry("photo-"+i,"样片 "+i+".png","image/png",false,bytes,i));
            }
            @Override public InputStream open(String id)throws IOException{throw new IOException("fixture loads through Glide");}
            @Override public void close(){}
        },()->{},()->{});
    }

    private static boolean loaded(GalleryActivity a,String name){
        return find(a.getWindow().getDecorView(),v->v instanceof ZoomImage image && image.getDrawable()!=null
                && name.contentEquals(String.valueOf(v.getContentDescription())) && v.isShown())!=null;
    }

    private static View control(GalleryActivity a,String name){
        return find(a.getWindow().getDecorView(),v->v.isShown() && (name.contentEquals(String.valueOf(v.getContentDescription()))
                || v instanceof TextView text && name.contentEquals(text.getText())));
    }

    private static View dialogText(String name){
        for(View root:WindowInspector.getGlobalWindowViews()){
            View row=find(root,v->v.isShown() && v instanceof TextView text && name.contentEquals(text.getText()));
            if(row!=null)return row;
        }
        return null;
    }

    private static View find(View view,Predicate<View> test){
        if(test.test(view))return view;
        if(view instanceof ViewGroup group){
            for(int i=0;i<group.getChildCount();i++){
                View found=find(group.getChildAt(i),test);
                if(found!=null)return found;
            }
        }
        return null;
    }
}
