package dev.picbranch.index;

import static org.junit.Assert.*;
import android.app.Instrumentation;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Physical-device SQL microbenchmarks. Both variants use the same WAL database and hot cache. */
@RunWith(AndroidJUnit4.class)
public final class IndexBenchmarkTest {
    private static final int SIZE = 8192, BATCH = 96, TRIALS = 7, WINDOW = 96;
    private static final String PROJECTION = "SELECT id,slot,name,mime,bytes,modified FROM images ";
    private static final String SELECT_PAGE = PROJECTION + "WHERE source=? ";
    private static final String UPDATE = "UPDATE images SET name=?3,mime=?4,bytes=?5,modified=?6,seen=?7 "
            + "WHERE source=?1 AND id=?2";
    private static final String ADD = "INSERT OR IGNORE INTO images(source,id,slot,name,mime,bytes,modified,seen) "
            + "VALUES(?1,?2,?8,?3,?4,?5,?6,?7)";

    private final String[] ids = new String[SIZE], names = new String[SIZE];

    @Test public void sameManifestWarmRefreshAndDeepPage() throws Exception {
        dev.picbranch.DeviceUi.foreground();
        Context context = ApplicationProvider.getApplicationContext();
        File file = new File(context.getCacheDir(), "bench-" + UUID.randomUUID() + ".db");
        try (SQLiteDatabase db = SQLiteDatabase.openDatabase(file.getPath(), null,
                SQLiteDatabase.CREATE_IF_NECESSARY | SQLiteDatabase.ENABLE_WRITE_AHEAD_LOGGING)) {
            db.execSQL("CREATE TABLE images(source TEXT NOT NULL,id TEXT NOT NULL,slot INTEGER NOT NULL,"
                    + "name TEXT NOT NULL,mime TEXT NOT NULL,bytes INTEGER NOT NULL,"
                    + "modified INTEGER NOT NULL,seen TEXT NOT NULL,"
                    + "PRIMARY KEY(source,id),UNIQUE(source,slot))");
            db.beginTransactionNonExclusive();
            try (SQLiteStatement stmt = db.compileStatement(ADD)) {
                for (int i = 0; i < SIZE; i++) {
                    names[i] = "照片" + (i % 64) + ".jpg";
                    ids[i] = "目录" + (i / 64) + "/" + names[i];
                    bind(stmt, i, "seed");
                    stmt.bindLong(8, i);
                    assertTrue(stmt.executeInsert() != -1);
                }
                db.setTransactionSuccessful();
            } finally { db.endTransaction(); }
            verifyAll(db, "seed");

            double[] old = new double[TRIALS], current = new double[TRIALS];
            // Warm each variant once. Interleave measured rounds in both orders.
            int sequence = 0;
            for (int round = -1; round < TRIALS; round++) {
                for (int turn = 0; turn < 2; turn++) {
                    boolean legacy = ((turn + round + 1) % 2 == 0);
                    String token = String.format(Locale.ROOT, "g%05d", ++sequence);
                    double millis = refresh(db, legacy, token);
                    verifyAll(db, token);
                    if (round >= 0) (legacy ? old : current)[round] = millis;
                }
            }
            report(String.format(Locale.ROOT, "rows=%d batch=%d trials=%d hot_refresh_old_ms=%.3f "
                    + "hot_refresh_new_ms=%.3f", SIZE, BATCH, TRIALS, median(old), median(current)));
            deepPage(db);
        } finally {
            SQLiteDatabase.deleteDatabase(file);
        }
    }

    private void bind(SQLiteStatement stmt, int i, String token) {
        stmt.bindString(1, "fixture");
        stmt.bindString(2, ids[i]);
        stmt.bindString(3, names[i]);
        stmt.bindString(4, "image/jpeg");
        stmt.bindLong(5, i + 100);
        stmt.bindLong(6, 100000 + i);
        stmt.bindString(7, token);
    }

    private double refresh(SQLiteDatabase db, boolean legacy, String token) {
        long start = SystemClock.elapsedRealtimeNanos();
        for (int base = 0; base < SIZE; base += BATCH) {
            db.beginTransactionNonExclusive();
            try (SQLiteStatement update = db.compileStatement(legacy
                    ? UPDATE + " AND (name<>?3 OR mime<>?4 OR bytes<>?5 OR modified<>?6)" : UPDATE);
                 SQLiteStatement insert = db.compileStatement(ADD);
                 SQLiteStatement mark = legacy ? db.compileStatement(
                         "UPDATE images SET seen=?3 WHERE source=?1 AND id=?2 AND seen<>?3") : null) {
                if (legacy) {
                    mark.bindString(1, "fixture");
                    mark.bindString(3, token);
                }
                for (int i = base; i < Math.min(base + BATCH, SIZE); i++) {
                    if (legacy) {
                        bind(insert, i, token);
                        insert.bindLong(8, SIZE);
                        insert.executeInsert();
                    }
                    bind(update, i, token);
                    update.executeUpdateDelete();
                    if (legacy) {
                        mark.bindString(2, ids[i]);
                        mark.executeUpdateDelete();
                    }
                }
                db.setTransactionSuccessful();
            } finally { db.endTransaction(); }
        }
        return (SystemClock.elapsedRealtimeNanos() - start) / 1_000_000d;
    }

    private void verifyAll(SQLiteDatabase db, String token) {
        try (Cursor c = db.rawQuery("SELECT id,slot,name,mime,bytes,modified,seen FROM images "
                + "WHERE source=? ORDER BY slot", new String[]{"fixture"})) {
            int i = 0;
            while (c.moveToNext()) {
                assertTrue(i < SIZE);
                verifyRow(c, i);
                assertEquals(token, c.getString(6));
                i++;
            }
            assertEquals(SIZE, i);
        }
    }

    private void verifyRow(Cursor c, int i) {
        assertEquals(ids[i], c.getString(0));
        assertEquals(i, c.getInt(1));
        assertEquals(names[i], c.getString(2));
        assertEquals("image/jpeg", c.getString(3));
        assertEquals(i + 100, c.getInt(4));
        assertEquals(100000 + i, c.getInt(5));
    }

    private void deepPage(SQLiteDatabase db) {
        int anchor = SIZE - WINDOW;
        double[] offsets = new double[31], slots = new double[31];
        for (int round = -1; round < slots.length; round++) {
            for (int turn = 0; turn < 2; turn++) {
                boolean bySlot = ((turn + round + 1) % 2 == 0);
                String sql = SELECT_PAGE + (bySlot ? "AND slot>=? ORDER BY slot LIMIT ?"
                        : "ORDER BY slot LIMIT ? OFFSET ?");
                String offset = Integer.toString(anchor), limit = Integer.toString(WINDOW);
                String[] args = {"fixture", bySlot ? offset : limit, bySlot ? limit : offset};
                long start = SystemClock.elapsedRealtimeNanos();
                String[] got = new String[WINDOW];
                int i = 0;
                try (Cursor c = db.rawQuery(sql, args)) {
                    while (c.moveToNext()) got[i++] = c.getString(0);
                }
                double elapsed = (SystemClock.elapsedRealtimeNanos() - start) / 1_000_000d;
                assertEquals(WINDOW, i);
                assertArrayEquals(Arrays.copyOfRange(ids, anchor, SIZE), got);
                if (round >= 0) (bySlot ? slots : offsets)[round] = elapsed;
            }
        }
        report(String.format(Locale.ROOT, "rows=%d anchor=%d page=%d trials=%d offset_ms=%.3f "
                + "slot_ms=%.3f", SIZE, anchor, WINDOW, slots.length, median(offsets), median(slots)));
    }

    private static double median(double[] values) {
        Arrays.sort(values);
        return values[values.length / 2];
    }

    private static void report(String message) {
        Log.i("PicBranchBench", message);
        Bundle status = new Bundle();
        status.putString(Instrumentation.REPORT_KEY_STREAMRESULT, "\n" + message + "\n");
        InstrumentationRegistry.getInstrumentation().sendStatus(2, status);
    }
}
