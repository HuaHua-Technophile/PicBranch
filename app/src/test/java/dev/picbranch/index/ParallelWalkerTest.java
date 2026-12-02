package dev.picbranch.index;

import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.core.SourceUnavailableException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import static org.junit.Assert.*;

public class ParallelWalkerTest {
    private abstract static class Tree implements Source {
        public String root(){return "";}
        public InputStream open(String id){throw new AssertionError();}
        public void close(){}
    }
    private static Entry dir(String id){return new Entry(id,id,"",true,0,0);}
    private static Entry photo(String id){return new Entry(id,"同名.jpg","",false,3,4);}

    @Test public void laterDirectoriesCanFinishFirstButPublishInOneThreadBfsOrder() throws Exception {
        for(int n=1;n<=4;n++){
            final int workers=n;
            CountDownLatch otherFinished=new CountDownLatch(1);
            CountDownLatch firstStarted=new CountDownLatch(1);
            AtomicInteger active=new AtomicInteger(),peak=new AtomicInteger();
            Tree source=new Tree(){
                public void list(String id,Sink sink,Cancel cancel)throws IOException{
                    int in=active.incrementAndGet();
                    peak.accumulateAndGet(in,Math::max);
                    try{
                        if(id.isEmpty()){for(String d:new String[]{"a","b","c"})sink.accept(dir(d));return;}
                        if(id.equals("a")&&workers>1) {
                            firstStarted.countDown();
                            try{assertTrue(otherFinished.await(3,TimeUnit.SECONDS));}
                            catch(InterruptedException e){throw new InterruptedIOException();}
                        }
                        if(id.equals("b")){
                            if(workers>1)try{assertTrue(firstStarted.await(3,TimeUnit.SECONDS));}
                            catch(InterruptedException e){throw new InterruptedIOException();}
                            otherFinished.countDown();
                        }
                        sink.accept(photo(id+"/图.jpg"));
                        if(id.equals("a"))sink.accept(dir("a/deep"));
                    }finally{active.decrementAndGet();}
                }
            };
            List<String> images=new ArrayList<>();
            ImageWalker.walk(source,()->{},e->images.add(e.id),e->{},workers);
            assertEquals(List.of("a/图.jpg","b/图.jpg","c/图.jpg","a/deep/图.jpg"),images);
            assertTrue(peak.get()<=workers);
            if(workers>1)assertTrue(peak.get()>1);
        }
    }
    @Test public void boundedPrefetchDoesNotBufferAnEntireDirectoryAfterCancel() {
        AtomicBoolean stop=new AtomicBoolean();
        AtomicInteger supplied=new AtomicInteger();
        Tree source=new Tree(){
            public void list(String id,Sink sink,Cancel cancel)throws IOException{
                if(id.isEmpty()){for(String d:new String[]{"a","b","c","d"})sink.accept(dir(d));return;}
                for(int i=0;i<10000;i++){cancel.check();supplied.incrementAndGet();sink.accept(photo(id+i));}
            }
        };
        assertThrows(IOException.class,()->ImageWalker.walk(source,()->{
            if(stop.get())throw new InterruptedIOException();
        },e->stop.set(true),e->{},4));
        assertTrue(supplied.get()<280);
    }
    @Test public void incompleteSiblingKeepsAccessibleResultsAndTransportStopsTheBatch() {
        List<String> found=new ArrayList<>();
        Tree source=new Tree(){
            public void list(String id,Sink sink,Cancel cancel)throws IOException{
                if(id.isEmpty()){for(String d:new String[]{"a","b","c","d"})sink.accept(dir(d));return;}
                if(id.equals("a"))throw new IOException("unreadable directory");
                if(id.equals("c"))throw new SourceUnavailableException("source offline");
                sink.accept(photo(id+"/known"));
            }
        };
        assertThrows(SourceUnavailableException.class,()->ImageWalker.walk(source,()->{},e->found.add(e.id),e->{},4));
        assertEquals(List.of("b/known"),found);
    }
}
