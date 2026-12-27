package dev.picbranch.ui;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.LruCache;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Last successfully decoded version of an unversioned source, per file identity and requested rendition. */
final class PreviewVersions extends SQLiteOpenHelper {
    private static final int LIMIT = 2048;
    private final ThreadPoolExecutor writes = new ThreadPoolExecutor(1,1,30,TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(256), new ThreadPoolExecutor.DiscardOldestPolicy());
    private final LruCache<String, Long> recent = new LruCache<>(256);
    // Catalog generation numbers start at a random offset for each application instance.
    private final String session=UUID.randomUUID().toString();
    PreviewVersions(Context c) { this(c,"preview-versions.db"); }
    PreviewVersions(Context c,String database) {
        super(c,database,null,2);
        writes.allowCoreThreadTimeOut(true);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE previews (sequence INTEGER PRIMARY KEY AUTOINCREMENT, identity TEXT UNIQUE, version INTEGER NOT NULL, session TEXT)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int old, int next) {
        // Keep prior offline previews readable, but never compare their versions with this session.
        if(old==1)db.execSQL("ALTER TABLE previews ADD COLUMN session TEXT");
    }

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
        Long hot=recent.get(identity);
        if(hot!=null && hot>=generation)return;
        writes.execute(() -> {
            try {
                SQLiteDatabase db = getWritableDatabase();
                db.beginTransactionNonExclusive();
                try {
                    // A slower decode can finish after the newer record has fallen out of the LRU.
                    // Check and replace in one transaction, including on Android before SQLite UPSERT.
                    try(Cursor row=db.rawQuery("SELECT version FROM previews WHERE identity=? AND session=?",
                            new String[]{identity,session})){
                        if(row.moveToFirst() && row.getLong(0)>=generation){
                            db.setTransactionSuccessful();
                            return;
                        }
                    }
                    db.execSQL("INSERT OR REPLACE INTO previews(identity,version,session) VALUES(?,?,?)",
                            new Object[]{identity,generation,session});
                    // A sequence threshold also bounds the table when one photo is updated frequently.
                    db.execSQL("DELETE FROM previews WHERE sequence <= (SELECT MAX(sequence)-? FROM previews)",new Object[]{LIMIT});
                    db.setTransactionSuccessful();
                } finally { db.endTransaction(); }
                // Do not advertise an unchecked or evicted queued write to the disk-cache thread.
                recent.put(identity,generation);
            } catch (android.database.SQLException ignored) {
                // Rendering the foreground image succeeds even when optional preview metadata cannot be saved.
            }
        });
    }
}
