package dev.picbranch.index;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.media.ExifInterface;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import dev.picbranch.core.*;
import java.io.IOException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilterInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class FolderNavigationTest {
    @Test public void actualCaptureTimeOverridesModificationTimeAndIsCached() throws Exception {
        Context context=ApplicationProvider.getApplicationContext();
        String db="capture-times-"+UUID.randomUUID()+".db";
        File photo=File.createTempFile("camera-date-",".jpg",context.getCacheDir());
        AtomicInteger opens=new AtomicInteger();
        try{
            Bitmap pixel=Bitmap.createBitmap(8,8,Bitmap.Config.ARGB_8888);
            try(FileOutputStream output=new FileOutputStream(photo)){
                assertTrue(pixel.compress(Bitmap.CompressFormat.JPEG,90,output));
            }finally{pixel.recycle();}
            ExifInterface exif=new ExifInterface(photo.getAbsolutePath());
            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL,"2024:03:01 12:30:30");
            exif.setAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL,"+08:00");
            exif.saveAttributes();
            long taken=java.time.Instant.parse("2024-03-01T04:30:30Z").toEpochMilli();
            Source folder=new Source(){
                public String root(){return "album";}
                public boolean supportsPhotoMetadata(){return true;}
                public void list(String id,Sink out,Cancel cancel)throws IOException{
                    out.accept(new Entry("camera","A.jpg","image/jpeg",false,photo.length(),taken+3000));
                    out.accept(new Entry("fallback","B.gif","image/gif",false,200,taken+1000));
                }
                public InputStream open(String id)throws IOException{
                    opens.incrementAndGet();
                    return new FilterInputStream(new FileInputStream(photo)){
                        @Override public int available(){return 0;}
                    };
                }
                public void close(){}
            };
            try(Index index=new Index(context,db)){
                index.scan("album",folder,()->{},()->{},2);
                assertEquals(taken+1000,index.albumStats("album").taken());
                assertEquals("fallback",index.browse("album",null,true,BrowseOrder.TAKEN,true,0,1).get(0).id);
                assertEquals("camera",index.browse("album",null,true,BrowseOrder.TAKEN,false,0,1).get(0).id);
                assertEquals(1,index.browsePosition("album",null,true,BrowseOrder.TAKEN,true,"camera",false));
                index.scan("album",folder,()->{},()->{});
                assertEquals("camera",index.browse("album",null,true,BrowseOrder.TAKEN,false,0,1).get(0).id);
                assertEquals(1,opens.get());
            }
        }finally{photo.delete();context.deleteDatabase(db);}
    }
    @Test public void recursiveSortKeepsPagesAndPositionsInTheSameOrder() throws Exception {
        Context context=ApplicationProvider.getApplicationContext();
        String db="browse-order-"+UUID.randomUUID()+".db";
        Source source=new Source(){
            public String root(){return "root";}
            public void list(String id,Sink out,Cancel cancel)throws IOException{
                if(id.equals(root())){
                    out.accept(item("left","B",true,0,4,2));
                    out.accept(item("right","A",true,0,7,1));
                    out.accept(item("top","z.jpg",false,3,10,-1));
                }else if(id.equals("left")){
                    out.accept(item("deep","Nested",true,0,2,9));
                    out.accept(item("one","A.jpg",false,5,3,5));
                }else if(id.equals("deep"))out.accept(item("two","a.jpg",false,21,6,3));
                else if(id.equals("right"))out.accept(item("three","T.jpg",false,11,9,-1));
            }
            public InputStream open(String id){throw new AssertionError();}
            public void close(){}
        };
        try(Index index=new Index(context,db)){
            index.scan("k",source,()->{},()->{});
            assertEquals(40,index.albumStats("k").bytes());
            assertEquals(10,index.albumStats("k").modified());
            assertEquals(5,index.albumStats("k").created());
            assertEquals(-1,index.albumStats("unscanned").bytes());
            assertEquals(3,index.browseCount("k",null,false));
            assertEquals("left",index.browse("k",null,false,BrowseOrder.SIZE,true,0,1).get(0).id);
            assertEquals(26,index.browse("k",null,false,BrowseOrder.SIZE,true,0,1).get(0).size);
            assertEquals("right",index.browse("k",null,false,BrowseOrder.CREATED,false,0,1).get(0).id);
            assertEquals(2,index.browseCount("k","left",true));
            assertEquals("two",index.browse("k","left",true,BrowseOrder.MODIFIED,true,0,1).get(0).id);
            assertEquals(-1,index.browsePosition("k","left",true,BrowseOrder.SIZE,false,"three",false));
            for(BrowseOrder order:List.of(BrowseOrder.DEFAULT,BrowseOrder.NAME,BrowseOrder.SIZE,BrowseOrder.MODIFIED,BrowseOrder.CREATED)){
                for(boolean reverse:new boolean[]{false,true}){
                    for(boolean flat:new boolean[]{false,true}){
                        List<Entry> entries=index.browse("k",null,flat,order,reverse,0,10);
                        for(int pos=0;pos<entries.size();pos++){
                            Entry entry=entries.get(pos);
                            assertEquals(entry.id,index.browse("k",null,flat,order,reverse,pos,1).get(0).id);
                            assertEquals(order+" "+entry.id,pos,index.browsePosition("k",null,flat,order,reverse,entry.id,entry.directory));
                        }
                    }
                }
            }
        }finally{context.deleteDatabase(db);}
    }
    private static Entry item(String id,String name,boolean folder,long bytes,long modified,long created){
        return new Entry(id,name,"",folder,bytes,modified,null,null,created,-1,-1);
    }
    @Test public void upgradingExistingV2DoesNotReorderImageSlotsOrDropParents(){
        Context context=ApplicationProvider.getApplicationContext();
        String name="migration-v2-"+UUID.randomUUID()+".db";
        try{
            try(SQLiteDatabase old=context.openOrCreateDatabase(name,Context.MODE_PRIVATE,null)){
                old.execSQL("CREATE TABLE roots(source TEXT PRIMARY KEY,token TEXT,total INTEGER,complete INTEGER)");
                old.execSQL("CREATE TABLE images(source TEXT,id TEXT,slot INTEGER,name TEXT,mime TEXT,bytes INTEGER,modified INTEGER,seen TEXT,parent TEXT,PRIMARY KEY(source,id),UNIQUE(source,slot))");
                old.execSQL("CREATE TABLE folders(source TEXT,id TEXT,parent TEXT,name TEXT,seen TEXT,PRIMARY KEY(source,id))");
                old.execSQL("INSERT INTO roots VALUES('k','old',2,1)");
                old.execSQL("INSERT INTO folders VALUES('k','opaque','','共享','old')");
                old.execSQL("INSERT INTO images VALUES('k','a',0,'甲.jpg','image/jpeg',2,1,'old','dopaque')");
                old.execSQL("INSERT INTO images VALUES('k','b',1,'乙.jpg','image/jpeg',2,1,'old','dopaque')");
                old.setVersion(2);
            }
            try(Index migrated=new Index(context,name)){
                assertEquals(2,migrated.count("k"));assertEquals(1,migrated.position("k","b"));
                assertEquals("共享/甲.jpg",migrated.displayPath("k","a"));
                assertEquals(1,migrated.neighborInFolder("k","a",1));
                assertTrue(migrated.isComplete("k"));
            }
        }finally{context.deleteDatabase(name);}
    }
    @Test public void interleavedRefreshGroupsGapsDeletionAndFullClear() throws Exception {
        Context c=ApplicationProvider.getApplicationContext();
        String db="folder-nav-test-"+UUID.randomUUID()+".db";
        boolean[] append={false};
        Source tree=new Source(){
            public String root(){return "root-id";}
            public void list(String id,Sink out,Cancel cancel)throws IOException{
                switch(id){
                    case "root-id":
                        out.accept(new Entry("10","目录甲","",true,0,0));
                        out.accept(new Entry("20","目录乙","",true,0,0));break;
                    case "10":
                        out.accept(new Entry("a1","同名.jpg","",false,10,1));
                        out.accept(new Entry("30","深","",true,0,0));
                        if(append[0])out.accept(new Entry("a2","追加.jpg","",false,10,1));break;
                    case "20":out.accept(new Entry("b1","同名.jpg","",false,10,1));break;
                    case "30":out.accept(new Entry("d1","花.png","",false,10,1));break;
                    default:throw new AssertionError(id);
                }
            }
            public InputStream open(String id){throw new AssertionError();}
            public void close(){}
        };
        try(Index index=new Index(c,db)){
            index.scan("test",tree,()->{},()->{},4);
            append[0]=true;index.scan("test",tree,()->{},()->{},3);
            assertEquals("目录甲/深/花.png",index.displayPath("test","d1"));
            assertEquals(3,index.folderBoundary("test","a1",1));
            assertEquals(0,index.folderBoundary("test","a2",-1));
            assertEquals(3,index.neighborInFolder("test","a1",1));
            assertEquals(-1,index.neighborInFolder("test","a2",1));
            assertEquals(1,index.adjacentFolder("test","a2",1));
            assertEquals(3,index.adjacentFolder("test","b1",-1));
            index.removeImage("test","b1");
            assertEquals(3,index.count("test"));
            assertEquals(-1,index.position("test","b1"));
            assertEquals(2,index.position("test","a2"));
            assertEquals(1,index.adjacentFolder("test","a1",1));
            index.clearAll();
            assertEquals(0,index.count("test"));
            assertTrue(index.children("test",null,0,10).isEmpty());
        }finally{c.deleteDatabase(db);}
    }
}
