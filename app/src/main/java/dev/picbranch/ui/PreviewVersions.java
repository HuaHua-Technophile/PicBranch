package dev.picbranch.ui;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.LruCache;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Last successfully decoded version of an unversioned source, per file identity and requested rendition. */
final class PreviewVersions extends SQLiteOpenHelper {
    private static final int LIMIT = 2048;
    private final ThreadPoolExecutor writes = new ThreadPoolExecutor(1,1,30,TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(256), new ThreadPoolExecutor.DiscardOldestPolicy());
    private final LruCache<String, Long> recent = new LruCache<>(256);
    PreviewVersions(Context c) { super(c, "preview-versions.db", null, 1); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE previews (sequence INTEGER PRIMARY KEY AUTOINCREMENT, identity TEXT UNIQUE, version INTEGER NOT NULL)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int old, int next) { throw new IllegalStateException(); }

    // A non-reversible identity also keeps paths out of the metadata database.
    static String identity(PhotoRequests.Photo photo, int w, int h, boolean thumbnail) {
        String value = photo.identity + ":" + w + "x" + h + (thumbnail ? "t" : "v");
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return android.util.Base64.encodeToString(digest, android.util.Base64.NO_WRAP | android.util.Base64.URL_SAFE);
        } catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    /** Runs on Glide's disk-cache thread. */
    Long find(String identity) {
        Long hot = recent.get(identity);
        if (hot != null) return hot;
        try (Cursor c = getReadableDatabase().rawQuery("SELECT version FROM previews WHERE identity=?",new String[]{identity})) {
            if (c.moveToFirst()) return c.getLong(0);
        } catch (android.database.SQLException ignored) { }
        return null;
    }

    void record(String identity, long generation) {
        synchronized (recent) {
            Long hot = recent.get(identity);
            // recent only holds successes from this process; its generations increase monotonically.
            if (hot != null && hot >= generation) return;
            recent.put(identity,generation);
        }
        writes.execute(() -> {
            try {
                SQLiteDatabase db = getWritableDatabase();
                db.beginTransactionNonExclusive();
                try {
                    db.execSQL("INSERT OR REPLACE INTO previews(identity,version) VALUES(?,?)", new Object[]{identity,generation});
                    // A sequence threshold also bounds the table when one photo is updated frequently.
                    db.execSQL("DELETE FROM previews WHERE sequence <= (SELECT MAX(sequence)-? FROM previews)",new Object[]{LIMIT});
                    db.setTransactionSuccessful();
                } finally { db.endTransaction(); }
            } catch (android.database.SQLException ignored) {
                // Rendering the foreground image succeeds even when optional preview metadata cannot be saved.
            }
        });
    }
}
