package dev.picbranch.ui;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.app.UiAutomation;
import android.view.View;
import android.widget.Switch;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import dev.picbranch.AlbumPresentation;
import dev.picbranch.AppLanguage;
import dev.picbranch.MainActivity;
import dev.picbranch.R;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.HomePhotoId;
import java.util.ArrayList;
import java.util.concurrent.FutureTask;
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

    @Test @SdkSuppress(minSdkVersion=34)
    public void systemAlbumStartsSequentialEveryOpen() throws Exception { systemReader(false); }

    @Test @SdkSuppress(minSdkVersion=34)
    public void systemFeedStartsSequentialEveryOpen() throws Exception { systemReader(true); }

    private void systemReader(boolean feed) throws Exception {
        Instrumentation runner=InstrumentationRegistry.getInstrumentation();
        Context app=runner.getTargetContext();
        Sources sources=App.get(app).sources();
        int display=Integer.parseInt(InstrumentationRegistry.getArguments().getString("virtualDisplayId","-1"));
        assertTrue(display>0);
        assertEquals("dev.picbranch.audit",app.getPackageName());
        assertEquals(Sources.LibraryAccess.NONE,sources.libraryAccess());
        ContentResolver resolver=app.getContentResolver();
        List<Uri> samples=new ArrayList<>();
        String folder="Pictures/PB-Order-"+UUID.randomUUID()+"/";
        String album=null;
        UiAutomation auth=null;
        MainActivity[] launcher={null};
        try{
            for(int i=0;i<2;i++){
                ContentValues values=new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME,"sample-"+i+".png");
                values.put(MediaStore.MediaColumns.MIME_TYPE,"image/png");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH,folder);
                values.put(MediaStore.MediaColumns.IS_PENDING,1);
                Uri sample=resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),values);
                assertNotNull(sample);
                samples.add(sample);
                try(OutputStream out=resolver.openOutputStream(sample)){
                    out.write(UiImageFixture.png(i==0?0xff247583:0xffea9858,120,90));
                }
                values.clear();
                values.put(MediaStore.MediaColumns.IS_PENDING,0);
                assertEquals(1,resolver.update(sample,values,null,null));
            }
            auth=runner.getUiAutomation(UiAutomation.FLAG_DONT_USE_ACCESSIBILITY);
            auth.adoptShellPermissionIdentity(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
            sources.invalidateSystemAlbums();
            List<SystemAlbum> visible=sources.systemAlbums();
            assertEquals("Only the two dedicated samples may be visible",1,visible.size());
            assertEquals(folder,visible.get(0).directory);
            assertEquals(2,visible.get(0).count);
            album=visible.get(0).key;
            String key=feed?Catalog.SYSTEM_FEED:album;
            String id=samples.get(0).toString();
            Intent launch=new Intent(app,GalleryActivity.class).putExtra("key",key).putExtra("label","Atlas")
                    .putExtra("openId",feed?new HomePhotoId(album,id).packed():id).putExtra("fromExplorer",true)
                    .putExtra(AlbumPresentation.SORT,BrowseOrder.NAME.name()).putExtra(AlbumPresentation.DESC,false);
            ReaderOptions global=new ReaderOptions(app);
            global.put("random",true);
            global.put("slideRandom",true);
            global.put("flow","pages");
            var optionsField=GalleryActivity.class.getDeclaredField("readerOptions");
            var playbackField=GalleryActivity.class.getDeclaredField("playback");
            var randomField=ReaderPlayback.class.getDeclaredField("randomMode");
            var show=GalleryActivity.class.getDeclaredMethod("showReaderSettings",ReaderSettings.Panel.class);
            var dialogField=GalleryActivity.class.getDeclaredField("readerDialog");
            for(var field:List.of(optionsField,playbackField,randomField,dialogField))field.setAccessible(true);
            show.setAccessible(true);
            long deadline=SystemClock.uptimeMillis()+2500;
            DeviceUi.foreground();
            awaitHost(runner,MainActivity.class,display,deadline,host->{
                if(!host.hasWindowFocus())return false;
                launcher[0]=host;
                host.startActivity(new Intent(launch),ActivityOptions.makeBasic().setLaunchDisplayId(display).toBundle());
                return true;
            });
            GalleryActivity[] first={null};
            AlertDialog[] options={null};
            for(int run=0;run<2;run++){
                boolean reopen=run==1;
                awaitHost(runner,GalleryActivity.class,display,deadline,host->{
                    if(!host.hasWindowFocus() || currentPhoto(host)==null || reopen && first[0]==host)return false;
                    assertEquals(key,host.getIntent().getStringExtra("key"));
                    assertEquals(0,GalleryDeviceTest.pager(host).getCurrentItem());
                    assertEquals(2,GalleryDeviceTest.pager(host).getAdapter().getItemCount());
                    ReaderOptions local=(ReaderOptions)optionsField.get(host);
                    assertFalse(local.random());
                    assertFalse(local.flag("slideRandom",true));
                    assertFalse(randomField.getBoolean(playbackField.get(host)));
                    assertTrue(global.random());
                    assertTrue(global.flag("slideRandom",false));
                    android.util.Log.i("PicBranchDemo",(reopen?"reader-reopened":"reader-sequential")+" display="+display);
                    if(reopen){host.finish();return true;}
                    first[0]=host;
                    show.invoke(host,ReaderSettings.Panel.ALL);
                    options[0]=(AlertDialog)dialogField.get(host);
                    options[0].getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
                    return true;
                });
                if(reopen)break;
                awaitHost(runner,GalleryActivity.class,display,deadline,host->{
                    View window=options[0].getWindow().getDecorView();
                    if(!window.isAttachedToWindow() || !window.hasWindowFocus())return false;
                    assertSame(first[0],host);
                    assertEquals(display,window.getDisplay().getDisplayId());
                    assertEquals("dev.picbranch.audit",window.getContext().getPackageName());
                    Switch pages=toggle(window,AppLanguage.text(R.string.pb_settings_shuffle_pages));
                    Switch slides=toggle(window,AppLanguage.text(R.string.pb_settings_shuffle_slideshow));
                    assertNotNull(pages);
                    assertNotNull(slides);
                    assertFalse(pages.isChecked());
                    assertFalse(slides.isChecked());
                    ReaderOptions local=(ReaderOptions)optionsField.get(host);
                    for(boolean enabled:new boolean[]{true,false,true}){
                        pages.performClick();
                        slides.performClick();
                        assertEquals(enabled,pages.isChecked());
                        assertEquals(enabled,slides.isChecked());
                        assertEquals(enabled,local.random());
                        assertEquals(enabled,local.flag("slideRandom",!enabled));
                        assertEquals(enabled,randomField.getBoolean(playbackField.get(host)));
                        assertTrue(global.random());
                        assertTrue(global.flag("slideRandom",false));
                    }
                    options[0].dismiss();
                    android.util.Log.i("PicBranchDemo","reader-manual-shuffle display="+display);
                    return true;
                });
                awaitHost(runner,GalleryActivity.class,display,deadline,host->{
                    if(!host.hasWindowFocus())return false;
                    assertTrue(((ReaderOptions)optionsField.get(host)).random());
                    host.startActivity(new Intent(launch),ActivityOptions.makeBasic().setLaunchDisplayId(display).toBundle());
                    host.finish();
                    return true;
                });
            }
        }finally{
            if(launcher[0]!=null)runner.runOnMainSync(()->launcher[0].finishAndRemoveTask());
            if(auth!=null)auth.dropShellPermissionIdentity();
            if(album!=null){
                new ReadingProgress(app).clear(album);
                if(feed)new ReadingProgress(app).clear(Catalog.SYSTEM_FEED);
            }
            for(Uri sample:samples){
                if(album!=null)HistoryTestData.removeVisit(app,album,sample.toString());
                resolver.delete(sample,null,null);
            }
        }
    }

    private interface Probe<A> { boolean check(A host) throws Exception; }

    private static <A extends Activity> void awaitHost(Instrumentation runner,Class<A> type,int display,long deadline,
                                                       Probe<A> probe) throws Exception {
        do{
            FutureTask<Boolean> check=new FutureTask<>(()->{
                for(Activity activity:ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)){
                    if(!type.isInstance(activity) || activity.isFinishing())continue;
                    assertEquals("dev.picbranch.audit",activity.getPackageName());
                    var actual=activity.getWindowManager().getDefaultDisplay();
                    assertTrue(actual.isValid());
                    assertEquals(display,actual.getDisplayId());
                    assertEquals("scrcpy",actual.getName());
                    return probe.check(type.cast(activity));
                }
                return false;
            });
            runner.runOnMainSync(check);
            if(check.get())return;
            SystemClock.sleep(20);
        }while(SystemClock.uptimeMillis()<deadline);
        fail("No matching reader state on the verified virtual display");
    }

    private static Switch toggle(View view,String name){
        if(view instanceof Switch sw && name.contentEquals(sw.getText()))return sw;
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){
            Switch found=toggle(group.getChildAt(i),name);
            if(found!=null)return found;
        }
        return null;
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
