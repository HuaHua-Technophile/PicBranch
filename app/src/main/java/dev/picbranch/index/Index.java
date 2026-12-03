package dev.picbranch.index;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteStatement;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.AlbumStats;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Source;
import java.io.IOException;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/** Persistent discovery order. Slots are contiguous after every visible transaction. */
public final class Index extends SQLiteOpenHelper {
    private static final int BATCH = 96;
    private static final long BATCH_NANOS = TimeUnit.MILLISECONDS.toNanos(200);

    public Index(Context context) {
        this(context,"picbranch-index.db");
    }
    Index(Context context,String databaseName) {
        super(context.getApplicationContext(), databaseName, null, 5);
        setWriteAheadLoggingEnabled(true);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE roots (source TEXT PRIMARY KEY, token TEXT NOT NULL, "
                + "total INTEGER NOT NULL, complete INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE images (source TEXT NOT NULL, id TEXT NOT NULL, "
                + "slot INTEGER NOT NULL, name TEXT NOT NULL, mime TEXT NOT NULL, "
                + "bytes INTEGER NOT NULL, modified INTEGER NOT NULL, seen TEXT NOT NULL, parent TEXT, "
                + "PRIMARY KEY(source,id), UNIQUE(source,slot))");
        createDirectoryIndex(db);
        createFolderSlots(db);
        addBrowseColumns(db);
        addCaptureTime(db);
    }

    private static void createDirectoryIndex(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE folders (source TEXT NOT NULL,id TEXT NOT NULL,parent TEXT NOT NULL,"
                + "name TEXT NOT NULL,seen TEXT NOT NULL, PRIMARY KEY(source,id))");
        db.execSQL("CREATE INDEX folder_children ON folders(source,parent,name,id)");
        db.execSQL("CREATE INDEX image_children ON images(source,parent,name,id)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if(oldVersion<1 || oldVersion>4 || newVersion!=5)throw new IllegalStateException("缺少索引迁移");
        if (oldVersion == 1) {
            // Old rows still have usable slots and thumbnails. Only a fresh enumeration knows their parents.
            db.execSQL("ALTER TABLE images ADD COLUMN parent TEXT");
            createDirectoryIndex(db);
        }
        if(oldVersion<3)createFolderSlots(db);
        if(oldVersion<4)addBrowseColumns(db);
        addCaptureTime(db);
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
        db.execSQL("CREATE INDEX image_missing_taken ON images(source,slot) WHERE taken=-2");
    }

    private static String photoTime(String alias){
        return "CASE WHEN "+alias+"taken>0 THEN "+alias+"taken ELSE "+alias+"modified END";
    }

    public int count(String key) { return state(key, "total"); }
    public AlbumStats albumStats(String key){
        String query="SELECT CASE WHEN COUNT(CASE WHEN bytes>=0 THEN 1 END)>0 "
                +"THEN CAST(TOTAL(CASE WHEN bytes>=0 THEN bytes END) AS INTEGER) "
                +"WHEN COUNT(*)=0 AND (SELECT complete FROM roots WHERE source=?1)=1 THEN 0 ELSE -1 END, "
                +"IFNULL(MAX(modified),-1),IFNULL(MAX(created),-1),IFNULL(MAX(accessed),-1),IFNULL(MAX(changed),-1), "
                +"IFNULL(MAX("+photoTime("")+"),-1) "
                +"FROM images WHERE source=?1";
        try(Cursor c=getReadableDatabase().rawQuery(query,new String[]{key})){
            c.moveToFirst();
            return new AlbumStats(c.getLong(0),c.getLong(1),c.getLong(2),c.getLong(3),c.getLong(4),-1,c.getLong(5));
        }
    }
    public boolean isComplete(String key) { return state(key, "complete") != 0; }

    private int state(String key, String column) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT " + column + " FROM roots WHERE source=?", new String[]{key})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }

    public int position(String key, String fileId) {
        if (fileId == null) return -1;
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT slot FROM images WHERE source=? AND id=?", new String[]{key, fileId})) {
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
        return slot("SELECT slot FROM images WHERE source=?1 AND parent="+HERE+" AND slot "+(direction<0?"<":">")+
                " (SELECT slot FROM images WHERE source=?1 AND id=?2) ORDER BY slot "+(direction<0?"DESC":"ASC")+" LIMIT 1",key,id);
    }
    public int adjacentFolder(String key,String id,int direction) {
        // Each populated directory is ordered by its first slot, even after refresh appends new
        // files from that directory at the end. Empty folders have no representative image.
        String sql="WITH parents(p) AS (SELECT '' UNION ALL SELECT 'd'||id FROM folders WHERE source=?1), "+
                "borders AS (SELECT p,(SELECT MIN(slot) FROM images WHERE source=?1 AND parent=p) firstSlot,"+
                "(SELECT MAX(slot) FROM images WHERE source=?1 AND parent=p) lastSlot FROM parents) "+
                "SELECT "+(direction<0?"lastSlot":"firstSlot")+" FROM borders WHERE firstSlot "+(direction<0?"<":">")+
                " (SELECT MIN(slot) FROM images WHERE source=?1 AND parent="+HERE+") ORDER BY firstSlot "+
                (direction<0?"DESC":"ASC")+" LIMIT 1";
        return slot(sql,key,id);
    }

    public List<Entry> page(String key, int offset, int limit) {
        if (offset < 0 || limit < 0) throw new IllegalArgumentException("分页参数必须为非负数");
        List<Entry> result = new ArrayList<>(Math.min(limit, BATCH));
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT i.id,i.name,i.mime,i.bytes,i.modified,f.id,f.name FROM images i "
                        + "LEFT JOIN folders f ON f.source=i.source AND i.parent<>'' AND f.id=substr(i.parent,2) "
                        + "WHERE i.source=? AND i.slot>=? ORDER BY i.slot LIMIT ?",
                new String[]{key, Integer.toString(offset), Integer.toString(limit)})) {
            while (c.moveToNext()) result.add(new Entry(c.getString(0), c.getString(1),
                    c.getString(2), false, c.getLong(3), c.getLong(4), c.getString(5), c.getString(6)));
        }
        return result;
    }

    private static String parentKey(String id) { return id == null ? "" : "d"+id; }

    private static final String SUBTREE="tree(parent) AS (SELECT ?2 UNION SELECT 'd'||f.id FROM folders f "
            +"JOIN tree t ON f.parent=t.parent WHERE f.source=?1)";
    private static String browseQuery(String parent,boolean flat,BrowseOrder order){
        String base="WITH RECURSIVE ";
        if(flat && parent!=null)base+=SUBTREE+", ";
        boolean folderSizes=!flat && order==BrowseOrder.SIZE, folderDates=!flat && order==BrowseOrder.TAKEN;
        boolean rollup=folderSizes || folderDates;
        if(rollup)base+="branches(root,parent) AS (SELECT id,'d'||id FROM folders WHERE source=?1 AND parent=?2 "
                +"UNION SELECT b.root,'d'||f.id FROM branches b JOIN folders f ON f.parent=b.parent WHERE f.source=?1), "
                +"summaries AS (SELECT b.root,"+(folderSizes?"CAST(TOTAL(i.bytes) AS INTEGER) bytes":"MAX("+photoTime("i.")+") taken")
                +" FROM branches b JOIN images i ON i.source=?1 AND i.parent=b.parent"
                +(folderSizes?" AND i.bytes>=0":"")+" GROUP BY b.root), ";
        String where=flat?(parent==null?"":" AND parent IN (SELECT parent FROM tree)"):" AND parent=?2";
        return base+"items AS (SELECT id,name,mime,bytes,modified,created,accessed,changed,"
                +"0 dir,slot,"+photoTime("")+" taken FROM images WHERE source=?1"+where
                +(flat?"":" UNION ALL SELECT f.id,f.name,'',"+(folderSizes?"COALESCE(s.bytes,0)":"-1")
                +",f.modified,f.created,f.accessed,f.changed,1,-1,"+(folderDates?"COALESCE(s.taken,f.modified)":"f.modified")
                +" FROM folders f "+(rollup?"LEFT JOIN summaries s ON s.root=f.id ":"")+"WHERE f.source=?1 AND f.parent=?2")+") ";
    }
    public List<Entry> browse(String key,String parent,boolean flat,BrowseOrder order,boolean desc,int offset,int limit){
        if(order==BrowseOrder.ADDED)order=BrowseOrder.DEFAULT;
        if(order==BrowseOrder.DEFAULT && !desc){
            if(!flat)return children(key,parent,offset,limit);
            if(parent==null)return page(key,offset,limit);
        }
        String sql=browseQuery(parent,flat,order)+"SELECT * FROM items ORDER BY "+order.indexSql(desc)+" LIMIT ?4 OFFSET ?3";
        List<Entry> rows=new ArrayList<>(Math.min(96,limit));
        try(Cursor c=getReadableDatabase().rawQuery(sql,new String[]{key,parentKey(parent),""+offset,""+limit})){
            while(c.moveToNext())rows.add(new Entry(c.getString(0),c.getString(1),c.getString(2),c.getInt(8)!=0,
                    c.getLong(3),c.getLong(4),null,null,c.getLong(5),c.getLong(6),c.getLong(7)));
        }
        return rows;
    }
    public int browseCount(String key,String parent,boolean flat){
        if(!flat)return childCount(key,parent);
        if(parent==null)return count(key);
        try(Cursor c=getReadableDatabase().rawQuery("WITH RECURSIVE "+SUBTREE
                +" SELECT count(*) FROM images WHERE source=?1 AND parent IN (SELECT parent FROM tree)",
                new String[]{key,parentKey(parent)})){c.moveToFirst();return c.getInt(0);}
    }
    public boolean contains(String key,String id,boolean folder){
        if(!folder)return position(key,id)>=0;
        try(Cursor c=getReadableDatabase().rawQuery("SELECT id FROM folders WHERE source=? AND id=?",new String[]{key,id})){
            return c.moveToFirst();
        }
    }
    public int browsePosition(String key,String parent,boolean flat,BrowseOrder order,boolean desc,String id,boolean folder){
        if(id==null)return -1;
        if(order==BrowseOrder.ADDED)order=BrowseOrder.DEFAULT;
        if(order==BrowseOrder.DEFAULT && !desc){
            if(!flat)return childPosition(key,parent,id,folder);
            if(parent==null)return position(key,id);
        }
        String byName="(a.name COLLATE NOCASE,-a.dir,a.id)<(b.name COLLATE NOCASE,-b.dir,b.id)";
        String before;
        if(order==BrowseOrder.NAME){
            before=desc?"a.name COLLATE NOCASE>b.name OR (a.name COLLATE NOCASE=b.name AND (-a.dir,a.id)<(-b.dir,b.id))":byName;
        }else if(order==BrowseOrder.DEFAULT){
            before="a.dir>b.dir OR (a.dir=b.dir AND (a.slot"+(desc?">":"<")
                    +"b.slot OR (a.slot=b.slot AND (a.name,a.id)<(b.name,b.id))))";
        }else{
            String a="a."+order.column,b="b."+order.column;
            before="("+a+"<0)<("+b+"<0) OR (("+a+"<0)=("+b+"<0) AND ("+a+(desc?">":"<")+b
                    +" OR ("+a+"="+b+" AND "+byName+")))";
        }
        String sql=browseQuery(parent,flat,order)+"SELECT (SELECT count(*) FROM items a WHERE "+before+") "
                +"FROM items b WHERE b.id=?3 AND b.dir=CAST(?4 AS INTEGER)";
        try(Cursor c=getReadableDatabase().rawQuery(sql,new String[]{key,parentKey(parent),id,folder?"1":"0"})){
            return c.moveToFirst()?c.getInt(0):-1;
        }
    }

    /** Count immediate children in the very same folder-first order used by children(). */
    public int childCount(String key,String parentId){
        try(Cursor c=getReadableDatabase().rawQuery("SELECT (SELECT count(*) FROM folders WHERE source=?1 AND parent=?2)"
                +" + (SELECT count(*) FROM images WHERE source=?1 AND parent=?2)",new String[]{key,parentKey(parentId)})){
            c.moveToFirst();return c.getInt(0);
        }
    }

    /** Restore a clicked or scrolled item after the contents of this directory changed. */
    public int childPosition(String key,String parentId,String id,boolean folder){
        if(id==null)return -1;
        String table=folder?"folders":"images";
        String prefix=folder?"0":"(SELECT count(*) FROM folders WHERE source=?1 AND parent=?2)";
        String sql="SELECT "+prefix+" + (SELECT count(*) FROM "+table+" t WHERE t.source=?1 AND t.parent=?2"
                +" AND (t.name,t.id)<(item.name,item.id)) FROM "+table+" item WHERE item.source=?1 AND item.parent=?2 AND item.id=?3";
        try(Cursor c=getReadableDatabase().rawQuery(sql,new String[]{key,parentKey(parentId),id})){
            return c.moveToFirst()?c.getInt(0):-1;
        }
    }

    /** Immediate children. File identities are opaque even when two SAF display names coincide. */
    public List<Entry> children(String key, String parentId, int offset, int limit) {
        if(offset<0 || limit<0) throw new IllegalArgumentException("无效分页");
        List<Entry> rows = new ArrayList<>();
        String parent = parentKey(parentId);
        // One SQLite snapshot for the complete page. Each ordered range uses its own
        // (source,parent,name,id) index. The final sort sees at most one page of rows.
        String sql = "WITH dirs AS (SELECT id,name FROM folders WHERE source=?1 AND parent=?2 "
                + "ORDER BY name,id LIMIT ?3 OFFSET ?4), "
                + "pics AS (SELECT id,name,mime,bytes,modified FROM images WHERE source=?1 AND parent=?2 "
                + "ORDER BY name,id LIMIT (SELECT ?3-count(*) FROM dirs) OFFSET "
                + "CASE WHEN CAST(?4 AS INTEGER)=0 OR EXISTS(SELECT 1 FROM dirs) THEN 0 ELSE "
                + "(SELECT max(0,?4-count(*)) FROM folders WHERE source=?1 AND parent=?2) END) "
                + "SELECT id,name,'' AS mime,-1 AS bytes,-1 AS modified,1 AS dir FROM dirs UNION ALL "
                + "SELECT id,name,mime,bytes,modified,0 FROM pics ORDER BY dir DESC,name,id";
        try (Cursor c=getReadableDatabase().rawQuery(sql,new String[]{key,parent,
                Integer.toString(limit),Integer.toString(offset)})) {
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
            db.delete("roots", "source=?", new String[]{key});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    public void scan(String key, Source source, Cancel cancel, Runnable changed) throws IOException {
        scan(key,source,cancel,changed,1);
    }
    public void scan(String key, Source source, Cancel cancel, Runnable changed,int threads) throws IOException {
        String token = UUID.randomUUID().toString();
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransactionNonExclusive();
        try {
            cancel.check();
            db.execSQL("INSERT OR IGNORE INTO roots VALUES(?,?,0,0)", new Object[]{key, token});
            db.execSQL("UPDATE roots SET token=?, complete=0 WHERE source=?", new Object[]{token, key});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }

        Writer writer = new Writer(db, key, token, cancel, changed);
        try {
            ImageWalker.walk(source, cancel, writer::accept, writer::accept,threads);
        } catch (ImageWalker.IndexWriteFailed e) {
            throw e;
        } catch (IOException e) {
            // Publish entries from accessible siblings on a partial traversal.
            cancel.check();
            writer.flush();
            throw e;
        }
        writer.flush();
        finish(db, key, token, cancel);
        changed.run();
        if(source.supportsPhotoMetadata())captureTimes(db, key, source, cancel, changed,threads);
    }

    private static void captureTimes(SQLiteDatabase db,String key,Source source,Cancel cancel,Runnable changed,int threads)
            throws IOException{
        ExecutorService workers=threads>1?Executors.newFixedThreadPool(threads):null;
        try{
            int slot=-1;
            while(true){
                cancel.check();
                List<Entry> batch=new ArrayList<>();
                try(Cursor c=db.rawQuery("SELECT id,name,mime,slot FROM images WHERE source=?1 AND taken=-2 "
                        +"AND slot>?2 ORDER BY slot LIMIT 32",new String[]{key,Integer.toString(slot)})){
                    while(c.moveToNext()){
                        batch.add(new Entry(c.getString(0),c.getString(1),c.getString(2),false,-1,-1));
                        slot=c.getInt(3);
                    }
                }
                if(batch.isEmpty())return;
                List<Future<Long>> tasks=new ArrayList<>(batch.size());
                if(workers!=null)for(Entry entry:batch)tasks.add(workers.submit(()->CaptureTime.read(source,entry)));
                long[] values=new long[batch.size()];
                for(int i=0;i<batch.size();i++){
                    cancel.check();
                    try{values[i]=workers==null?CaptureTime.read(source,batch.get(i)):tasks.get(i).get();}
                    catch(InterruptedException e){Thread.currentThread().interrupt();throw new java.io.InterruptedIOException("扫描已取消");}
                    catch(ExecutionException failed){values[i]=CaptureTime.UNREAD;}
                }
                db.beginTransactionNonExclusive();
                try(SQLiteStatement update=db.compileStatement("UPDATE images SET taken=? WHERE source=? AND id=? AND taken=-2")){
                    for(int i=0;i<batch.size();i++){
                        cancel.check();
                        if(values[i]==CaptureTime.UNREAD)continue;
                        update.bindLong(1,values[i]);update.bindString(2,key);update.bindString(3,batch.get(i).id);
                        update.executeUpdateDelete();
                    }
                    db.setTransactionSuccessful();
                }finally{db.endTransaction();}
                changed.run();
            }
        }finally{if(workers!=null)workers.shutdownNow();}
    }

    public void clearAll() {
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransactionNonExclusive();
        try{
            db.delete("images",null,null);db.delete("folders",null,null);db.delete("roots",null,null);
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
        db.execSQL("VACUUM");
    }
    public void removeImage(String key,String id) {
        SQLiteDatabase db=getWritableDatabase();
        db.beginTransactionNonExclusive();
        try{
            int oldSlot=position(key,id);
            if(oldSlot>=0){
                db.delete("images","source=? AND id=?",new String[]{key,id});
                // Use a disjoint temporary range so UNIQUE(source,slot) holds during both updates.
                db.execSQL("UPDATE images SET slot=-slot-1 WHERE source=? AND slot>?",new Object[]{key,oldSlot});
                db.execSQL("UPDATE images SET slot=-slot-2 WHERE source=? AND slot<0",new Object[]{key});
                db.execSQL("UPDATE roots SET total=total-1,token=? WHERE source=?",new Object[]{UUID.randomUUID().toString(),key});
            }
            db.setTransactionSuccessful();
        }finally{db.endTransaction();}
    }

    private static int activeCount(SQLiteDatabase db, String key, String token) throws IOException {
        try (Cursor c = db.rawQuery("SELECT total FROM roots WHERE source=? AND token=?",
                new String[]{key, token})) {
            if (!c.moveToFirst()) throw new IOException("刷新已被替换");
            return c.getInt(0);
        }
    }

    private static final class Writer {
        private final SQLiteDatabase db;
        private final String key, token;
        private final Cancel cancel;
        private final Runnable changed;
        private final List<Entry> entries = new ArrayList<>(BATCH);
        private boolean first = true;
        private long lastFlush;

        Writer(SQLiteDatabase db, String key, String token, Cancel cancel, Runnable changed) {
            this.db = db;
            this.key = key;
            this.token = token;
            this.cancel = cancel;
            this.changed = changed;
        }

        void accept(Entry entry) throws IOException {
            entries.add(entry);
            if ((first && !entry.directory) || entries.size() >= BATCH ||
                    (lastFlush != 0 && System.nanoTime() - lastFlush >= BATCH_NANOS)) {
                flush();
            }
        }

        void flush() throws IOException {
            cancel.check();
            if (entries.isEmpty()) return;
            boolean dirty = false;
            db.beginTransactionNonExclusive();
            try (SQLiteStatement add = db.compileStatement(
                    "INSERT OR IGNORE INTO images(source,id,slot,name,mime,bytes,modified,seen,parent,created,accessed,changed) "
                            + "VALUES(?1,?2,?8,?3,?4,?5,?6,?7,?9,?10,?11,?12)");
                 SQLiteStatement update = db.compileStatement(
                    "UPDATE images SET name=?3,mime=?4,bytes=?5,modified=?6,seen=?7,parent=?8,created=?9,accessed=?10,changed=?11,"
                            + "taken=CASE WHEN bytes=?5 AND modified=?6 AND ?6>0 THEN taken ELSE -2 END "
                            + "WHERE source=?1 AND id=?2");
                 SQLiteStatement folder = db.compileStatement("INSERT OR REPLACE INTO folders(source,id,parent,name,seen,modified,created,accessed,changed) VALUES(?,?,?,?,?,?,?,?,?)")) {
                int next = activeCount(db, key, token);
                int original = next;
                for (Entry entry : entries) {
                    cancel.check();
                    if (entry.directory) {
                        folder.bindString(1,key); folder.bindString(2,entry.id);
                        folder.bindString(3,parentKey(entry.parentId)); folder.bindString(4,entry.name);
                        folder.bindString(5,token);folder.bindLong(6,entry.modified);
                        bindTimes(folder,7,entry);folder.executeInsert();
                        continue;
                    }
                    first = false;
                    // Most refreshes revisit unchanged IDs. Update metadata and mark seen
                    // with one primary-key seek. Final publication reloads changed metadata.
                    bind(update, entry);
                    update.bindString(8,parentKey(entry.parentId));
                    bindTimes(update,9,entry);
                    if (update.executeUpdateDelete() != 0) continue;
                    bind(add, entry);
                    add.bindLong(8, next);
                    add.bindString(9,parentKey(entry.parentId));
                    bindTimes(add,10,entry);
                    if (add.executeInsert() == -1) throw new IOException("索引序号冲突");
                    next++;
                    dirty = true;
                }
                if (next != original) db.execSQL("UPDATE roots SET total=? WHERE source=?",
                        new Object[]{next, key});
                cancel.check();
                db.setTransactionSuccessful();
            } finally { db.endTransaction(); }
            entries.clear();
            lastFlush = System.nanoTime();
            if (dirty) changed.run();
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
            int gap;
            try (Cursor c = db.rawQuery("SELECT MIN(slot) FROM images WHERE source=? AND seen<>?", args)) {
                c.moveToFirst();
                gap = c.isNull(0) ? -1 : c.getInt(0);
            }
            if (gap >= 0) {
                int removed = db.delete("images", "source=? AND seen<>?", args);
                compact(db, key, gap, cancel);
                total -= removed;
            }
            db.execSQL("UPDATE roots SET complete=1, total=? WHERE source=?", new Object[]{total, key});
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
}
