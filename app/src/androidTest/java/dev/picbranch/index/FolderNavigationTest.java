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
            long taken=writeCapturePhoto(photo);
            byte[] gif=java.util.Base64.getDecoder().decode("R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw==");
            Source folder=new Source(){
                public String root(){return "album";}
                public boolean supportsPhotoMetadata(){return true;}
                public void list(String id,Sink out,Cancel cancel)throws IOException{
                    out.accept(new Entry("camera","A.jpg","image/jpeg",false,photo.length(),taken+3000));
                    out.accept(new Entry("fallback","B.gif","image/gif",false,gif.length,taken+1000));
                }
                public InputStream open(String id)throws IOException{
                    opens.incrementAndGet();
                    if(id.equals("fallback"))return new java.io.ByteArrayInputStream(gif);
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
                String tiny=PhotoSearch.withPixels("",new PhotoSearch.Pixels(0,1,0,1));
                assertEquals(1,index.explorerCount("album",null,true,true,tiny));
                assertEquals("fallback",index.explorerPage("album",null,true,true,BrowseOrder.NAME,false,0,1,tiny).get(0).id);
                assertEquals(2,opens.get());
            }
        }finally{photo.delete();context.deleteDatabase(db);}
    }

    @Test public void displayPixelsFilterSearchPagesTimelineAndAliases()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="pixels-"+UUID.randomUUID()+".db";
        File photo=File.createTempFile("camera-pixels-",".jpg",context.getCacheDir());
        AtomicInteger stamp=new AtomicInteger(1),opens=new AtomicInteger();
        try(Index index=new Index(context,db)){
            long taken=writeCapturePhoto(photo,16,8);
            ExifInterface exif=new ExifInterface(photo.getAbsolutePath());
            exif.setAttribute(ExifInterface.TAG_ORIENTATION,"6");
            exif.saveAttributes();
            Source source=new Source(){
                public String root(){return "root";}
                public boolean supportsPhotoMetadata(){return true;}
                public void list(String dir,Sink sink,Cancel cancel)throws IOException{
                    if(!dir.equals(root()))return;
                    sink.accept(new Entry("folder","cam","",true,-1,taken));
                    sink.accept(new Entry("video","cam.mp4","video/mp4",false,1,taken));
                    sink.accept(new Entry("file","cam.txt","text/plain",false,1,taken));
                    for(String id:List.of("28","3"))sink.accept(new Entry(id,"cam_"+id+".jpg","image/jpeg",
                            false,photo.length(),taken,null,null,-1,-1,stamp.get()));
                }
                public InputStream open(String id)throws IOException{
                    opens.incrementAndGet();return new FileInputStream(photo);
                }
                public void close(){}
            };
            String exact=PhotoSearch.withPixels("",new PhotoSearch.Pixels(8,8,16,16));
            String filtered=PhotoSearch.withPixels("@2024 cam_",new PhotoSearch.Pixels(0,8,16,0));
            index.scan("one",source,()->{},()->{},2);
            index.scan("one",source,()->{},()->{});
            assertEquals(2,opens.get());
            for(boolean flat:new boolean[]{true,false}){
                assertEquals(2,index.explorerCount("one",null,flat,true,exact));
                assertEquals(2,index.explorerCount("one",null,flat,true,filtered));
                assertEquals("28",index.explorerPage("one",null,flat,true,BrowseOrder.NAME,false,1,1,exact).get(0).id);
                assertEquals(1,index.explorerPosition("one",null,flat,true,BrowseOrder.NAME,false,"28",false,filtered));
                assertEquals(-1,index.explorerPosition("one",null,flat,true,BrowseOrder.NAME,false,"video",false,filtered));
            }
            assertEquals(2,index.timeline("one",null,true,BrowseOrder.NAME,false,filtered,null).count);
            assertEquals(0,index.explorerCount("one",null,true,true,PhotoSearch.withPixels("",new PhotoSearch.Pixels(9,0,0,0))));
            assertEquals(2,index.explorerPage("one",null,true,true,BrowseOrder.TAKEN,true,0,4,exact).size());
            index.scan("two",source,()->{},()->{});
            var grants=List.of(new dev.picbranch.source.Sources.HomeImport("one","share","","first"),
                    new dev.picbranch.source.Sources.HomeImport("two","share","","second"));
            var scope=new Index.FavoriteScope(false,true,List.of(new HomePhotoId("one","video")),List.of());
            index.invalidateCapture("one","28");
            assertEquals(1,index.explorerCount("one",null,true,true,exact));
            assertEquals(2,index.homePhotoCount(grants,filtered,null,scope));
            HomePhotoId second=new HomePhotoId("two","28");
            assertEquals(second.packed(),index.homePhotos(grants,BrowseOrder.NAME,false,filtered,1,1,null,scope).get(0).id);
            assertEquals(1,index.homePhotoPosition(grants,BrowseOrder.NAME,false,filtered,second,null,scope));
            assertEquals(2,index.homeTimeline(grants,BrowseOrder.NAME,false,filtered,null,scope).count);
            stamp.incrementAndGet();
            String token=index.scanEntries("two",source,()->{},()->{},1);
            assertEquals(0,index.explorerCount("two",null,true,false,exact));
            index.enrichCaptureTimes("two",token,source,()->{},()->{},2);
            assertEquals(2,index.explorerCount("two",null,true,false,exact));
            assertEquals(6,opens.get());
        }finally{photo.delete();context.deleteDatabase(db);}
    }

    @Test public void changeStampInvalidatesCaptureTimeWithoutChangingSizeOrMtime()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="capture-stamp-"+UUID.randomUUID()+".db";
        File photo=File.createTempFile("camera-stamp-",".jpg",context.getCacheDir());
        AtomicInteger stamp=new AtomicInteger(1),opens=new AtomicInteger();
        try(Index index=new Index(context,db)){
            long taken=writeCapturePhoto(photo),length=photo.length();
            Source folder=new Source(){
                public String root(){return "album";}
                public boolean supportsPhotoMetadata(){return true;}
                public void list(String id,Sink out,Cancel cancel)throws IOException{
                    out.accept(new Entry("camera","A.jpg","image/jpeg",false,photo.length(),taken+3000,
                            null,null,-1,-1,stamp.get()));
                }
                public InputStream open(String id)throws IOException{
                    opens.incrementAndGet();
                    return new FileInputStream(photo);
                }
                public void close(){}
            };
            index.scan("album",folder,()->{},()->{});
            assertEquals(taken,index.albumStats("album").taken());
            // Re-saving with a platform ExifInterface can add padding. Change only the seconds byte.
            byte[] jpeg=java.nio.file.Files.readAllBytes(photo.toPath());
            String timestamp="2024:03:01 12:30:30";
            var charset=java.nio.charset.StandardCharsets.ISO_8859_1;
            String original=new String(jpeg,charset);
            assertTrue(original.contains(timestamp));
            String edited=original.replace(timestamp,"2024:03:01 12:30:31");
            java.nio.file.Files.write(photo.toPath(),edited.getBytes(charset));
            assertEquals(length,photo.length());
            stamp.incrementAndGet();
            index.scan("album",folder,()->{},()->{});
            assertEquals(taken+1000,index.albumStats("album").taken());
            index.scan("album",folder,()->{},()->{});
            assertEquals(2,opens.get());
        }finally{photo.delete();context.deleteDatabase(db);}
    }

    @Test public void manualRefreshRechecksOnlyOneAlbumAndPreservesUnreadableDates()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="manual-capture-"+UUID.randomUUID()+".db";
        File photo=File.createTempFile("manual-capture-",".jpg",context.getCacheDir());
        AtomicInteger opens=new AtomicInteger();
        boolean[] truncated={false};
        try(Index index=new Index(context,db)){
            long taken=writeCapturePhoto(photo);
            Source folder=new Source(){
                public String root(){return "root";}
                public boolean supportsPhotoMetadata(){return true;}
                public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    sink.accept(new Entry("stable","sample.jpg","image/jpeg",false,photo.length(),500));
                }
                public InputStream open(String id)throws IOException{
                    opens.incrementAndGet();
                    return truncated[0]?new java.io.ByteArrayInputStream(new byte[0]):new FileInputStream(photo);
                }
                public void close(){}
            };
            for(String source:List.of("one","two"))index.scan(source,folder,()->{},()->{});
            assertEquals(2,opens.get());
            var charset=java.nio.charset.StandardCharsets.ISO_8859_1;
            String original=new String(java.nio.file.Files.readAllBytes(photo.toPath()),charset);
            String edited=original.replace("2024:03:01 12:30:30","2024:03:01 12:30:31");
            java.nio.file.Files.write(photo.toPath(),edited.getBytes(charset));
            index.scan("one",folder,()->{},()->{});
            assertEquals(2,opens.get());
            String token=index.scanEntries("one",folder,()->{},()->{},1);
            truncated[0]=true;
            index.enrichCaptureTimes("one",token,folder,()->{},()->{},1,true);
            assertEquals(3,opens.get());
            assertEquals(taken,index.albumStats("one").taken());
            truncated[0]=false;
            index.enrichCaptureTimes("one",token,folder,()->{},()->{},2,true);
            assertEquals(4,opens.get());
            assertEquals(taken+1000,index.albumStats("one").taken());
            assertEquals(taken,index.albumStats("two").taken());
            index.scan("one",folder,()->{},()->{});
            assertEquals(4,opens.get());
        }finally{photo.delete();context.deleteDatabase(db);}
    }

    @Test public void interruptedExifStreamRetriesAfterTheSourceRecovers() throws Exception {
        Context context=ApplicationProvider.getApplicationContext();
        String name="capture-read-retry-"+UUID.randomUUID()+".db";
        File photo=File.createTempFile("camera-retry-",".jpg",context.getCacheDir());
        try(Index index=new Index(context,name)){
            long taken=writeCapturePhoto(photo),modified=taken+3_000;
            byte[] jpeg=java.nio.file.Files.readAllBytes(photo.toPath());
            AtomicInteger opens=new AtomicInteger();
            Source interrupted=new Source(){
                public String root(){return "album";}
                public boolean supportsPhotoMetadata(){return true;}
                public void list(String id,Sink out,Cancel cancel)throws IOException{
                    out.accept(new Entry("camera","camera.jpg","image/jpeg",false,jpeg.length,modified));
                }
                public InputStream open(String id){
                    int attempt=opens.incrementAndGet();
                    if(attempt>2)return new java.io.ByteArrayInputStream(jpeg);
                    return new InputStream(){
                        private int position;
                        private void check()throws IOException{
                            if(position<12)return;
                            if(attempt==1)throw new IOException("read failed");
                            throw new SourceUnavailableException("source disconnected");
                        }
                        @Override public int read()throws IOException{
                            check();return jpeg[position++]&255;
                        }
                        @Override public int read(byte[] bytes,int offset,int length)throws IOException{
                            if(length==0)return 0;
                            check();
                            int copy=Math.min(12-position,length);
                            System.arraycopy(jpeg,position,bytes,offset,copy);
                            position+=copy;
                            return copy;
                        }
                    };
                }
                public void close(){}
            };

            index.scan("k",interrupted,()->{},()->{});
            assertEquals(modified,index.albumStats("k").taken());
            assertThrows(SourceUnavailableException.class,()->index.scan("k",interrupted,()->{},()->{},2));
            assertEquals(1,index.count("k"));
            index.scan("k",interrupted,()->{},()->{});
            assertEquals(taken,index.albumStats("k").taken());
            index.scan("k",interrupted,()->{},()->{});
            assertEquals(3,opens.get());
        }finally{photo.delete();context.deleteDatabase(name);}
    }

    @Test public void subsecondCaptureOrdersBurstsAndKeepsMalformedFractionsAtWholeSeconds()throws Exception{
        Context context=ApplicationProvider.getApplicationContext();
        String db="burst-"+UUID.randomUUID()+".db";
        File photo=File.createTempFile("burst-",".jpg",context.getCacheDir());
        try(Index index=new Index(context,db)){
            long whole=writeCapturePhoto(photo);
            String[] fractions={"9","04","0029","12x"};
            long[] millis={900,40,2,0};
            byte[][] jpeg=new byte[fractions.length][];
            for(int i=0;i<fractions.length;i++){
                var exif=new androidx.exifinterface.media.ExifInterface(photo);
                exif.setAttribute(androidx.exifinterface.media.ExifInterface.TAG_SUBSEC_TIME_ORIGINAL,fractions[i]);
                exif.saveAttributes();
                jpeg[i]=java.nio.file.Files.readAllBytes(photo.toPath());
            }
            AtomicInteger opens=new AtomicInteger();
            Source source=new Source(){
                public String root(){return "root";}
                public boolean supportsPhotoMetadata(){return true;}
                public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    for(int i=0;i<jpeg.length;i++)
                        sink.accept(new Entry(""+i,i+".jpg","image/jpeg",false,jpeg[i].length,whole+10000));
                }
                public InputStream open(String id){
                    opens.incrementAndGet();
                    return new java.io.ByteArrayInputStream(jpeg[Integer.parseInt(id)]);
                }
                public void close(){}
            };
            index.scan("burst",source,()->{},()->{},2);
            index.scan("burst",source,()->{},()->{});
            assertEquals(jpeg.length,opens.get());
            assertEquals(whole+900,index.albumStats("burst").taken());
            for(boolean desc:new boolean[]{false,true}){
                for(int i=0;i<jpeg.length;i++){
                    int expected=desc?i:jpeg.length-1-i;
                    Entry entry=index.browsePhotos("burst",null,false,BrowseOrder.TAKEN,desc,i,1).get(0);
                    assertEquals(""+expected,entry.id);
                    assertEquals(whole+millis[expected],entry.taken);
                    assertEquals(i,index.browsePhotoPosition("burst",null,false,BrowseOrder.TAKEN,desc,entry.id));
                }
            }
        }finally{photo.delete();context.deleteDatabase(db);}
    }

    private static long writeCapturePhoto(File photo)throws IOException{
        return writeCapturePhoto(photo,8,8);
    }
    private static long writeCapturePhoto(File photo,int width,int height)throws IOException{
        Bitmap pixel=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        try(FileOutputStream output=new FileOutputStream(photo)){
            assertTrue(pixel.compress(Bitmap.CompressFormat.JPEG,90,output));
        }finally{pixel.recycle();}
        ExifInterface exif=new ExifInterface(photo.getAbsolutePath());
        exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL,"2024:03:01 12:30:30");
        exif.setAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL,"+08:00");
        exif.saveAttributes();
        return java.time.Instant.parse("2024-03-01T04:30:30Z").toEpochMilli();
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
                }else if(id.equals("deep"))out.accept(item("two","A.jpg",false,21,6,3));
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
            assertEquals(1,index.browsePhotoCount("k",null,true));
            assertEquals(1,index.browsePhotoCount("k","left",true));
            assertEquals(2,index.browsePhotoCount("k","left",false));
            assertEquals("top",index.browsePhotos("k",null,true,BrowseOrder.DEFAULT,false,0,5).get(0).id);
            assertEquals("one",index.browsePhotos("k","left",true,BrowseOrder.NAME,true,0,5).get(0).id);
            assertEquals(-1,index.browsePhotoPosition("k",null,true,BrowseOrder.DEFAULT,false,"one"));
            assertEquals(-1,index.browsePhotoPosition("k","left",true,BrowseOrder.TAKEN,true,"two"));
            assertEquals(0,index.browsePhotoPosition("k","left",true,BrowseOrder.TAKEN,true,"one"));
            List<Entry> paths=index.browseWithLocations("k",null,BrowseOrder.NAME,false,0,4);
            assertEquals(List.of("one","two","three","top"),paths.stream().map(e->e.id).collect(java.util.stream.Collectors.toList()));
            assertEquals(List.of("B","B/Nested","A",""),paths.stream().map(e->e.relativeFolder).collect(java.util.stream.Collectors.toList()));
            List<Entry> childPaths=index.browseWithLocations("k","left",BrowseOrder.NAME,false,0,2);
            assertEquals("",childPaths.get(0).relativeFolder);
            assertEquals("Nested",childPaths.get(1).relativeFolder);
            for(BrowseOrder order:List.of(BrowseOrder.DEFAULT,BrowseOrder.NAME,BrowseOrder.SIZE,BrowseOrder.MODIFIED,BrowseOrder.CREATED,BrowseOrder.TAKEN)){
                for(boolean reverse:new boolean[]{false,true}){
                    for(boolean flat:new boolean[]{false,true}){
                        List<Entry> entries=index.browse("k",null,flat,order,reverse,0,10);
                        if(!flat)assertTrue(entries.get(0).directory && entries.get(1).directory && !entries.get(2).directory);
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

    @Test public void defaultDirectPhotoOrderMatchesTheDirectory() throws Exception {
        Context context=ApplicationProvider.getApplicationContext();
        String db="direct-order-"+UUID.randomUUID()+".db";
        Source source=new Source(){
            public String root(){return "root";}
            public void list(String id,Sink out,Cancel cancel)throws IOException{
                if(id.equals(root()))out.accept(item("branch","目录",true,0,4,2));
                out.accept(item(id+"1","Z.jpg",false,1,2,3));
                out.accept(item(id+"2","A.jpg",false,1,2,3));
            }
            public InputStream open(String id){throw new AssertionError();}
            public void close(){}
        };
        try(Index index=new Index(context,db)){
            index.scan("k",source,()->{},()->{});
            for(String parent:new String[]{null,"branch"})for(boolean desc:new boolean[]{false,true}){
                List<Entry> shown=index.browse("k",parent,false,BrowseOrder.DEFAULT,desc,0,4);
                List<Entry> reader=index.browsePhotos("k",parent,true,BrowseOrder.DEFAULT,desc,0,4);
                List<String> visiblePhotos=shown.stream().filter(entry->!entry.directory).map(entry->entry.id)
                        .collect(java.util.stream.Collectors.toList());
                assertEquals(2,reader.size());
                for(int i=0;i<reader.size();i++){
                    assertEquals(visiblePhotos.get(i),reader.get(i).id);
                    assertEquals(i,index.browsePhotoPosition("k",parent,true,BrowseOrder.DEFAULT,desc,reader.get(i).id));
                }
            }
        }finally{context.deleteDatabase(db);}
    }

    @Test public void upgradingV5KeepsCaptureTimesAndTheDefaultPageOrder() {
        Context context=ApplicationProvider.getApplicationContext();
        String name="migration-v5-"+UUID.randomUUID()+".db";
        try{
            try(Index existing=new Index(context,name)){
                SQLiteDatabase db=existing.getWritableDatabase();
                LegacyIndexFixture.removeV10Schema(db);
                db.execSQL("DROP INDEX image_capture_order");
                db.execSQL("DROP TABLE files");
                db.execSQL("INSERT INTO roots VALUES('k','old',4,1)");
                db.execSQL("INSERT INTO images(source,id,slot,name,mime,bytes,modified,seen,parent,taken) VALUES"
                        +"('k','a',0,'SAME.jpg','',10,3,'old','',10),"
                        +"('k','b',1,'same.jpg','',10,1,'old','',10),"
                        +"('k','c',2,'Other.jpg','',10,30,'old','',-1),"
                        +"('k','d',3,'Unknown.jpg','',10,-1,'old','',-2)");
                db.setVersion(5);
            }
            try(Index migrated=new Index(context,name)){
                assertEquals(4,migrated.count("k"));
                assertTrue(migrated.isComplete("k"));
                assertEquals(0,migrated.position("k","a"));
                List<String> descending=List.of("c","a","b","d");
                List<String> ascending=List.of("a","b","c","d");
                for(int pos=0;pos<4;pos++){
                    assertEquals(descending.get(pos),migrated.browse("k",null,true,BrowseOrder.TAKEN,true,pos,1).get(0).id);
                    assertEquals(ascending.get(pos),migrated.browse("k",null,true,BrowseOrder.TAKEN,false,pos,1).get(0).id);
                    assertEquals(pos,migrated.browsePosition("k",null,true,BrowseOrder.TAKEN,true,descending.get(pos),false));
                }
            }
        }finally{context.deleteDatabase(name);}
    }

    @Test public void disconnectedCaptureTimeScanLeavesRowsAndStopsQueuedReads() throws Exception {
        Context context=ApplicationProvider.getApplicationContext();
        String name="capture-offline-"+UUID.randomUUID()+".db";
        try(Index index=new Index(context,name)){
            for(int threads:new int[]{1,4}){
                AtomicInteger opens=new AtomicInteger();
                Source offline=new Source(){
                    public String root(){return "album";}
                    public boolean supportsPhotoMetadata(){return true;}
                    public void list(String id,Sink out,Cancel cancel)throws IOException{
                        for(int i=0;i<64;i++)out.accept(new Entry("photo-"+i,"p.jpg","image/jpeg",false,100,123));
                    }
                    public InputStream open(String id)throws IOException{
                        opens.incrementAndGet();
                        throw new SourceUnavailableException("offline");
                    }
                    public void close(){}
                };
                String key="k"+threads;
                assertThrows(SourceUnavailableException.class,()->index.scan(key,offline,()->{},()->{},threads));
                assertEquals(64,index.count(key));
                assertTrue(opens.get()>0 && opens.get()<=threads);
            }
        }finally{context.deleteDatabase(name);}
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
