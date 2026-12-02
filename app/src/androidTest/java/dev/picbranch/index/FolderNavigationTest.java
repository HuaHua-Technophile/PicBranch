package dev.picbranch.index;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import dev.picbranch.core.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class FolderNavigationTest {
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
