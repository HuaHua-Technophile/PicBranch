package dev.picbranch.index;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.os.CancellationSignal;
import android.os.OperationCanceledException;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.PhotoTimeline;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.source.Sources.HomeImport;
import dev.picbranch.source.Sources.SafRoot;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class FileExplorerIndexTest {
    @Test public void locationUsesOpaqueAncestryAndSourceIdentity()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="locate-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            for(String source:List.of("first","second")){
                index.scan(source,new Tree(){
                    @Override public void list(String folder,Sink sink,Cancel cancel)throws IOException{
                        if(folder.equals(root())){
                            sink.accept(new Entry("opaque:"+source,"A","",true,-1,-1));
                            sink.accept(new Entry("sibling","same.png","image/png",false,100,1));
                        }else if(folder.equals("opaque:"+source)){
                            sink.accept(new Entry("unrelated-id","B / C","",true,-1,-1));
                        }else{
                            sink.accept(new Entry("D/X","same.png","image/png",false,100,1));
                            sink.accept(new Entry("movie","same.mp4","video/mp4",false,120,1));
                        }
                    }
                },()->{},()->{});
            }
            for(String source:List.of("first","second")){
                var path=index.containingFolders(source,"D/X",false,null);
                assertEquals(2,path.size());
                assertEquals("opaque:"+source,path.get(0).id);
                assertEquals("unrelated-id",path.get(1).id);
                assertEquals("B / C",path.get(1).name);
                assertTrue(index.containingFolders(source,"sibling",false,null).isEmpty());
                assertEquals("unrelated-id",index.containingFolders(source,"movie",true,null).get(1).id);
                assertNull(index.containingFolders(source,"D/X",true,null));
                assertNull(index.containingFolders(source,"missing",false,null));
            }
            SQLiteDatabase writable=index.getWritableDatabase();
            writable.execSQL("UPDATE folders SET parent='dunrelated-id' WHERE source='first' AND id='opaque:first'");
            assertNull("A cycle must not resolve as the album root",index.containingFolders("first","D/X",false,null));
            writable.execSQL("DELETE FROM folders WHERE source='first' AND id='opaque:first'");
            assertNull(index.containingFolders("first","D/X",false,null));
            assertEquals(2,index.containingFolders("second","D/X",false,null).size());
            CancellationSignal signal=new CancellationSignal();
            signal.cancel();
            assertThrows(OperationCanceledException.class,()->index.containingFolders("second","D/X",false,signal));
        }finally{context.deleteDatabase(db);}
    }
    private abstract static class Tree implements Source {
        @Override public String root(){return "root";}
        @Override public InputStream open(String id){throw new AssertionError("枚举文件时不应读取文件内容");}
        @Override public void close(){}
    }

    @Test public void dateFilterMatchesCurrentScopeAndCrossSourceAnchors()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="dates-"+UUID.randomUUID()+".db";
        String query="@2024-02-29..2024-02-29 海_";
        var date=dev.picbranch.core.PhotoSearch.parse(query);
        var a=new HomeImport("local.dateA","saf/provider","","A");
        var b=new HomeImport("local.dateB","saf/provider","","B");
        try(Index index=new Index(context,db)){
            for(var grant:List.of(a,b)){
                index.scan(grant.key(),new Tree(){
                    @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                        if("root".equals(id)){
                            sink.accept(new Entry("dir","海_","",true,-1,date.from()));
                            sink.accept(new Entry("txt","海_.txt","text/plain",false,1,date.from()));
                            sink.accept(new Entry("unknown","海_.jpg","image/jpeg",false,1,-1));
                            sink.accept(new Entry("not","海0.jpg","image/jpeg",false,1,date.from()));
                            sink.accept(new Entry("last","海_末.jpg","image/jpeg",false,1,date.until()-1));
                            sink.accept(new Entry("after","海_外.jpg","image/jpeg",false,1,date.until()));
                            sink.accept(new Entry("clip","海_短.mp4","video/mp4",false,1,date.from()));
                        }else sink.accept(new Entry("inner","海_内.jpg","image/jpeg",false,1,date.from()-1));
                    }
                },()->{},()->{});
            }
            index.getWritableDatabase().execSQL("UPDATE images SET taken=? WHERE source=? AND id='inner'",
                    new Object[]{date.from(),b.key()});
            var both=List.of(a,b);
            for(var order:List.of(BrowseOrder.NAME,BrowseOrder.TAKEN,BrowseOrder.DEFAULT,BrowseOrder.SIZE)){
                for(boolean desc:new boolean[]{false,true}){
                    for(boolean flat:new boolean[]{false,true}){
                        int n=flat?3:2;
                        assertEquals(n,index.explorerCount(b.key(),null,flat,true,query,null));
                        var page=index.explorerPage(b.key(),null,flat,true,order,desc,0,9,query,null);
                        assertEquals(n,page.size());
                        for(int i=0;i<n;i++)assertEquals(i,index.explorerPosition(b.key(),null,flat,true,order,desc,
                                page.get(i).id,false,query,null));
                        assertTrue(ids(page).containsAll(List.of("clip","last")));
                        assertEquals(flat,ids(page).contains("inner"));
                    }
                    assertEquals(2,index.homePhotoCount(both,query,null));
                    var page=index.homePhotos(both,order,desc,query,0,9,null);
                    assertEquals(2,page.size());
                    for(int i=0;i<2;i++){
                        assertEquals(i,index.homePhotoPosition(both,order,desc,query,HomePhotoId.unpack(page.get(i).id),null));
                        assertEquals(page.get(i).id,index.homePhotos(both,order,desc,query,i,1,null).get(0).id);
                    }
                }
            }
            assertEquals(3,index.timeline(b.key(),null,true,BrowseOrder.TAKEN,true,query,null).count);
            assertEquals(2,index.homeTimeline(both,BrowseOrder.TAKEN,true,query,null,null).count);
            assertEquals(1,index.explorerCount(b.key(),"dir",true,false,query,null));
            assertEquals(2,index.homePhotos(List.of(b),BrowseOrder.NAME,true,query,0,3,null).size());
            assertEquals(0,index.homePhotoCount(both,"@2023",null));
        }finally{context.deleteDatabase(db);}
    }

    @Test public void pathPhotoIdsRespectExactFolderBoundaries()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="path-rotation-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            for(String key:List.of("first","second")){
                index.scan(key,new Tree(){
                    @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                        for(String path:List.of("A%_/one.jpg","A%_/内/🍂.png","a%_/other.jpg","A%_2/sibling.jpg",
                                "ABC/wildcard.jpg","A%_/text.txt","A%_/clip.mp4")){
                            sink.accept(new Entry(path,path.substring(path.lastIndexOf('/')+1),"",false,1,1));
                        }
                    }
                },()->{},()->{});
            }
            var ids=new java.util.ArrayList<String>();
            index.forEachPathPhoto("first","A%_",ids::add);
            assertEquals(2,ids.size());
            assertEquals(Set.of("A%_/one.jpg","A%_/内/🍂.png"),Set.copyOf(ids));
        }finally{context.deleteDatabase(db);}
    }

    @Test public void favoriteVideoSearchFiltersBeforeExcludingOverlappingAliases()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="video-alias-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            var a=new HomeImport("local.a","saf/provider","","A");
            var b=new HomeImport("local.b","saf/provider","","B");
            var all=List.of(a,b);
            for(var grant:all){
                index.scan(grant.key(),new Tree(){
                    @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                        String name=grant==a?"old.mp4":"new.mp4";
                        sink.accept(new Entry("clip",name,"video/mp4",false,30,200));
                    }
                },()->{},()->{});
            }
            var old=new HomePhotoId(a.key(),"clip");
            var current=new HomePhotoId(b.key(),"clip");
            for(boolean only:new boolean[]{false,true}){
                var scope=new Index.FavoriteScope(only,true,List.of(old,current),List.of());
                assertEquals(1,index.homePhotoCount(all,null,null,scope));
                assertEquals(1,index.homePhotoCount(all,"mp4",null,scope));
                assertEquals(1,index.homePhotoCount(all,"new",null,scope));
                assertEquals(List.of(current.packed()),ids(index.homePhotos(all,BrowseOrder.NAME,false,"new",0,5,null,scope)));
                assertEquals(0,index.homePhotoPosition(all,BrowseOrder.NAME,false,"new",current,null,scope));
                assertEquals(1,index.homeTimeline(all,BrowseOrder.NAME,false,"new",null,scope).count);
            }
        }finally{context.deleteDatabase(db);}
    }

    @Test public void wideHomePageKeepsPathsAcrossLocationBatches()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="wide-home-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            var main=new HomeImport("local.main","saf/a","","Main");
            var other=new HomeImport("local.other","saf/b","","Other");
            index.scanEntries(main.key(),new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    if(id.equals("root"))sink.accept(new Entry("d","Trip","",true,0,1));
                    else for(int i=0;i<1025;i++)
                        sink.accept(new Entry(""+i,"frame.jpg","image/jpeg",false,i+1,1));
                }
            },()->{},()->{},1);
            index.scanEntries(other.key(),new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    sink.accept(new Entry("0","frame.jpg","image/jpeg",false,0,1));
                }
            },()->{},()->{},1);
            var page=index.homePhotos(List.of(main,other),BrowseOrder.SIZE,false,"",0,1026,null);
            assertEquals(1026,page.size());
            assertEquals("Other",page.get(0).relativeFolder);
            for(int i=0;i<1025;i++){
                assertEquals(new HomePhotoId(main.key(),""+i).packed(),page.get(i+1).id);
                assertEquals("Main / Trip",page.get(i+1).relativeFolder);
            }
        }finally{context.deleteDatabase(db);}
    }

    @Test public void homeFeedPagesFollowOneOrderAndCollapseOnlyProvenAliases()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="home-photo-feed-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            Tree first=new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    if(id.equals("root")){
                        sink.accept(new Entry("opaque-folder","旅行","",true,0,12));
                        sink.accept(new Entry("clip","0 视频.mp4","video/mp4",false,3,100));
                    }else if(id.equals("opaque-folder")){
                        sink.accept(new Entry("opaque-shared","B 湖.jpg","image/jpeg",false,30,200));
                    }
                }
            };
            Tree second=new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    if(id.equals("root")){
                        sink.accept(new Entry("opaque-shared","B 湖.jpg","image/jpeg",false,30,200));
                        sink.accept(new Entry("unique-second","A 山.jpg","image/jpeg",false,20,600));
                    }
                }
            };
            index.scan("local.a",first,()->{},()->{});
            index.scan("local.b",second,()->{},()->{});
            index.scan("local.c",second,()->{},()->{});
            var a=new HomeImport("local.a","saf/provider-one","","相册一");
            var b=new HomeImport("local.b","saf/provider-one","","相册二");
            var c=new HomeImport("local.c","saf/provider-two","","相册三");
            var all=List.of(a,b,c);
            assertEquals(4,index.homePhotoCount(all,"",null));
            assertEquals(2,index.homePhotoCount(all,"湖",null));
            List<Entry> page=index.homePhotos(all,BrowseOrder.NAME,false,"",1,2,null);
            assertEquals(List.of(new HomePhotoId("local.c","unique-second").packed(),
                    new HomePhotoId("local.a","opaque-shared").packed()),ids(page));
            assertEquals("相册一 / 旅行",page.get(1).relativeFolder);
            assertEquals(2,index.homePhotoPosition(all,BrowseOrder.NAME,false,"",new HomePhotoId("local.b","opaque-shared"),null));
            var separate=List.of(a,c);
            assertEquals(3,index.homePhotoCount(separate,"",null));
            assertEquals(2,index.homePhotoCount(separate,"湖",null));
            var otherVolume=new HomePhotoId("local.c","opaque-shared");
            assertEquals(List.of(new HomePhotoId("local.a","opaque-shared").packed(),otherVolume.packed()),
                    ids(index.homePhotos(separate,BrowseOrder.NAME,false,"湖",0,2,null)));
            assertEquals(1,index.homePhotoPosition(separate,BrowseOrder.NAME,false,"湖",otherVolume,null));
            assertEquals(-1,index.homePhotoPosition(separate,BrowseOrder.NAME,false,"",new HomePhotoId("local.b","opaque-shared"),null));
            assertEquals(1,index.homePhotoCount(List.of(a),"",null));
            HomePhotoId system=new HomePhotoId("media.camera","content://media/external/images/media/456");
            Entry camera=new Entry(system.packed(),"O'Brien.jpg","image/jpeg",false,12,350).withTaken(172800000L);
            var shared=new HomePhotoId("local.b","opaque-shared");
            var marked=List.of(shared,new HomePhotoId("local.a","clip"));
            var only=new Index.FavoriteScope(true,true,marked,List.of(camera));
            assertEquals(3,index.homePhotoCount(all,null,null,only));
            assertEquals(1,index.homePhotoCount(List.of(),null,null,only));
            assertEquals(0,index.homePhotoCount(List.of(),null,null,new Index.FavoriteScope(true,true,marked,List.of())));
            assertEquals(1,index.homePhotoCount(all,"Brien",null,only));
            assertEquals(0,index.homePhotoPosition(all,BrowseOrder.MODIFIED,true,null,system,null,only));
            assertEquals(List.of(shared.packed()),ids(index.homePhotos(all,BrowseOrder.MODIFIED,true,null,1,1,null,only)));
            var merged=new Index.FavoriteScope(false,true,marked,List.of(camera));
            assertEquals(6,index.homePhotoCount(all,null,null,merged));
            assertEquals(2,index.homePhotoPosition(all,BrowseOrder.MODIFIED,true,null,system,null,merged));
            assertEquals(5,index.homePhotoCount(all,null,null,new Index.FavoriteScope(false,false,marked,List.of(camera))));
            // Independent expected sequence comes from the public, paged explorer path.
            for(var order:List.of(BrowseOrder.TAKEN,BrowseOrder.MODIFIED,BrowseOrder.NAME,BrowseOrder.SIZE)){
                for(boolean descending:List.of(true,false)){
                    for(var scope:List.of(only,merged)){
                        var visible=index.homePhotos(all,order,descending,null,0,100,null,scope);
                        var days=index.homeTimeline(all,order,descending,null,null,scope);
                        assertTimeline(visible,days,order);
                    }
                    for(String parent:new String[]{null,"opaque-folder"}){
                        var visible=index.explorerPage("local.a",parent,true,true,order,descending,0,100,"",null);
                        var days=index.timeline("local.a",parent,true,order,descending,"",null);
                        assertTimeline(visible,days,order);
                    }
                }
            }
            assertEquals(1,index.homeTimeline(all,BrowseOrder.NAME,true,"Brien",null,only).count);
            assertEquals(0,index.timeline("local.a","opaque-folder",true,BrowseOrder.TAKEN,true,"absent",null).count);
            var removed=index.removeAfterDelete("local.a","opaque-shared",false,List.of(new SafRoot("local.b","root",false)));
            assertEquals(Set.of("local.a","local.b"),removed.keySet());
            assertEquals(List.of("opaque-shared"),removed.get("local.b").photos());
            assertFalse(index.contains("local.b","opaque-shared",false));
            assertEquals(0,index.position("local.b","unique-second"));
            assertTrue(index.contains("local.c","opaque-shared",false));
            assertEquals(3,index.homePhotoCount(all,"",null));
            assertEquals(1,index.homePhotoCount(all,"湖",null));
        }finally{context.deleteDatabase(db);}
    }

    private static void assertTimeline(List<Entry> visible,PhotoTimeline days,BrowseOrder order){
        var expected=new PhotoTimeline.Builder(java.time.ZoneId.systemDefault());
        for(Entry item:visible)expected.add(order==BrowseOrder.MODIFIED || item.taken<=0?item.modified:item.taken);
        assertEquals(visible.size(),days.count);
        assertTrue(expected.build().sameHeaders(days));
    }

    @Test public void folderDeletionUsesEachSafRootsOwnParentEdges()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="saf-folder-delete-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            Tree enclosing=new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    if(id.equals(root())){
                        sink.accept(new Entry("opaque-folder","目录","",true,0,12));
                        sink.accept(new Entry("unrelated","保留.jpg","image/jpeg",false,20,600));
                    }else{
                        sink.accept(new Entry("opaque-photo","删除.jpg","image/jpeg",false,30,200));
                        sink.accept(new Entry("opaque-video","delete.mp4","video/mp4",false,30,200));
                        sink.accept(new Entry("opaque-other","other.txt","text/plain",false,30,200));
                    }
                }
            };
            Tree direct=new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    sink.accept(new Entry("opaque-photo","删除.jpg","image/jpeg",false,30,200));
                }
            };
            index.scan("local.a",enclosing,()->{},()->{});
            index.scan("local.b",enclosing,()->{},()->{});
            index.scan("local.c",direct,()->{},()->{});
            index.scan("local.d",direct,()->{},()->{});
            index.scan("local.e",direct,()->{},()->{});
            var roots=List.of(new SafRoot("local.b","enclosing",false),new SafRoot("local.c","opaque-folder",true),
                    new SafRoot("local.d","other-folder",false),new SafRoot("local.e","opaque-folder/deep",true));
            var removed=index.removeAfterDelete("local.a","opaque-folder",true,roots,true);
            assertEquals(List.of("opaque-video"),removed.get("local.a").videos());
            assertEquals(List.of("opaque-video"),removed.get("local.b").videos());
            assertTrue(removed.get("local.c").videos().isEmpty());
            assertEquals(Set.of("local.a","local.b","local.c","local.e"),removed.keySet());
            assertEquals(List.of("opaque-photo"),removed.get("local.c").photos());
            assertFalse(index.contains("local.b","opaque-folder",true));
            assertEquals(0,index.count("local.c"));
            assertEquals(0,index.count("local.e"));
            assertEquals(0,index.position("local.b","unrelated"));
            // A provider can link the same document under a different surviving parent.
            assertTrue(index.contains("local.d","opaque-photo",false));
        }finally{context.deleteDatabase(db);}
    }

    @Test public void safAliasDeletionFencesAnUncommittedProviderListing()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="saf-alias-delete-race-"+UUID.randomUUID()+".db";
        CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);
        var worker=Executors.newSingleThreadExecutor();
        try(Index index=new Index(context,db)){
            Tree stalled=new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    entered.countDown();
                    try{if(!release.await(5,TimeUnit.SECONDS))throw new IOException("测试枚举超时");}
                    catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException(e);}
                    sink.accept(new Entry("opaque-photo","已删除.jpg","image/jpeg",false,30,200));
                }
            };
            try{
                var old=worker.submit(()->index.scanEntries("local.alias",stalled,()->{},()->{},1));
                assertTrue(entered.await(5,TimeUnit.SECONDS));
                index.removeAfterDelete("local.actual","opaque-photo",false,List.of(new SafRoot("local.alias","different-root",false)));
                release.countDown();
                try{old.get(5,TimeUnit.SECONDS);fail("过期的别名枚举不应恢复照片");}
                catch(ExecutionException stale){assertTrue(stale.getCause() instanceof Index.ScanSupersededException);}
                assertFalse(index.contains("local.alias","opaque-photo",false));
            }finally{release.countDown();}
        }finally{worker.shutdownNow();context.deleteDatabase(db);}
    }

    @Test public void confirmedLocalDeletionPrunesOnlyItsOpaqueSubtreeAndCompactsSurvivors()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="explorer-delete-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            Tree source=new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    switch(id){
                        case "root" -> {
                            sink.accept(new Entry("opaque","目录","",true,0,12));
                            sink.accept(new Entry("opaque-peer","同前缀","",true,0,12));
                            sink.accept(new Entry("anchor","原位置.jpg","image/jpeg",false,20,999));
                            sink.accept(new Entry("clip","视频.mp4","video/mp4",false,30,999));
                        }
                        case "opaque" -> {
                            sink.accept(new Entry("unrelated-native-id","后代","",true,0,12));
                            sink.accept(new Entry("first","直接.jpg","image/jpeg",false,20,999));
                            sink.accept(new Entry("doc","文档.pdf","application/pdf",false,20,999));
                        }
                        case "unrelated-native-id" -> sink.accept(new Entry("second","深层.jpg","image/jpeg",false,20,999));
                        case "opaque-peer" -> sink.accept(new Entry("survivor","相邻.jpg","image/jpeg",false,20,999));
                    }
                }
            };
            index.scan("first-source",source,()->{},()->{});
            index.scan("other-source",source,()->{},()->{});
            String previousCaptureToken=index.pendingCaptureToken("first-source");
            assertNotNull(previousCaptureToken);
            Index.RemovedDirectory removed=index.removeDirectory("first-source","opaque");
            assertEquals(Set.of("opaque","unrelated-native-id"),removed.folders());
            assertEquals(Set.of("first","second"),Set.copyOf(removed.photos()));
            assertFalse(index.contains("first-source","opaque",true));
            assertFalse(index.contains("first-source","unrelated-native-id",true));
            assertFalse(index.containsFile("first-source","doc"));
            assertTrue(index.contains("first-source","opaque-peer",true));
            assertTrue(index.isComplete("first-source"));
            String newCaptureToken=index.pendingCaptureToken("first-source");
            assertNotNull(newCaptureToken);
            assertNotEquals(previousCaptureToken,newCaptureToken);
            assertEquals(2,index.count("first-source"));
            assertEquals("anchor",index.page("first-source",0,1).get(0).id);
            assertEquals("survivor",index.page("first-source",1,1).get(0).id);
            assertEquals(1,index.position("first-source","survivor"));
            assertEquals(4,index.count("other-source"));
            assertTrue(index.containsFile("other-source","doc"));
            assertTrue(index.containsFile("first-source","clip"));
            index.removeImage("first-source","clip");
            assertFalse(index.containsFile("first-source","clip"));
            assertEquals(2,index.count("first-source"));
            assertTrue(index.containsFile("other-source","clip"));
        }finally{context.deleteDatabase(db);}
    }

    @Test public void deletionFencesAnEnumerationThatReturnsAnOldFolderListing()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="explorer-delete-race-"+UUID.randomUUID()+".db";
        CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);
        var worker=Executors.newSingleThreadExecutor();
        try(Index index=new Index(context,db)){
            Tree source=new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    if(root().equals(id))sink.accept(new Entry("opaque","目录","",true,0,12));
                    else{
                        entered.countDown();
                        try{if(!release.await(5,TimeUnit.SECONDS))throw new IOException("测试目录读取超时");}
                        catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException(e);}
                        sink.accept(new Entry("late","旧列表.jpg","image/jpeg",false,18,999));
                    }
                }
            };
            try{
                var old=worker.submit(()->index.scanEntries("source",source,()->{},()->{},1));
                assertTrue(entered.await(5,TimeUnit.SECONDS));
                assertTrue(index.contains("source","opaque",true));
                index.removeDirectory("source","opaque");
                assertFalse(index.contains("source","opaque",true));
                assertNull(index.pendingCaptureToken("source"));
                release.countDown();
                try{old.get(5,TimeUnit.SECONDS);fail("过期扫描不应重写已删除目录");}
                catch(ExecutionException stale){assertTrue(stale.getCause() instanceof IOException);}
                assertFalse(index.contains("source","late",false));
                assertEquals(0,index.count("source"));
            }finally{release.countDown();}
        }finally{worker.shutdownNow();context.deleteDatabase(db);}
    }

    @Test public void directoryShowsAllFilesAndTraversalAddsOnlyVideos()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="explorer-files-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            var source=new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    if(root().equals(id)){
                        sink.accept(new Entry("opaque","样例","",true,0,12));
                        sink.accept(new Entry("photo","重复.jpg","image/jpeg",false,20,999));
                        sink.accept(new Entry("script","typescript.ts","text/typescript",false,6,700));
                        sink.accept(new Entry("video","样例.MP4","",false,17,900));
                        sink.accept(new Entry("svg","图形.svg","image/svg+xml",false,5,800));
                    }else if("opaque".equals(id)){
                        sink.accept(new Entry("child","重复.jpg","image/jpeg",false,18,600));
                        sink.accept(new Entry("clip","片段.webm","video/webm",false,26,200));
                        sink.accept(new Entry("document","文字.pdf","application/pdf",false,40,100));
                    }
                }
            };
            index.scan("album",source,()->{},()->{},2);
            assertEquals(2,index.count("album"));
            assertTrue(index.contains("album","photo",false));
            assertTrue(index.contains("album","opaque",true));
            assertEquals(1,index.browsePhotoCount("album",null,true));
            assertEquals(5,index.explorerCount("album",null,false,false));
            assertEquals(3,index.explorerCount("album","opaque",false,false));
            assertEquals(2,index.explorerCount("album",null,true,false));
            assertEquals(4,index.explorerCount("album",null,true,true));
            assertEquals(2,index.explorerCount("album","opaque",true,true));
            List<Entry> directory=index.explorerPage("album",null,false,false,BrowseOrder.SIZE,true,0,8);
            assertTrue(directory.get(0).directory);
            assertEquals(84,directory.get(0).size);
            Entry script=directory.stream().filter(entry->entry.id.equals("script")).findFirst().orElseThrow(AssertionError::new);
            assertFalse(script.isImage());
            assertFalse(script.isVideo());
            assertEquals("text/typescript",script.mime);
            assertEquals(700,script.modified);
            assertNull(script.relativeFolder);
            List<Entry> mixed=index.explorerPage("album",null,true,true,BrowseOrder.TAKEN,true,0,8);
            assertEquals("photo",mixed.get(0).id);
            assertEquals("video",mixed.get(1).id);
            assertTrue(mixed.get(1).isVideo());
            assertTrue(mixed.get(1).mime.startsWith("video/"));
            assertEquals("",mixed.get(1).relativeFolder);
            assertEquals("样例",mixed.get(2).relativeFolder);
            assertEquals("样例",mixed.get(3).relativeFolder);
            List<Entry> sub=index.explorerPage("album","opaque",true,true,BrowseOrder.NAME,true,0,8);
            for(Entry entry:sub)assertEquals("",entry.relativeFolder);
            for(boolean flat:new boolean[]{false,true})for(boolean desc:new boolean[]{false,true})
                for(BrowseOrder order:List.of(BrowseOrder.DEFAULT,BrowseOrder.NAME,BrowseOrder.SIZE,BrowseOrder.TAKEN)){
                    var entries=index.explorerPage("album",null,flat,true,order,desc,0,10);
                    assertEquals(index.explorerCount("album",null,flat,true),entries.size());
                    for(int i=0;i<entries.size();i++){
                        Entry entry=entries.get(i);
                        assertEquals(i,index.explorerPosition("album",null,flat,true,order,desc,entry.id,entry.directory));
                        assertEquals(entry.id,index.explorerPage("album",null,flat,true,order,desc,i,1).get(0).id);
                    }
                }
        }finally{context.deleteDatabase(db);}
    }

    @Test public void manualCoverFollowsOnlyItsOwnSubtreeAfterAnOpaqueMove()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="moved-cover-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            var tree=new Tree(){
                String parent="A";
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    if("root".equals(id)){
                        sink.accept(new Entry("A","same","",true,0,1));
                        sink.accept(new Entry("B","same","",true,0,1));
                    }
                    if("A".equals(id))sink.accept(new Entry("fallback","cover.jpg","image/jpeg",false,3,1));
                    if(parent.equals(id))sink.accept(new Entry("opaque","child","",true,0,1));
                    if("opaque".equals(id))sink.accept(new Entry("42","cover.jpg","image/jpeg",false,3,1));
                }
            };
            var selections=java.util.Map.of("A","42","B","42","opaque","42");
            for(String parent:List.of("A","B","root","A")){
                tree.parent=parent;
                index.scanEntries("album",tree,()->{},()->{},1);
                var covers=index.explorerFolderPreviews("album",selections,null);
                assertEquals("42",covers.get("opaque").selected().id);
                assertEquals("fallback",covers.get("A").automatic().id);
                for(String folder:List.of("A","B")){
                    if(folder.equals(parent))assertEquals("42",covers.get(folder).selected().id);
                    else assertNull("Moved outside "+folder,covers.get(folder).selected());
                }
            }
        }finally{context.deleteDatabase(db);}
    }

    @Test public void folderPreviewsFollowOpaqueParentsChooseAnAlternateAndRespectManualSelection()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="explorer-covers-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            var tree=new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    switch(id){
                        case "root" -> {
                            sink.accept(new Entry("opaque-slot","递归目录","",true,0,12));
                            sink.accept(new Entry("direct","直属目录","",true,0,12));
                            sink.accept(new Entry("empty-photo","无图目录","",true,0,12));
                        }
                        case "opaque-slot" -> sink.accept(new Entry("native-nested","子层","",true,0,12));
                        case "native-nested" -> {
                            sink.accept(new Entry("descendant-photo","损坏候选.jpg","image/jpeg",false,18,600));
                            sink.accept(new Entry("alternate-photo","后一张.jpg","image/jpeg",false,23,601));
                        }
                        case "direct" -> {
                            sink.accept(new Entry("native-deeper","另一层","",true,0,12));
                            sink.accept(new Entry("direct-photo","直属图.jpg","image/jpeg",false,29,540));
                        }
                        case "native-deeper" -> sink.accept(new Entry("manual-photo","手选图.jpg","image/jpeg",false,28,800));
                        case "empty-photo" -> sink.accept(new Entry("video-file","视频.mp4","video/mp4",false,19,940));
                        default -> { }
                    }
                }
            };
            index.scanEntries("album",tree,()->{},()->{},1);
            LinkedHashMap<String,String> choices=new LinkedHashMap<>();
            choices.put("opaque-slot","no-longer-a-photo");
            choices.put("direct","manual-photo");
            choices.put("empty-photo",null);
            var covers=index.explorerFolderPreviews("album",choices,null);
            assertNull(covers.get("opaque-slot").selected());
            assertEquals("descendant-photo",covers.get("opaque-slot").automatic().id);
            assertEquals(600,covers.get("opaque-slot").automatic().modified);
            assertEquals("alternate-photo",covers.get("opaque-slot").alternate().id);
            assertEquals("direct-photo",covers.get("direct").automatic().id);
            assertEquals("manual-photo",covers.get("direct").selected().id);
            assertNull(covers.get("empty-photo").automatic());
            assertNull(index.explorerFolderPreviews("different-album",choices,null).get("direct").selected());

            interrupted(index,new Entry("descendant-photo","已改成文档.txt","text/plain",false,40,700));
            assertEquals("alternate-photo",index.explorerFolderPreviews("album",choices,null).get("opaque-slot").automatic().id);
            CancellationSignal canceled=new CancellationSignal();canceled.cancel();
            assertThrows(OperationCanceledException.class,()->index.explorerFolderPreviews("album",choices,canceled));
        }finally{context.deleteDatabase(db);}
    }

    @Test public void migrationAndPartialRefreshPreserveRowsWithoutDuplicateFileTypes()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="explorer-v6-"+UUID.randomUUID()+".db";
        try{
            try(Index original=new Index(context,db)){
                SQLiteDatabase old=original.getWritableDatabase();
                LegacyIndexFixture.removeV10Schema(old);
                old.execSQL("DROP TABLE files");
                old.execSQL("INSERT INTO roots VALUES('album','v6',1,1)");
                old.execSQL("INSERT INTO images(source,id,slot,name,mime,bytes,modified,seen,parent,taken)"
                        +" VALUES('album','native',0,'样例.jpg','image/jpeg',7,25,'v6','',100)");
                old.setVersion(6);
            }
            try(Index migrated=new Index(context,db)){
                Entry fromV6=migrated.explorerPage("album",null,false,false,BrowseOrder.TAKEN,true,0,1).get(0);
                assertEquals("native",fromV6.id);
                assertEquals(100,fromV6.taken);
                assertEquals(0,migrated.position("album","native"));
                migrated.scan("album",new Tree(){
                    @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                        sink.accept(new Entry("native","样例.jpg","image/jpeg",false,7,25));
                        sink.accept(new Entry("notes","说明.txt","text/plain",false,3,29));
                    }
                },()->{},()->{});
                Entry video=new Entry("native","样例.mp4","video/mp4",false,11,30);
                interrupted(migrated,video);
                List<Entry> partial=migrated.explorerPage("album",null,false,false,BrowseOrder.NAME,false,0,4);
                assertEquals(2,partial.size());
                assertEquals(2,migrated.explorerCount("album",null,false,false));
                assertEquals(1,migrated.explorerCount("album",null,true,true));
                assertTrue(partial.stream().anyMatch(entry->entry.id.equals("native") && entry.isVideo()));
                assertEquals(1,migrated.count("album"));
                assertFalse("陈旧图库条目不可用于操作新视频",migrated.contains("album","native",false));
                interrupted(migrated,null);
                assertTrue(listing(migrated,"native").isVideo());
                assertEquals(1,migrated.explorerCount("album",null,true,true));
                assertFalse(migrated.contains("album","native",false));
                interrupted(migrated,new Entry("native","恢复.jpg","image/jpeg",false,12,32));
                assertTrue(listing(migrated,"native").isImage());
                assertEquals("恢复.jpg",listing(migrated,"native").name);
                assertTrue(migrated.contains("album","native",false));
                interrupted(migrated,new Entry("native","恢复.txt","text/plain",false,12,34));
                interrupted(migrated,null);
                assertEquals("恢复.txt",listing(migrated,"native").name);
                assertEquals(0,migrated.explorerCount("album",null,true,true));
                assertEquals(1,migrated.count("album"));
                assertFalse(migrated.contains("album","native",false));
                migrated.scan("album",new Tree(){
                    @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                        sink.accept(video);
                    }
                },()->{},()->{});
                assertEquals(0,migrated.count("album"));
                assertEquals(1,migrated.explorerCount("album",null,false,false));
                migrated.clear("album");
                assertEquals(0,migrated.explorerCount("album",null,false,false));
            }
        }finally{context.deleteDatabase(db);}
    }

    @Test public void v7MixedClassificationRemainsVisibleAfterUpgradeAndAnotherInterruption()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="explorer-v7-"+UUID.randomUUID()+".db";
        try{
            try(Index original=new Index(context,db)){
                SQLiteDatabase old=original.getWritableDatabase();
                LegacyIndexFixture.removeV10Schema(old);
                old.execSQL("DROP TABLE files");
                old.execSQL("CREATE TABLE files(source TEXT,id TEXT,parent TEXT,slot INTEGER,name TEXT,mime TEXT,bytes INTEGER,"
                        +"modified INTEGER,created INTEGER,accessed INTEGER,changed INTEGER,seen TEXT,video INTEGER,"
                        +"PRIMARY KEY(source,id))");
                old.execSQL("CREATE INDEX file_children ON files(source,parent,name,id)");
                old.execSQL("INSERT INTO roots VALUES('album','current',2,0)");
                old.execSQL("INSERT INTO images(source,id,slot,name,mime,bytes,modified,seen,parent) VALUES"
                        +"('album','new-video',0,'原照片.jpg','image/jpeg',3,15,'prior',''),"
                        +"('album','new-photo',1,'新照片.jpg','image/jpeg',4,18,'current','')");
                old.execSQL("INSERT INTO files VALUES"
                        +"('album','new-video','',0,'新视频.mp4','video/mp4',6,20,-1,-1,-1,'current',1),"
                        +"('album','new-photo','',1,'旧视频.mp4','video/mp4',5,10,-1,-1,-1,'prior',1)");
                old.setVersion(7);
            }
            try(Index migrated=new Index(context,db)){
                assertTrue(listing(migrated,"new-video").isVideo());
                assertTrue(listing(migrated,"new-photo").isImage());
                interrupted(migrated,null);
                assertTrue(listing(migrated,"new-video").isVideo());
                assertTrue(listing(migrated,"new-photo").isImage());
                assertEquals(2,migrated.explorerCount("album",null,true,true));
            }
        }finally{context.deleteDatabase(db);}
    }

    @Test public void nameSearchFollowsTheCurrentScopeAndUsesLiteralWildcards()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="explorer-search-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            index.scan("search",new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    if(root().equals(id)){
                        sink.accept(new Entry("branch","Plan_50%\\Kit","",true,0,3));
                        sink.accept(new Entry("sibling","另一个目录","",true,0,2));
                        sink.accept(new Entry("note","plan_50%\\kit.txt","text/plain",false,4,1));
                        sink.accept(new Entry("similar","PlanX500Kit.jpg","image/jpeg",false,8,8));
                    }else if("branch".equals(id)){
                        sink.accept(new Entry("child","更深处","",true,0,4));
                        sink.accept(new Entry("picture","Plan_50%\\Kit.jpg","image/jpeg",false,10,10));
                        sink.accept(new Entry("film","Plan_50%\\Kit.mp4","video/mp4",false,30,30));
                    }else if("child".equals(id)){
                        sink.accept(new Entry("deep","Plan_50%\\Kit.jpg","image/jpeg",false,20,20));
                    }else if("sibling".equals(id)){
                        sink.accept(new Entry("other","Plan_50%\\Kit.jpg","image/jpeg",false,40,40));
                    }
                }
            },()->{},()->{},2);
            String needle="plan_50%\\kit";
            assertEquals(4,index.explorerCount("search",null,false,true," \t\u3000"));
            assertEquals(2,index.explorerCount("search",null,false,false,needle));
            List<Entry> directory=index.explorerPage("search",null,false,false,BrowseOrder.SIZE,true,0,8,needle);
            assertEquals("branch",directory.get(0).id);
            assertEquals(60,directory.get(0).size);
            assertEquals("note",directory.get(1).id);
            assertEquals(1,index.explorerPosition("search",null,false,false,
                    BrowseOrder.SIZE,true,"note",false,needle));
            assertEquals(2,index.explorerCount("search","branch",true,false,needle));
            assertEquals(3,index.explorerCount("search","branch",true,true,needle));
            assertEquals(4,index.explorerCount("search",null,true,true,needle));
            assertEquals(0,index.explorerCount("search",null,true,true,"' OR 1=1 --"));
            assertEquals(-1,index.explorerPosition("search","branch",true,true,
                    BrowseOrder.TAKEN,true,"other",false,needle));
            assertEquals(-1,index.explorerPosition("search","branch",true,false,
                    BrowseOrder.TAKEN,true,"film",false,needle));
            List<Entry> branch=index.explorerPage("search","branch",true,true,BrowseOrder.TAKEN,true,0,3,needle);
            assertEquals("film",branch.get(0).id);
            assertEquals("deep",branch.get(1).id);
            assertEquals("更深处",branch.get(1).relativeFolder);
            assertEquals("",branch.get(2).relativeFolder);
            for(boolean mixed:new boolean[]{false,true}){
                List<Entry> root=index.explorerPage("search",null,true,mixed,BrowseOrder.TAKEN,true,0,8,needle);
                assertEquals(index.explorerCount("search",null,true,mixed,needle),root.size());
                for(int i=0;i<root.size();i++){
                    Entry item=root.get(i);
                    assertEquals(item.id,index.explorerPage("search",null,true,mixed,
                            BrowseOrder.TAKEN,true,i,1,needle).get(0).id);
                    assertEquals(i,index.explorerPosition("search",null,true,mixed,
                            BrowseOrder.TAKEN,true,item.id,false,needle));
                }
            }
            CancellationSignal obsolete=new CancellationSignal();
            obsolete.cancel();
            assertThrows(OperationCanceledException.class,()->index.explorerPage("search",null,true,true,
                    BrowseOrder.TAKEN,true,0,2,needle,obsolete));
            assertThrows(OperationCanceledException.class,()->index.explorerPage("search","branch",true,false,
                    BrowseOrder.NAME,false,0,2,needle,obsolete));
            assertThrows(OperationCanceledException.class,()->index.explorerCount("search","branch",true,true,needle,obsolete));
            assertThrows(OperationCanceledException.class,()->index.explorerPosition("search","branch",true,true,
                    BrowseOrder.TAKEN,true,"film",false,needle,obsolete));
            assertThrows(OperationCanceledException.class,()->index.explorerCount("search",null,false,false," ",obsolete));
            assertThrows(OperationCanceledException.class,()->index.explorerCount("search",null,true,false,"",obsolete));
            assertThrows(OperationCanceledException.class,()->index.explorerPage("search",null,true,false,
                    BrowseOrder.DEFAULT,false,0,2,"",obsolete));
            assertThrows(OperationCanceledException.class,()->index.explorerPosition("search",null,true,false,
                    BrowseOrder.DEFAULT,false,"film",false,"",obsolete));
        }finally{context.deleteDatabase(db);}
    }

    @Test public void readyRootFoldersAreCommittedBeforeEnteringTheFirstChild()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="explorer-root-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            index.scanEntries("album",new Tree(){
                @Override public void list(String dir,Sink sink,Cancel cancel)throws IOException{
                    if(dir.equals(root())){
                        sink.accept(new Entry("a","A","",true,-1,10));
                        assertEquals(1,index.explorerCount("album",null,false,false));
                        sink.accept(new Entry("b","B","",true,-1,20));
                    }else{
                        assertEquals(2,index.explorerCount("album",null,false,false));
                    }
                }
            },()->{},()->{},1);
        }finally{context.deleteDatabase(db);}
    }

    @Test public void versionEightMigrationAndBoundedPagesPreserveDirectoryOrdering()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="explorer-v8-"+UUID.randomUUID()+".db";
        try{
            try(Index index=new Index(context,db)){
                index.scan("album",new Tree(){
                    @Override public void list(String dir,Sink sink,Cancel cancel)throws IOException{
                        switch(dir){
                            case "root" -> {
                                sink.accept(new Entry("left","Empty","",true,-1,500));
                                sink.accept(new Entry("right","Nested","",true,-1,10));
                                sink.accept(new Entry("unknown","Unknown","",true,-1,-1));
                                for(int i=0;i<660;i++){
                                    String name=(i%3==0?"image-":"Image-")+(i%71);
                                    boolean photo=i%2==0;
                                    sink.accept(new Entry("id-"+i,name+(photo?".jpg":".txt"),
                                            photo?"image/jpeg":"text/plain",false,100,i%5==0?-1:i%29));
                                }
                            }
                            case "right" -> sink.accept(new Entry("deep","Deep","",true,-1,10));
                            case "deep" -> sink.accept(new Entry("newest","Newest.jpg","image/jpeg",false,100,900));
                        }
                    }
                },()->{},()->{});
                SQLiteDatabase prior=index.getWritableDatabase();
                LegacyIndexFixture.removeV10Schema(prior);
                prior.execSQL("DROP INDEX image_folder_capture_order");
                prior.execSQL("UPDATE files SET supersedes_photo=1");
                prior.setVersion(8);
            }
            try(Index migrated=new Index(context,db)){
                for(BrowseOrder order:List.of(BrowseOrder.DEFAULT,BrowseOrder.TAKEN)){
                    boolean descending=order==BrowseOrder.TAKEN;
                    List<String> all=ids(migrated.explorerPage("album",null,false,false,order,descending,0,700));
                    assertEquals(663,all.size());
                    assertEquals(descending?List.of("right","left","unknown"):List.of("left","right","unknown"),all.subList(0,3));
                    for(int offset:new int[]{0,2,3,16,64,127,510,653}){
                        int size=Math.min(12,all.size()-offset);
                        assertEquals(all.subList(offset,offset+size),
                                ids(migrated.explorerPage("album",null,false,false,order,descending,offset,size)));
                    }
                }
                List<String> matching=ids(migrated.explorerPage("album",null,false,false,BrowseOrder.TAKEN,true,0,700,"image-4"));
                assertFalse(matching.isEmpty());
                assertEquals(matching.subList(0,4),ids(migrated.explorerPage("album",null,false,false,
                        BrowseOrder.TAKEN,true,0,4,"image-4")));
            }
        }finally{context.deleteDatabase(db);}
    }

    @Test public void metadataFromAnOldGenerationCannotUpdateReplacementRows()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="explorer-metadata-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            Tree replacement=new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    sink.accept(new Entry("photo","Photo.jpg","image/jpeg",false,512,700));
                }
            };
            Source older=new Source(){
                @Override public boolean supportsPhotoMetadata(){return true;}
                @Override public String root(){return "root";}
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    sink.accept(new Entry("photo","Photo.jpg","image/jpeg",false,256,300));
                }
                @Override public InputStream open(String id)throws IOException{
                    index.scanEntries("album",replacement,()->{},()->{},1);
                    return new java.io.ByteArrayInputStream(new byte[256]);
                }
                @Override public void close(){}
            };
            String token=index.scanEntries("album",older,()->{},()->{},1);
            assertThrows(IOException.class,()->index.enrichCaptureTimes("album",token,older,()->{},()->{},1));
            Entry photo=index.page("album",0,1).get(0);
            assertEquals(700,photo.modified);
            // Entry normalizes every unknown time. The index still distinguishes unread EXIF.
            try(android.database.Cursor row=index.getReadableDatabase().rawQuery(
                    "SELECT taken FROM images WHERE source=? AND id=?",new String[]{"album","photo"})){
                assertTrue(row.moveToFirst());
                assertEquals(CaptureTime.UNREAD,row.getLong(0));
            }
            assertTrue(index.isComplete("album"));
        }finally{context.deleteDatabase(db);}
    }

    private static List<String> ids(List<Entry> rows){
        return rows.stream().map(entry->entry.id).collect(java.util.stream.Collectors.toList());
    }

    @Test public void confirmedReclassificationLeavesRawSlotsButRemovesTheOldPhotoFromBrowseProjection()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="photo-projection-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            index.scan("album",new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    if(id.equals("root")){
                        sink.accept(new Entry("cover","cover.jpg","image/jpeg",false,6,400));
                        sink.accept(new Entry("nested","子目录","",true,0,40));
                    }else{
                        sink.accept(new Entry("first","a.jpg","image/jpeg",false,7,100));
                        sink.accept(new Entry("changed","b.jpg","image/jpeg",false,8,300));
                        sink.accept(new Entry("last","c.jpg","image/jpeg",false,9,200));
                    }
                }
            },()->{},()->{});
            assertEquals(List.of("changed","last"),ids(index.explorerPage("album",null,true,false,
                    BrowseOrder.DEFAULT,false,2,2)));
            assertEquals(4,index.browsePhotoCount("album",null,false));

            assertThrows(IOException.class,()->index.scan("album",new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    if(id.equals("root")){
                        for(int j=0;j<128;j++)sink.accept(new Entry("doc-"+j,j+".txt","text/plain",false,8,50));
                        sink.accept(new Entry("nested","子目录","",true,0,40));
                    }else{
                        sink.accept(new Entry("changed","b.mp4","video/mp4",false,12,350));
                        throw new IOException("模拟视频更新已知、其余照片仍保留缓存");
                    }
                }
            },()->{},()->{}));

            assertEquals(4,index.count("album"));
            assertEquals(3,index.position("album","last"));
            assertEquals("changed",index.page("album",2,1).get(0).id);
            assertEquals(3,index.explorerCount("album",null,true,false));
            assertEquals(4,index.explorerCount("album",null,true,true));
            assertEquals(List.of("first","last"),ids(index.explorerPage("album",null,true,false,
                    BrowseOrder.DEFAULT,false,1,2)));
            assertEquals(2,index.explorerPosition("album",null,true,false,BrowseOrder.DEFAULT,false,"last",false));
            assertEquals(-1,index.explorerPosition("album",null,true,false,BrowseOrder.TAKEN,true,"changed",false));
            assertEquals(List.of("cover","last","first"),ids(index.browsePhotos("album",null,false,
                    BrowseOrder.TAKEN,true,0,4)));
            assertEquals(3,index.browsePhotoCount("album",null,false));
            assertEquals(1,index.browsePhotoPosition("album",null,false,BrowseOrder.TAKEN,true,"last"));
            assertEquals(-1,index.browsePhotoPosition("album",null,false,BrowseOrder.TAKEN,true,"changed"));
            assertEquals(2,index.browsePhotoCount("album","nested",true));
            assertEquals(2,index.browsePhotoCount("album","nested",false));
            assertEquals(List.of("first","last"),ids(index.browsePhotos("album","nested",true,
                    BrowseOrder.DEFAULT,false,0,4)));
            assertEquals(1,index.browsePhotoPosition("album","nested",true,BrowseOrder.DEFAULT,false,"last"));
            assertEquals(-1,index.browsePhotoPosition("album","nested",true,BrowseOrder.DEFAULT,false,"changed"));
        }finally{context.deleteDatabase(db);}
    }

    @Test public void rejectedAliasDeletionLeavesBothRootsPendingUntilRescan()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="delete-rollback-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            Tree before=new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    sink.accept(new Entry("removed","a.jpg","image/jpeg",false,9,700));
                    sink.accept(new Entry("retained","b.jpg","image/jpeg",false,7,300));
                }
            };
            for(String key:List.of("primary","alias","separate"))index.scan(key,before,()->{},()->{});
            SQLiteDatabase sql=index.getWritableDatabase();
            sql.execSQL("CREATE TRIGGER reject_alias BEFORE DELETE ON images WHEN OLD.source='alias' "
                    +"BEGIN SELECT RAISE(ABORT,'test rollback'); END");
            assertThrows(android.database.sqlite.SQLiteConstraintException.class,()->index.removeAfterDelete("primary","removed",false,
                    List.of(new SafRoot("alias","root",false))));
            sql.execSQL("DROP TRIGGER reject_alias");
            Set<String> affected=Set.of("primary","alias");
            index.requireRefresh(affected);
            for(String key:affected){
                assertFalse(index.isComplete(key));
                assertEquals(2,index.count(key));
                assertEquals(1,index.position(key,"retained"));
                index.scan(key,new Tree(){
                    @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                        sink.accept(new Entry("retained","b.jpg","image/jpeg",false,7,300));
                    }
                },()->{},()->{});
                assertTrue(index.isComplete(key));
                assertEquals(-1,index.position(key,"removed"));
                assertEquals(0,index.position(key,"retained"));
            }
            assertTrue(index.isComplete("separate"));
            assertEquals(2,index.count("separate"));
        }finally{context.deleteDatabase(db);}
    }

    @Test public void byteTotalsKeepLowBitsAndSaturateOnlyAboveLongRange()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="album-bytes-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            long exact=(1L<<53)+1;
            for(long size:new long[]{exact,Long.MAX_VALUE-3,Long.MAX_VALUE-1,Long.MAX_VALUE}){
                index.scan("album",new Tree(){
                    @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                        if(id.equals("root")){
                            sink.accept(new Entry("folder","folder","",true,-1,-1));
                        }else{
                            sink.accept(new Entry("big","a.jpg","image/jpeg",false,size,1));
                            sink.accept(new Entry("tiny","b.jpg","image/jpeg",false,2,1));
                            sink.accept(new Entry("unknown","c.jpg","image/jpeg",false,-1,1));
                            sink.accept(new Entry("doc","d.txt","text/plain",false,4,1));
                        }
                    }
                },()->{},()->{});
                long photos=size<=Long.MAX_VALUE-2?size+2:Long.MAX_VALUE;
                long files=size==exact?exact+6:Long.MAX_VALUE;
                assertEquals(photos,index.albumStats("album").bytes());
                assertEquals(photos,index.browse("album",null,false,BrowseOrder.SIZE,true,0,1).get(0).size);
                assertEquals(files,index.explorerPage("album",null,false,false,BrowseOrder.SIZE,true,0,1).get(0).size);
            }
        }finally{context.deleteDatabase(db);}
    }

    @Test public void albumPreviewCountsOnlyVisibleTypesAndSkipsReclassifiedCovers()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="album-preview-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,db)){
            assertEquals(new Index.AlbumPreview(0,0,null),index.albumPreview("album",null,true));
            Entry first=new Entry("a","a.jpg","image/jpeg",false,9,700);
            index.scan("album",new Tree(){
                @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    sink.accept(first);
                    sink.accept(new Entry("b","b.jpg","image/jpeg",false,7,300));
                    sink.accept(new Entry("doc","c.txt","text/plain",false,99,900));
                }
            },()->{},()->{});
            assertEquals("b",index.albumPreview("album","b",true).cover().id);
            interrupted(index,new Entry("a","a.mp4","video/mp4",false,20,800));
            assertEquals(2,index.count("album"));
            for(String selected:new String[]{null,"a","b","missing"}){
                Index.AlbumPreview preview=index.albumPreview("album",selected,true);
                assertEquals(1,preview.photos());
                assertEquals(1,preview.videos());
                assertEquals("b",preview.cover().id);
            }
            assertEquals(0,index.albumPreview("album","a",false).videos());
            assertEquals(7,index.albumStats("album").bytes());
            assertEquals(300,index.albumStats("album").modified());
            interrupted(index,new Entry("b","b.txt","text/plain",false,7,300));
            assertEquals(new Index.AlbumPreview(0,1,null),index.albumPreview("album","b",true));
            assertEquals(-1,index.albumStats("album").bytes());
            interrupted(index,first);
            Index.AlbumPreview recovered=index.albumPreview("album",null,true);
            assertEquals(1,recovered.photos());
            assertEquals(0,recovered.videos());
            assertEquals("a",recovered.cover().id);
            assertEquals(9,index.albumStats("album").bytes());
        }finally{context.deleteDatabase(db);}
    }

    private static void interrupted(Index index,Entry seen){
        assertThrows(IOException.class,()->index.scan("album",new Tree(){
            @Override public void list(String id,Sink sink,Cancel cancel)throws IOException{
                if(seen!=null)sink.accept(seen);
                throw new IOException("模拟不完整的目录读取");
            }
        },()->{},()->{}));
    }

    private static Entry listing(Index index,String id){
        List<Entry> matches=index.explorerPage("album",null,false,false,BrowseOrder.NAME,false,0,8)
                .stream().filter(entry->id.equals(entry.id)).collect(java.util.stream.Collectors.toList());
        assertEquals("双类缓存中可见且唯一的 "+id,1,matches.size());
        return matches.get(0);
    }
}
