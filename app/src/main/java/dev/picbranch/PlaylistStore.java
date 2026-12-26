package dev.picbranch;

import android.content.Context;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteDatabaseCorruptException;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteStatement;
import dev.picbranch.SelectionPlayback.Track;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.source.MediaAlbumSource;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/** User records, independent of rebuildable indexes. Run on a worker and check access before playback. */
final class PlaylistStore extends SQLiteOpenHelper {
    static final int MAX_NAME_LENGTH=80;
    record Summary(long id,String name,int count) {}
    private static PlaylistStore instance;

    static synchronized PlaylistStore get(Context context){
        if(instance==null)instance=new PlaylistStore(context.getApplicationContext(),"playlists.db");
        return instance;
    }

    PlaylistStore(Context context,String file){
        // SQLite's default corruption handler deletes the database. These lists cannot be rebuilt.
        super(context,file,null,1,db->{throw new SQLiteDatabaseCorruptException("Playlist database unavailable");});
    }

    @Override public void onConfigure(SQLiteDatabase db){db.setForeignKeyConstraintsEnabled(true);}

    @Override public void onCreate(SQLiteDatabase db){
        // Never recycle IDs: a delayed dialog callback must not target a newly created list.
        db.execSQL("CREATE TABLE playlists(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,"+
                "name_key TEXT NOT NULL UNIQUE)");
        db.execSQL("CREATE TABLE tracks(list_id INTEGER NOT NULL REFERENCES playlists(id) ON DELETE CASCADE,"+
                "ordinal INTEGER NOT NULL,source TEXT NOT NULL,media_id TEXT NOT NULL,name TEXT NOT NULL,mime TEXT,"+
                "size INTEGER NOT NULL,modified INTEGER NOT NULL,parent_id TEXT,parent_name TEXT,"+
                "created INTEGER NOT NULL,accessed INTEGER NOT NULL,changed INTEGER NOT NULL,taken INTEGER NOT NULL,"+
                "UNIQUE(list_id,source,media_id) ON CONFLICT IGNORE)");
        db.execSQL("CREATE INDEX tracks_order ON tracks(list_id,ordinal)");
        db.execSQL("CREATE INDEX tracks_identity ON tracks(source,media_id)");
    }

    @Override public void onUpgrade(SQLiteDatabase db,int from,int to){throw new IllegalStateException();}

    private <T> T write(Function<SQLiteDatabase,T> action){
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransactionNonExclusive();
        try{
            T result=action.apply(db);
            db.setTransactionSuccessful();
            return result;
        }finally{db.endTransaction();}
    }

    static String cleanName(String name){
        if(name==null)throw new IllegalArgumentException();
        int start=0,end=name.length();
        while(start<end && space(name.charAt(start)))start++;
        while(start<end && space(name.charAt(end-1)))end--;
        String clean=name.substring(start,end);
        if(clean.isEmpty() || clean.codePointCount(0,clean.length())>MAX_NAME_LENGTH
                || clean.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException();
        return clean;
    }

    private static boolean space(char value){return Character.isWhitespace(value) || Character.isSpaceChar(value);}

    static String nameKey(String clean){
        return Normalizer.normalize(clean.toLowerCase(Locale.ROOT),Normalizer.Form.NFC);
    }

    List<Summary> lists(){
        List<Summary> result=new ArrayList<>();
        try(var rows=getReadableDatabase().rawQuery("SELECT id,name,(SELECT count(*) FROM tracks WHERE list_id=p.id)"+
                " FROM playlists p ORDER BY id DESC",null)){
            while(rows.moveToNext())result.add(new Summary(rows.getLong(0),rows.getString(1),rows.getInt(2)));
        }
        return List.copyOf(result);
    }

    Track firstTrack(long id){
        List<Track> first=tracks(id,true);
        return first.isEmpty()?null:first.get(0);
    }

    List<Track> tracks(long id){return tracks(id,false);}

    private List<Track> tracks(long id,boolean first){
        List<Track> result=new ArrayList<>();
        try(var rows=getReadableDatabase().rawQuery("SELECT source,media_id,name,mime,size,modified,parent_id,"+
                "parent_name,created,accessed,changed,taken FROM tracks WHERE list_id=? ORDER BY ordinal"+(first?" LIMIT 1":""),args(id))){
            while(rows.moveToNext()){
                String source=rows.getString(0);
                Entry entry=new Entry(rows.getString(1),rows.getString(2),rows.getString(3),false,rows.getLong(4),
                        rows.getLong(5),rows.getString(6),rows.getString(7),rows.getLong(8),rows.getLong(9),
                        rows.getLong(10)).withTaken(rows.getLong(11));
                if(MediaAlbumSource.isMedia(source))entry=entry.asSystemMedia();
                result.add(new Track(source,entry));
            }
        }
        return List.copyOf(result);
    }

    long create(String name,List<Track> initial){
        String clean=cleanName(name);
        return write(db->{
            long id;
            try(SQLiteStatement insert=db.compileStatement("INSERT INTO playlists(name,name_key) VALUES(?,?)")){
                insert.bindString(1,clean);
                insert.bindString(2,nameKey(clean));
                id=insert.executeInsert();
            }catch(SQLiteConstraintException duplicate){throw new IllegalArgumentException(duplicate);}
            append(db,id,initial);
            return id;
        });
    }

    boolean rename(long id,String name){
        String clean=cleanName(name);
        try(SQLiteStatement update=getWritableDatabase().compileStatement("UPDATE playlists SET name=?,name_key=? WHERE id=?")){
            update.bindString(1,clean);
            update.bindString(2,nameKey(clean));
            update.bindLong(3,id);
            return update.executeUpdateDelete()==1;
        }catch(SQLiteConstraintException duplicate){throw new IllegalArgumentException(duplicate);}
    }

    boolean delete(long id){return getWritableDatabase().delete("playlists","id=?",args(id))==1;}

    private static String[] args(long id){return new String[]{Long.toString(id)};}

    private static boolean exists(SQLiteDatabase db,long id){
        return DatabaseUtils.longForQuery(db,"SELECT count(*) FROM playlists WHERE id=?",args(id))==1;
    }

    int add(long id,List<Track> items){
        return write(db->{
            if(!exists(db,id))throw new IllegalStateException("Playlist no longer exists");
            return append(db,id,items);
        });
    }

    private static void optional(SQLiteStatement statement,int index,String value){
        if(value==null)statement.bindNull(index);
        else statement.bindString(index,value);
    }

    private static int append(SQLiteDatabase db,long id,List<Track> items){
        if(items.isEmpty())return 0;
        long next=DatabaseUtils.longForQuery(db,"SELECT coalesce(max(ordinal),-1)+1 FROM tracks WHERE list_id=?",args(id));
        int added=0;
        try(SQLiteStatement insert=db.compileStatement("INSERT INTO tracks(list_id,ordinal,source,media_id,name,mime,"+
                "size,modified,parent_id,parent_name,created,accessed,changed,taken) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)")){
            for(Track track:items){
                Entry item=track.entry();
                validateSource(track.source());
                validateId(item.id);
                if(item.name==null || !item.isImage() && !item.isVideo())throw new IllegalArgumentException();
                insert.bindLong(1,id);
                insert.bindLong(2,next);
                insert.bindString(3,track.source());
                insert.bindString(4,item.id);
                insert.bindString(5,item.name);
                optional(insert,6,item.mime);
                insert.bindLong(7,item.size);
                insert.bindLong(8,item.modified);
                optional(insert,9,item.parentId);
                optional(insert,10,item.parentName);
                insert.bindLong(11,item.created);
                insert.bindLong(12,item.accessed);
                insert.bindLong(13,item.changed);
                insert.bindLong(14,item.taken);
                if(insert.executeInsert()!=-1){next++;added++;}
            }
        }
        return added;
    }

    private static void validateSource(String source){
        validateId(source);
        if(Catalog.homeFeed(source))throw new IllegalArgumentException();
    }

    private static void validateId(String id){
        if(id==null || id.isEmpty() || id.indexOf(0)>=0)throw new IllegalArgumentException();
    }

    boolean remove(long id,Track item){
        return getWritableDatabase().delete("tracks","list_id=? AND source=? AND media_id=?",
                new String[]{Long.toString(id),item.source(),item.entry().id})==1;
    }

    // Use the current identity, never a position cached before another edit or a file removal.
    boolean move(long id,Track item,int delta){
        if(delta==0)return false;
        return write(db->{
            long from;
            try(var row=db.rawQuery("SELECT ordinal FROM tracks WHERE list_id=? AND source=? AND media_id=?",
                    new String[]{Long.toString(id),item.source(),item.entry().id})){
                if(!row.moveToFirst())return false;
                from=row.getLong(0);
            }
            long to;
            String direction=delta>0?">? ORDER BY ordinal ASC":"<? ORDER BY ordinal DESC";
            try(var row=db.rawQuery("SELECT ordinal FROM tracks WHERE list_id=? AND ordinal"+direction+
                    " LIMIT 1 OFFSET ?",new String[]{Long.toString(id),Long.toString(from),Long.toString(Math.abs((long)delta)-1)})){
                if(!row.moveToFirst())return false;
                to=row.getLong(0);
            }
            db.execSQL("UPDATE tracks SET ordinal=CASE WHEN ordinal=? THEN ? ELSE ordinal+? END"+
                    " WHERE list_id=? AND ordinal BETWEEN ? AND ?",
                    new Object[]{from,to,delta>0?-1:1,id,Math.min(from,to),Math.max(from,to)});
            return true;
        });
    }

    boolean reorder(long id,List<Track> ordered){
        return write(db->{
            if(!exists(db,id))return false;
            Map<HomePhotoId,Long> current=new HashMap<>();
            try(var rows=db.rawQuery("SELECT source,media_id,ordinal FROM tracks WHERE list_id=?",args(id))){
                while(rows.moveToNext())current.put(new HomePhotoId(rows.getString(0),rows.getString(1)),rows.getLong(2));
            }
            if(!sameMembers(current,ordered))return false;
            // Change only ranks. A drag begun before a rename must not restore a stale display name.
            try(SQLiteStatement update=db.compileStatement(
                    "UPDATE tracks SET ordinal=? WHERE list_id=? AND source=? AND media_id=?")){
                int rank=0;
                for(Track item:ordered){
                    if(current.get(item.identity())!=rank){
                        update.bindLong(1,rank);
                        update.bindLong(2,id);
                        update.bindString(3,item.source());
                        update.bindString(4,item.entry().id);
                        if(update.executeUpdateDelete()!=1)throw new IllegalStateException();
                    }
                    rank++;
                }
            }
            return true;
        });
    }

    static boolean sameMembers(Map<HomePhotoId,Long> current,List<Track> ordered){
        if(current.size()!=ordered.size())return false;
        var remaining=new java.util.HashSet<>(current.keySet());
        for(Track item:ordered)if(!remaining.remove(item.identity()))return false;
        return true;
    }

    void deleted(String source,String id){
        getWritableDatabase().delete("tracks","source=? AND media_id=?",new String[]{source,id});
    }

    void deleted(String source,Collection<String> ids){
        if(ids.isEmpty())return;
        write(db->{
            try(SQLiteStatement remove=db.compileStatement("DELETE FROM tracks WHERE source=? AND media_id=?")){
                remove.bindString(1,source);
                for(String id:ids){
                    remove.bindString(2,id);
                    remove.executeUpdateDelete();
                }
            }
            return null;
        });
    }

    // The system album action can target multiple albums and only photos within them.
    // Check only playlist members. Keep entries on denied, null or inconclusive reads.
    void reconcileMediaDeletion(Context context,java.util.Set<String> requested){
        Map<String,List<String>> matches=new HashMap<>();
        try(var rows=getReadableDatabase().rawQuery(
                "SELECT DISTINCT source,media_id FROM tracks WHERE source GLOB 'media.*'",null)){
            while(rows.moveToNext()){
                String id=rows.getString(1);
                if(requested.contains(id))matches.computeIfAbsent(rows.getString(0),ignored->new ArrayList<>()).add(id);
            }
        }
        matches.forEach((source,items)->{
            List<String> gone=new ArrayList<>();
            for(String id:items)try(var rows=context.getContentResolver().query(android.net.Uri.parse(id),
                    new String[]{"_id"},null,null,null)){
                if(rows!=null && !rows.moveToFirst())gone.add(id);
            }catch(RuntimeException failure){Diagnostics.log(Diagnostics.Event.FILE_OP_FAILED,failure);}
            deleted(source,gone);
        });
    }

    void removeSource(String source){
        getWritableDatabase().delete("tracks","source=?",new String[]{source});
    }

    void renamed(String source,Entry original,String newId,String name){
        validateId(newId);
        // A stale entry at the new ID is superseded, retaining the original item's place.
        getWritableDatabase().execSQL("UPDATE OR REPLACE tracks SET media_id=?,name=coalesce(?,name)"+
                " WHERE source=? AND media_id=?",new Object[]{newId,name,source,original.id});
    }

    void relocated(String oldSource,String oldId,String newSource,String newId,String name){
        validateSource(newSource);
        validateId(newId);
        getWritableDatabase().execSQL("UPDATE OR REPLACE tracks SET source=?,media_id=?,name=coalesce(?,name),"+
                "parent_id=NULL,parent_name=NULL WHERE source=? AND media_id=?",
                new Object[]{newSource,newId,name,oldSource,oldId});
    }

    // Only for path-based sources. Binary [folder+'/',folder+'0') matches exact descendants,
    // including literal %, _ and non-BMP characters, and uses the identity index.
    void deletedTree(String source,String folderId){
        validateId(folderId);
        getWritableDatabase().delete("tracks","source=? AND media_id>=? AND media_id<?",
                new String[]{source,folderId+"/",folderId+"0"});
    }

    void renamedTree(String source,String oldId,String newId){
        relocatedTree(source,oldId,source,newId);
    }

    void relocatedTree(String source,String oldId,String newSource,String newId){
        validateSource(newSource);
        validateId(oldId);
        validateId(newId);
        if(source.equals(newSource) && oldId.equals(newId))return;
        if(newId.startsWith(oldId+"/") || oldId.startsWith(newId+"/"))throw new IllegalArgumentException();
        getWritableDatabase().execSQL("UPDATE OR REPLACE tracks SET source=?,media_id=?||substr(media_id,length(?)+1),"+
                "parent_id=NULL,parent_name=NULL WHERE source=? AND media_id>=? AND media_id<?",
                new Object[]{newSource,newId,oldId,source,oldId+"/",oldId+"0"});
    }
}
