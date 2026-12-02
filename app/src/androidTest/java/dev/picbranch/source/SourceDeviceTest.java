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
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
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

    @Test @SdkSuppress(minSdkVersion = 29)
    public void partialProviderStillPublishesLaterSiblingsAndHonorsCancel() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        String authority = context.getPackageName() + ".fixture";
        ProviderInfo info = new ProviderInfo();
        info.authority = authority;
        ContentProvider fixture = new ContentProvider() {
            public boolean onCreate() { return true; }
            public Cursor query(Uri uri, String[] projection, String selection, String[] args, String order) {
                MatrixCursor cursor = new MatrixCursor(projection);
                cursor.addRow(new Object[]{null, "unreadable", "image/jpeg", 1, 1});
                cursor.addRow(new Object[]{"opaque1", "中文.jpg", null, null, null});
                cursor.addRow(new Object[]{"opaque2", "图.png", "image/png", 1, 2});
                Bundle extras = new Bundle();
                extras.putBoolean(DocumentsContract.EXTRA_LOADING, true);
                cursor.setExtras(extras);
                return cursor;
            }
            public String getType(Uri uri) { return null; }
            public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
            public int delete(Uri uri, String s, String[] a) { throw new UnsupportedOperationException(); }
            public int update(Uri uri, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException(); }
        };
        fixture.attachInfo(context, info);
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
}
