package dev.picbranch.index;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class DirectoryMigrationTest {
    @Test public void preservesOldSlotsAndLearnsOpaqueParentsWithoutGuessingPaths() throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String dbName="migration-"+UUID.randomUUID()+".db";
        String key="test";
        try {
            try(SQLiteDatabase old=context.openOrCreateDatabase(dbName,Context.MODE_PRIVATE,null)) {
                old.execSQL("CREATE TABLE roots(source TEXT PRIMARY KEY, token TEXT NOT NULL,total INTEGER NOT NULL,complete INTEGER NOT NULL)");
                old.execSQL("CREATE TABLE images(source TEXT NOT NULL,id TEXT NOT NULL,slot INTEGER NOT NULL,name TEXT NOT NULL,mime TEXT NOT NULL,bytes INTEGER NOT NULL,modified INTEGER NOT NULL,seen TEXT NOT NULL, PRIMARY KEY(source,id),UNIQUE(source,slot))");
                old.execSQL("INSERT INTO roots VALUES('test','old',1,1)");
                old.execSQL("INSERT INTO images VALUES('test','opaque:17',0,'同名.jpg','image/jpeg',101,123,'old')");
                old.setVersion(1);
            }
            try(Index index=new Index(context,dbName)) {
                assertEquals(1,index.count(key));assertEquals("opaque:17",index.page(key,0,1).get(0).id);
                assertTrue(index.children(key,null,0,20).isEmpty());
                boolean[] remove={false};
                Source source=new Source() {
                    public String root(){return "not/a/path";}
                    public void list(String id,Sink sink,Cancel cancel)throws IOException {
                        if(id.equals(root())) {
                            sink.accept(new Entry("Q/42","相册甲","",true,0,0));
                            if(!remove[0]) sink.accept(new Entry("ALIAS","相册乙","",true,0,0));
                            sink.accept(new Entry("fn","直达.jpg","",false,1,1));
                        } else if(id.equals("Q/42")) {
                            sink.accept(new Entry("opaque:17","同名.jpg","",false,101,123));
                            sink.accept(new Entry(root(),"循环引用","",true,0,0));
                        } else sink.accept(new Entry("B-9","同名.jpg","",false,103,456));
                    }
                    public InputStream open(String id){throw new AssertionError();}
                    public void close(){}
                };
                index.scan(key,source,()->{},()->{});
                List<Entry> root=index.children(key,null,0,5);
                assertEquals(3,root.size());
                assertTrue(root.get(0).directory); assertTrue(root.get(1).directory);
                assertEquals("fn",index.children(key,null,2,1).get(0).id);
                assertEquals("opaque:17",index.children(key,"Q/42",0,1).get(0).id);
                assertEquals("B-9",index.children(key,"ALIAS",0,1).get(0).id);
                assertEquals("相册甲",index.page(key,0,1).get(0).parentName);
                assertEquals(0,index.position(key,"opaque:17"));
                remove[0]=true;index.scan(key,source,()->{},()->{});
                assertEquals(2,index.children(key,null,0,5).size());
                assertTrue(index.children(key,"ALIAS",0,1).isEmpty());
                assertEquals(0,index.position(key,"opaque:17"));
            }
        } finally {context.deleteDatabase(dbName);}
    }
}
