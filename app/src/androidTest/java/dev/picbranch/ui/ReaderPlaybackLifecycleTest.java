package dev.picbranch.ui;

import android.Manifest;
import android.app.Instrumentation;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.view.ViewGroup;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.App;
import dev.picbranch.HistoryTestData;
import dev.picbranch.Catalog;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.ReadingProgress;
import dev.picbranch.SettingsActivity;
import dev.picbranch.core.Entry;
import dev.picbranch.source.Sources;
import dev.picbranch.source.SystemAlbum;
import java.io.OutputStream;
import java.util.ArrayDeque;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class ReaderPlaybackLifecycleTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test public void anOldHistoryLookupCannotOverrideASelectionThatReturnedToTheSamePhoto()throws Exception{
        DeviceUi.foreground();
        ArrayDeque<Runnable> pending=new ArrayDeque<>();
        PlaybackHost host=new PlaybackHost();
        ReaderPlayback[] playback={null};
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            try{
                screen.onActivity(a->{
                    ReaderOptions options=new ReaderOptions(a);
                    options.put("random",true);
                    options.put("randomBack","history");
                    ReaderPlayback reader=new ReaderPlayback(a,"fixture",null,options,host,pending::add,new RandomReading());
                    playback[0]=reader;
                    reader.foreground(true);
                    reader.focus(true);
                    reader.selected(host.selected(),true);
                    reader.direct(1);
                    reader.selected(host.selected(),true);
                    reader.orderChanged();
                    reader.step(-1,false);
                    assertEquals("历史读取尚未返回",1,pending.size());
                    reader.direct(2);
                    reader.selected(host.selected(),true);
                    reader.direct(1);
                    reader.selected(host.selected(),true);
                });
                pending.remove().run();
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                screen.onActivity(a->{
                    assertEquals("旧的历史读取不能覆盖主动选择",1,host.index());
                    assertEquals(3,host.jumps);
                });
            }finally{if(playback[0]!=null)screen.onActivity(a->playback[0].close());}
        }
    }

    @Test public void slideshowWaitsForTheChosenPhotoAndRestartsTheFullInterval()throws Exception{
        var instrument=InstrumentationRegistry.getInstrumentation();
        PlaybackHost host=new PlaybackHost();
        ReaderPlayback[] playback={null};
        try{
            instrument.runOnMainSync(()->{
                ReaderOptions options=new ReaderOptions(instrument.getTargetContext());
                options.put("seconds",1);
                options.put("slideProgress",true);
                // This clock test supplies the UI lifecycle directly and never opens a window.
                ReaderPlayback reader=new ReaderPlayback(null,"fixture",null,options,host,Runnable::run,new RandomReading());
                playback[0]=reader;
                reader.foreground(true);
                reader.focus(true);
                reader.selected(host.selected(),true);
                reader.toggle();
                reader.selectionStarted();
            });
            SystemClock.sleep(1100);
            instrument.runOnMainSync(()->{
                assertEquals("手动选择期间不得自动换页",0,host.jumps);
                playback[0].direct(1);
            });
            SystemClock.sleep(1100);
            long[] settled={0};
            instrument.runOnMainSync(()->{
                assertEquals("等待新图绘制期间不得换页",1,host.jumps);
                settled[0]=SystemClock.uptimeMillis();
                playback[0].selected(host.selected(),true);
            });
            assertTrue("新图达到间隔后继续播放",host.secondJump.await(2400,TimeUnit.MILLISECONDS));
            instrument.runOnMainSync(()->{
                assertEquals(2,host.index());
                assertTrue("显示后应停留完整一秒",host.lastJump-settled[0]>=1000);
            });
        }finally{if(playback[0]!=null)instrument.runOnMainSync(()->playback[0].close());}
    }

    @Test public void playbackQueueFollowsSelectionOrderAndStopsAtItsLastPhoto() {
        var instrument=InstrumentationRegistry.getInstrumentation();
        instrument.runOnMainSync(()->{
            PlaybackHost host=new PlaybackHost(true);
            ReaderOptions options=new ReaderOptions(instrument.getTargetContext());
            options.put("random",true);
            options.put("slideRandom",true);
            options.put("slideLoop",true);
            options.put("boundary","wrap");
            ReaderPlayback reader=new ReaderPlayback(null,"fixture",null,options,host,Runnable::run,new RandomReading());
            try{
                reader.foreground(true);
                reader.focus(true);
                reader.selected(host.selected(),true);
                reader.toggle();
                assertFalse(reader.canStep(-1));
                reader.step(1,true);
                assertEquals(1,host.index());
                reader.selected(host.selected(),true);
                reader.step(1,true);
                assertEquals(2,host.index());
                reader.selected(host.selected(),true);
                assertFalse(reader.canStep(1));
                reader.step(1,true);
                assertFalse(reader.playing());
                assertEquals(2,host.index());
            }finally{
                reader.close();
            }
        });
    }

    @Test @SdkSuppress(minSdkVersion=34)
    public void resumingTheSameSystemReaderKeepsThePhotoZoomAndPan()throws Exception{
        DeviceUi.foreground();
        Instrumentation instrument=InstrumentationRegistry.getInstrumentation();
        Context context=instrument.getTargetContext();
        ContentResolver resolver=context.getContentResolver();
        String album="PicBranch-Zoom-"+UUID.randomUUID();
        ContentValues values=new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME,"zoom.png");
        values.put(MediaStore.MediaColumns.MIME_TYPE,"image/png");
        values.put(MediaStore.MediaColumns.RELATIVE_PATH,"Pictures/"+album+"/");
        values.put(MediaStore.MediaColumns.IS_PENDING,1);
        Uri photo=resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),values);
        assertNotNull("创建专用系统相册样片",photo);
        String key=null;
        boolean adopted=false;
        try{
            Bitmap bitmap=Bitmap.createBitmap(240,180,Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(0xff287590);
            try(OutputStream out=resolver.openOutputStream(photo)){
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));
            }finally{bitmap.recycle();}
            values.clear();values.put(MediaStore.MediaColumns.IS_PENDING,0);
            resolver.update(photo,values,null,null);
            Sources sources=App.get(context).sources();
            if(sources.libraryAccess()==Sources.LibraryAccess.NONE){
                instrument.getUiAutomation().adoptShellPermissionIdentity(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
                adopted=true;
            }
            for(SystemAlbum candidate:sources.systemAlbums())if(album.equals(candidate.label())){key=candidate.key;break;}
            assertNotNull("样片出现在系统相册索引中",key);
            Intent intent=new Intent(context,GalleryActivity.class).putExtra("key",key).putExtra("label",album)
                    .putExtra("openId",photo.toString()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try(ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(intent)){
                GalleryActivity[] original={null};
                float[][] zoom={null};
                GalleryDeviceTest.waitFor(screen,a->currentPhoto(a)!=null);
                screen.onActivity(a->{
                    original[0]=a;
                    ZoomImage image=currentPhoto(a);
                    assertNotNull(image);
                    image.restore(new float[]{2.5f,.12f,.03f});
                    zoom[0]=image.snapshot();
                    assertTrue(Math.abs(zoom[0][1])>.01f);
                });
                screen.moveToState(Lifecycle.State.STARTED);
                screen.moveToState(Lifecycle.State.RESUMED);
                GalleryDeviceTest.waitFor(screen,a->{
                    ZoomImage image=currentPhoto(a);
                    return image!=null && Math.abs(image.snapshot()[0]-zoom[0][0])<.01f;
                });
                screen.onActivity(a->{
                    assertSame("验收的是同一 Activity 前后台恢复",original[0],a);
                    assertArrayEquals("保留同一图片的缩放和平移",zoom[0],currentPhoto(a).snapshot(),.01f);
                });
            }
        }finally{
            if(adopted)instrument.getUiAutomation().dropShellPermissionIdentity();
            if(key!=null){
                new ReadingProgress(context).clear(key);
                HistoryTestData.removeVisit(context,key,photo.toString());
            }
            resolver.delete(photo,null,null);
        }
    }

    private static ZoomImage currentPhoto(GalleryActivity activity){
        ViewPager2 pager=GalleryDeviceTest.pager(activity);
        if(pager==null || !pager.isShown() || pager.getAdapter()==null)return null;
        RecyclerView list=(RecyclerView)pager.getChildAt(0);
        RecyclerView.ViewHolder holder=list.findViewHolderForAdapterPosition(pager.getCurrentItem());
        if(holder!=null && holder.itemView instanceof ViewGroup page && page.getChildAt(0) instanceof ZoomImage image
                && image.isShown() && image.getDrawable()!=null)return image;
        return null;
    }

    private static final class PlaybackHost implements ReaderPlayback.Host {
        private final List<Entry> entries=List.of(new Entry("a","A","image/png",false,1,0),
                new Entry("b","B","image/png",false,1,0),new Entry("c","C","image/png",false,1,0));
        final CountDownLatch secondJump=new CountDownLatch(1);
        private int index,jumps;
        private long lastJump;
        private final boolean queue;
        PlaybackHost(){this(false);}
        PlaybackHost(boolean queue){this.queue=queue;}
        @Override public int index(){return index;}
        @Override public int count(){return entries.size();}
        @Override public Entry selected(){return entries.get(index);}
        @Override public boolean viewing(){return true;}
        @Override public void jump(int target,int direction){
            index=target;
            lastJump=SystemClock.uptimeMillis();
            if(++jumps==2)secondJump.countDown();
        }
        @Override public int position(String id){
            for(int i=0;i<entries.size();i++)if(entries.get(i).id.equals(id))return i;
            return -1;
        }
        @Override public boolean ordered(){return false;}
        @Override public boolean queueOrder(){return queue;}
        @Override public void playbackUi(boolean running,int progress){}
        @Override public Catalog.AlbumTarget adjacentAlbum(int direction){return null;}
        @Override public void openAlbum(Catalog.AlbumTarget album){throw new AssertionError("不应跳转到另一个系统相册");}
    }
}
