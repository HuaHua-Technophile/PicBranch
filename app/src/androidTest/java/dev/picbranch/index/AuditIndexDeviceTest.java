package dev.picbranch.index;

import android.content.Context;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.*;
import dev.picbranch.source.Sources.HomeImport;
import dev.picbranch.source.Sources.SafRoot;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.Test;
import static org.junit.Assert.*;

public final class AuditIndexDeviceTest {
    private static Context app(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}
    private static void report(String value){
        Bundle status=new Bundle();
        status.putString("stream","\nAUDIT_INDEX "+value+"\n");
        InstrumentationRegistry.getInstrumentation().sendStatus(2,status);
    }
    private static String name(){return "audit-"+UUID.randomUUID()+".db";}
    private abstract static class Tree implements Source {
        public String root(){return "root";}
        public InputStream open(String id){return new ByteArrayInputStream(id.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
        public void close(){}
    }
    private static Entry folder(String id){return new Entry(id,id,"",true,0,0);}
    private static Entry image(String id,String name,long size,long time){
        return new Entry(id,name,"image/jpeg",false,size,time,null,null,-1,-1,100+time);
    }
    private static Tree tree(boolean complete){
        return new Tree(){
            public void list(String dir,Sink sink,Cancel cancel)throws IOException{
                switch(dir){
                    case "root" -> {
                        sink.accept(folder("A"));sink.accept(folder("B"));
                        sink.accept(image("one","IMG_2.jpg",10,500));
                        sink.accept(new Entry("note","notes.txt","text/plain",false,10,1));
                        sink.accept(new Entry("clip","v.mp4","video/mp4",false,50,900));
                    }
                    case "A" -> {
                        sink.accept(image("two","IMG_10.jpg",11,500));
                        sink.accept(image("three","img_2.jpg",10,-1));
                        sink.accept(new Entry("subclip","video.mp4","video/mp4",false,2,20));
                    }
                    case "B" -> {
                        if(!complete)throw new IOException("unavailable");
                        sink.accept(image("four","IMG_2.jpg",9,600));
                    }
                }
            }
        };
    }
    private static List<String> ids(List<Entry> entries){
        List<String> result=new ArrayList<>();
        for(Entry e:entries)result.add(e.id);
        return result;
    }
    private static void checkIntegrity(Index index){
        SQLiteDatabase db=index.getReadableDatabase();
        for(String table:List.of("images","folders","files")){
            assertEquals(table,0,DatabaseUtils.longForQuery(db,"SELECT count(*) FROM "+table+" t LEFT JOIN roots r "
                    +"ON t.source=r.source LEFT JOIN folders f ON t.source=f.source AND t.parent='d'||f.id "
                    +"WHERE r.source IS NULL OR (t.parent<>'' AND f.id IS NULL)",null));
        }
        assertEquals(0,DatabaseUtils.longForQuery(db,"SELECT count(*) FROM roots r WHERE "
                +"total<>(SELECT count(*) FROM images i WHERE i.source=r.source) OR "
                +"total<>coalesce((SELECT max(slot)+1 FROM images i WHERE i.source=r.source),0)",null));
        assertEquals("ok",DatabaseUtils.stringForQuery(db,"PRAGMA integrity_check",null));
    }

    @Test public void countSortSearchScopeCoverAndPartialRefresh()throws Exception{
        String file=name();
        try(Index idx=new Index(app(),file)){
            idx.scan("a",tree(true),()->{},()->{},3);
            assertEquals(5,idx.explorerCount("a",null,false,false));
            assertEquals(3,idx.explorerCount("a","A",false,true));
            assertEquals(1,idx.browsePhotoCount("a",null,true));
            assertEquals(4,idx.browsePhotoCount("a",null,false));
            assertEquals(6,idx.explorerCount("a",null,true,true));
            assertEquals(4,idx.explorerCount("a",null,true,false));
            assertEquals(3,idx.explorerCount("a",null,true,true,"IMG_2"));
            var preview=idx.albumPreview("a","four",true);
            assertEquals(4,preview.photos());assertEquals(2,preview.videos());
            assertEquals("four",preview.cover().id);
            var covers=idx.explorerFolderPreviews("a",Map.of("A","three"),null).get("A");
            assertEquals(600,covers.automatic().changed);
            assertEquals(99,covers.alternate().changed);
            assertEquals(99,covers.selected().changed);
            var imports=List.of(new HomeImport("a","test","","A"));
            for(BrowseOrder order:List.of(BrowseOrder.NAME,BrowseOrder.MODIFIED,BrowseOrder.SIZE)){
                for(boolean desc:new boolean[]{false,true}){
                    List<String> expected=switch(order){
                        case NAME -> desc?List.of("two","four","one","three"):List.of("four","one","three","two");
                        case MODIFIED -> desc?List.of("four","two","one","three"):List.of("two","one","four","three");
                        default -> desc?List.of("two","one","three","four"):List.of("four","one","three","two");
                    };
                    List<Entry> rows=idx.browsePhotos("a",null,false,order,desc,0,2);
                    var all=new ArrayList<>(rows);
                    all.addAll(idx.browsePhotos("a",null,false,order,desc,2,2));
                    assertEquals(order+" "+desc,expected,ids(all));
                    var home=idx.homePhotos(imports,order,desc,"",0,4,null);
                    for(int i=0;i<4;i++){
                        String id=expected.get(i);
                        assertEquals(i,idx.browsePhotoPosition("a",null,false,order,desc,id));
                        assertEquals(i,idx.explorerPosition("a",null,true,false,order,desc,id,false));
                        HomePhotoId item=new HomePhotoId("a",id);
                        assertEquals(item.packed(),home.get(i).id);
                        assertEquals(i,idx.homePhotoPosition(imports,order,desc,null,item,null));
                    }
                }
            }
            assertThrows(IOException.class,()->idx.scan("a",tree(false),()->{},()->{},3));
            assertFalse(idx.isComplete("a"));
            assertEquals(4,idx.albumPreview("a",null,true).photos());
            assertTrue(idx.contains("a","four",false));
            idx.scan("a",tree(true),()->{},()->{});
            assertTrue(idx.isComplete("a"));
            checkIntegrity(idx);
        }finally{app().deleteDatabase(file);}
    }

    @Test public void confirmedDeletionSupersedesUnflushedListingAndAliases()throws Exception{
        String file=name();
        ExecutorService worker=Executors.newSingleThreadExecutor();
        CountDownLatch waiting=new CountDownLatch(1),resume=new CountDownLatch(1);
        try(Index idx=new Index(app(),file)){
            idx.scan("alias",tree(true),()->{},()->{});
            Future<?> old=worker.submit(()->{
                idx.scan("a",new Tree(){
                    public void list(String dir,Sink sink,Cancel cancel)throws IOException{
                        waiting.countDown();
                        try{if(!resume.await(8,TimeUnit.SECONDS))throw new IOException("timeout");}
                        catch(InterruptedException e){throw new InterruptedIOException();}
                        sink.accept(image("one","IMG_2.jpg",10,500));
                    }
                },()->{},()->{});
                return null;
            });
            try{
                assertTrue(waiting.await(6,TimeUnit.SECONDS));
                idx.removeAfterDelete("a","one",false,List.of(new SafRoot("alias","root",false)));
            }finally{resume.countDown();}
            ExecutionException ex=assertThrows(ExecutionException.class,()->old.get(6,TimeUnit.SECONDS));
            assertTrue(ex.toString(),ex.getCause() instanceof Index.ScanSupersededException);
            assertFalse(idx.contains("a","one",false));
            assertFalse(idx.contains("alias","one",false));
            assertTrue(idx.contains("alias","two",false));
            idx.scan("a",tree(true),()->{},()->{});
            assertEquals(4,idx.count("a"));
            assertEquals(3,idx.count("alias"));
            checkIntegrity(idx);
        }finally{resume.countDown();worker.shutdownNow();app().deleteDatabase(file);}
    }

    @Test public void stalledFirstDirectoryPreservesOrderAndAllowsHealthySiblings()throws Exception{
        CountDownLatch third=new CountDownLatch(1);
        List<String> rows=new ArrayList<>();
        Tree source=new Tree(){
            public void list(String dir,Sink out,Cancel cancel)throws IOException{
                if(dir.equals(root())){
                    out.accept(folder("slow"));out.accept(folder("second"));out.accept(folder("third"));
                }else if(dir.equals("slow")){
                    try{Thread.sleep(5000);}catch(InterruptedException e){throw new InterruptedIOException();}
                }else{
                    if(dir.equals("third"))third.countDown();
                    out.accept(image(dir+".jpg",dir+".jpg",1,1));
                }
            }
        };
        assertThrows(IOException.class,()->ImageWalker.walk(source,()->{},e->rows.add(e.id),
                d->{},null,()->{},2,TimeUnit.MILLISECONDS.toNanos(350)));
        assertEquals(0,third.getCount());
        assertEquals(List.of("second.jpg","third.jpg"),rows);
    }

    private static String plan(SQLiteDatabase db,String sql,String[] args){
        StringJoiner steps=new StringJoiner("; ");
        try(var rows=db.rawQuery("EXPLAIN QUERY PLAN "+sql,args)){
            while(rows.moveToNext())steps.add(rows.getString(3));
        }
        return steps.toString();
    }

    private static long measure(SQLiteDatabase db,String sql,String[] args,List<String> expected){
        long start=System.nanoTime();
        List<String> actual=new ArrayList<>();
        try(var rows=db.rawQuery(sql,args)){while(rows.moveToNext())actual.add(rows.getString(0));}
        long elapsed=System.nanoTime()-start;
        assertEquals(expected,actual);
        return elapsed/1000;
    }

    @Test public void isolateIncrementalNameIndexMaintenanceCost()throws Exception{
        String file=name();
        int size=4096;
        try(Index idx=new Index(app(),file)){
            SQLiteDatabase db=idx.getWritableDatabase();
            Tree tree=new Tree(){
                public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    for(int n=0;n<size;n++)sink.accept(image("id"+n,"p"+n+".jpg",100,n));
                }
            };
            idx.scan("album",tree,()->{},()->{});
            String sql=Index.rootNamePageSql(false,false);
            String[] bind={"album","64","4032"};
            List<String> expected=ids(idx.browsePhotos("album",null,false,BrowseOrder.NAME,false,4032,64));
            long[] with=new long[5],without=new long[5];
            for(int i=0;i<5;i++){
                for(boolean indexed:new boolean[]{i%2==0,i%2!=0}){
                    if(indexed)db.execSQL("CREATE INDEX IF NOT EXISTS image_name_order ON images(source,name_key,id)");
                    else db.execSQL("DROP INDEX IF EXISTS image_name_order");
                    String plan=plan(db,sql,bind);
                    assertEquals(plan,indexed,plan.contains("image_name_order"));
                    assertEquals(plan,!indexed,plan.contains("TEMP B-TREE"));
                    assertEquals(expected,ids(idx.browsePhotos("album",null,false,BrowseOrder.NAME,false,4032,64)));
                    long start=System.nanoTime();
                    idx.scan("album",tree,()->{},()->{});
                    (indexed?with:without)[i]=(System.nanoTime()-start)/1000;
                    assertEquals(size,idx.count("album"));
                    assertEquals(expected,ids(idx.browsePhotos("album",null,false,BrowseOrder.NAME,false,4032,64)));
                }
            }
            Arrays.sort(with);Arrays.sort(without);
            report("rows=4096 incrementalRefreshMedianUs without="+without[2]+" indexed="+with[2]);
        }finally{app().deleteDatabase(file);}
    }

    @Test public void compareRealNameQueryPlanAndLastPage()throws Exception{
        String file=name();
        int count=10000,limit=64;
        Tree tree=new Tree(){
            public void list(String dir,Sink sink,Cancel cancel)throws IOException{
                for(int i=count-1;i>=0;i--)sink.accept(image("n"+i,(100000+i)+".jpg",i+1,100));
            }
        };
        try(Index idx=new Index(app(),file)){
            long start=System.nanoTime();
            idx.scan("a",tree,()->{},()->{});
            long first=System.nanoTime()-start;
            assertEquals(count,idx.count("a"));
            SQLiteDatabase db=idx.getWritableDatabase();
            String fast=Index.rootNamePageSql(false,false);
            String baseline=fast.replace("FROM images WHERE","FROM images INDEXED BY image_folder_slots WHERE");
            String[] args={"a",Integer.toString(limit),Integer.toString(count-limit)};
            List<String> expected=new ArrayList<>();
            for(int i=count-limit;i<count;i++)expected.add("n"+i);
            assertEquals(expected,ids(idx.browsePhotos("a",null,false,BrowseOrder.NAME,false,count-limit,limit)));
            assertEquals(count-1,idx.browsePhotoPosition("a",null,false,BrowseOrder.NAME,false,"n9999"));
            String slowPlan=plan(db,baseline,args),fastPlan=plan(db,fast,args);
            report("baseline="+slowPlan+" optimized="+fastPlan);
            assertTrue(slowPlan,slowPlan.contains("TEMP B-TREE"));
            assertTrue(fastPlan,fastPlan.contains("image_name_order"));
            assertFalse(fastPlan,fastPlan.contains("TEMP B-TREE"));
            measure(db,fast,args,expected);measure(db,baseline,args,expected);
            long[] slow=new long[11],quick=new long[11];
            for(int i=0;i<quick.length;i++){
                if(i%2==0)quick[i]=measure(db,fast,args,expected);
                slow[i]=measure(db,baseline,args,expected);
                if(i%2==1)quick[i]=measure(db,fast,args,expected);
            }
            Arrays.sort(slow);Arrays.sort(quick);
            start=System.nanoTime();
            idx.scan("a",tree,()->{},()->{});
            long refresh=System.nanoTime()-start;
            assertEquals(count,idx.count("a"));
            report("rows=10000 firstScanMs="+first/1000000+" refreshMs="+refresh/1000000
                    +" offset=9936 limit=64 hotMedianUs baseline="+slow[5]+" nameIndex="+quick[5]);
            checkIntegrity(idx);
        }finally{app().deleteDatabase(file);}
    }

    private static List<String> dumpRows(SQLiteDatabase db){
        List<String> snapshot=new ArrayList<>();
        for(String table:List.of("roots","folders","images","files","folder_conflicts")){
            String order=table.equals("roots")?"source":"source,id";
            try(var cursor=db.rawQuery("SELECT * FROM "+table+" ORDER BY "+order,null)){
                snapshot.add(table+Arrays.toString(cursor.getColumnNames()));
                while(cursor.moveToNext()){
                    for(int i=0;i<cursor.getColumnCount();i++)
                        snapshot.add(cursor.getType(i)+":"+cursor.getString(i));
                }
            }
        }
        return snapshot;
    }

    @Test public void versionElevenUpgradePreservesAllColumnsAndPartialConflicts()throws Exception{
        String file=name();
        List<String> expected;
        try{
            try(Index baseline=new Index(app(),file)){
                baseline.scan("a",tree(true),()->{},()->{});
                baseline.scan("b",tree(true),()->{},()->{});
                assertThrows(IOException.class,()->baseline.scan("b",new Tree(){
                    @Override public void list(String dir,Sink sink,Cancel cancel)throws IOException{
                        sink.accept(folder("one"));
                        sink.accept(new Entry("two","v.mp4","video/mp4",false,33,90));
                        throw new IOException("unavailable");
                    }
                },()->{},()->{}));
                SQLiteDatabase db=baseline.getWritableDatabase();
                assertEquals(1,DatabaseUtils.longForQuery(db,"SELECT count(*) FROM folder_conflicts",null));
                db.execSQL("DROP INDEX image_name_order");
                expected=dumpRows(db);
                db.setVersion(11);
            }
            try(Index upgraded=new Index(app(),file)){
                SQLiteDatabase db=upgraded.getReadableDatabase();
                assertEquals(13,db.getVersion());
                assertEquals(expected,dumpRows(db));
                assertEquals(2,upgraded.browsePhotoCount("b",null,false));
                assertEquals(2,upgraded.albumPreview("b",null,true).photos());
                assertEquals(3,upgraded.albumPreview("b",null,true).videos());
                upgraded.scan("b",tree(true),()->{},()->{});
                assertEquals(4,upgraded.albumPreview("b",null,true).photos());
                assertEquals(2,upgraded.albumPreview("b",null,true).videos());
                checkIntegrity(upgraded);
            }
        }finally{app().deleteDatabase(file);}
    }

    @Test public void naturalNamesSurviveMigrationAndRefresh()throws Exception{
        String file=name();
        try{
            try(SQLiteDatabase old=app().openOrCreateDatabase(file,Context.MODE_PRIVATE,null)){
                historicalSchema(old,12);
                old.execSQL("INSERT INTO roots(source,token,total,complete) VALUES('a','old',3,1)");
                old.execSQL("INSERT INTO images(source,id,slot,name,mime,bytes,modified,seen,parent) VALUES "
                        +"('a','a',0,'IMG_100.jpg','image/jpeg',1,10,'old',''),"
                        +"('a','b',1,'IMG_28.jpg','image/jpeg',1,10,'old',''),"
                        +"('a','c',2,'IMG_3.jpg','image/jpeg',1,10,'old','')");
                old.execSQL("INSERT INTO folders(source,id,parent,name,seen) VALUES ('a','d','','IMG_11','old'),('a','e','','IMG_2','old')");
                old.execSQL("INSERT INTO files(source,id,parent,slot,name,mime,bytes,modified,seen,video,created,accessed,changed) "
                        +"VALUES('a','f','',0,'IMG_9.mp4','video/mp4',1,10,'old',1,-1,-1,-1)");
                old.setVersion(12);
            }
            try(Index index=new Index(app(),file)){
                var order=BrowseOrder.NAME;
                assertEquals(List.of("c","b","a"),ids(index.browsePhotos("a",null,false,order,false,0,3)));
                assertEquals(List.of("e","d","c","f","b","a"),ids(index.explorerPage("a",null,false,true,order,false,0,6)));
                assertEquals(List.of("b","f"),ids(index.explorerPage("a",null,true,true,order,true,1,2,"IMG_",null)));
                assertEquals(3,index.explorerPosition("a",null,false,true,order,false,"f",false));
                index.scan("a",new Tree(){
                    public void list(String dir,Sink sink,Cancel cancel)throws IOException{
                        sink.accept(image("a","IMG_1.jpg",1,10));
                        sink.accept(image("b","IMG_28.jpg",1,10));
                        sink.accept(image("c","IMG_3.jpg",1,10));
                    }
                },()->{},()->{});
                assertEquals(List.of("a","c","b"),ids(index.browsePhotos("a",null,false,order,false,0,3)));
                checkIntegrity(index);
            }
        }finally{app().deleteDatabase(file);}
    }

    @Test public void migrateEveryPreviousSchemaWithStableIds()throws Exception{
        for(int version=1;version<13;version++){
            String dbName=name();
            try{
                try(SQLiteDatabase old=app().openOrCreateDatabase(dbName,Context.MODE_PRIVATE,null)){
                    historicalSchema(old,version);
                    old.execSQL("INSERT INTO roots(source,token,total,complete) VALUES('album','generation',1,1)");
                    old.execSQL("INSERT INTO images(source,id,name,mime,slot,bytes,modified,seen) "
                            +"VALUES('album','opaque:17','same.jpg','image/jpeg',0,1024,500,'generation')");
                    if(version>=2)old.execSQL("UPDATE images SET parent=''");
                    if(version>=5)old.execSQL("UPDATE images SET taken=123");
                    old.setVersion(version);
                }
                try(Index idx=new Index(app(),dbName)){
                    String which="v"+version;
                    assertEquals(which,13,idx.getReadableDatabase().getVersion());
                    assertEquals(which,1,idx.count("album"));
                    assertEquals(which,0,idx.position("album","opaque:17"));
                    Entry item=idx.browsePhotos("album",null,false,BrowseOrder.NAME,false,0,1).get(0);
                    assertEquals(which,"opaque:17",item.id);
                    assertEquals(which,1024,item.size);
                    assertEquals(which,version>=5?123:-1,item.taken);
                    assertEquals(which,1,DatabaseUtils.longForQuery(idx.getReadableDatabase(),
                            "SELECT count(*) FROM sqlite_master WHERE type='index' AND name='image_name_order'",null));
                    idx.scan("other",tree(true),()->{},()->{});
                    assertEquals(which,1,idx.count("album"));
                    checkIntegrity(idx);
                }
            }finally{app().deleteDatabase(dbName);}
        }
        report("synthetic schemas 1..12 -> 13 verified");
    }

    // Model the historical columns and constraints directly, independent of onUpgrade().
    private static void historicalSchema(SQLiteDatabase db,int v){
        db.execSQL("CREATE TABLE roots(source TEXT PRIMARY KEY,token TEXT NOT NULL,total INTEGER NOT NULL,complete INTEGER NOT NULL"
                +(v>=10?",revision INTEGER NOT NULL DEFAULT 0":"")+")");
        String times=v>=4?",created INTEGER NOT NULL DEFAULT -1,accessed INTEGER NOT NULL DEFAULT -1,changed INTEGER NOT NULL DEFAULT -1":"";
        db.execSQL("CREATE TABLE images(source TEXT NOT NULL,id TEXT NOT NULL,slot INTEGER NOT NULL,name TEXT NOT NULL,"
                +"mime TEXT NOT NULL,bytes INTEGER NOT NULL,modified INTEGER NOT NULL,seen TEXT NOT NULL"
                +(v>=2?",parent TEXT":"")+times+(v>=5?",taken INTEGER NOT NULL DEFAULT -2":"")
                +",PRIMARY KEY(source,id),UNIQUE(source,slot))");
        if(v>=2){
            db.execSQL("CREATE TABLE folders(source TEXT NOT NULL,id TEXT NOT NULL,parent TEXT NOT NULL,name TEXT NOT NULL,"
                    +"seen TEXT NOT NULL"+times+(v>=4?",modified INTEGER NOT NULL DEFAULT -1":"")+",PRIMARY KEY(source,id))");
            db.execSQL("CREATE INDEX folder_children ON folders(source,parent,name,id)");
            db.execSQL("CREATE INDEX image_children ON images(source,parent,name,id)");
        }
        if(v>=3)db.execSQL("CREATE INDEX image_folder_slots ON images(source,parent,slot)");
        if(v>=5)db.execSQL("CREATE INDEX image_missing_taken ON images(source,slot) WHERE taken=-2");
        String time="CASE WHEN taken>0 THEN taken ELSE modified END";
        String order="("+time+"<0),"+time+" DESC,name COLLATE NOCASE,id";
        if(v>=6)db.execSQL("CREATE INDEX image_capture_order ON images(source,"+order+")");
        if(v>=7){
            db.execSQL("CREATE TABLE files(source TEXT NOT NULL,id TEXT NOT NULL,parent TEXT NOT NULL,slot INTEGER NOT NULL,"
                    +"name TEXT NOT NULL,mime TEXT NOT NULL,bytes INTEGER NOT NULL,modified INTEGER NOT NULL,"
                    +"created INTEGER NOT NULL,accessed INTEGER NOT NULL,changed INTEGER NOT NULL,seen TEXT NOT NULL,"
                    +"video INTEGER NOT NULL"+(v>=8?",supersedes_photo INTEGER NOT NULL DEFAULT 0":"")+",PRIMARY KEY(source,id))");
            db.execSQL("CREATE INDEX file_children ON files(source,parent,name,id)");
            db.execSQL("CREATE INDEX file_videos ON files(source,parent) WHERE video=1");
            db.execSQL("CREATE INDEX file_video_capture_order ON files(source,(modified<0),modified DESC,name COLLATE NOCASE,id) WHERE video=1");
        }
        if(v>=9)db.execSQL("CREATE INDEX image_folder_capture_order ON images(source,parent,"+order+")");
        if(v>=10)db.execSQL("CREATE INDEX file_photo_conflicts ON files(source,id) WHERE supersedes_photo=1");
        if(v>=12)db.execSQL("CREATE INDEX image_name_order ON images(source,name COLLATE NOCASE,id)");
        if(v>=11)db.execSQL("CREATE TABLE folder_conflicts(source TEXT NOT NULL,id TEXT NOT NULL,folder_wins INTEGER NOT NULL,"
                +"PRIMARY KEY(source,id)) WITHOUT ROWID");
    }
}
