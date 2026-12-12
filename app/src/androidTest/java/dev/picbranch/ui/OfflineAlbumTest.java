package dev.picbranch.ui;

import dev.picbranch.AppLanguage;
import dev.picbranch.R;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.bumptech.glide.Glide;
import dev.picbranch.App;
import dev.picbranch.Catalog;
import dev.picbranch.DeviceUi;
import dev.picbranch.FixtureGrantTest;
import dev.picbranch.core.Entry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Opt in after GalleryPerfTest warms the identical 192-item fixture on the chosen source. */
@RunWith(AndroidJUnit4.class)
public final class OfflineAlbumTest {
    @org.junit.Rule public final dev.picbranch.DisplayPrefsRule displayPrefs = new dev.picbranch.DisplayPrefsRule();
    @Test public void reopenTheWarmedFixture() throws Exception {
        Bundle args = InstrumentationRegistry.getArguments();
        boolean recovering = args.containsKey("recovered");
        String kind = args.getString(recovering ? "recovered" : "offline", "");
        Assume.assumeTrue(kind.equals("smb") || kind.equals("local"));
        assertFalse("Choose offline or recovered", recovering && args.containsKey("offline"));
        Instrumentation ins = InstrumentationRegistry.getInstrumentation();
        Context context = ins.getTargetContext();
        App app = App.get(context);
        Uri tree = DocumentsContract.buildTreeDocumentUri("com.android.externalstorage.documents", FixtureGrantTest.ID);
        String key = existingKey(context,app,kind,tree);
        assertManifest(app.catalog().page(key,0,205),kind);
        if (kind.equals("local")) {
            boolean granted = hasGrant(context,tree);
            if (recovering) assertTrue("Reauthorize the fixture through DocumentsUI first",granted);
            else {
                if (granted) context.getContentResolver().releasePersistableUriPermission(tree,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                assertFalse("Disposable fixture read grant still exists",hasGrant(context,tree));
                assertFalse(app.catalog().canShowAlbum(key));
                assertFalse(app.sources().homeReadableKeys().contains(key));
                assertFalse(app.sources().homeImports().stream().anyMatch(root->root.key().equals(key)));
                assertThrows(java.io.IOException.class,()->app.catalog().open(key,FixtureGrantTest.ID+"/a/同名.jpg"));
                assertManifest(app.catalog().page(key,0,205),kind);
                return;
            }
        }
        assertTrue(app.catalog().canShowAlbum(key));
        assertTrue(app.sources().homeReadableKeys().contains(key));
        DeviceUi.foreground();
        ins.runOnMainSync(() -> Glide.get(context).clearMemory());
        Intent launch = new Intent(context,GalleryActivity.class).putExtra("key",key)
            .putExtra("label","验收相册").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        long start = SystemClock.elapsedRealtime();
        AtomicLong first = new AtomicLong();
        int expectedStatus = recovering ? R.string.pb_scan_complete : R.string.pb_scan_incomplete;
        String expected = AppLanguage.text(expectedStatus);
        boolean[] statusVisible = {false};
        try (ActivityScenario<GalleryActivity> scenario = ActivityScenario.launch(launch)) {
            long deadline = start + 35000;
            while (SystemClock.elapsedRealtime() < deadline) {
                scenario.onActivity(a -> {
                    ArrayList<View> matches = new ArrayList<>();
                    View decor = a.getWindow().getDecorView();
                    decor.findViewsWithText(matches,AppLanguage.text(R.string.pb_reader_photo_grid),View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
                    for (View view : matches) {
                        if (!(view instanceof RecyclerView) || !view.isShown()) continue;
                        RecyclerView grid = (RecyclerView)view;
                        if (grid.getAdapter().getItemCount() == 192 && thumbnail(grid))
                            first.compareAndSet(0,SystemClock.elapsedRealtime() - start);
                    }
                    matches.clear();
                    decor.findViewsWithText(matches,expected,View.FIND_VIEWS_WITH_TEXT);
                    statusVisible[0] = matches.stream().anyMatch(View::isShown);
                });
                Catalog.State s = app.catalog().state(key);
                if (first.get() > 0 && s != null && !s.scanning && s.count == 192 && statusVisible[0]) break;
                SystemClock.sleep(30);
            }
            Catalog.State end = app.catalog().state(key);
            assertTrue("Cached grid did not render a real thumbnail within 5 s. ms=" + first,first.get() > 0 && first.get() <= 5000);
            assertNotNull(end);
            assertFalse("Scan still running",end.scanning);
            assertEquals("Catalog state: " + end.status(),expectedStatus,end.statusId);
            assertTrue("Expected scan outcome not displayed",statusVisible[0]);
            assertEquals(192,end.count);
            assertManifest(app.catalog().page(key,0,205),kind);
        }
        Bundle metric = new Bundle();
        metric.putString(Instrumentation.REPORT_KEY_STREAMRESULT,kind+" "+(recovering?"recovered":"offline")
            +" count=192 cached_thumbnail_ms="+first.get()+"\n");
        ins.sendStatus(0,metric);
    }

    static String existingKey(Context context,App app,String kind,Uri tree) {
        List<String> matches = new ArrayList<>();
        for (String candidate : app.sources().keys()) {
            if (kind.equals("local") && candidate.startsWith("local.") && tree.toString().equals(
                    context.getSharedPreferences("picture-sources",Context.MODE_PRIVATE).getString(candidate,null))) {
                matches.add(candidate);
            }
            if (kind.equals("smb") && candidate.startsWith("smb.") &&
                app.sources().label(candidate).equals("127.0.0.1:18445/GALLERY/album")) matches.add(candidate);
        }
        assertEquals("Expected one previously warmed fixture position",1,matches.size());
        return matches.get(0);
    }

    private static boolean hasGrant(Context context,Uri tree) {
        return context.getContentResolver().getPersistedUriPermissions().stream()
            .anyMatch(p -> tree.equals(p.getUri()) && p.isReadPermission());
    }
    private static boolean thumbnail(View v) {
        if (v instanceof ImageView) return v.isShown() && ((ImageView)v).getDrawable() != null;
        if (v instanceof ViewGroup) {
            ViewGroup g=(ViewGroup)v;
            for (int i=0;i<g.getChildCount();i++) if (thumbnail(g.getChildAt(i))) return true;
        }
        return false;
    }
    private static void assertManifest(List<Entry> items,String kind) {
        Set<String> expected = new HashSet<>();
        expected.add("a/同名.jpg"); expected.add("b/同名.jpg"); expected.add("b/深/图.png");
        for (int i=0;i<189;i++) expected.add(String.format(Locale.ROOT,"b/深/组%d/照片%04d.jpg",i%8,i));
        Set<String> actual = new HashSet<>();
        String prefix = FixtureGrantTest.ID+"/";
        for (Entry item : items) {
            String id = item.id;
            if (kind.equals("local")) {
                assertTrue("Document outside the known fixture",id.startsWith(prefix));
                id = id.substring(prefix.length());
            }
            assertTrue("Repeated item",actual.add(id));
        }
        assertEquals(expected,actual);
    }
}
