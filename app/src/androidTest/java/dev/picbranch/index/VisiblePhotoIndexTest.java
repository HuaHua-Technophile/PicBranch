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
import dev.picbranch.core.SourceUnavailableException;
import dev.picbranch.source.Sources.SafRoot;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class VisiblePhotoIndexTest {
    @Test public void interruptedKindChangesKeepOneRowAcrossReopenAndReconcileOnFinish()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String file="folder-conflicts-"+UUID.randomUUID()+".db";
        Entry video=new Entry("shared","file-shared.mp4","video/mp4",false,25,50);
        try{
            try(Index index=new Index(context,file)){
                index.scan("album",source((id,sink)->{
                    sink.accept(photo("shared",10));sink.accept(photo("tail",20));
                }),()->{},()->{});
                offlineAfter(index,video);
                offlineAfter(index,directory("shared"));
                assertKind(index,directory("shared"),List.of("tail"));
                assertEquals(2,index.count("album"));
                assertEquals(20,index.albumStats("album").bytes());
                assertEquals(0,index.browsePhotoPosition("album",null,false,BrowseOrder.DEFAULT,false,"tail"));
                assertEquals(-1,index.childPosition("album",null,"shared",false));
                assertEquals(0,index.childPosition("album",null,"shared",true));
                assertEquals(List.of("tail"),ids(index.children("album",null,1,1)));
            }
            try(Index reopened=new Index(context,file)){
                offlineAfter(reopened);
                assertKind(reopened,directory("shared"),List.of("tail"));
                reopened.scan("album",source((id,sink)->{
                    if(id.isEmpty()){
                        sink.accept(directory("shared"));sink.accept(photo("tail",20));
                    }else sink.accept(photo("deep",30));
                }),()->{},()->{});
                offlineAfter(reopened,photo("shared",10));
                assertKind(reopened,photo("shared",10),List.of("tail","deep","shared"));
                offlineAfter(reopened,other("shared"));
                assertKind(reopened,other("shared"),List.of("tail","deep"));
                offlineAfter(reopened,video);
                assertKind(reopened,video,List.of("tail","deep"));
                assertEquals("file-shared/file-deep.jpg",reopened.displayPath("album","deep"));
                offlineAfter(reopened,directory("shared"));
                assertKind(reopened,directory("shared"),List.of("tail","deep"));
                assertEquals(List.of("deep"),ids(reopened.children("album","shared",0,2)));
                reopened.scan("album",source((id,sink)->{
                    sink.accept(video);sink.accept(photo("tail",20));
                }),()->{},()->{});
                assertTrue(reopened.isComplete("album"));
                assertEquals(-1,reopened.position("album","deep"));
                assertEquals(1,reopened.count("album"));
                assertEquals(1,reopened.albumPreview("album",null,true).videos());
                assertEquals(2,reopened.explorerCount("album",null,false,false));
            }
        }finally{context.deleteDatabase(file);}
    }

    private static void offlineAfter(Index index,Entry... entries){
        assertThrows(SourceUnavailableException.class,()->index.scan("album",source((id,sink)->{
            for(Entry entry:entries)sink.accept(entry);
            throw new SourceUnavailableException("offline");
        }),()->{},()->{}));
        assertFalse(index.isComplete("album"));
    }

    private static void assertKind(Index index,Entry current,List<String> photos){
        String id=current.id;
        assertEquals(current.directory,index.contains("album",id,true));
        assertEquals(current.isImage(),index.contains("album",id,false));
        assertEquals(!current.directory&&!current.isImage(),index.containsFile("album",id));
        assertEquals(2,index.explorerCount("album",null,false,false));
        assertEquals(1,index.explorerCount("album",null,false,false,"shared"));
        assertEquals(current.directory||current.isImage()?2:1,index.childCount("album",null));
        assertEquals(photos.size(),index.browsePhotoCount("album",null,false));
        Index.AlbumPreview preview=index.albumPreview("album",id,true);
        assertEquals(photos.size(),preview.photos());
        assertEquals(current.isVideo()?1:0,preview.videos());
        assertEquals(current.isImage()?id:"tail",preview.cover().id);
        for(int i=0;i<photos.size();i++){
            assertEquals(photos.get(i),index.browsePhotos("album",null,false,BrowseOrder.DEFAULT,false,i,1).get(0).id);
            assertEquals(i,index.browsePhotoPosition("album",null,false,BrowseOrder.DEFAULT,false,photos.get(i)));
            int reverse=photos.size()-1-i;
            assertEquals(photos.get(i),index.browsePhotos("album",null,false,BrowseOrder.DEFAULT,true,reverse,1).get(0).id);
            assertEquals(reverse,index.browsePhotoPosition("album",null,false,BrowseOrder.DEFAULT,true,photos.get(i)));
        }
        for(BrowseOrder order:List.of(BrowseOrder.DEFAULT,BrowseOrder.NAME,BrowseOrder.SIZE,BrowseOrder.TAKEN)){
            boolean desc=order==BrowseOrder.TAKEN;
            List<Entry> page=index.explorerPage("album",null,false,false,order,desc,0,4);
            assertEquals(2,page.size());
            int pos=ids(page).indexOf(id);
            assertTrue(pos>=0);
            assertEquals(current.name,page.get(pos).name);
            assertEquals("tail",page.get(1-pos).id);
            assertEquals(current.directory,index.explorerPage("album",null,false,false,order,desc,pos,1).get(0).directory);
            assertEquals(pos,index.explorerPosition("album",null,false,false,order,desc,id,current.directory));
            assertEquals(-1,index.explorerPosition("album",null,false,false,order,desc,id,!current.directory));
            assertEquals(0,index.explorerPosition("album",null,false,false,order,desc,id,current.directory,"shared"));
        }
    }

    @Test public void deletingTheConfirmedKindNeverRevivesItsPreviousIdentity()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String file="remove-conflict-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,file)){
            index.scan("album",source((id,sink)->{
                if(id.isEmpty()){
                    sink.accept(directory("shared"));sink.accept(photo("tail",20));
                }else sink.accept(photo("deep",30));
            }),()->{},()->{});
            offlineAfter(index,photo("shared",10));
            index.removeImage("album","shared");
            assertFalse(index.contains("album","shared",true));
            assertTrue(index.contains("album","deep",false));
            offlineAfter(index,directory("shared"));
            assertTrue(index.contains("album","shared",true));
            offlineAfter(index,photo("shared",10));
            offlineAfter(index,other("shared"));
            offlineAfter(index,directory("shared"));
            index.removeDirectory("album","shared");
            assertEquals(List.of("tail"),ids(index.explorerPage("album",null,false,false,BrowseOrder.NAME,false,0,5)));
            assertFalse(index.containsFile("album","shared"));
            assertEquals(-1,index.position("album","shared"));
            assertEquals(-1,index.position("album","deep"));
            assertEquals(1,index.count("album"));
        }finally{context.deleteDatabase(file);}
    }

    @Test public void deletionDoesNotFollowAShadowedDirectoryToUnverifiedDescendants()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String file="shadowed-parent-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,file)){
            index.scan("album",source((id,sink)->{
                switch(id){
                    case "" -> sink.accept(directory("outer"));
                    case "outer" -> {sink.accept(directory("shared"));sink.accept(photo("confirmed",10));}
                    case "shared" -> sink.accept(photo("deep",20));
                }
            }),()->{},()->{});
            offlineAfter(index,photo("shared",30));
            Index.RemovedDirectory removed=index.removeDirectory("album","outer");
            assertEquals(Set.of("outer"),removed.folders());
            assertEquals(List.of("confirmed"),removed.photos());
            assertTrue(index.contains("album","shared",false));
            assertFalse(index.contains("album","shared",true));
            assertTrue(index.contains("album","deep",false));
            assertFalse(index.isComplete("album"));
        }finally{context.deleteDatabase(file);}
    }

    @Test public void staleAliasKindsDisappearWithoutDiscardingUnverifiedChildren()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String file="alias-kind-"+UUID.randomUUID()+".db";
        Entries folder=(id,sink)->{
            if(id.isEmpty()){sink.accept(directory("shared"));sink.accept(photo("tail",10));}
            else sink.accept(photo("deep",20));
        };
        Entries picture=(id,sink)->{sink.accept(photo("shared",30));sink.accept(photo("tail",10));};
        try{
            for(int scenario=0;scenario<3;scenario++){
                boolean directory=scenario!=0;
                boolean cachedFolder=scenario!=1;
                try(Index index=new Index(context,file)){
                    index.scan("primary",source(directory?folder:picture),()->{},()->{});
                    index.scan("album",source(cachedFolder?folder:picture),()->{},()->{});
                    if(scenario==2)offlineAfter(index,photo("shared",30));
                    var removed=index.removeAfterDelete("primary","shared",directory,
                            List.of(new SafRoot("album","root",false)));
                    assertEquals(Set.of("primary","album"),removed.keySet());
                    assertTrue(removed.get("album").folders().isEmpty());
                    assertFalse(removed.get("album").photos().contains("deep"));
                    assertTrue(index.isComplete("primary"));
                }
                try(Index index=new Index(context,file)){
                    assertFalse(index.isComplete("album"));
                    assertFalse(index.contains("album","shared",true));
                    assertFalse(index.contains("album","shared",false));
                    assertTrue(index.contains("album","tail",false));
                    assertEquals(cachedFolder,index.contains("album","deep",false));
                    index.scan("album",source((id,sink)->sink.accept(photo("tail",10))),()->{},()->{});
                    assertTrue(index.isComplete("album"));
                    assertEquals(1,index.count("album"));
                    assertEquals(0,index.position("album","tail"));
                }
            }
        }finally{context.deleteDatabase(file);}
    }

    @Test public void v10ChoosesTheLastObservedKindWithoutDroppingUnconfirmedChildren()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String file="folder-v10-"+UUID.randomUUID()+".db";
        try{
            try(Index index=new Index(context,file)){
                index.scan("album",source((id,sink)->{
                    if(id.isEmpty()){
                        sink.accept(directory("a"));sink.accept(photo("b",10));sink.accept(photo("tail",20));
                    }else sink.accept(photo("deep",30));
                }),()->{},()->{});
                offlineAfter(index,other("a"),directory("b"));
                SQLiteDatabase old=index.getWritableDatabase();
                old.execSQL("DROP TABLE folder_conflicts");
                old.setVersion(10);
            }
            try(Index migrated=new Index(context,file)){
                offlineAfter(migrated);
                assertTrue(migrated.containsFile("album","a"));
                assertFalse(migrated.contains("album","a",true));
                assertTrue(migrated.contains("album","b",true));
                assertFalse(migrated.contains("album","b",false));
                assertEquals(List.of("b","tail"),ids(migrated.children("album",null,0,4)));
                assertEquals(List.of("tail","deep"),ids(migrated.browse("album",null,true,BrowseOrder.DEFAULT,false,0,4)));
                assertEquals(3,migrated.explorerCount("album",null,false,false));
                assertEquals(2,migrated.browseCount("album",null,true));
                assertEquals(1,migrated.browsePosition("album",null,true,BrowseOrder.DEFAULT,false,"deep",false));
            }
        }finally{context.deleteDatabase(file);}
    }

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
                List<String> reverse=List.of("last","a1");
                for(int offset=0;offset<=expected.size();offset++){
                    List<String> tail=expected.subList(offset,expected.size());
                    assertEquals(tail,ids(index.browsePhotos("album",null,false,BrowseOrder.DEFAULT,false,offset,64)));
                    assertEquals(tail,ids(index.explorerPage("album",null,true,false,BrowseOrder.DEFAULT,false,offset,64)));
                    assertEquals(reverse.subList(offset,reverse.size()),
                            ids(index.browsePhotos("album",null,false,BrowseOrder.DEFAULT,true,offset,64)));
                }
                assertEquals(1,index.browsePhotoPosition("album",null,false,BrowseOrder.DEFAULT,true,"a1"));
                assertEquals(-1,index.browsePhotoPosition("album",null,false,BrowseOrder.DEFAULT,true,"a2"));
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
