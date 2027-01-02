package dev.picbranch.source;

import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class SourceDeviceTest {
    @Test public void vaultPersistsWithoutPlaintextAndRejectsTamper() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        Sources sources = new Sources(context);
        String host = UUID.randomUUID() + ".invalid";
        char[] password = "pw-测试".toCharArray();
        String key = sources.addSmb(host, 1445, "图库", "旅行", "", "阅片用户", password);
        SharedPreferences records = context.getSharedPreferences("picture-sources", Context.MODE_PRIVATE);
        try {
            String sealed = records.getString(key, "");
            assertFalse(sealed.contains(host));
            assertFalse(sealed.contains("阅片用户"));
            assertFalse(sealed.contains("pw-"));
            try (SmbEndpoint endpoint = CredentialVault.unseal(key, sealed)) {
                assertArrayEquals(password, endpoint.password);
            }
            assertThrows(IOException.class, () -> CredentialVault.unseal(key + "X", sealed));
            assertEquals(key, sources.addSmb(host, 1445, "图库", "/旅行/", "", "阅片用户", password));
            assertNotEquals(sealed, records.getString(key, ""));
            try (Source reopened = new Sources(context).connect(key)) { assertEquals("", reopened.root()); }
            records.edit().putString(key, "broken").commit();
            assertThrows(IOException.class, () -> sources.connect(key));
        } finally {
            sources.forget(key);
        }
        assertFalse(sources.keys().contains(key));
    }

    private static ContentProvider provider(Context context, String authority, BiConsumer<Uri, MatrixCursor> rows) {
        ProviderInfo info = new ProviderInfo();
        info.authority = authority;
        ContentProvider fixture = new ContentProvider() {
            public boolean onCreate() { return true; }
            public Cursor query(Uri uri, String[] projection, String selection, String[] args, String order) {
                MatrixCursor cursor = new MatrixCursor(projection);
                rows.accept(uri, cursor);
                return cursor;
            }
            public String getType(Uri uri) { return null; }
            public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
            public int delete(Uri uri, String s, String[] a) { throw new UnsupportedOperationException(); }
            public int update(Uri uri, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
        };
        fixture.attachInfo(context, info);
        return fixture;
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void opaqueWebDavIdsDoNotBecomeFilesystemPathsAndFailureIsNotEmpty()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String authority=context.getPackageName()+".davfixture";
        String root="source:3/remote",child="opaque:17/A%2FB";
        var provider=provider(context,authority,(uri,cursor)->{
            assertEquals(root,DocumentsContract.getDocumentId(uri));
            cursor.addRow(new Object[]{child,"cloud.jpg","image/jpeg",null,null});
            Bundle extras=new Bundle();
            extras.putString(DocumentsContract.EXTRA_ERROR,"offline");
            cursor.setExtras(extras);
        });
        var seen=new ArrayList<Entry>();
        try(var source=new LocalSource(ContentResolver.wrap(provider),DocumentsContract.buildTreeDocumentUri(authority,root))){
            assertEquals(root,source.root());
            assertThrows(IOException.class,()->source.list(root,seen::add,()->{}));
            assertEquals(1,seen.size());
            assertEquals(child,seen.get(0).id);
            assertEquals(-1,seen.get(0).size);
            assertThrows(IOException.class,()->source.checkTransferFolder(root,false));
            assertThrows(IOException.class,()->source.checkTransferFolder(root,true));
        }
    }

    @Test @SdkSuppress(minSdkVersion = 29)
    public void partialProviderStillPublishesLaterSiblingsAndHonorsCancel() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        String authority = context.getPackageName() + ".fixture";
        ContentProvider fixture = provider(context, authority, (uri, cursor) -> {
            cursor.addRow(new Object[]{null, "unreadable", "image/jpeg", 1, 1});
            cursor.addRow(new Object[]{"opaque1", "中文.jpg", null, null, null});
            cursor.addRow(new Object[]{"opaque2", "图.png", "image/png", 1, 2});
            Bundle extras = new Bundle();
            extras.putBoolean(DocumentsContract.EXTRA_LOADING, true);
            cursor.setExtras(extras);
        });
        List<Entry> seen = new ArrayList<>();
        try (Source source = new LocalSource(ContentResolver.wrap(fixture),
                DocumentsContract.buildTreeDocumentUri(authority, "root"))) {
            assertThrows(IOException.class, () -> source.list(source.root(), seen::add, () -> {}));
            assertEquals(2, seen.size());
            assertEquals("opaque1", seen.get(0).id);
            assertEquals(-1, seen.get(0).modified);
            assertEquals("图.png", seen.get(1).name);
            seen.clear();
            assertThrows(InterruptedIOException.class, () -> source.list(source.root(), seen::add,
                    () -> { if (seen.size() == 1) throw new InterruptedIOException(); }));
            assertEquals(1, seen.size());
        }
    }

    @Test @SdkSuppress(minSdkVersion = 29)
    public void missingSafTypeDiscoversPhotosWithoutOverridingKnownKinds() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        String authority = context.getPackageName() + ".missing-type";
        String key = "missing-type-" + UUID.randomUUID();
        int[] phase = {0};
        ContentProvider fixture = provider(context, authority, (uri, cursor) -> {
            if (DocumentsContract.getDocumentId(uri).equals("folder")) {
                cursor.addRow(new Object[]{"child", "child.jpg", "image/jpeg", 10, 1});
            } else if (phase[0] == 0) {
                cursor.addRow(new Object[]{"folder", "folder.jpg", DocumentsContract.Document.MIME_TYPE_DIR, 0, 1});
                cursor.addRow(new Object[]{"photo", "photo", "image/jpeg", 20, 1});
                cursor.addRow(new Object[]{"video", "video.mp4", "video/mp4", 30, 1});
            } else {
                String type = phase[0] == 1 ? null : "image/jpeg";
                cursor.addRow(new Object[]{"folder", "folder.jpg", type, 40, 2});
                cursor.addRow(new Object[]{"photo", "photo", phase[0] == 1 ? " " : "image/jpeg", 20, 2});
                cursor.addRow(new Object[]{"video", "video.jpg", type, 30, 2});
                cursor.addRow(new Object[]{"new", "new.jpg", type, 50, 2});
                cursor.addRow(new Object[]{"sibling", "sibling.png", "image/png", 60, 2});
            }
        });
        try (Source source = new LocalSource(ContentResolver.wrap(fixture),
                DocumentsContract.buildTreeDocumentUri(authority, "root"))) {
            try (Index index = new Index(context)) {
                index.scanEntries(key, source, () -> {}, () -> {}, 1);
                phase[0] = 1;
                assertThrows(IOException.class, () -> index.scanEntries(key, source, () -> {}, () -> {}, 1));
            }
            try (Index index = new Index(context)) {
                assertFalse(index.isComplete(key));
                assertTrue(index.contains(key, "folder", true));
                assertFalse(index.contains(key, "folder", false));
                assertTrue(index.contains(key, "child", false));
                assertTrue(index.contains(key, "photo", false));
                assertTrue(index.containsFile(key, "video"));
                assertTrue(index.contains(key, "new", false));
                assertTrue(index.contains(key, "sibling", false));
                assertEquals(4, index.albumPreview(key, null, true).photos());
                assertEquals(1, index.albumPreview(key, null, true).videos());
                phase[0] = 2;
                index.scanEntries(key, source, () -> {}, () -> {}, 1);
                assertTrue(index.isComplete(key));
                assertTrue(index.contains(key, "folder", false));
                assertFalse(index.contains(key, "folder", true));
                assertFalse(index.contains(key, "child", false));
                assertEquals(5, index.albumPreview(key, null, true).photos());
                assertEquals(0, index.albumPreview(key, null, true).videos());
            }
        } finally {
            try (Index index = new Index(context)) { index.clear(key); }
        }
    }
}
