package dev.picbranch.index;

import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteStatement;
import android.os.CancellationSignal;
import android.util.LruCache;
import dev.picbranch.index.CaptureTime.Metadata;
import dev.picbranch.source.Sources;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.PhotoTimeline;
import dev.picbranch.core.AlbumStats;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.core.PhotoSearch;
import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import dev.picbranch.source.Sources.HomeImport;
import dev.picbranch.source.Sources.SafRoot;
import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.IntConsumer;

/** Persistent discovery order. Slots are contiguous after every visible transaction. */
public final class Index extends SQLiteOpenHelper {
    private static final int VERSION = 13;
    private static final String MISSING_METADATA="(taken=-2 OR pixel_width=-1)";
    private static final String SAME_STAMP="bytes=?5 AND modified=?6 AND ?6>0 AND changed=?11";
    private static final int BATCH = 96;
    private static final int LOCATION_BATCH = 64;
    private static final int EARLY_PAGE_ROWS = 512;
    private static final int DIRECTORY_CACHE_ROWS = 4096;
    private static final long BATCH_NANOS = TimeUnit.MILLISECONDS.toNanos(200);
    private static final String BROWSE_FIELDS = "id,name,mime,bytes,modified,created,accessed,changed";
    private static final String CAPTURE_ORDER = captureOrder("");
    private static final String PHOTOS_VISIBLE=photoVisibility("images.");
    private static final String FILES_VISIBLE=" AND NOT EXISTS (SELECT 1 FROM images x WHERE x.source=files.source "
            +"AND x.id=files.id AND files.supersedes_photo=0)"+kindVisible("files.",false);
    private static final String FOLDERS_VISIBLE=kindVisible("folders.",true);
    private static final String CONFLICT_INDEX="file_photo_conflicts";
    // A photo can have both a stale video and a newer directory. Count that slot just once.
    private static final String HIDDEN_PHOTOS="SELECT id FROM files INDEXED BY "+CONFLICT_INDEX
            +" WHERE source=?1 AND supersedes_photo=1 UNION SELECT c.id FROM folder_conflicts c"
            +" CROSS JOIN images i ON i.source=c.source AND i.id=c.id WHERE c.source=?1 AND c.folder_wins=1";
    private static final String HIDDEN_PHOTO_COUNT="(SELECT count(*) FROM ("+HIDDEN_PHOTOS+"))";
    private static final String LAST_SLOT="(SELECT total-1 FROM roots WHERE source=?1)";
    private static final String PHOTO_COLUMNS="SELECT i.id,i.name,i.mime,i.bytes,i.modified,f.id,f.name,i.taken,i.created,i.accessed,i.changed";
    private static final String PHOTO_PARENT=" LEFT JOIN folders f ON f.source=i.source AND i.parent<>'' AND f.id=substr(i.parent,2) ";
    private final LruCache<DirectoryKey,DirectorySummary> directorySummaries=new LruCache<>(DIRECTORY_CACHE_ROWS){
        @Override protected int sizeOf(DirectoryKey key,DirectorySummary result){
            return Math.max(16,result.rows()==null?0:result.rows().size());
        }
    };

    public Index(Context context) {
        this(context,"picbranch-index.db");
    }
    Index(Context context,String databaseName) {
        super(context.getApplicationContext(), databaseName, null, VERSION);
        setWriteAheadLoggingEnabled(true);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE roots (source TEXT PRIMARY KEY, token TEXT NOT NULL, "
                + "total INTEGER NOT NULL, complete INTEGER NOT NULL, revision INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE images (source TEXT NOT NULL, id TEXT NOT NULL, "
                + "slot INTEGER NOT NULL, name TEXT NOT NULL, mime TEXT NOT NULL, "
                + "bytes INTEGER NOT NULL, modified INTEGER NOT NULL, seen TEXT NOT NULL, parent TEXT, "
                + "PRIMARY KEY(source,id), UNIQUE(source,slot))");
        createDirectoryIndex(db);
        createFolderSlots(db);
        addBrowseColumns(db);
        addCaptureTime(db);
        createCaptureOrder(db);
        createFiles(db);
        createFolderCaptureOrder(db);
        createConflictIndex(db);
        createFolderConflicts(db);
        addMetadataKeys(db);
    }

    private static void addMetadataKeys(SQLiteDatabase db){
        db.execSQL("DROP INDEX IF EXISTS image_name_order");
        for(String table:new String[]{"images","folders","files"}){
            try(Cursor schema=db.rawQuery("SELECT * FROM "+table+" LIMIT 0",null)){
                if(table.equals("images") && schema.getColumnIndex("pixel_width")<0){
                    db.execSQL("ALTER TABLE images ADD COLUMN pixel_width INTEGER NOT NULL DEFAULT -1");
                    db.execSQL("ALTER TABLE images ADD COLUMN pixel_height INTEGER NOT NULL DEFAULT -1");
                }
                if(schema.getColumnIndex("name_key")<0)
                    db.execSQL("ALTER TABLE "+table+" ADD COLUMN name_key TEXT");
            }
            // Row order and membership must stay stable across cursor window refills.
            try(Cursor rows=db.rawQuery("SELECT rowid,name FROM "+table+" ORDER BY rowid",null);
                SQLiteStatement write=db.compileStatement("UPDATE "+table+" SET name_key=? WHERE rowid=?")){
                while(rows.moveToNext()){
                    write.bindString(1,BrowseOrder.nameKey(rows.getString(1)));
                    write.bindLong(2,rows.getLong(0));
                    write.executeUpdateDelete();
                }
            }
        }
        db.execSQL("DROP INDEX IF EXISTS image_missing_taken");
        db.execSQL("CREATE INDEX IF NOT EXISTS image_missing_metadata ON images(source,slot) WHERE "+MISSING_METADATA);
        db.execSQL("CREATE INDEX image_name_order ON images(source,name_key,id)");
    }

    private static void createDirectoryIndex(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE folders (source TEXT NOT NULL,id TEXT NOT NULL,parent TEXT NOT NULL,"
                + "name TEXT NOT NULL,seen TEXT NOT NULL, PRIMARY KEY(source,id))");
        db.execSQL("CREATE INDEX folder_children ON folders(source,parent,name,id)");
        db.execSQL("CREATE INDEX image_children ON images(source,parent,name,id)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if(oldVersion<1 || oldVersion>=VERSION || newVersion!=VERSION)throw new IllegalStateException("缺少索引迁移");
        if(oldVersion>=11){
            addMetadataKeys(db);
            return;
        }
        if (oldVersion == 1) {
            // Old rows still have usable slots and thumbnails. Only a fresh enumeration knows their parents.
            db.execSQL("ALTER TABLE images ADD COLUMN parent TEXT");
            createDirectoryIndex(db);
        }
        if(oldVersion<3)createFolderSlots(db);
        if(oldVersion<4)addBrowseColumns(db);
        if(oldVersion<5)addCaptureTime(db);
        if(oldVersion<6)createCaptureOrder(db);
        if(oldVersion<7)createFiles(db);
        else if(oldVersion<8){
            db.execSQL("ALTER TABLE files ADD COLUMN supersedes_photo INTEGER NOT NULL DEFAULT 1");
            // Carry forward the classification that was visible in the v7 mixed listing.
            db.execSQL("UPDATE files SET supersedes_photo=0 WHERE seen<>(SELECT token FROM roots WHERE source=files.source)"
                    +" AND EXISTS (SELECT 1 FROM images WHERE source=files.source AND id=files.id)");
        }
        if(oldVersion<10){
            createFolderCaptureOrder(db);
            db.execSQL("ALTER TABLE roots ADD COLUMN revision INTEGER NOT NULL DEFAULT 0");
            // Old versions marked every ordinary file. Keep the decision only for actual overlaps.
            db.execSQL("UPDATE files SET supersedes_photo=0 WHERE supersedes_photo=1"+noCachedPhoto("files."));
            createConflictIndex(db);
        }
        createFolderConflicts(db);
        addMetadataKeys(db);
        // Only the active scan's token is ordered in older databases. If neither row was
        // observed by it, preserve the directory route until the provider confirms a kind.
        db.execSQL("INSERT INTO folder_conflicts SELECT f.source,f.id,"
                +"CASE WHEN f.seen=r.token THEN 1 WHEN i.seen=r.token OR v.seen=r.token THEN 0 ELSE 1 END"
                +" FROM folders f JOIN roots r ON r.source=f.source"
                +" LEFT JOIN images i ON i.source=f.source AND i.id=f.id"
                +" LEFT JOIN files v ON v.source=f.source AND v.id=f.id WHERE i.id IS NOT NULL OR v.id IS NOT NULL");
    }
    private static void addBrowseColumns(SQLiteDatabase db){
        for(String table:new String[]{"images","folders"})
            for(String name:new String[]{"created","accessed","changed"})
                db.execSQL("ALTER TABLE "+table+" ADD COLUMN "+name+" INTEGER NOT NULL DEFAULT -1");
        db.execSQL("ALTER TABLE folders ADD COLUMN modified INTEGER NOT NULL DEFAULT -1");
    }
    private static void createFolderSlots(SQLiteDatabase db) {
        db.execSQL("CREATE INDEX image_folder_slots ON images(source,parent,slot)");
    }
    private static void addCaptureTime(SQLiteDatabase db){
        db.execSQL("ALTER TABLE images ADD COLUMN taken INTEGER NOT NULL DEFAULT -2");
    }

    private static void createCaptureOrder(SQLiteDatabase db){
        db.execSQL("CREATE INDEX image_capture_order ON images(source,"+CAPTURE_ORDER+")");
    }

    private static void createFolderCaptureOrder(SQLiteDatabase db){
        db.execSQL("CREATE INDEX IF NOT EXISTS image_folder_capture_order ON images(source,parent,"+CAPTURE_ORDER+")");
    }

    private static void createFiles(SQLiteDatabase db){
        db.execSQL("CREATE TABLE files (source TEXT NOT NULL,id TEXT NOT NULL,parent TEXT NOT NULL,"
                +"slot INTEGER NOT NULL,name TEXT NOT NULL,mime TEXT NOT NULL,bytes INTEGER NOT NULL,"
                +"modified INTEGER NOT NULL,created INTEGER NOT NULL,accessed INTEGER NOT NULL,changed INTEGER NOT NULL,"
                +"seen TEXT NOT NULL,video INTEGER NOT NULL,supersedes_photo INTEGER NOT NULL DEFAULT 0,PRIMARY KEY(source,id))");
        db.execSQL("CREATE INDEX file_children ON files(source,parent,name,id)");
        db.execSQL("CREATE INDEX file_videos ON files(source,parent) WHERE video=1");
        db.execSQL("CREATE INDEX file_video_capture_order ON files(source,(modified<0),modified DESC,name COLLATE NOCASE,id) WHERE video=1");
    }

    private static void createConflictIndex(SQLiteDatabase db){
        db.execSQL("CREATE INDEX "+CONFLICT_INDEX+" ON files(source,id) WHERE supersedes_photo=1");
    }

    private static void createFolderConflicts(SQLiteDatabase db){
        db.execSQL("CREATE TABLE folder_conflicts(source TEXT NOT NULL,id TEXT NOT NULL,folder_wins INTEGER NOT NULL,"
                +"PRIMARY KEY(source,id)) WITHOUT ROWID");
    }

    private static String noCachedPhoto(String fileAlias){
        return " AND NOT EXISTS (SELECT 1 FROM images x WHERE x.source="+fileAlias+"source AND x.id="+fileAlias+"id)";
    }

    private static String photoTime(String alias){
        return "CASE WHEN "+alias+"taken>0 THEN "+alias+"taken ELSE "+alias+"modified END";
    }

    private static String captureOrder(String alias){
        return "("+photoTime(alias)+"<0),"+photoTime(alias)+" DESC,"+alias+"name COLLATE NOCASE,"+alias+"id";
    }

    public int count(String key) { return state(key,"total",null); }

    public record AlbumPreview(int photos,int videos,Entry cover) {}

    /** Read the shelf counts and cover from the same committed view, including partial scans. */
    public AlbumPreview albumPreview(String key,String selected,boolean includeVideos){
        String first="(SELECT slot FROM images WHERE source=?1"+PHOTOS_VISIBLE+" ORDER BY slot LIMIT 1)";
        String cover=selected==null?first:"COALESCE((SELECT slot FROM images WHERE source=?1 AND id=?2"
                +PHOTOS_VISIBLE+"),"+first+")";
        String videos=includeVideos?"(SELECT count(*) FROM files WHERE source=?1 AND video=1"+FILES_VISIBLE+")":"0";
        String sql=PHOTO_COLUMNS+",r.total-"+HIDDEN_PHOTO_COUNT+","+videos
                +" FROM roots r LEFT JOIN images i ON i.source=r.source AND i.slot="+cover+PHOTO_PARENT+"WHERE r.source=?1";
        String[] args=selected==null?new String[]{key}:new String[]{key,selected};
        try(Cursor c=getReadableDatabase().rawQuery(sql,args)){
            if(!c.moveToFirst())return new AlbumPreview(0,0,null);
            return new AlbumPreview(c.getInt(11),c.getInt(12),c.isNull(0)?null:readPhoto(c));
        }
    }

    // TOTAL rounds above 2^53 and SUM(bytes) can overflow. Each half fits SUM for up to
    // Integer.MAX_VALUE entries. Only a combined value above Long.MAX_VALUE saturates on CAST.
    private static String byteSum(String nonnegative){
        return "CAST(SUM(("+nonnegative+") >> 32) * 4294967296 + SUM(("+nonnegative+") & 4294967295) AS INTEGER)";
    }

    public AlbumStats albumStats(String key){
        String query="SELECT COALESCE("+byteSum("CASE WHEN bytes>=0 THEN bytes END")+", "
                +"CASE WHEN COUNT(*)=0 AND (SELECT complete FROM roots WHERE source=?1)=1 THEN 0 ELSE -1 END), "
                +"IFNULL(MAX(modified),-1),IFNULL(MAX(created),-1),IFNULL(MAX(accessed),-1),IFNULL(MAX(changed),-1), "
                +"IFNULL(MAX("+photoTime("")+"),-1) "
                +"FROM images WHERE source=?1"+PHOTOS_VISIBLE;
        try(Cursor c=getReadableDatabase().rawQuery(query,new String[]{key})){
            c.moveToFirst();
            return new AlbumStats(c.getLong(0),c.getLong(1),c.getLong(2),c.getLong(3),c.getLong(4),-1,c.getLong(5));
        }
    }
    public boolean isComplete(String key) { return state(key,"complete",null)!=0; }

    public void invalidateCapture(String source,String id){
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransactionNonExclusive();
        try(SQLiteStatement reset=db.compileStatement("UPDATE images SET taken=-2,pixel_width=-1,pixel_height=-1 WHERE source=? AND id=?")){
            reset.bindString(1,source);
            reset.bindString(2,id);
            if(reset.executeUpdateDelete()>0)
                db.execSQL("UPDATE roots SET revision=revision+1 WHERE source=?",new Object[]{source});
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
    }

    public String pendingCaptureToken(String key){
        try(Cursor c=rawBrowseQuery("SELECT token FROM roots WHERE source=?1 AND complete=1"
                +" AND EXISTS (SELECT 1 FROM images WHERE source=?1 AND "+MISSING_METADATA+")",new String[]{key},null)){
            return c.moveToFirst()?c.getString(0):null;
        }
    }

    private int state(String key,String column,CancellationSignal signal) {
        try(Cursor c=rawBrowseQuery("SELECT "+column+" FROM roots WHERE source=?",new String[]{key},signal)){
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public int position(String key, String fileId) {
        return position(key,fileId,null);
    }

    private int position(String key,String fileId,CancellationSignal signal){
        if (fileId == null) return -1;
        try(Cursor c=rawBrowseQuery("SELECT slot FROM images WHERE source=? AND id=?",new String[]{key,fileId},signal)){
            return c.moveToFirst() ? c.getInt(0) : -1;
        }
    }

    public String displayPath(String key,String id) {
        SQLiteDatabase db=getReadableDatabase();
        ArrayDeque<String> names=new ArrayDeque<>();
        String parent;
        try(Cursor c=db.rawQuery("SELECT name,parent FROM images WHERE source=? AND id=?",new String[]{key,id})){
            if(!c.moveToFirst())return "";
            names.addFirst(c.getString(0));parent=c.getString(1);
        }
        HashSet<String> seen=new HashSet<>();
        while(parent!=null&&!parent.isEmpty()&&seen.add(parent)){
            try(Cursor c=db.rawQuery("SELECT name,parent FROM folders WHERE source=? AND id=?",
                    new String[]{key,parent.substring(1)})){
                if(!c.moveToFirst()){names.addFirst("…");break;}
                names.addFirst(c.getString(0));parent=c.getString(1);
            }
        }
        return String.join("/",names);
    }
    private int slot(String sql,String key,String id) {
        if(id==null)return -1;
        try(Cursor c=getReadableDatabase().rawQuery(sql,new String[]{key,id})){
            return c.moveToFirst()&&!c.isNull(0)?c.getInt(0):-1;
        }
    }
    private static final String HERE="(SELECT parent FROM images WHERE source=?1 AND id=?2)";
    public int folderBoundary(String key,String id,int direction) {
        return slot("SELECT "+(direction<0?"MIN":"MAX")+"(slot) FROM images WHERE source=?1 AND parent="+HERE,key,id);
    }
    public int neighborInFolder(String key,String id,int direction) {
        return neighborInFolder(key,id,direction,false);
    }
    public int visibleNeighborInFolder(String key,String id,int direction){return neighborInFolder(key,id,direction,true);}
    private int neighborInFolder(String key,String id,int direction,boolean visible){
        String candidate="SELECT slot FROM images WHERE source=?1 AND parent="+HERE+" AND slot "+(direction<0?"<":">")
                +" (SELECT slot FROM images WHERE source=?1 AND id=?2)"+(visible?PHOTOS_VISIBLE:"")
                +" ORDER BY slot "+(direction<0?"DESC":"ASC")+" LIMIT 1";
        return slot(visible?"SELECT slot-"+conflictsBefore("candidate.slot",false)+" FROM ("+candidate+") candidate":candidate,key,id);
    }

    public int adjacentFolder(String key,String id,int direction) {
        return adjacentFolder(key,id,direction,false);
    }
    public int visibleAdjacentFolder(String key,String id,int direction){return adjacentFolder(key,id,direction,true);}
    private int adjacentFolder(String key,String id,int direction,boolean visible){
        // Each populated directory is ordered by its first slot, even after refresh appends new
        // files from that directory at the end. Empty folders have no representative image.
        String filter=visible?PHOTOS_VISIBLE:"";
        String bounds="WITH parents(p) AS (SELECT '' UNION ALL SELECT 'd'||id FROM folders WHERE source=?1), "
                +"borders AS (SELECT p,(SELECT MIN(slot) FROM images WHERE source=?1 AND parent=p"+filter+") firstSlot,"
                +"(SELECT MAX(slot) FROM images WHERE source=?1 AND parent=p"+filter+") lastSlot FROM parents) ";
        String candidate="SELECT "+(direction<0?"lastSlot":"firstSlot")+" AS slot FROM borders WHERE firstSlot "+(direction<0?"<":">")
                +" (SELECT MIN(slot) FROM images WHERE source=?1 AND parent="+HERE+filter+") ORDER BY firstSlot "
                +(direction<0?"DESC":"ASC")+" LIMIT 1";
        String sql=bounds+(visible?"SELECT slot-"+conflictsBefore("candidate.slot",false)+" FROM ("+candidate+") candidate":candidate);
        return slot(sql,key,id);
    }

    public List<Entry> page(String key, int offset, int limit) {
        return page(key,offset,limit,null);
    }

    public List<Entry> page(String key,int offset,int limit,CancellationSignal signal){
        if (offset < 0 || limit < 0) throw new IllegalArgumentException("分页参数必须为非负数");
        return readPhotoPage(PHOTO_COLUMNS+" FROM images i"+PHOTO_PARENT+"WHERE i.source=? AND i.slot>=? ORDER BY i.slot LIMIT ?",
                new String[]{key,Integer.toString(offset),Integer.toString(limit)},limit,signal);
    }

    private List<Entry> visibleRootPhotoPage(String key,boolean desc,int offset,int limit,CancellationSignal signal){
        // Seek from the requested end, skipping one visible row per conflict already passed.
        String[] args={key,Integer.toString(offset),Integer.toString(limit)};
        if(desc){
            String start=LAST_SLOT+"-?2";
            String sql="SELECT "+BROWSE_FIELDS+",0,taken FROM images WHERE source=?1 AND slot<="+start
                    +PHOTOS_VISIBLE+" ORDER BY slot DESC LIMIT ?3 OFFSET "+conflictsBefore(start,true);
            return readBrowse(sql,args,limit,signal);
        }
        String sql=PHOTO_COLUMNS+" FROM images i"+PHOTO_PARENT+"WHERE i.source=?1 AND i.slot>=?2"
                +photoVisibility("i.")+" ORDER BY i.slot LIMIT ?3 OFFSET "+conflictsBefore("?2",false);
        return readPhotoPage(sql,args,limit,signal);
    }

    private static String conflictsBefore(String slot,boolean desc){
        return "(SELECT count(*) FROM ("+HIDDEN_PHOTOS+") x CROSS JOIN images hidden"
                +" ON hidden.source=?1 AND hidden.id=x.id WHERE hidden.slot"+(desc?">":"<")+slot+")";
    }

    private List<Entry> readPhotoPage(String sql,String[] args,int limit,CancellationSignal signal){
        List<Entry> result = new ArrayList<>(Math.min(limit, BATCH));
        try (Cursor c = rawBrowseQuery(sql,args,signal)) {
            while (c.moveToNext()) result.add(readPhoto(c));
        }
        return result;
    }

    private static Entry readPhoto(Cursor c){
        return new Entry(c.getString(0),c.getString(1),c.getString(2),false,c.getLong(3),c.getLong(4),
                c.getString(5),c.getString(6),c.getLong(8),c.getLong(9),c.getLong(10)).withTaken(c.getLong(7));
    }

    private static String parentKey(String id) { return id == null ? "" : "d"+id; }

    // Follow parent keys through folder_children, including when table statistics favor a scan.
    private static final String SUBTREE="tree(parent) AS (SELECT ?2 UNION SELECT 'd'||f.id FROM tree t "
            +"CROSS JOIN folders f ON f.source=?1 AND f.parent=t.parent)";
    private enum Scope { ITEMS, DIRECT, RECURSIVE }
    private enum ExtraFiles {
        PHOTOS, VIDEOS, ALL;
        boolean includesFiles(){return this==VIDEOS || this==ALL;}
    }

    private static String nameFilter(String column,int parameter){
        return parameter==0?"":" AND "+column+" LIKE ?"+parameter+" ESCAPE '\\'";
    }

    private static boolean dated(PhotoSearch pattern){return pattern!=null && pattern.dated();}

    private static boolean sized(PhotoSearch pattern){return pattern!=null && pattern.sized();}

    private static String pixelFilter(PhotoSearch pattern,String alias){
        return sized(pattern)?" AND "+pattern.pixels().sql(alias+"pixel_width",alias+"pixel_height"):"";
    }

    private static String dateFilter(PhotoSearch pattern,String column,int param){
        if(!dated(pattern))return "";
        // Bind as integers: computed CASE expressions and VALUES have no SQLite type affinity.
        return " AND ("+column+")>=CAST(?"+(param+1)+" AS INTEGER) AND ("+column+")<CAST(?"+(param+2)+" AS INTEGER)";
    }

    private static String[] withSearch(PhotoSearch pattern,String... params){
        if(pattern==null)return params;
        String[] args=Arrays.copyOf(params,params.length+(pattern.dated()?3:1));
        args[params.length]=pattern.like()==null?"%":pattern.like();
        if(pattern.dated()){
            args[params.length+1]=Long.toString(pattern.from());
            args[params.length+2]=Long.toString(pattern.until());
        }
        return args;
    }
    private static String browseWhere(String parent,Scope scope,int searchParameter){
        return (scope==Scope.RECURSIVE?(parent==null?"":" AND parent IN (SELECT parent FROM tree)"):" AND parent=?2")
                +nameFilter("name",searchParameter);
    }

    private static String kindVisible(String alias,boolean folder){
        return " AND NOT EXISTS (SELECT 1 FROM folder_conflicts fc WHERE fc.source="+alias+"source"
                +" AND fc.id="+alias+"id AND fc.folder_wins="+(folder?0:1)+")";
    }

    private static String photoVisibility(String alias){
        return " AND NOT EXISTS (SELECT 1 FROM files x INDEXED BY "+CONFLICT_INDEX+" WHERE x.source="
                +alias+"source AND x.id="+alias+"id AND x.supersedes_photo=1)"+kindVisible(alias,false);
    }

    private static String visibleFiles(ExtraFiles extras){
        return (extras==ExtraFiles.VIDEOS?" AND video=1":"")+FILES_VISIBLE;
    }

    private static boolean usesFolderSummary(BrowseOrder order){return order==BrowseOrder.SIZE || order==BrowseOrder.TAKEN;}

    private static String folderRollup(BrowseOrder order,ExtraFiles extras,int searchParameter){
        String branches="branches(root,parent) AS (SELECT id,'d'||id FROM folders WHERE source=?1 AND parent=?2"
                +FOLDERS_VISIBLE+nameFilter("name",searchParameter)
                +" UNION SELECT b.root,'d'||f.id FROM branches b CROSS JOIN folders f ON f.source=?1 AND f.parent=b.parent), ";
        if(order==BrowseOrder.SIZE && extras==ExtraFiles.ALL){
            return branches+"branch_sizes AS (SELECT b.root,images.bytes FROM branches b CROSS JOIN images "
                    +"ON images.source=?1 AND images.parent=b.parent WHERE images.bytes>=0"+PHOTOS_VISIBLE
                    +" UNION ALL SELECT b.root,files.bytes FROM branches b CROSS JOIN files "
                    +"ON files.source=?1 AND files.parent=b.parent WHERE files.bytes>=0"+FILES_VISIBLE+"), "
                    +"summaries AS (SELECT root,"+byteSum("bytes")+" bytes FROM branch_sizes GROUP BY root), ";
        }
        if(order==BrowseOrder.SIZE){
            return branches+"summaries AS (SELECT b.root,"+byteSum("i.bytes")+" bytes"
                    +" FROM branches b CROSS JOIN images i ON i.source=?1 AND i.parent=b.parent AND i.bytes>=0"+photoVisibility("i.")
                    +" GROUP BY b.root), ";
        }
        // Resolve the newest dated photo of each descendant without scanning its entire folder.
        return branches+"summaries AS (SELECT b.root,MAX((SELECT "+photoTime("i.")
                +" FROM images i INDEXED BY image_folder_capture_order WHERE i.source=?1 AND i.parent=b.parent"
                +photoVisibility("i.")
                +" ORDER BY "+captureOrder("i.")+" LIMIT 1)) taken FROM branches b GROUP BY b.root), ";
    }

    private static String folderDate(BrowseOrder order){return order==BrowseOrder.TAKEN?"COALESCE(s.taken,f.modified)":"f.modified";}

    private static String folderProjection(BrowseOrder order,int searchParameter){
        return "SELECT f.id,f.name,'',"+(order==BrowseOrder.SIZE?"COALESCE(s.bytes,0)":"-1")
                +",f.modified,f.created,f.accessed,f.changed,1,-1,"+folderDate(order)+",-1,f.name_key"
                +" FROM folders f "+(usesFolderSummary(order)?"LEFT JOIN summaries s ON s.root=f.id ":"")
                +"WHERE f.source=?1 AND f.parent=?2"+kindVisible("f.",true)+nameFilter("f.name",searchParameter);
    }

    private static String browseQuery(String parent,Scope scope,BrowseOrder order,ExtraFiles extras,int searchParameter,
                                      boolean boundPage,PhotoSearch pattern){
        String base="WITH RECURSIVE ";
        boolean recursive=scope==Scope.RECURSIVE, includeFolders=scope==Scope.ITEMS && !dated(pattern) && !sized(pattern);
        if(recursive && parent!=null)base+=SUBTREE+", ";
        boolean folderDates=includeFolders && order==BrowseOrder.TAKEN;
        if(includeFolders && usesFolderSummary(order))base+=folderRollup(order,extras,searchParameter);
        String where=browseWhere(parent,scope,searchParameter);
        // Preserve prior rows on interrupted scans while showing a reclassified native ID only once.
        String files=!extras.includesFiles()?null:"SELECT "+BROWSE_FIELDS
                +",0,slot,modified,-1,name_key FROM files WHERE source=?1"+where+visibleFiles(extras)+dateFilter(pattern,"files.modified",searchParameter);
        String photos="SELECT "+BROWSE_FIELDS+",0 dir,slot,"+photoTime("images.")+" taken,images.taken capture_time,name_key"
                +" FROM images WHERE source=?1"+where+PHOTOS_VISIBLE+pixelFilter(pattern,"")+dateFilter(pattern,photoTime("images."),searchParameter);
        String date=folderDate(order);
        String folders=includeFolders?folderProjection(order,searchParameter):null;
        if(boundPage && includeFolders){
            // The final page can consume at most offset+limit entries from each ordered stream.
            String cap=" LIMIT (?3+?4)), ";
            String photoOrder=folderDates?captureOrder("images."):"images.name,images.id";
            String fileOrder=folderDates?"(modified<0),modified DESC,name COLLATE NOCASE,id":"name,id";
            String folderOrder=folderDates?"("+date+"<0),"+date+" DESC,f.name COLLATE NOCASE,f.id":"f.name,f.id";
            base+="photo_page AS ("+photos+" ORDER BY "+photoOrder+cap;
            if(files!=null)base+="file_page AS ("+files+" ORDER BY "+fileOrder+cap;
            base+="folder_page AS ("+folders+" ORDER BY "+folderOrder+cap;
            photos="SELECT * FROM photo_page";
            files=files==null?null:"SELECT * FROM file_page";
            folders="SELECT * FROM folder_page";
        }
        StringJoiner items=new StringJoiner(" UNION ALL ",base+"items AS (",") ");
        items.add(photos);
        if(files!=null)items.add(files);
        if(folders!=null)items.add(folders);
        return items.toString();
    }
    public List<Entry> browse(String key,String parent,boolean flat,BrowseOrder order,boolean desc,int offset,int limit){
        return browse(key,parent,flat?Scope.RECURSIVE:Scope.ITEMS,order,desc,offset,limit);
    }
    public List<Entry> browsePhotos(String key,String parent,boolean direct,BrowseOrder order,boolean desc,int offset,int limit){
        return browsePhotos(key,parent,direct,order,desc,offset,limit,null);
    }
    public List<Entry> browsePhotos(String key,String parent,boolean direct,BrowseOrder order,boolean desc,
                                   int offset,int limit,CancellationSignal signal){
        return browse(key,parent,direct?Scope.DIRECT:Scope.RECURSIVE,order,desc,offset,limit,ExtraFiles.PHOTOS,null,signal);
    }

    public List<Entry> homePhotos(List<HomeImport> imports,BrowseOrder order,boolean descending,String query,
                                 int offset,int limit,CancellationSignal signal){
        return homePhotos(imports,order,descending,query,offset,limit,signal,null);
    }
    public List<Entry> homePhotos(List<HomeImport> imports,BrowseOrder order,boolean descending,String query,
                                 int offset,int limit,CancellationSignal signal,FavoriteScope scope){
        if(offset<0 || limit<0)throw new IllegalArgumentException("Invalid page");
        if((scope==null && imports.isEmpty()) || limit==0)return List.of();
        if(scope==null && imports.size()==1){
            HomeImport source=imports.get(0);
            List<Entry> page=explorerPage(source.key(),null,true,false,order,descending,offset,limit,query,signal);
            List<Entry> result=new ArrayList<>(page.size());
            for(Entry photo:page)result.add(homeEntry(source.key(),source.label(),photo));
            return result;
        }
        PhotoSearch pattern=PhotoSearch.parse(query);
        String columns="SELECT source,label,id,name,mime,bytes,modified,created,accessed,changed,capture "
                +"FROM feed ORDER BY "+homeOrder(order,descending)+(dated(pattern)?" LIMIT ?4 OFFSET ?5":" LIMIT ?2 OFFSET ?3");
        List<Entry> page=new ArrayList<>(Math.min(96,limit));
        Map<String,List<Integer>> positions=new HashMap<>();
        Map<String,String> labels=new HashMap<>();
        try(Cursor cursor=rawBrowseQuery(homeFeed(imports,pattern,scope)+columns,
                homePageArgs(pattern,limit,offset),signal)){
            while(cursor.moveToNext()){
                String source=cursor.getString(0);
                positions.computeIfAbsent(source,ignored->new ArrayList<>()).add(page.size());
                labels.putIfAbsent(source,cursor.getString(1));
                Entry photo=new Entry(cursor.getString(2),cursor.getString(3),cursor.getString(4),false,
                        cursor.getLong(5),cursor.getLong(6),null,null,cursor.getLong(7),cursor.getLong(8),cursor.getLong(9))
                        .withTaken(cursor.getLong(10));
                page.add(source.startsWith("media.")?photo.asSystemMedia():photo);
            }
        }
        for(var group:positions.entrySet()){
            String source=group.getKey(),label=labels.get(source);
            List<Integer> slots=group.getValue();
            List<Entry> local=new ArrayList<>(slots.size());
            for(int slot:slots)local.add(page.get(slot));
            if(!source.startsWith("media."))addLocations(source,"",local,signal);
            for(int i=0;i<slots.size();i++)page.set(slots.get(i),homeEntry(source,label,local.get(i)));
        }
        return page;
    }

    private static Entry homeEntry(String source,String label,Entry photo){
        String directory=photo.relativeFolder;
        return photo.withIdentity(new HomePhotoId(source,photo.id).packed()).inDirectory(null,label)
                .withRelativeFolder(directory==null || directory.isEmpty()?label:label+" / "+directory);
    }

    public int homePhotoCount(List<HomeImport> imports,String query,CancellationSignal signal){
        return homePhotoCount(imports,query,signal,null);
    }
    public int homePhotoCount(List<HomeImport> imports,String query,CancellationSignal signal,FavoriteScope scope){
        if((scope==null && imports.isEmpty()))return 0;
        if(scope==null && imports.size()==1)return explorerCount(imports.get(0).key(),null,true,false,query,signal);
        PhotoSearch pattern=PhotoSearch.parse(query);
        try(Cursor c=rawBrowseQuery(homeFeed(imports,pattern,scope)+"SELECT count(*) FROM feed",
                pattern==null?null:withSearch(pattern),signal)){
            c.moveToFirst();return c.getInt(0);
        }
    }

    public int homePhotoPosition(List<HomeImport> imports,BrowseOrder order,boolean descending,String query,
                                 HomePhotoId photo,CancellationSignal signal){
        return homePhotoPosition(imports,order,descending,query,photo,signal,null);
    }
    public int homePhotoPosition(List<HomeImport> imports,BrowseOrder order,boolean descending,String query,
                                 HomePhotoId photo,CancellationSignal signal,FavoriteScope scope){
        HomeImport source=null;
        for(HomeImport candidate:imports)if(candidate.key().equals(photo.source())){source=candidate;break;}
        if(source==null && scope==null)return -1;
        if(scope==null && imports.size()==1)return explorerPosition(source.key(),null,true,false,order,descending,photo.id(),false,query,signal);
        PhotoSearch pattern=PhotoSearch.parse(query);
        String path=source==null?null:source.prefix()+photo.id();
        try(Cursor c=rawBrowseQuery(homeFeed(imports,pattern,scope)+"SELECT source,id,area,path FROM feed ORDER BY "+homeOrder(order,descending),
                pattern==null?null:withSearch(pattern),signal)){
            while(c.moveToNext()){
                if(signal!=null && (c.getPosition()&63)==0)signal.throwIfCanceled();
                if(photo.source().equals(c.getString(0)) && photo.id().equals(c.getString(1))
                        || source!=null && source.area().equals(c.getString(2)) && path.equals(c.getString(3)))return c.getPosition();
            }
        }
        return -1;
    }

    /** Use the exact feed union, search, alias rules and tie-breakers of the displayed
     * page. Only one timestamp per row crosses the cursor, never a full Entry list. */
    public PhotoTimeline homeTimeline(List<HomeImport> imports,BrowseOrder order,boolean descending,
                                      String query,CancellationSignal signal,FavoriteScope scope){
        if(scope==null && imports.isEmpty())return PhotoTimeline.NONE;
        if(scope==null && imports.size()==1)
            return timeline(imports.get(0).key(),null,false,order,descending,query,signal);
        PhotoSearch pattern=PhotoSearch.parse(query);
        String sql=homeFeed(imports,pattern,scope)+"SELECT "+PhotoTimeline.basis(order).column
                +" FROM feed ORDER BY "+homeOrder(order,descending);
        return readTimeline(sql,pattern==null?null:withSearch(pattern),signal);
    }

    public PhotoTimeline timeline(String key,String parent,boolean videos,BrowseOrder order,boolean desc,
                                  String query,CancellationSignal signal){
        PhotoSearch pattern=PhotoSearch.parse(query);
        if(order==BrowseOrder.ADDED)order=BrowseOrder.DEFAULT;
        // The recursive projection already falls back to modified for missing captures and videos.
        String sql=browseQuery(parent,Scope.RECURSIVE,order,extraFiles(true,videos,pattern),pattern==null?0:3,false,pattern)
                +"SELECT "+PhotoTimeline.basis(order).column+" FROM items ORDER BY "+order.indexSql(desc);
        String[] args=parent==null && pattern==null?new String[]{key}:withSearch(pattern,key,parentKey(parent));
        return readTimeline(sql,args,signal);
    }

    private PhotoTimeline readTimeline(String sql,String[] args,CancellationSignal signal){
        PhotoTimeline.Builder days=new PhotoTimeline.Builder(java.time.ZoneId.systemDefault());
        try(Cursor rows=rawBrowseQuery(sql,args,signal)){
            while(rows.moveToNext()){
                if(signal!=null && (rows.getPosition()&63)==0)signal.throwIfCanceled();
                days.add(rows.getLong(0));
            }
        }
        if(signal!=null)signal.throwIfCanceled();
        return days.build();
    }

    private static String homeOrder(BrowseOrder order,boolean descending){
        return (order==BrowseOrder.ADDED?BrowseOrder.DEFAULT:order).indexSql(descending)+",source";
    }

    public record FavoriteScope(boolean only,boolean videos,List<HomePhotoId> marks,List<Entry> media) {}

    private static String quote(String value){return DatabaseUtils.sqlEscapeString(value==null?"":value);}

    private static String[] homePageArgs(PhotoSearch pattern,int limit,int offset){
        String[] args=Arrays.copyOf(withSearch(pattern),dated(pattern)?5:3);
        if(pattern==null)args[0]="";
        args[args.length-2]=Integer.toString(limit);
        args[args.length-1]=Integer.toString(offset);
        return args;
    }
    private static String homeFeed(List<HomeImport> imports,PhotoSearch pattern,FavoriteScope scope){
        // Quoted values keep even very large source sets within SQLite's bind variable limit.
        var grants=new StringJoiner(",","WITH grants(source,area,prefix,label) AS (VALUES ","), ");
        Set<String> areas=new HashSet<>();
        boolean canOverlap=false;
        for(HomeImport grant:imports){
            canOverlap|=!areas.add(grant.area());
            grants.add("("+DatabaseUtils.sqlEscapeString(grant.key())+","+DatabaseUtils.sqlEscapeString(grant.area())+","+
                    DatabaseUtils.sqlEscapeString(grant.prefix())+","+DatabaseUtils.sqlEscapeString(grant.label())+")");
        }
        int search=pattern==null?0:1;
        // A SAF provider's document ID is scoped by its authority. For SMB, compare the exact
        // share-relative path (including case), since two case variants can be distinct files.
        String path="(g.prefix||i.id)";
        String excludeAliases=canOverlap?" AND NOT EXISTS (SELECT 1 FROM grants h CROSS JOIN images j "
                +"ON j.source=h.source AND j.id=substr("+path+",length(h.prefix)+1) "
                +"WHERE h.area=g.area AND h.source<g.source AND substr("+path+",1,length(h.prefix))=h.prefix"
                +photoVisibility("j.")+pixelFilter(pattern,"j.")+nameFilter("j.name",search)+dateFilter(pattern,photoTime("j."),search)
                +(scope!=null && scope.only()?" AND (j.source,j.id) IN (SELECT source,id FROM marked)":"")+")":"";
        if(imports.isEmpty())grants.add("(NULL,NULL,NULL,NULL)");
        String base=grants+(scope==null?"feed":"base")+" AS (SELECT i.source,g.label,g.area,"+path+" path,i.id,i.name,i.mime,i.bytes,i.modified,"
                +" i.created,i.accessed,i.changed,i.slot,0 dir,"+photoTime("i.")+" taken,i.taken capture,i.name_key "
                +"FROM grants g CROSS JOIN images i ON i.source=g.source WHERE 1"+photoVisibility("i.")
                +nameFilter("i.name",search)+pixelFilter(pattern,"i.")+dateFilter(pattern,photoTime("i."),search)+excludeAliases+") ";
        if(scope==null)return base;

        // Keep the live MediaStore rows in this single statement. Never persist media
        // metadata in the imported-source index or use it after a grant change.
        var marked=new StringJoiner(",",", marked(source,id) AS (VALUES ",")");
        for(HomePhotoId photo:scope.marks())marked.add("("+quote(photo.source())+","+quote(photo.id())+")");
        if(scope.marks().isEmpty())marked.add("(NULL,NULL)");
        String photos="SELECT * FROM base";
        if(scope.only())photos+=" WHERE (source,id) IN (SELECT source,id FROM marked)";
        if(scope.videos() && !sized(pattern))photos+=" UNION ALL SELECT files.source,g.label,g.area,g.prefix||files.id,files.id,"
                +"files.name,files.mime,files.bytes,files.modified,files.created,files.accessed,files.changed,"
                +"files.slot,0,files.modified,-1,files.name_key FROM marked m JOIN grants g ON g.source=m.source "
                +"JOIN files ON files.source=m.source AND files.id=m.id WHERE files.video=1"+FILES_VISIBLE
                +nameFilter("files.name",search)+dateFilter(pattern,"files.modified",search)
                +(canOverlap?" AND NOT EXISTS (SELECT 1 FROM marked n JOIN grants h ON n.source=h.source "
                        +"JOIN files v ON v.source=n.source AND v.id=n.id WHERE h.area=g.area AND h.source<g.source "
                        +"AND h.prefix||v.id=g.prefix||files.id AND v.video=1"+FILES_VISIBLE.replace("files.","v.")
                        +nameFilter("v.name",search)+dateFilter(pattern,"v.modified",search)+")":"");
        if(scope.media().isEmpty())return base+marked+", feed AS ("+photos+") ";
        var media=new StringJoiner(",",", media(source,label,area,path,id,name,mime,bytes,modified,created,"
                +"accessed,changed,slot,dir,taken,capture,name_key) AS (VALUES ",")");
        for(Entry entry:scope.media()){
            HomePhotoId photo=HomePhotoId.unpack(entry.id);
            String source=quote(photo.source()),id=quote(photo.id());
            media.add("("+source+","+quote(entry.parentName)+","+source+","+id+","+id+","+quote(entry.name)
                    +","+quote(entry.mime)+","+entry.size+","+entry.modified+",-1,-1,-1,0,0,"
                    +(entry.taken>0?entry.taken:entry.modified)+","+entry.taken+","+quote(BrowseOrder.nameKey(entry.name))+")");
        }
        return base+marked+media+", feed AS ("+photos+" UNION ALL SELECT * FROM media WHERE 1"
                +nameFilter("name",search)+dateFilter(pattern,"taken",search)+") ";
    }
    // A root photo page has no directory rows. Sorting by the constant directory flag
    // would still force SQLite to re-sort ties instead of streaming the name index.
    static String rootNamePageSql(boolean descending,PhotoSearch pattern){
        return "SELECT "+BROWSE_FIELDS+",0,taken FROM images WHERE source=?1"
                +nameFilter("name",pattern==null?0:4)+pixelFilter(pattern,"")+PHOTOS_VISIBLE+" ORDER BY name_key"
                +(descending?" DESC":"")+",id LIMIT ?2 OFFSET ?3";
    }

    private List<Entry> browse(String key,String parent,Scope scope,BrowseOrder order,boolean desc,int offset,int limit){
        return browse(key,parent,scope,order,desc,offset,limit,ExtraFiles.PHOTOS,null,null);
    }
    private List<Entry> browse(String key,String parent,Scope scope,BrowseOrder order,boolean desc,int offset,int limit,
                               ExtraFiles extras,PhotoSearch pattern,CancellationSignal signal){
        if(offset<0 || limit<0)throw new IllegalArgumentException("分页参数必须为非负数");
        if(order==BrowseOrder.ADDED)order=BrowseOrder.DEFAULT;
        if(scope==Scope.ITEMS && pattern==null && usesFolderSummary(order) && limit>0){
            List<Entry> cached=pageWithFolderSummary(key,parent,order,desc,offset,limit,extras,signal);
            if(cached!=null)return cached;
        }
        if(scope==Scope.DIRECT && order==BrowseOrder.DEFAULT){
            // Match the photo rows in the directory, including its indexed name order in the default direction.
            String orderBy=desc?"slot DESC":"name,id";
            return readBrowse("SELECT "+BROWSE_FIELDS+",0,taken FROM images WHERE source=? AND parent=?"
                    +PHOTOS_VISIBLE+" ORDER BY "+orderBy+" LIMIT ? OFFSET ?",
                    new String[]{key,parentKey(parent),Integer.toString(limit),Integer.toString(offset)},limit,signal);
        }
        if(order==BrowseOrder.DEFAULT && extras==ExtraFiles.PHOTOS && pattern==null){
            if(scope==Scope.ITEMS && !desc)return children(key,parent,offset,limit,signal);
            if(scope==Scope.RECURSIVE && parent==null)return visibleRootPhotoPage(key,desc,offset,limit,signal);
        }
        if(order==BrowseOrder.NAME && scope==Scope.RECURSIVE && parent==null && !extras.includesFiles() && !dated(pattern)){
            return readBrowse(rootNamePageSql(desc,pattern),
                    withSearch(pattern,key,Integer.toString(limit),Integer.toString(offset)),limit,signal);
        }
        if(order==BrowseOrder.TAKEN && desc && scope==Scope.RECURSIVE && parent==null && !extras.includesFiles()){
            // The default sorted album can read its index directly without sorting every window.
            String sql="SELECT "+BROWSE_FIELDS+",0,taken FROM images WHERE source=?1"
                    +nameFilter("name",pattern==null?0:4)+pixelFilter(pattern,"")+dateFilter(pattern,photoTime("images."),4)+PHOTOS_VISIBLE+" ORDER BY "+CAPTURE_ORDER+" LIMIT ?2 OFFSET ?3";
            return readBrowse(sql,withSearch(pattern,key,Integer.toString(limit),Integer.toString(offset)),limit,signal);
        }
        if(order==BrowseOrder.TAKEN && desc && scope==Scope.RECURSIVE && parent==null && extras==ExtraFiles.VIDEOS){
            // Merge the two capture-ordered indices instead of sorting every image and video for each page.
            String time=photoTime("");
            String find=nameFilter("name",pattern==null?0:4);
            String sql="SELECT "+BROWSE_FIELDS+",0,images.taken,"+time+" moment,("+time+"<0) unknown FROM images WHERE source=?1"
                    +find+dateFilter(pattern,time,4)+PHOTOS_VISIBLE+" UNION ALL SELECT "+BROWSE_FIELDS+",0,-1,modified,(modified<0) FROM files WHERE source=?1 "
                    +"AND video=1"+find+dateFilter(pattern,"files.modified",4)+FILES_VISIBLE+" ORDER BY unknown,moment DESC,name COLLATE NOCASE,id LIMIT ?2 OFFSET ?3";
            return readBrowse(sql,withSearch(pattern,key,Integer.toString(limit),Integer.toString(offset)),limit,signal);
        }
        String orderBy=scope==Scope.ITEMS && order==BrowseOrder.DEFAULT && !desc
                ?"dir DESC,name,id":(scope==Scope.ITEMS && order!=BrowseOrder.DEFAULT?"dir DESC,":"")+order.indexSql(desc);
        boolean boundPage=scope==Scope.ITEMS && (order==BrowseOrder.TAKEN && desc || order==BrowseOrder.DEFAULT && !desc)
                && (long)offset+limit<=EARLY_PAGE_ROWS;
        String sql=browseQuery(parent,scope,order,extras,pattern==null?0:5,boundPage,pattern)
                +"SELECT "+BROWSE_FIELDS+",dir,capture_time FROM items ORDER BY "+orderBy+" LIMIT ?4 OFFSET ?3";
        return readBrowse(sql,withSearch(pattern,key,parentKey(parent),Integer.toString(offset),Integer.toString(limit)),limit,signal);
    }

    private record SourceRevision(String token,long revision) {}
    private record DirectoryKey(String source,String parent,BrowseOrder order,boolean descending,ExtraFiles extras) {}
    private record DirectorySummary(SourceRevision revision,List<Entry> rows) {}

    private SourceRevision sourceRevision(String key,CancellationSignal signal){
        try(Cursor cursor=rawBrowseQuery("SELECT token,revision FROM roots WHERE source=?",new String[]{key},signal)){
            return cursor.moveToFirst()?new SourceRevision(cursor.getString(0),cursor.getLong(1)):null;
        }
    }

    private DirectorySummary folderSummary(String key,String parent,BrowseOrder order,boolean desc,ExtraFiles extras,
                                           CancellationSignal signal){
        SourceRevision revision=sourceRevision(key,signal);
        if(revision==null)return null;
        DirectoryKey scope=new DirectoryKey(key,parent,order,desc,extras);
        DirectorySummary cached=directorySummaries.get(scope);
        if(cached!=null && revision.equals(cached.revision()))return cached;
        // The normal listing ranks folders ahead of every file for both aggregate orders.
        String sql="WITH RECURSIVE "+folderRollup(order,extras,0)
                +"directory_rows("+BROWSE_FIELDS+",dir,slot,taken,capture_time,name_key) AS ("+folderProjection(order,0)+") "
                +"SELECT "+BROWSE_FIELDS+",dir,capture_time FROM directory_rows ORDER BY "+order.indexSql(desc)+" LIMIT ?3";
        int limit=DIRECTORY_CACHE_ROWS+1;
        List<Entry> entries=readBrowse(sql,new String[]{key,parentKey(parent),Integer.toString(limit)},limit,signal);
        if(!revision.equals(sourceRevision(key,signal)))return null;
        // A very wide directory uses the ordinary SQL path for this revision.
        DirectorySummary summary=new DirectorySummary(revision,entries.size()>=limit?null:List.copyOf(entries));
        directorySummaries.put(scope,summary);
        return summary;
    }

    private List<Entry> pageWithFolderSummary(String key,String parent,BrowseOrder order,boolean desc,int offset,int limit,
                                              ExtraFiles extras,CancellationSignal signal){
        DirectorySummary summary=folderSummary(key,parent,order,desc,extras,signal);
        if(summary==null || summary.rows()==null)return null;
        int folders=summary.rows().size();
        List<Entry> result=new ArrayList<>(Math.min(limit,BATCH));
        if(offset<folders)result.addAll(summary.rows().subList(offset,offset+Math.min(limit,folders-offset)));
        int remaining=limit-result.size();
        if(remaining>0)result.addAll(browse(key,parent,Scope.DIRECT,order,desc,Math.max(0,offset-folders),remaining,extras,null,signal));
        // A concurrent writer may commit between the folder segment and the file segment.
        return summary.revision().equals(sourceRevision(key,signal))?result:null;
    }

    public List<Entry> browseWithLocations(String key,String parent,BrowseOrder order,boolean desc,int offset,int limit){
        return explorerPage(key,parent,true,false,order,desc,offset,limit);
    }

    public List<Entry> explorerPage(String key,String parent,boolean flat,boolean includeVideos,BrowseOrder order,boolean desc,
                                    int offset,int limit){
        return explorerPage(key,parent,flat,includeVideos,order,desc,offset,limit,null);
    }

    public List<Entry> explorerPage(String key,String parent,boolean flat,boolean includeVideos,BrowseOrder order,boolean desc,
                                    int offset,int limit,String query){
        return explorerPage(key,parent,flat,includeVideos,order,desc,offset,limit,query,null);
    }

    public List<Entry> explorerPage(String key,String parent,boolean flat,boolean includeVideos,BrowseOrder order,boolean desc,
                                    int offset,int limit,String query,CancellationSignal signal){
        Scope scope=flat?Scope.RECURSIVE:Scope.ITEMS;
        PhotoSearch pattern=PhotoSearch.parse(query);
        ExtraFiles extras=extraFiles(flat,includeVideos,pattern);
        List<Entry> rows=browse(key,parent,scope,order,desc,offset,limit,extras,pattern,signal);
        if(flat)addLocations(key,parentKey(parent),rows,signal);
        return rows;
    }

    public record FolderPreview(Entry selected,Entry automatic,Entry alternate) {}

    /** Resolve only the folders requested by the explorer from its existing photo index. */
    public Map<String,FolderPreview> explorerFolderPreviews(String key,Map<String,String> choices,CancellationSignal signal){
        if(choices.isEmpty())return Map.of();
        HashMap<String,Entry> automatic=new HashMap<>(),alternates=new HashMap<>();
        String first="(SELECT i.slot FROM images i INDEXED BY image_folder_slots WHERE i.source=?1"
                +" AND i.parent='d'||f.id"+photoVisibility("i.")+" ORDER BY i.slot LIMIT 1)";
        // Once a branch has its own photo, a deeper folder cannot replace it.
        String sql="WITH RECURSIVE branch(root,node,cover) AS ("
                +"SELECT f.id,'d'||f.id,"+first+" FROM folders f WHERE f.source=?1"+kindVisible("f.",true)+" AND f.id IN ("
                +bindSlots(choices.size())+") UNION SELECT b.root,'d'||f.id,"+first
                +" FROM branch b CROSS JOIN folders f ON f.source=?1 AND f.parent=b.node WHERE b.cover IS NULL), "
                +"covers AS (SELECT root,MIN(cover) slot FROM branch WHERE cover IS NOT NULL GROUP BY root) "
                +"SELECT c.root,i.id,i.name,i.mime,i.bytes,i.modified,i.changed,a.id,a.name,a.mime,a.bytes,a.modified,a.changed "
                +"FROM covers c CROSS JOIN images i ON i.source=?1 AND i.slot=c.slot "
                +"LEFT JOIN images a ON a.source=?1 AND a.slot=(SELECT n.slot FROM images n INDEXED BY image_folder_slots "
                +"WHERE n.source=?1 AND n.parent=i.parent AND n.slot>i.slot"+photoVisibility("n.")
                +" ORDER BY n.slot LIMIT 1)";
        try(Cursor rows=rawBrowseQuery(sql,coverArgs(key,choices.keySet()),signal)){
            while(rows.moveToNext()){
                String folder=rows.getString(0);
                automatic.put(folder,coverEntry(rows,1));
                if(!rows.isNull(7))alternates.put(folder,coverEntry(rows,7));
            }
        }
        HashSet<String> ids=new HashSet<>(choices.values());
        ids.remove(null);
        HashMap<String,Entry> selected=new HashMap<>();
        if(!ids.isEmpty()){
            // A provider can keep a photo ID when moving it outside the chosen folder.
            // Walk up only from the requested photos, using the same opaque parent edges
            // as the picker. UNION bounds cycles, even during a partial refresh.
            String explicit="WITH RECURSIVE ancestors(photo,folder,parent) AS ("
                    +"SELECT i.id,f.id,f.parent FROM images i CROSS JOIN folders f"
                    +" ON f.source=?1 AND i.parent<>'' AND f.id=substr(i.parent,2)"
                    +" WHERE i.source=?1 AND i.id IN ("+bindSlots(ids.size())+")"+photoVisibility("i.")+kindVisible("f.",true)
                    +" UNION SELECT a.photo,f.id,f.parent FROM ancestors a CROSS JOIN folders f"
                    +" ON f.source=?1 AND a.parent<>'' AND f.id=substr(a.parent,2)"+kindVisible("f.",true)+") "
                    +"SELECT i.id,i.name,i.mime,i.bytes,i.modified,i.changed,a.folder FROM ancestors a"
                    +" CROSS JOIN images i ON i.source=?1 AND i.id=a.photo";
            try(Cursor rows=rawBrowseQuery(explicit,coverArgs(key,ids),signal)){
                while(rows.moveToNext()){
                    String folder=rows.getString(6);
                    if(rows.getString(0).equals(choices.get(folder)))selected.put(folder,coverEntry(rows,0));
                }
            }
        }
        HashMap<String,FolderPreview> previews=new HashMap<>();
        for(String folder:choices.keySet()){
            previews.put(folder,new FolderPreview(selected.get(folder),automatic.get(folder),alternates.get(folder)));
        }
        return previews;
    }

    private static String bindSlots(int count){
        StringJoiner slots=new StringJoiner(",");
        for(int i=0;i<count;i++)slots.add("?"+(i+2));
        return slots.toString();
    }

    private static String[] coverArgs(String source,java.util.Set<String> ids){
        String[] args=new String[ids.size()+1];
        args[0]=source;
        int position=1;
        for(String id:ids)args[position++]=id;
        return args;
    }

    private static Entry coverEntry(Cursor row,int first){
        return new Entry(row.getString(first),row.getString(first+1),row.getString(first+2),false,
                row.getLong(first+3),row.getLong(first+4),null,null,-1,-1,row.getLong(first+5));
    }

    public int explorerCount(String key,String parent,boolean flat,boolean includeVideos){
        return explorerCount(key,parent,flat,includeVideos,null);
    }

    public int explorerCount(String key,String parent,boolean flat,boolean includeVideos,String query){
        return explorerCount(key,parent,flat,includeVideos,query,null);
    }

    public int explorerCount(String key,String parent,boolean flat,boolean includeVideos,String query,CancellationSignal signal){
        PhotoSearch pattern=PhotoSearch.parse(query);
        ExtraFiles extras=extraFiles(flat,includeVideos,pattern);
        if(extras==ExtraFiles.PHOTOS && pattern==null)return browsePhotoCount(key,parent,false,signal);
        Scope scope=flat?Scope.RECURSIVE:Scope.ITEMS;
        String where=browseWhere(parent,scope,pattern==null?0:3);
        String sql=(flat && parent!=null?"WITH RECURSIVE "+SUBTREE+" ":"")
                +"SELECT (SELECT count(*) FROM images WHERE source=?1"+where+PHOTOS_VISIBLE+pixelFilter(pattern,"")+dateFilter(pattern,photoTime("images."),3)+")";
        if(extras.includesFiles())
            sql+=" + (SELECT count(*) FROM files WHERE source=?1"+where+visibleFiles(extras)+dateFilter(pattern,"files.modified",3)+")";
        if(!flat && !dated(pattern) && !sized(pattern))sql+=" + (SELECT count(*) FROM folders WHERE source=?1"+where+FOLDERS_VISIBLE+")";
        String[] args=flat && parent==null && pattern==null?new String[]{key}:withSearch(pattern,key,parentKey(parent));
        try(Cursor cursor=rawBrowseQuery(sql,args,signal)){
            cursor.moveToFirst();
            return cursor.getInt(0);
        }
    }

    public int explorerPosition(String key,String parent,boolean flat,boolean includeVideos,BrowseOrder order,boolean desc,
                                String id,boolean directory){
        return explorerPosition(key,parent,flat,includeVideos,order,desc,id,directory,null);
    }

    public int explorerPosition(String key,String parent,boolean flat,boolean includeVideos,BrowseOrder order,boolean desc,
                                String id,boolean directory,String query){
        return explorerPosition(key,parent,flat,includeVideos,order,desc,id,directory,query,null);
    }

    public int explorerPosition(String key,String parent,boolean flat,boolean includeVideos,BrowseOrder order,boolean desc,
                                String id,boolean directory,String query,CancellationSignal signal){
        Scope scope=flat?Scope.RECURSIVE:Scope.ITEMS;
        PhotoSearch pattern=PhotoSearch.parse(query);
        return browsePosition(key,parent,scope,order,desc,id,directory,extraFiles(flat,includeVideos,pattern),pattern,signal);
    }

    private static ExtraFiles extraFiles(boolean flat,boolean includeVideos,PhotoSearch pattern){
        if(sized(pattern))return ExtraFiles.PHOTOS;
        return flat || dated(pattern)?(includeVideos?ExtraFiles.VIDEOS:ExtraFiles.PHOTOS):ExtraFiles.ALL;
    }

    private record DirectoryLocation(String parent,String name) {}

    /** Root-first chain in one snapshot. IDs may be opaque: never split a document ID as a path. */
    public List<Entry> containingFolders(String key,String id,boolean video,CancellationSignal signal){
        String target=video?"files WHERE source=?1 AND id=?2 AND video=1"+FILES_VISIBLE
                :"images WHERE source=?1 AND id=?2"+PHOTOS_VISIBLE;
        // UNION (not UNION ALL) terminates a corrupt/cyclic chain. The seed uses a NULL
        // node so an empty source-native ID cannot be confused with the root marker.
        String sql="WITH RECURSIVE chain(node,parent,name) AS (SELECT NULL,parent,NULL FROM "+target
                +" UNION SELECT 'd'||f.id,f.parent,f.name FROM chain c CROSS JOIN folders f"
                +" ON f.source=?1 AND c.parent<>'' AND f.id=substr(c.parent,2)"
                +kindVisible("f.",true)+") SELECT node,parent,name FROM chain";
        String parent=null;
        var folders=new HashMap<String,DirectoryLocation>();
        try(Cursor cursor=rawBrowseQuery(sql,new String[]{key,id},signal)){
            while(cursor.moveToNext()){
                if(cursor.isNull(0))parent=cursor.getString(1);
                else folders.put(cursor.getString(0),new DirectoryLocation(cursor.getString(1),cursor.getString(2)));
            }
        }
        var path=new ArrayDeque<Entry>();
        while(!"".equals(parent)){
            if(signal!=null)signal.throwIfCanceled();
            DirectoryLocation folder=folders.remove(parent);
            if(folder==null)return null; // Missing target, interrupted scan, or cycle.
            path.addFirst(new Entry(parent.substring(1),folder.name(),"",true,-1,-1));
            parent=folder.parent();
        }
        return List.copyOf(path);
    }

    private void addLocations(String key,String base,List<Entry> rows,CancellationSignal signal){
        // Home feeds can return many rows of a single source. Bound the number of
        // SQL parameters in exactly the same way as a recursive explorer page.
        for(int first=0;first<rows.size();first+=LOCATION_BATCH)
            addLocationBatch(key,base,rows.subList(first,Math.min(first+LOCATION_BATCH,rows.size())),signal);
    }

    private void addLocationBatch(String key,String base,List<Entry> rows,CancellationSignal signal){
        String[] args=new String[2+rows.size()];
        args[0]=key;args[1]=base;
        StringJoiner photoIds=new StringJoiner(","),fileIds=new StringJoiner(",");
        for(int i=0;i<rows.size();i++){
            Entry entry=rows.get(i);
            args[i+2]=entry.id;
            (entry.isImage()?photoIds:fileIds).add("?"+(i+3));
        }
        StringJoiner selected=new StringJoiner(" UNION ALL ");
        if(photoIds.length()>0)selected.add("SELECT id,parent FROM images WHERE source=?1 AND id IN ("+photoIds+")");
        if(fileIds.length()>0)selected.add("SELECT id,parent FROM files WHERE source=?1 AND id IN ("+fileIds+")");
        // Visit each ancestor once, driving lookups from the selected page's parent keys.
        String sql="WITH RECURSIVE selected(id,parent) AS ("+selected
                +"), ancestors(node) AS (SELECT parent FROM selected WHERE parent<>'' AND parent<>?2 "
                +"UNION SELECT f.parent FROM ancestors a CROSS JOIN folders f "
                +"ON f.source=?1 AND f.id=substr(a.node,2) WHERE f.parent<>'' AND f.parent<>?2) "
                +"SELECT id,parent,NULL FROM selected UNION ALL SELECT a.node,f.parent,f.name FROM ancestors a "
                +"CROSS JOIN folders f ON f.source=?1 AND f.id=substr(a.node,2)";
        Map<String,String> photoParents=new HashMap<>();
        Map<String,DirectoryLocation> directories=new HashMap<>();
        try(Cursor cursor=rawBrowseQuery(sql,args,signal)){
            while(cursor.moveToNext()){
                String id=cursor.getString(0),parent=cursor.getString(1);
                if(cursor.isNull(2))photoParents.put(id,parent);
                else directories.put(id,new DirectoryLocation(parent,cursor.getString(2)));
            }
        }
        if(signal!=null)signal.throwIfCanceled();
        Map<String,String> paths=new HashMap<>();
        paths.put(base,"");
        for(int i=0;i<rows.size();i++){
            Entry entry=rows.get(i);
            String path=paths.computeIfAbsent(photoParents.get(entry.id),parent->relativeFolder(base,parent,directories));
            if(path!=null)rows.set(i,entry.withRelativeFolder(path));
        }
    }

    private static String relativeFolder(String base,String parent,Map<String,DirectoryLocation> directories){
        ArrayDeque<String> names=new ArrayDeque<>();
        HashSet<String> visited=new HashSet<>();
        while(!base.equals(parent)){
            DirectoryLocation part=directories.get(parent);
            if(part==null || !visited.add(parent))return null;
            names.addFirst(part.name());parent=part.parent();
        }
        return String.join("/",names);
    }

    private List<Entry> readBrowse(String sql,String[] args,int limit,CancellationSignal signal){
        List<Entry> rows=new ArrayList<>(Math.min(96,limit));
        try(Cursor c=rawBrowseQuery(sql,args,signal)){
            while(c.moveToNext())rows.add(new Entry(c.getString(0),c.getString(1),c.getString(2),c.getInt(8)!=0,
                    c.getLong(3),c.getLong(4),null,null,c.getLong(5),c.getLong(6),c.getLong(7)).withTaken(c.getLong(9)));
        }
        return rows;
    }

    private Cursor rawBrowseQuery(String sql,String[] args,CancellationSignal signal){
        if(signal==null)return getReadableDatabase().rawQuery(sql,args);
        signal.throwIfCanceled();
        return getReadableDatabase().rawQuery(sql,args,signal);
    }
    public int browseCount(String key,String parent,boolean flat){
        return browseCount(key,parent,flat,null);
    }

    private int browseCount(String key,String parent,boolean flat,CancellationSignal signal){
        if(!flat)return childCount(key,parent,signal);
        return browsePhotoCount(key,parent,false,signal);
    }
    public int browsePhotoCount(String key,String parent,boolean direct){
        return browsePhotoCount(key,parent,direct,null);
    }

    public int browsePhotoCount(String key,String parent,boolean direct,CancellationSignal signal){
        String sql;
        String[] args;
        if(!direct && parent==null){
            sql="SELECT COALESCE((SELECT total FROM roots WHERE source=?1),0)-"+HIDDEN_PHOTO_COUNT;
            args=new String[]{key};
        }else{
            Scope scope=direct?Scope.DIRECT:Scope.RECURSIVE;
            sql=(direct?"":"WITH RECURSIVE "+SUBTREE+" ")+"SELECT count(*) FROM images WHERE source=?1"
                    +browseWhere(parent,scope,0)+PHOTOS_VISIBLE;
            args=new String[]{key,parentKey(parent)};
        }
        try(Cursor c=rawBrowseQuery(sql,args,signal)){c.moveToFirst();return c.getInt(0);}
    }
    /** Whether an indexed file still matches the identity shown by the image or directory action. */
    public boolean contains(String key,String id,boolean folder){
        if(id==null)return false;
        String sql=folder?"SELECT 1 FROM folders WHERE source=? AND id=?"+FOLDERS_VISIBLE
                :"SELECT 1 FROM images WHERE source=? AND id=?"+PHOTOS_VISIBLE;
        try(Cursor c=getReadableDatabase().rawQuery(sql,new String[]{key,id})){
            return c.moveToFirst();
        }
    }
    public boolean containsFile(String key,String id){
        if(id==null)return false;
        try(Cursor c=rawBrowseQuery("SELECT 1 FROM files WHERE source=? AND id=?"+FILES_VISIBLE,
                new String[]{key,id},null)){
            return c.moveToFirst();
        }
    }
    public int browsePosition(String key,String parent,boolean flat,BrowseOrder order,boolean desc,String id,boolean folder){
        return browsePosition(key,parent,flat?Scope.RECURSIVE:Scope.ITEMS,order,desc,id,folder);
    }
    public int browsePhotoPosition(String key,String parent,boolean direct,BrowseOrder order,boolean desc,String id){
        return browsePhotoPosition(key,parent,direct,order,desc,id,null);
    }
    public int browsePhotoPosition(String key,String parent,boolean direct,BrowseOrder order,boolean desc,String id,
                                   CancellationSignal signal){
        return browsePosition(key,parent,direct?Scope.DIRECT:Scope.RECURSIVE,order,desc,id,false,ExtraFiles.PHOTOS,null,signal);
    }
    private int browsePosition(String key,String parent,Scope scope,BrowseOrder order,boolean desc,String id,boolean folder){
        return browsePosition(key,parent,scope,order,desc,id,folder,ExtraFiles.PHOTOS,null,null);
    }
    private int browsePosition(String key,String parent,Scope scope,BrowseOrder order,boolean desc,String id,boolean folder,
                               ExtraFiles extras,PhotoSearch pattern,CancellationSignal signal){
        if(id==null || folder && scope!=Scope.ITEMS)return -1;
        if(order==BrowseOrder.ADDED)order=BrowseOrder.DEFAULT;
        if(scope==Scope.ITEMS && pattern==null && usesFolderSummary(order)){
            Integer cached=positionWithFolderSummary(key,parent,order,desc,id,folder,extras,signal);
            if(cached!=null)return cached;
        }
        if(scope==Scope.DIRECT && order==BrowseOrder.DEFAULT){
            String before=desc?"a.slot>target.slot":"(a.name,a.id)<(target.name,target.id)";
            String sql="SELECT (SELECT count(*) FROM images a WHERE a.source=?1 AND a.parent=?2 AND "+before
                    +photoVisibility("a.")
                    +") FROM images target WHERE target.source=?1 AND target.parent=?2 AND target.id=?3"
                    +photoVisibility("target.");
            try(Cursor c=rawBrowseQuery(sql,new String[]{key,parentKey(parent),id},signal)){
                return c.moveToFirst()?c.getInt(0):-1;
            }
        }
        if(order==BrowseOrder.DEFAULT && !desc && extras==ExtraFiles.PHOTOS && pattern==null){
            if(scope==Scope.ITEMS)return childPosition(key,parent,id,folder,signal);
        }
        if(order==BrowseOrder.DEFAULT && scope==Scope.RECURSIVE && parent==null
                && extras==ExtraFiles.PHOTOS && pattern==null){
            String sql="SELECT "+(desc?LAST_SLOT+"-":"")+"i.slot-"+conflictsBefore("i.slot",desc)
                    +" FROM images i WHERE i.source=?1 AND i.id=?2"+photoVisibility("i.");
            try(Cursor c=rawBrowseQuery(sql,new String[]{key,id},signal)){
                return c.moveToFirst()?c.getInt(0):-1;
            }
        }
        String byName="(a.name COLLATE NOCASE,-a.dir,a.id)<(b.name COLLATE NOCASE,-b.dir,b.id)";
        String before;
        if(order==BrowseOrder.NAME){
            before="a.name_key"+(desc?">":"<")+"b.name_key OR (a.name_key=b.name_key AND (-a.dir,a.id)<(-b.dir,b.id))";
        }else if(order==BrowseOrder.DEFAULT && scope==Scope.ITEMS && !desc){
            before="a.dir>b.dir OR (a.dir=b.dir AND (a.name,a.id)<(b.name,b.id))";
        }else if(order==BrowseOrder.DEFAULT){
            before="a.dir>b.dir OR (a.dir=b.dir AND (a.slot"+(desc?">":"<")
                    +"b.slot OR (a.slot=b.slot AND (a.name,a.id)<(b.name,b.id))))";
        }else{
            String a="a."+order.column,b="b."+order.column;
            before="("+a+"<0)<("+b+"<0) OR (("+a+"<0)=("+b+"<0) AND ("+a+(desc?">":"<")+b
                    +" OR ("+a+"="+b+" AND "+byName+")))";
        }
        if(scope==Scope.ITEMS && order!=BrowseOrder.DEFAULT)
            before="a.dir>b.dir OR (a.dir=b.dir AND ("+before+"))";
        String sql=browseQuery(parent,scope,order,extras,pattern==null?0:5,false,pattern)+"SELECT (SELECT count(*) FROM items a WHERE "+before+") "
                +"FROM items b WHERE b.id=?3 AND b.dir=CAST(?4 AS INTEGER)";
        try(Cursor c=rawBrowseQuery(sql,withSearch(pattern,key,parentKey(parent),id,folder?"1":"0"),signal)){
            return c.moveToFirst()?c.getInt(0):-1;
        }
    }

    private Integer positionWithFolderSummary(String key,String parent,BrowseOrder order,boolean desc,String id,boolean folder,
                                              ExtraFiles extras,CancellationSignal signal){
        DirectorySummary summary=folderSummary(key,parent,order,desc,extras,signal);
        if(summary==null || summary.rows()==null)return null;
        int position=-1;
        if(folder){
            for(int i=0;i<summary.rows().size();i++){
                if(id.equals(summary.rows().get(i).id)){position=i;break;}
            }
        }else{
            int file=browsePosition(key,parent,Scope.DIRECT,order,desc,id,false,extras,null,signal);
            if(file>=0)position=summary.rows().size()+file;
        }
        return summary.revision().equals(sourceRevision(key,signal))?position:null;
    }

    /** Count immediate children in the very same folder-first order used by children(). */
    public int childCount(String key,String parentId){
        return childCount(key,parentId,null);
    }

    private int childCount(String key,String parentId,CancellationSignal signal){
        try(Cursor c=rawBrowseQuery("SELECT (SELECT count(*) FROM folders WHERE source=?1 AND parent=?2"+FOLDERS_VISIBLE+")"
                +" + (SELECT count(*) FROM images WHERE source=?1 AND parent=?2"+PHOTOS_VISIBLE+")",new String[]{key,parentKey(parentId)},signal)){
            c.moveToFirst();return c.getInt(0);
        }
    }

    /** Restore a clicked or scrolled item after the contents of this directory changed. */
    public int childPosition(String key,String parentId,String id,boolean folder){
        return childPosition(key,parentId,id,folder,null);
    }

    private int childPosition(String key,String parentId,String id,boolean folder,CancellationSignal signal){
        if(id==null)return -1;
        String table=folder?"folders":"images";
        String prefix=folder?"0":"(SELECT count(*) FROM folders WHERE source=?1 AND parent=?2"+FOLDERS_VISIBLE+")";
        String sql="SELECT "+prefix+" + (SELECT count(*) FROM "+table+" t WHERE t.source=?1 AND t.parent=?2"
                +(folder?kindVisible("t.",true):photoVisibility("t."))
                +" AND (t.name,t.id)<(item.name,item.id)) FROM "+table+" item WHERE item.source=?1 AND item.parent=?2 AND item.id=?3"
                +(folder?kindVisible("item.",true):photoVisibility("item."));
        try(Cursor c=rawBrowseQuery(sql,new String[]{key,parentKey(parentId),id},signal)){
            return c.moveToFirst()?c.getInt(0):-1;
        }
    }

    /** Immediate children. File identities are opaque even when two SAF display names coincide. */
    public List<Entry> children(String key, String parentId, int offset, int limit) {
        return children(key,parentId,offset,limit,null);
    }

    private List<Entry> children(String key,String parentId,int offset,int limit,CancellationSignal signal){
        if(offset<0 || limit<0) throw new IllegalArgumentException("无效分页");
        List<Entry> rows = new ArrayList<>();
        String parent = parentKey(parentId);
        // One SQLite snapshot for the complete page. Each ordered range uses its own
        // (source,parent,name,id) index. The final sort sees at most one page of rows.
        String sql = "WITH dirs AS (SELECT id,name FROM folders WHERE source=?1 AND parent=?2"+FOLDERS_VISIBLE
                + " ORDER BY name,id LIMIT ?3 OFFSET ?4), "
                + "pics AS (SELECT id,name,mime,bytes,modified FROM images WHERE source=?1 AND parent=?2"+PHOTOS_VISIBLE
                + " ORDER BY name,id LIMIT (SELECT ?3-count(*) FROM dirs) OFFSET "
                + "CASE WHEN CAST(?4 AS INTEGER)=0 OR EXISTS(SELECT 1 FROM dirs) THEN 0 ELSE "
                + "(SELECT max(0,?4-count(*)) FROM folders WHERE source=?1 AND parent=?2"+FOLDERS_VISIBLE+") END) "
                + "SELECT id,name,'' AS mime,-1 AS bytes,-1 AS modified,1 AS dir FROM dirs UNION ALL "
                + "SELECT id,name,mime,bytes,modified,0 FROM pics ORDER BY dir DESC,name,id";
        try (Cursor c=rawBrowseQuery(sql,new String[]{key,parent,
                Integer.toString(limit),Integer.toString(offset)},signal)) {
            while(c.moveToNext()) rows.add(new Entry(c.getString(0),c.getString(1),c.getString(2),
                    c.getInt(5)!=0,c.getLong(3),c.getLong(4)));
        }
        return rows;
    }

    public void clear(String key) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransactionNonExclusive();
        try {
            db.delete("images", "source=?", new String[]{key});
            db.delete("folders", "source=?", new String[]{key});
            db.delete("folder_conflicts", "source=?", new String[]{key});
            db.delete("files", "source=?", new String[]{key});
            db.delete("roots", "source=?", new String[]{key});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    public void scan(String key, Source source, Cancel cancel, Runnable changed) throws IOException {
        scan(key,source,cancel,changed,1);
    }
    public void scan(String key, Source source, Cancel cancel, Runnable changed,int threads) throws IOException {
        String token=scanEntries(key,source,cancel,changed,threads);
        enrichCaptureTimes(key,token,source,cancel,changed,threads);
    }

    /** Index the directory structure and return the generation that owns any deferred photo metadata. */
    public String scanEntries(String key,Source source,Cancel cancel,Runnable changed,int threads) throws IOException {
        return scanEntries(key,source,cancel,count->changed.run(),threads);
    }

    /** Publish the committed photo count with each batch, including directory-only changes. */
    public String scanEntries(String key,Source source,Cancel cancel,IntConsumer changed,int threads) throws IOException {
        String token = UUID.randomUUID().toString();
        SQLiteDatabase db = getWritableDatabase();
        boolean refreshing;
        db.beginTransactionNonExclusive();
        try {
            cancel.check();
            db.execSQL("INSERT OR IGNORE INTO roots(source,token,total,complete) VALUES(?,?,0,0)", new Object[]{key, token});
            db.execSQL("UPDATE roots SET token=?, complete=0,revision=revision+1 WHERE source=?", new Object[]{token, key});
            refreshing=activeCount(db,key,token)>0;
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }

        Writer writer = new Writer(db, key, token, cancel, changed, refreshing);
        try {
            ImageWalker.walk(source,cancel,writer::accept,writer::accept,writer::accept,writer::flush,threads);
        } catch (ImageWalker.IndexWriteFailed e) {
            if(e.getCause() instanceof ScanSupersededException superseded)throw superseded;
            throw e;
        } catch (IOException e) {
            // Publish entries from accessible siblings on a partial traversal.
            cancel.check();
            writer.flush();
            throw e;
        }
        writer.flush();
        finish(db, key, token, cancel);
        changed.accept(count(key));
        return token;
    }

    public void enrichCaptureTimes(String key,String token,Source source,Cancel cancel,Runnable changed,int threads)
            throws IOException {
        enrichCaptureTimes(key,token,source,cancel,changed,threads,false);
    }

    /** Explicit single-album refresh can recheck unchanged stamps after the visible scan.
     * Do not clear valid dates up front. An unavailable file retains its previous value. */
    public void enrichCaptureTimes(String key,String token,Source source,Cancel cancel,Runnable changed,
                                   int threads,boolean recheck)throws IOException{
        if(!source.supportsPhotoMetadata())return;
        SQLiteDatabase db=getWritableDatabase();
        ExecutorService workers=threads>1?Executors.newFixedThreadPool(threads):null;
        AtomicBoolean sourceUnavailable=new AtomicBoolean();
        try{
            int slot=-1;
            while(true){
                cancel.check();
                activeCount(db,key,token);
                List<Entry> batch=new ArrayList<>();
                Metadata[] previous=new Metadata[32];
                try(Cursor c=db.rawQuery("SELECT id,name,mime,slot,bytes,taken,pixel_width,pixel_height FROM images WHERE source=?1 "
                        +(recheck?"":"AND "+MISSING_METADATA+" ")+"AND slot>?2 ORDER BY slot LIMIT 32",new String[]{key,Integer.toString(slot)})){
                    while(c.moveToNext()){
                        previous[batch.size()]=new Metadata(c.getLong(5),c.getInt(6),c.getInt(7));
                        batch.add(new Entry(c.getString(0),c.getString(1),c.getString(2),false,c.getLong(4),-1));
                        slot=c.getInt(3);
                    }
                }
                if(batch.isEmpty())return;
                List<Future<Metadata>> tasks=new ArrayList<>(batch.size());
                if(workers!=null)for(Entry entry:batch)tasks.add(workers.submit(()->{
                    if(sourceUnavailable.get())return null;
                    cancel.check();
                    try{return CaptureTime.read(source,entry);}
                    catch(SourceUnavailableException unavailable){sourceUnavailable.set(true);throw unavailable;}
                }));
                Metadata[] values=new Metadata[batch.size()];
                for(int i=0;i<batch.size();i++){
                    cancel.check();
                    try{values[i]=workers==null?CaptureTime.read(source,batch.get(i)):tasks.get(i).get();}
                    catch(InterruptedException e){Thread.currentThread().interrupt();throw new InterruptedIOException("扫描已取消");}
                    catch(ExecutionException failed){
                        if(failed.getCause() instanceof IOException)throw (IOException)failed.getCause();
                        if(failed.getCause() instanceof Error)throw (Error)failed.getCause();
                        values[i]=null;
                    }
                }
                boolean dirty=false;
                db.beginTransactionNonExclusive();
                try(SQLiteStatement update=db.compileStatement("UPDATE images SET taken=?,pixel_width=?,pixel_height=? "
                        +"WHERE source=? AND id=? AND taken=? AND pixel_width=? AND pixel_height=?")){
                    cancel.check();
                    activeCount(db,key,token);
                    for(int i=0;i<batch.size();i++){
                        cancel.check();
                        Metadata value=values[i],prior=previous[i];
                        if(value==null || value.equals(prior))continue;
                        update.bindLong(1,!recheck && prior.taken()!=CaptureTime.UNREAD?prior.taken():value.taken());
                        update.bindLong(2,value.width());update.bindLong(3,value.height());
                        update.bindString(4,key);update.bindString(5,batch.get(i).id);
                        update.bindLong(6,prior.taken());update.bindLong(7,prior.width());update.bindLong(8,prior.height());
                        dirty|=update.executeUpdateDelete()!=0;
                    }
                    if(dirty){
                        db.execSQL("UPDATE roots SET revision=revision+1 WHERE source=?",new Object[]{key});
                    }
                    db.setTransactionSuccessful();
                }finally{db.endTransaction();}
                if(dirty)changed.run();
            }
        }finally{if(workers!=null)workers.shutdownNow();}
    }

    public void clearAll() {
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransactionNonExclusive();
        try{
            db.delete("images",null,null);db.delete("folders",null,null);db.delete("files",null,null);db.delete("roots",null,null);
            db.delete("folder_conflicts",null,null);
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
        directorySummaries.evictAll();
        db.execSQL("VACUUM");
    }
    public void removeImage(String key,String id) {
        removeAfterDelete(key,id,false,List.of());
    }

    /** Only for sources whose document IDs are verified hierarchical paths. No LIKE wildcards. */
    public void forEachPathPhoto(String key,String folder,java.util.function.Consumer<String> visit){
        try(Cursor rows=getReadableDatabase().rawQuery(
                "SELECT id FROM images WHERE source=?1 AND id>=?2 AND id<?3"+PHOTOS_VISIBLE,
                new String[]{key,folder+"/",folder+"0"})){
            while(rows.moveToNext())visit.accept(rows.getString(0));
        }
    }

    public record RemovedDirectory(Set<String> folders,List<String> photos,List<String> videos) {
        public RemovedDirectory(Set<String> folders,List<String> photos){this(folders,photos,List.of());}
    }

    /** Drop a confirmed deletion by stored parent edges. Source-native IDs may be opaque. */
    public RemovedDirectory removeDirectory(String key,String id){
        return removeAfterDelete(key,id,true,List.of()).get(key);
    }

    /** Publish the confirmed deletion and related SAF index changes atomically. */
    public Map<String,RemovedDirectory> removeAfterDelete(String key,String id,boolean directory,
                                                           List<SafRoot> otherSafRoots){
        return removeAfterDelete(key,id,directory,otherSafRoots,false);
    }

    public Map<String,RemovedDirectory> removeAfterDelete(String key,String id,boolean directory,
                                                           List<SafRoot> otherSafRoots,boolean includeVideosBeforeRemoval){
        SQLiteDatabase db=getWritableDatabase();
        Map<String,RemovedDirectory> removed=new LinkedHashMap<>();
        db.beginTransactionNonExclusive();
        try{
            RemovedDirectory primary=directory?removeDirectoryRows(db,key,id,false,includeVideosBeforeRemoval):removeFileRows(db,key,id);
            // A deletion can beat the first flush of a listing on either the direct or alias route.
            if(primary==null)invalidatePartialListing(db,key);
            removed.put(key,primary==null?new RemovedDirectory(Set.of(),List.of()):primary);
            for(SafRoot alias:otherSafRoots){
                String source=alias.key();
                RemovedDirectory result;
                if(directory && alias.insideDeletedDirectory())result=removeDirectoryRows(db,source,alias.rootId(),true,includeVideosBeforeRemoval);
                else result=removeAliasRows(db,source,id,directory,includeVideosBeforeRemoval);
                if(result!=null)removed.put(source,result);
                // A stale scan may already be holding a provider result that has not reached SQLite.
                else invalidatePartialListing(db,source);
            }
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
        return removed;
    }

    private static void invalidatePartialListing(SQLiteDatabase db,String source){
        db.execSQL("UPDATE roots SET token=?,revision=revision+1 WHERE source=? AND complete=0",
                new Object[]{UUID.randomUUID().toString(),source});
    }

    private RemovedDirectory removeAliasRows(SQLiteDatabase db,String source,String id,boolean directory,boolean includeVideosBeforeRemoval){
        boolean folder=exists(db,"SELECT 1 FROM folders WHERE source=? AND id=?"+FOLDERS_VISIBLE,source,id);
        if(directory && folder)return removeDirectoryRows(db,source,id,false,includeVideosBeforeRemoval);
        RemovedDirectory result=removeFileRows(db,source,id);
        if(!directory && folder){
            // This alias still sees the old directory. Hide only that ID until a rescan
            // verifies its descendants. A confirmed file deletion says nothing about them.
            db.execSQL("INSERT OR REPLACE INTO folder_conflicts(source,id,folder_wins) VALUES(?,?,0)",
                    new Object[]{source,id});
            if(result==null)result=new RemovedDirectory(Set.of(),List.of());
        }
        if(directory!=folder && result!=null)requireRefresh(db,source);
        return result;
    }

    private RemovedDirectory removeFileRows(SQLiteDatabase db,String key,String id){
        int oldSlot=position(key,id);
        String[] args={key,id};
        int removedFile=db.delete("files","source=? AND id=?",args);
        if(oldSlot<0 && removedFile==0)return null;
        if(oldSlot>=0){
            db.delete("images","source=? AND id=?",args);
            shiftAfterGap(db,key,oldSlot,1);
        }
        updateAfterRemoval(db,key,oldSlot>=0?1:0);
        return new RemovedDirectory(Set.of(),oldSlot>=0?List.of(id):List.of());
    }

    private static boolean exists(SQLiteDatabase db,String sql,String... args){
        try(Cursor c=db.rawQuery(sql,args)){return c.moveToFirst();}
    }

    private RemovedDirectory removeDirectoryRows(SQLiteDatabase db,String key,String id,boolean entireRoot,boolean includeVideosBeforeRemoval){
        String[] args={key};
        String folderFilter="source=?",entryFilter="source=?";
        HashSet<String> folders=new HashSet<>();
        folders.add(id);
        ArrayList<String> photos=new ArrayList<>();
        if(!entireRoot){
            db.execSQL("CREATE TEMP TABLE removed_folders (id TEXT PRIMARY KEY) WITHOUT ROWID");
            db.execSQL("WITH RECURSIVE branch(id) AS (SELECT ?2 UNION SELECT f.id FROM branch b"
                            +" CROSS JOIN folders f ON f.source=?1 AND f.parent='d'||b.id"+kindVisible("f.",true)+")"
                            +" INSERT INTO temp.removed_folders SELECT id FROM branch",new Object[]{key,id});
            db.execSQL("CREATE TEMP TABLE removed_entries (id TEXT PRIMARY KEY) WITHOUT ROWID");
            String children="source=?1 AND parent IN (SELECT 'd'||id FROM temp.removed_folders)";
            // Resolve each alias by its own parent edges. A provider may link a document elsewhere.
            // Also discard shadowed file copies of a deleted folder, even after a move.
            db.execSQL("INSERT INTO temp.removed_entries SELECT id FROM images WHERE "+children+PHOTOS_VISIBLE
                            +" UNION SELECT id FROM files WHERE "+children+FILES_VISIBLE
                            +" UNION SELECT id FROM folder_conflicts WHERE source=?1 AND folder_wins=1"
                            +" AND id IN (SELECT id FROM temp.removed_folders)",new Object[]{key});
            folderFilter+=" AND id IN (SELECT id FROM temp.removed_folders)";
            entryFilter+=" AND id IN (SELECT id FROM temp.removed_entries)";
        }
        try(Cursor c=db.rawQuery("SELECT id FROM folders WHERE "+folderFilter,args)){
            while(c.moveToNext())folders.add(c.getString(0));
        }
        int first=Integer.MAX_VALUE,last=-1;
        try(Cursor c=db.rawQuery("SELECT id,slot FROM images WHERE "+entryFilter,args)){
            while(c.moveToNext()){
                photos.add(c.getString(0));
                first=Math.min(first,c.getInt(1));
                last=Math.max(last,c.getInt(1));
            }
        }
        // Non-path providers need exact child IDs to remove saved video references.
        List<String> videos=includeVideosBeforeRemoval?new ArrayList<>():List.of();
        if(includeVideosBeforeRemoval)try(Cursor c=db.rawQuery("SELECT id FROM files WHERE video=1 AND "+entryFilter,args)){
            while(c.moveToNext())videos.add(c.getString(0));
        }
        db.delete("files",entryFilter,args);
        int deleted=db.delete("images",entryFilter,args);
        db.delete("folders",folderFilter,args);
        db.delete("folder_conflicts",folderFilter,args);
        if(!entireRoot && deleted>0){
            if(last-first==deleted-1)shiftAfterGap(db,key,last,deleted);
            else compact(db,key,first);
            db.execSQL("UPDATE files SET supersedes_photo=0 WHERE source=? AND supersedes_photo=1"
                    +noCachedPhoto("files."),new Object[]{key});
        }
        updateAfterRemoval(db,key,deleted);
        if(!entireRoot){
            db.execSQL("DROP TABLE temp.removed_entries");
            db.execSQL("DROP TABLE temp.removed_folders");
        }
        return new RemovedDirectory(folders,photos,videos);
    }

    public void requireRefresh(Set<String> keys){
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransactionNonExclusive();
        try{
            for(String key:keys)requireRefresh(db,key);
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
    }

    private static void requireRefresh(SQLiteDatabase db,String key){
        db.execSQL("UPDATE roots SET complete=0,token=?,revision=revision+1 WHERE source=?",
                new Object[]{UUID.randomUUID().toString(),key});
    }

    private static void updateAfterRemoval(SQLiteDatabase db,String key,int removed){
        db.execSQL("UPDATE roots SET total=total-?,token=?,revision=revision+1 WHERE source=?",
                new Object[]{removed,UUID.randomUUID().toString(),key});
    }

    private static void shiftAfterGap(SQLiteDatabase db,String key,int last,int removed){
        // Move a contiguous gap using a disjoint temporary range to preserve UNIQUE(source,slot).
        db.execSQL("UPDATE images SET slot=-slot-1 WHERE source=? AND slot>?",new Object[]{key,last});
        db.execSQL("UPDATE images SET slot=-slot-1-? WHERE source=? AND slot<0",new Object[]{removed,key});
    }

    private static int activeCount(SQLiteDatabase db, String key, String token) throws IOException {
        try (Cursor c = db.rawQuery("SELECT total FROM roots WHERE source=? AND token=?",
                new String[]{key, token})) {
            if (!c.moveToFirst()) throw new ScanSupersededException();
            return c.getInt(0);
        }
    }

    public static final class ScanSupersededException extends IOException {
        private ScanSupersededException(){super("刷新已被替换");}
    }

    private static final class Writer {
        private final SQLiteDatabase db;
        private final String key, token;
        private final Cancel cancel;
        private final IntConsumer changed;
        private final boolean refreshing;
        private final List<Entry> entries = new ArrayList<>(BATCH);
        private boolean firstFile = true, firstPhoto;
        private long lastFlush;
        private int nextFile;
        private boolean knownFiles,knownFolders;

        Writer(SQLiteDatabase db, String key, String token, Cancel cancel, IntConsumer changed, boolean refreshing) {
            this.db = db;
            this.key = key;
            this.token = token;
            this.cancel = cancel;
            this.changed = changed;
            this.refreshing = refreshing;
            firstPhoto=!refreshing;
            knownFiles=exists(db,"SELECT 1 FROM files WHERE source=? LIMIT 1",key);
            knownFolders=exists(db,"SELECT 1 FROM folders WHERE source=? LIMIT 1",key);
        }

        void accept(Entry entry) throws IOException {
            entries.add(entry);
            if (lastFlush==0 || (firstFile && !entry.directory) || (firstPhoto && entry.isImage()) || entries.size()>=BATCH
                    || System.nanoTime()-lastFlush>=BATCH_NANOS) {
                flush();
            }
        }

        void flush() throws IOException {
            cancel.check();
            if (entries.isEmpty()) return;
            boolean dirty = false;
            int publishedCount;
            HashSet<String> confirmedPhotos=new HashSet<>();
            HashSet<String> confirmedFolders=new HashSet<>(),confirmedFiles=new HashSet<>();
            db.beginTransactionNonExclusive();
            try (SQLiteStatement add = db.compileStatement(
                    "INSERT OR IGNORE INTO images(source,id,slot,name,mime,bytes,modified,seen,parent,created,accessed,changed,name_key) "
                            + "VALUES(?1,?2,?8,?3,?4,?5,?6,?7,?9,?10,?11,?12,?13)");
                 SQLiteStatement update = db.compileStatement(
                    "UPDATE images SET name=?3,name_key=?12,mime=?4,bytes=?5,modified=?6,seen=?7,parent=?8,created=?9,accessed=?10,changed=?11,"
                            + "taken=CASE WHEN "+SAME_STAMP+" THEN taken ELSE -2 END,"
                            + "pixel_width=CASE WHEN "+SAME_STAMP+" THEN pixel_width ELSE -1 END,"
                            + "pixel_height=CASE WHEN "+SAME_STAMP+" THEN pixel_height ELSE -1 END "
                            + "WHERE source=?1 AND id=?2");
                 SQLiteStatement touch = db.compileStatement(
                    "UPDATE images SET seen=?7,accessed=?10 WHERE source=?1 AND id=?2 AND name=?3 AND mime=?4 "
                            + "AND bytes=?5 AND modified=?6 AND parent=?8 AND created=?9 AND changed=?11 "
                            + "AND (modified>0 OR taken=-2)");
                 SQLiteStatement folder = db.compileStatement("INSERT OR REPLACE INTO folders(source,id,parent,name,seen,modified,created,accessed,changed,name_key) VALUES(?,?,?,?,?,?,?,?,?,?)");
                 SQLiteStatement other = db.compileStatement("INSERT OR REPLACE INTO files"
                         +"(source,id,name,mime,bytes,modified,seen,parent,created,accessed,changed,video,slot,supersedes_photo,name_key)"
                         +"VALUES(?1,?2,?3,?4,?5,?6,?7,?8,?9,?10,?11,?12,?13,"
                         +"EXISTS (SELECT 1 FROM images WHERE source=?1 AND id=?2),?14)")) {
                int next = activeCount(db, key, token);
                for (Entry entry : entries) {
                    cancel.check();
                    if (entry.directory) {
                        folder.bindString(1,key); folder.bindString(2,entry.id);
                        folder.bindString(3,parentKey(entry.parentId)); folder.bindString(4,entry.name);
                        folder.bindString(5,token);folder.bindLong(6,entry.modified);
                        bindTimes(folder,7,entry);folder.bindString(10,BrowseOrder.nameKey(entry.name));folder.executeInsert();
                        knownFolders=true;
                        confirmedFolders.add(entry.id);
                        confirmedFiles.remove(entry.id);
                        dirty=true;
                        continue;
                    }
                    // SAF reports a partial listing when the type is missing. An extension
                    // is useful for discovery but cannot override an already indexed ID.
                    if(entry.mime==null && exists(db,"SELECT 1 FROM folders WHERE source=?1 AND id=?2"
                            +" UNION ALL SELECT 1 FROM images WHERE source=?1 AND id=?2"
                            +" UNION ALL SELECT 1 FROM files WHERE source=?1 AND id=?2 LIMIT 1",key,entry.id))continue;
                    if(knownFolders){
                        confirmedFiles.add(entry.id);
                        confirmedFolders.remove(entry.id);
                    }
                    firstFile = false;
                    if(!entry.isImage()){
                        bind(other,entry);
                        String mime=Sources.indexedFileMime(entry);
                        other.bindString(4,mime);
                        other.bindString(8,parentKey(entry.parentId));
                        bindTimes(other,9,entry);
                        other.bindLong(12,entry.isVideo() || mime.startsWith("video/")?1:0);
                        other.bindLong(13,nextFile++);
                        other.bindString(14,BrowseOrder.nameKey(entry.name));
                        other.executeInsert();
                        knownFiles=true;
                        confirmedPhotos.remove(entry.id);
                        dirty=true;
                        continue;
                    }
                    // A document or video must not consume the first-photo publication.
                    firstPhoto=false;
                    if(knownFiles)confirmedPhotos.add(entry.id);
                    // Avoid rewriting the capture and directory indexes when only the scan token or access time changed.
                    if(refreshing && updateExisting(touch,entry))continue;
                    String nameKey=BrowseOrder.nameKey(entry.name);
                    update.bindString(12,nameKey);
                    if(refreshing && updateExisting(update,entry))continue;
                    bind(add, entry);
                    add.bindLong(8, next);
                    add.bindString(9,parentKey(entry.parentId));
                    bindTimes(add,10,entry);add.bindString(13,nameKey);
                    if(add.executeInsert()==-1){
                        // A document provider can report the same native ID more than once.
                        if(!refreshing && updateExisting(update,entry))continue;
                        throw new IOException("索引序号冲突");
                    }
                    next++;
                    dirty = true;
                }
                if(confirmPhotoTypes(confirmedPhotos)>0)dirty=true;
                confirmFolderTypes(confirmedFolders,true);
                if(confirmFolderTypes(confirmedFiles,false)>0)dirty=true;
                db.execSQL("UPDATE roots SET total=?,revision=revision+1 WHERE source=?",
                        new Object[]{next, key});
                cancel.check();
                db.setTransactionSuccessful();
                publishedCount=next;
            } finally { db.endTransaction(); }
            entries.clear();
            lastFlush = System.nanoTime();
            if (dirty) changed.accept(publishedCount);
        }

        private int confirmPhotoTypes(HashSet<String> ids){
            if(ids.isEmpty())return 0;
            StringJoiner placeholders=new StringJoiner(",");
            for(int i=0;i<ids.size();i++)placeholders.add("?");
            try(SQLiteStatement stmt=db.compileStatement("UPDATE files SET supersedes_photo=0 WHERE source=?"
                    +" AND supersedes_photo=1 AND id IN ("+placeholders+")")){
                stmt.bindString(1,key);
                int argument=2;
                for(String id:ids)stmt.bindString(argument++,id);
                return stmt.executeUpdateDelete();
            }
        }

        // Resolve only overlapping IDs in this transaction. The losing directory and its
        // unverified descendants remain intact until finish() confirms which rows are stale.
        private int confirmFolderTypes(Set<String> ids,boolean folderWins){
            if(ids.isEmpty())return 0;
            String filter=folderWins?" AND (EXISTS (SELECT 1 FROM images i WHERE i.source=f.source AND i.id=f.id)"
                    +" OR EXISTS (SELECT 1 FROM files v WHERE v.source=f.source AND v.id=f.id)"
                    +" OR EXISTS (SELECT 1 FROM folder_conflicts c WHERE c.source=f.source AND c.id=f.id))":"";
            String sql="INSERT OR REPLACE INTO folder_conflicts SELECT f.source,f.id,"+(folderWins?1:0)
                    +" FROM folders f WHERE f.source=?1 AND f.id IN ("+bindSlots(ids.size())+")"+filter;
            try(SQLiteStatement stmt=db.compileStatement(sql)){
                stmt.bindString(1,key);
                int argument=2;
                for(String id:ids)stmt.bindString(argument++,id);
                return stmt.executeUpdateDelete();
            }
        }

        private void bind(SQLiteStatement stmt, Entry entry) {
            stmt.bindString(1, key);
            stmt.bindString(2, entry.id);
            stmt.bindString(3, entry.name);
            stmt.bindString(4, entry.mime == null ? "" : entry.mime);
            stmt.bindLong(5, entry.size);
            stmt.bindLong(6, entry.modified);
            stmt.bindString(7, token);
        }
        private boolean updateExisting(SQLiteStatement stmt,Entry entry){
            bind(stmt,entry);
            stmt.bindString(8,parentKey(entry.parentId));
            bindTimes(stmt,9,entry);
            return stmt.executeUpdateDelete()!=0;
        }
        private void bindTimes(SQLiteStatement stmt,int i,Entry entry){
            stmt.bindLong(i,entry.created);stmt.bindLong(i+1,entry.accessed);stmt.bindLong(i+2,entry.changed);
        }
    }

    private static void finish(SQLiteDatabase db, String key, String token, Cancel cancel)
            throws IOException {
        cancel.check();
        db.beginTransactionNonExclusive();
        try {
            int total = activeCount(db, key, token);
            String[] args = {key, token};
            db.delete("folders", "source=? AND seen<>?", args);
            db.delete("files", "source=? AND seen<>?", args);
            int gap;
            try (Cursor c = db.rawQuery("SELECT MIN(slot) FROM images WHERE source=? AND seen<>?", args)) {
                c.moveToFirst();
                gap = c.isNull(0) ? -1 : c.getInt(0);
            }
            if (gap >= 0) {
                int removed = db.delete("images", "source=? AND seen<>?", args);
                compact(db, key, gap, cancel);
                total -= removed;
                db.execSQL("UPDATE files SET supersedes_photo=0 WHERE source=? AND supersedes_photo=1"
                        +noCachedPhoto("files."),new Object[]{key});
            }
            db.delete("folder_conflicts","source=? AND (NOT EXISTS (SELECT 1 FROM folders f"
                    +" WHERE f.source=folder_conflicts.source AND f.id=folder_conflicts.id)"
                    +" OR (NOT EXISTS (SELECT 1 FROM files v WHERE v.source=folder_conflicts.source AND v.id=folder_conflicts.id)"
                    +noCachedPhoto("folder_conflicts.")+"))",new String[]{key});
            db.execSQL("UPDATE roots SET complete=1, total=?,revision=revision+1 WHERE source=?", new Object[]{total, key});
            cancel.check();
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    /** Move survivors forward in their existing order. Never mutate an open traversal cursor. */
    private static void compact(SQLiteDatabase db, String key, int gap, Cancel cancel)
            throws IOException {
        int[] window = new int[256];
        int after = gap, target = gap;
        try (SQLiteStatement move = db.compileStatement(
                "UPDATE images SET slot=? WHERE source=? AND slot=?")) {
            move.bindString(2, key);
            while (true) {
                cancel.check();
                int size = 0;
                try (Cursor c = db.rawQuery("SELECT slot FROM images WHERE source=? AND slot>? "
                        + "ORDER BY slot LIMIT 256", new String[]{key, Integer.toString(after)})) {
                    while (c.moveToNext()) window[size++] = c.getInt(0);
                }
                if (size == 0) return;
                for (int i = 0; i < size; i++) {
                    move.bindLong(1, target++);
                    move.bindLong(3, window[i]);
                    move.executeUpdateDelete();
                }
                after = window[size - 1];
            }
        }
    }

    private static void compact(SQLiteDatabase db,String key,int gap){
        try{compact(db,key,gap,()->{});}
        catch(IOException unreachable){throw new AssertionError(unreachable);}
    }
}
