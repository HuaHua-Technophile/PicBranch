package dev.picbranch;

import static org.junit.Assert.*;

import android.Manifest;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.core.Entry;
import dev.picbranch.source.Sources;
import dev.picbranch.source.SystemAlbum;
import dev.picbranch.ui.GalleryActivity;
import dev.picbranch.ui.ReaderOptions;
import dev.picbranch.ui.VideoActivity;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.Rule;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public final class SelectionPlaybackDeviceTest {
    @Rule public final DisplayPrefsRule displayPrefs = new DisplayPrefsRule(true);

    @Test public void boundedQueueRestoreSurvivesProcessCacheLoss(){
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String key="local."+UUID.randomUUID();
        List<SelectionPlayback.Track> tracks=SelectionPlayback.tracks(key,List.of(
                new Entry("opaque:17","one.png","image/png",false,123,456),
                new Entry("opaque:09","two.png","image/png",false,789,101)));
        var intent=SelectionPlayback.playbackIntent(app,tracks,1);
        var saved=new android.os.Bundle();
        SelectionPlayback.save(intent,saved);
        for(int i=0;i<9;i++)SelectionPlayback.playbackIntent(app,tracks,0);
        assertTrue(SelectionPlayback.opened(intent).isEmpty());
        var restored=SelectionPlayback.opened(intent,saved);
        assertEquals(2,restored.size());
        assertEquals("opaque:17",restored.get(0).entry().id);
        assertEquals("opaque:09",restored.get(SelectionPlayback.start(intent)).entry().id);
        assertEquals(101,restored.get(1).entry().modified);
        assertTrue("Unregistered source must stay inaccessible",SelectionPlayback.readable(app,restored).isEmpty());
        SelectionPlayback.deleted(key,"opaque:17");
        assertEquals(1,SelectionPlayback.opened(intent,saved).size());
        var tooLarge=new android.os.Bundle();
        SelectionPlayback.save(SelectionPlayback.playbackIntent(app,java.util.Collections.nCopies(129,tracks.get(0)),0),tooLarge);
        assertTrue(tooLarge.isEmpty());
    }

    @Test @SdkSuppress(minSdkVersion=34)
    public void autoPlaysOnlySelectedPhotosInSelectionOrder() throws Exception {
        DeviceUi.foreground();
        var instrument = InstrumentationRegistry.getInstrumentation();
        Context context = instrument.getTargetContext();
        var resolver = context.getContentResolver();
        String fixture = "PicBranch-Queue-" + UUID.randomUUID();
        List<Uri> media = new ArrayList<>();
        String key = null;
        boolean adopted = false;
        try {
            for (String name : List.of("alpha.png","excluded.png","zulu.png")) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME,name);
                values.put(MediaStore.MediaColumns.MIME_TYPE,"image/png");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH,"Pictures/" + fixture + "/");
                values.put(MediaStore.MediaColumns.IS_PENDING,1);
                Uri id = resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),values);
                assertNotNull(id);
                media.add(id);
                Bitmap bitmap = Bitmap.createBitmap(180,120,Bitmap.Config.ARGB_8888);
                bitmap.eraseColor(0xff54728f);
                try (OutputStream out = resolver.openOutputStream(id)) {
                    assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));
                } finally {
                    bitmap.recycle();
                }
                values.clear();
                values.put(MediaStore.MediaColumns.IS_PENDING,0);
                resolver.update(id,values,null,null);
            }
            Sources sources = App.get(context).sources();
            if (sources.libraryAccess() == Sources.LibraryAccess.NONE) {
                instrument.getUiAutomation().adoptShellPermissionIdentity(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
                adopted = true;
            }
            sources.invalidateSystemAlbums();
            for (SystemAlbum candidate : sources.systemAlbums()) if (fixture.equals(candidate.label())) {
                key = candidate.key;
                break;
            }
            assertNotNull("Find the dedicated test album",key);
            ReaderOptions options = new ReaderOptions(context);
            options.put("flow","pages");
            options.put("random",true);
            options.put("slideLoop",true);
            int interval="1".equals(InstrumentationRegistry.getArguments().getString("queueIntervalSeconds"))?1:2;
            options.put("seconds",interval);
            List<Entry> entries = List.of(
                    new Entry(media.get(2).toString(),"zulu.png","image/png",false,-1,-1),
                    new Entry(media.get(0).toString(),"alpha.png","image/png",false,-1,-1));
            var intent = SelectionPlayback.playbackIntent(context,SelectionPlayback.tracks(key,entries),0)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            try (ActivityScenario<GalleryActivity> player = ActivityScenario.launch(intent)) {
                awaitPhoto(player,0,"zulu.png");
                awaitPhoto(player,1,"alpha.png");
                SystemClock.sleep(interval*1000L+350);
                player.onActivity(activity -> assertTrue(photo(activity,1,"alpha.png")));
            }
        } finally {
            if (adopted) instrument.getUiAutomation().dropShellPermissionIdentity();
            for (Uri id : media) {
                if (key!=null) HistoryTestData.removeVisit(context,key,id.toString());
                resolver.delete(id,null,null);
            }
        }
    }

    @Test @SdkSuppress(minSdkVersion=34)
    public void continuesToTheNextVideoWhenTheFirstEnds() throws Exception {
        var instrument = InstrumentationRegistry.getInstrumentation();
        String encoded = InstrumentationRegistry.getArguments().getString("queueVideoFixture");
        Assume.assumeTrue("Pass a small disposable, silent MP4 as queueVideoFixture",encoded!=null && encoded.length()<24000);
        byte[] clip = Base64.decode(encoded,Base64.NO_WRAP);
        DeviceUi.foreground();
        Context context = instrument.getTargetContext();
        var resolver = context.getContentResolver();
        String fixture = "PicBranch-Video-Queue-" + UUID.randomUUID();
        List<Uri> media = new ArrayList<>();
        boolean adopted = false;
        try {
            assertTrue(context.getSharedPreferences("explorer-display",Context.MODE_PRIVATE)
                    .edit().putBoolean("videos",true).commit());
            List<String> titles = List.of("zulu.mp4","alpha.mp4");
            for (String title : titles) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME,title);
                values.put(MediaStore.MediaColumns.MIME_TYPE,"video/mp4");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH,"Movies/" + fixture + "/");
                values.put(MediaStore.MediaColumns.IS_PENDING,1);
                Uri id = resolver.insert(MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),values);
                assertNotNull(id);
                media.add(id);
                try (OutputStream out = resolver.openOutputStream(id)) { out.write(clip); }
                values.clear();
                values.put(MediaStore.MediaColumns.IS_PENDING,0);
                resolver.update(id,values,null,null);
            }
            Sources sources = App.get(context).sources();
            if (sources.videoAccess() == Sources.LibraryAccess.NONE) {
                instrument.getUiAutomation().adoptShellPermissionIdentity(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
                adopted = true;
            }
            sources.invalidateSystemAlbums();
            String source = sources.systemAlbums().stream().filter(album -> fixture.equals(album.label()))
                    .findFirst().orElseThrow().key;
            List<Entry> entries = List.of(
                    new Entry(media.get(0).toString(),titles.get(0),"video/mp4",false,clip.length,0),
                    new Entry(media.get(1).toString(),titles.get(1),"video/mp4",false,clip.length,0));
            var intent = SelectionPlayback.playbackIntent(context,SelectionPlayback.tracks(source,entries),0)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
            try (ActivityScenario<VideoActivity> player = ActivityScenario.launch(intent)) {
                long deadline=SystemClock.uptimeMillis()+Long.parseLong(InstrumentationRegistry.getArguments()
                        .getString("videoBudgetMs","12000"));
                awaitVideo(player,titles.get(0),R.string.pb_reader_video_pause,deadline);
                awaitVideo(player,titles.get(1),R.string.pb_reader_video_pause,deadline);
                awaitVideo(player,titles.get(1),R.string.pb_reader_video_replay,deadline);
            }
        } finally {
            if (adopted) instrument.getUiAutomation().dropShellPermissionIdentity();
            for (Uri id : media) resolver.delete(id,null,null);
        }
    }

    private static void awaitVideo(ActivityScenario<VideoActivity> player,String title,int action,long deadline) {
        String label = AppLanguage.text(action);
        var visible = new java.util.concurrent.atomic.AtomicBoolean();
        while (SystemClock.uptimeMillis()<deadline) {
            player.onActivity(activity -> {
                View root = activity.getWindow().getDecorView();
                visible.set(contains(root,view->view instanceof TextView text && title.contentEquals(text.getText()))
                        && contains(root,view->label.equals(String.valueOf(view.getContentDescription()))));
            });
            if (visible.get()) return;
            SystemClock.sleep(60);
        }
        fail("Expected " + title + " with playback action " + label);
    }

    private static boolean contains(View view,java.util.function.Predicate<View> match) {
        if (!view.isShown()) return false;
        if (match.test(view)) return true;
        if (view instanceof ViewGroup group) for (int i=0;i<group.getChildCount();i++) {
            if (contains(group.getChildAt(i),match)) return true;
        }
        return false;
    }

    private static void awaitPhoto(ActivityScenario<GalleryActivity> player,int position,String name) {
        var visible = new java.util.concurrent.atomic.AtomicBoolean();
        long until = SystemClock.uptimeMillis()+12000;
        while (SystemClock.uptimeMillis()<until) {
            player.onActivity(activity -> visible.set(photo(activity,position,name)));
            if (visible.get()) return;
            SystemClock.sleep(75);
        }
        fail("Expected loaded photo " + name + " at ordinal " + position);
    }

    private static boolean photo(GalleryActivity activity,int position,String name) {
        ViewPager2 pager = pager(activity.getWindow().getDecorView());
        if (pager==null || !pager.isShown() || pager.getAdapter()==null
                || pager.getAdapter().getItemCount()!=2 || pager.getCurrentItem()!=position) return false;
        RecyclerView recycler = (RecyclerView)pager.getChildAt(0);
        RecyclerView.ViewHolder holder = recycler.findViewHolderForAdapterPosition(position);
        if (holder==null || !(holder.itemView instanceof ViewGroup child) || child.getChildCount()==0
                || !(child.getChildAt(0) instanceof ImageView image)) return false;
        return image.getDrawable()!=null && name.equals(String.valueOf(image.getContentDescription()));
    }

    private static ViewPager2 pager(View root) {
        if (root instanceof ViewPager2 selected) return selected;
        if (root instanceof ViewGroup group) for (int i=0;i<group.getChildCount();i++) {
            ViewPager2 result = pager(group.getChildAt(i));
            if (result!=null) return result;
        }
        return null;
    }
}
