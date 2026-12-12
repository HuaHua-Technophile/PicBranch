package dev.picbranch.index;

import android.database.sqlite.SQLiteDatabase;

/** Removes newer schema pieces when a test builds an older database from the current fixture. */
final class LegacyIndexFixture {
    private LegacyIndexFixture() {}

    static void removeV10Schema(SQLiteDatabase database){
        database.execSQL("DROP TABLE folder_conflicts");
        database.execSQL("ALTER TABLE roots RENAME TO roots_current");
        database.execSQL("CREATE TABLE roots(source TEXT PRIMARY KEY, token TEXT NOT NULL,"+
                "total INTEGER NOT NULL, complete INTEGER NOT NULL)");
        database.execSQL("INSERT INTO roots SELECT source,token,total,complete FROM roots_current");
        database.execSQL("DROP TABLE roots_current");
        database.execSQL("DROP INDEX IF EXISTS file_photo_conflicts");
    }
}
