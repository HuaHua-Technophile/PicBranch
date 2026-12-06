package dev.picbranch.index;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.CancellationSignal;
import android.os.OperationCanceledException;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class VisiblePhotoIndexTest {
    @Test public void migratesOnlyTrueConflictsAndSeeksInLogicalPhotoOrder()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String file="visible-v9-"+UUID.randomUUID()+".db";
        try{
            try(Index old=new Index(context,file)){
                old.scan("album",source((id,sink)->{
                    if(id.isEmpty()){
                        sink.accept(photo("first",10));
                        sink.accept(directory("a"));sink.accept(directory("b"));sink.accept(directory("c"));
                        for(int i=0;i<128;i++)sink.accept(other("ordinary-"+i));
                    }else if(id.equals("a")){sink.accept(photo("a1",20));sink.accept(photo("a2",30));}
                    else if(id.equals("b")){sink.accept(photo("b1",40));sink.accept(photo("b2",50));}
                    else sink.accept(photo("last",60));
                }),()->{},()->{});
                SQLiteDatabase sql=old.getWritableDatabase();
                sql.execSQL("UPDATE files SET supersedes_photo=1");
                for(String hidden:new String[]{"first","a2","b1","b2"}){
                    sql.execSQL("INSERT INTO files(source,id,parent,slot,name,mime,bytes,modified,created,accessed,changed,seen,video,supersedes_photo)"
                            +" SELECT source,id,parent,slot,name,'video/mp4',bytes,modified,created,accessed,changed,seen,1,1"
                            +" FROM images WHERE source='album' AND id=?",new Object[]{hidden});
                }
                LegacyIndexFixture.removeV10Schema(sql);
                sql.setVersion(9);
            }
            try(Index index=new Index(context,file)){
                assertEquals(6,index.count("album"));
                assertEquals(2,index.browsePhotoCount("album",null,false));
                try(Cursor cursor=index.getReadableDatabase().rawQuery(
                        "SELECT count(*) FROM files INDEXED BY file_photo_conflicts WHERE source='album' AND supersedes_photo=1",null)){
                    assertTrue(cursor.moveToFirst());assertEquals(4,cursor.getInt(0));
                }
                List<String> expected=List.of("a1","last");
                for(int offset=0;offset<=expected.size();offset++){
                    List<String> tail=expected.subList(offset,expected.size());
                    assertEquals(tail,ids(index.browsePhotos("album",null,false,BrowseOrder.DEFAULT,false,offset,64)));
                    assertEquals(tail,ids(index.explorerPage("album",null,true,false,BrowseOrder.DEFAULT,false,offset,64)));
                }
                assertEquals(1,index.browsePhotoPosition("album",null,false,BrowseOrder.DEFAULT,false,"last"));
                assertEquals(-1,index.browsePhotoPosition("album",null,false,BrowseOrder.DEFAULT,false,"a2"));
                assertEquals(1,index.visibleAdjacentFolder("album","a1",1));
                assertEquals(0,index.visibleAdjacentFolder("album","last",-1));
                assertEquals(-1,index.visibleNeighborInFolder("album","a1",1));

                index.scan("album",source((id,sink)->{
                    if(id.isEmpty()){
                        sink.accept(other("first"));sink.accept(directory("a"));sink.accept(directory("c"));
                    }else if(id.equals("a")){sink.accept(photo("a1",20));sink.accept(photo("a2",30));}
                    else sink.accept(photo("last",60));
                }),()->{},()->{});
                assertEquals(3,index.count("album"));
                assertEquals(List.of("a1","a2","last"),ids(index.browsePhotos("album",null,false,BrowseOrder.DEFAULT,false,0,64)));
                assertEquals(1,index.visibleNeighborInFolder("album","a1",1));
                try(Cursor cursor=index.getReadableDatabase().rawQuery(
                        "SELECT count(*) FROM files INDEXED BY file_photo_conflicts WHERE source='album' AND supersedes_photo=1",null)){
                    assertTrue(cursor.moveToFirst());assertEquals(0,cursor.getInt(0));
                }
            }
        }finally{context.deleteDatabase(file);}
    }

    @Test public void directorySummariesFollowCommittedMovesDeletesAndCancelledRefresh()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String file="directory-summary-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,file);Index writer=new Index(context,file)){
            writer.scan("album",summaryTree(false,false),()->{},()->{});
            assertSummary(index,List.of("a","b","root"),60,20);
            assertSummary(index,List.of("a","b","root"),60,20);
            CancellationSignal cancelled=new CancellationSignal();cancelled.cancel();
            assertThrows(OperationCanceledException.class,()->index.explorerPage("album",null,false,false,
                    BrowseOrder.SIZE,true,0,1,null,cancelled));
            assertThrows(OperationCanceledException.class,()->index.explorerPosition("album",null,false,false,
                    BrowseOrder.SIZE,true,"a",true,null,cancelled));

            assertThrows(IOException.class,()->writer.scan("album",summaryTree(true,true),()->{},()->{}));
            assertSummary(index,List.of("b","a","root"),0,80);
            writer.removeImage("album","heavy");
            assertSummary(index,List.of("b","a","root"),0,20);

            AtomicBoolean stop=new AtomicBoolean();
            InterruptedIOException interrupted=new InterruptedIOException("simulated cancellation");
            ImageWalker.IndexWriteFailed failure=assertThrows(ImageWalker.IndexWriteFailed.class,()->writer.scan("album",source((id,sink)->{
                sink.accept(new Entry("a","zz-a","",true,0,5));
                stop.set(true);
            }),()->{if(stop.get())throw interrupted;},()->{}));
            assertSame("The root flush failure must retain the cancellation cause",interrupted,failure.getCause());
            assertEquals("zz-a",index.explorerPage("album",null,false,false,BrowseOrder.SIZE,true,1,1).get(0).name);
            assertFalse(writer.isComplete("album"));
        }finally{context.deleteDatabase(file);}
    }

    private static void assertSummary(Index index,List<String> order,long aBytes,long bBytes){
        List<Entry> rows=index.explorerPage("album",null,false,false,BrowseOrder.SIZE,true,0,3);
        assertEquals(order,ids(rows));
        assertEquals(order,ids(index.explorerPage("album",null,false,false,BrowseOrder.SIZE,true,0,3,"file-")));
        assertEquals(order,ids(index.explorerPage("album",null,false,false,BrowseOrder.TAKEN,true,0,3)));
        assertEquals(order,ids(index.explorerPage("album",null,false,false,BrowseOrder.TAKEN,true,0,3,"file-")));
        assertEquals(aBytes,rows.stream().filter(row->row.id.equals("a")).findFirst().orElseThrow().size);
        assertEquals(bBytes,rows.stream().filter(row->row.id.equals("b")).findFirst().orElseThrow().size);
        for(int i=0;i<order.size();i++){
            assertEquals(order.get(i),index.explorerPage("album",null,false,false,BrowseOrder.SIZE,true,i,1).get(0).id);
            assertEquals(i,index.explorerPosition("album",null,false,false,BrowseOrder.SIZE,true,order.get(i),i<2));
        }
    }

    private static Source summaryTree(boolean moved,boolean partial){
        return source((id,sink)->{
            if(id.isEmpty()){
                sink.accept(directory("a"));sink.accept(directory("b"));sink.accept(photo("root",10));
            }else if(id.equals("a")){
                if(!moved)sink.accept(directory("nested"));
            }else if(id.equals("b")){
                if(moved)sink.accept(directory("nested"));
                sink.accept(photo("light",20));
            }else{
                if(partial)throw new IOException("nested provider temporarily unavailable");
                sink.accept(photo("heavy",60));
            }
        });
    }

    private interface Entries { void list(String id,Sink sink)throws IOException; }
    private static Source source(Entries entries){
        return new Source(){
            public String root(){return "";}
            public void list(String id,Sink sink,Cancel cancel)throws IOException{entries.list(id,sink);}
            public InputStream open(String id){throw new AssertionError("No image contents needed");}
            public void close(){}
        };
    }
    private static Entry directory(String id){return new Entry(id,"file-"+id,"",true,0,1);}
    private static Entry photo(String id,long bytes){return new Entry(id,"file-"+id+".jpg","image/jpeg",false,bytes,bytes);}
    private static Entry other(String id){return new Entry(id,"file-"+id+".txt","text/plain",false,1,1);}
    private static List<String> ids(List<Entry> rows){return rows.stream().map(row->row.id).collect(Collectors.toList());}
}
