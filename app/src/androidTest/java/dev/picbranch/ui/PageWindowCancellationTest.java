package dev.picbranch.ui;

import android.os.CancellationSignal;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.Entry;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class PageWindowCancellationTest {
    @Test public void tenThousandGroupUsesBoundedReadsAndOneCompleteResult()throws Exception{
        var device=InstrumentationRegistry.getInstrumentation();
        AtomicInteger reads=new AtomicInteger(),largest=new AtomicInteger(),callbacks=new AtomicInteger();
        var ready=new CountDownLatch(1);
        AtomicReference<List<Entry>> selected=new AtomicReference<>();
        PageWindow pages=new PageWindow((first,length,signal)->{
            reads.incrementAndGet();
            largest.accumulateAndGet(length,Math::max);
            var block=new java.util.ArrayList<Entry>();
            for(int i=0;i<length;i++)block.add(new Entry("id"+(first+i),"sample.png","image/png",false,4,10));
            return block;
        },(offset,size)->{});
        try{
            device.runOnMainSync(()->{
                pages.replace(10003,0,List.of());
                pages.readRange(3,10000,(i,entry)->entry.id.equals("id"+(i+3)),items->{
                    callbacks.incrementAndGet();
                    selected.set(items);
                    ready.countDown();
                });
            });
            assertTrue(ready.await(8,TimeUnit.SECONDS));
            assertEquals(10000,selected.get().size());
            assertEquals("id10002",selected.get().get(9999).id);
            assertEquals(1,callbacks.get());
            assertTrue(largest.get()<=512);
            assertTrue(reads.get()>=20);
        }finally{device.runOnMainSync(pages::close);}
    }

    @Test public void dateGroupRejectsInterruptedIncompleteAndRemappedPages()throws Exception{
        var device=InstrumentationRegistry.getInstrumentation();
        Entry a=new Entry("a","same.jpg","image/jpeg",false,4,10);
        Entry b=new Entry("b","same.jpg","image/jpeg",false,4,10);
        CountDownLatch started=new CountDownLatch(1),release=new CountDownLatch(1);
        AtomicInteger calls=new AtomicInteger(),obsolete=new AtomicInteger();
        PageWindow pages=new PageWindow((first,length,signal)->{
            int pass=calls.incrementAndGet();
            if(pass==1){
                signal.setOnCancelListener(release::countDown);
                started.countDown();
                try{release.await(5,TimeUnit.SECONDS);}
                catch(InterruptedException e){Thread.currentThread().interrupt();}
                return List.of(a,b);
            }
            if(pass==2)return List.of(a);
            if(pass==3)return List.of(b,a);
            return List.of(a,b);
        },(first,length)->{});
        try{
            device.runOnMainSync(()->{
                pages.replace(2,0,List.of(a));
                pages.readRange(0,2,(i,item)->true,items->obsolete.incrementAndGet());
            });
            assertTrue(started.await(5,TimeUnit.SECONDS));
            device.runOnMainSync(()->pages.replace(2,0,List.of(a)));
            assertEquals(0,release.getCount());
            for(int pass=2;pass<=4;pass++){
                AtomicReference<List<Entry>> output=new AtomicReference<>();
                CountDownLatch done=new CountDownLatch(1);
                device.runOnMainSync(()->pages.readRange(0,2,(i,item)->true,items->{output.set(items);done.countDown();}));
                assertTrue(done.await(5,TimeUnit.SECONDS));
                if(pass<4)assertNull(output.get());
                else assertEquals(List.of(a,b),output.get());
            }
            assertEquals(0,obsolete.get());
        }finally{device.runOnMainSync(pages::close);}
    }

    @Test public void failedBlockWaitsForExplicitRetryWithoutLosingVisibleRows()throws Exception{
        CountDownLatch failed=new CountDownLatch(1),loaded=new CountDownLatch(1);
        AtomicInteger reads=new AtomicInteger();
        AtomicReference<PageWindow> ref=new AtomicReference<>();
        Entry current=new Entry("current","current.jpg","image/jpeg",false,4,10);
        Entry restored=new Entry("restored","restored.jpg","image/jpeg",false,4,10);
        var device=InstrumentationRegistry.getInstrumentation();
        try{
            device.runOnMainSync(()->{
                PageWindow window=new PageWindow((offset,limit,signal)->{
                    if(reads.incrementAndGet()==1)throw new IllegalStateException("temporary index failure");
                    return List.of(restored);
                },(offset,count)->loaded.countDown(),failed::countDown);
                ref.set(window);
                window.replace(PageWindow.BLOCK+1,0,List.of(current));
                assertNull(window.get(PageWindow.BLOCK));
            });
            assertTrue(failed.await(5,TimeUnit.SECONDS));
            device.runOnMainSync(()->{
                PageWindow window=ref.get();
                assertTrue(window.failed(PageWindow.BLOCK));
                assertSame(current,window.get(0));
                assertNull(window.get(PageWindow.BLOCK));
                assertNull(window.get(PageWindow.BLOCK));
                assertEquals(1,reads.get());
                window.retry(PageWindow.BLOCK);
            });
            assertTrue(loaded.await(5,TimeUnit.SECONDS));
            device.runOnMainSync(()->{
                assertSame(restored,ref.get().peek(PageWindow.BLOCK));
                assertFalse(ref.get().failed(PageWindow.BLOCK));
                assertEquals(2,reads.get());
            });
        }finally{device.runOnMainSync(()->{if(ref.get()!=null)ref.get().close();});}
    }

    @Test public void stoppingCancelsInFlightReadsWithoutDiscardingBoundRows() throws Exception {
        CountDownLatch firstRead=new CountDownLatch(1),canceled=new CountDownLatch(1),delivered=new CountDownLatch(1);
        AtomicInteger reads=new AtomicInteger(),callbacks=new AtomicInteger();
        AtomicReference<CancellationSignal> resumedSignal=new AtomicReference<>();
        AtomicReference<PageWindow> ref=new AtomicReference<>();
        Entry first=new Entry("first","first.jpg","image/jpeg",false,4,10);
        Entry stale=new Entry("stale","stale.jpg","image/jpeg",false,4,10);
        Entry fresh=new Entry("fresh","fresh.jpg","image/jpeg",false,4,10);
        var device=InstrumentationRegistry.getInstrumentation();
        try{
            device.runOnMainSync(()->{
                PageWindow window=new PageWindow((offset,limit,signal)->{
                    if(reads.incrementAndGet()==1){
                        signal.setOnCancelListener(canceled::countDown);
                        firstRead.countDown();
                        try{canceled.await(5,TimeUnit.SECONDS);}
                        catch(InterruptedException stop){Thread.currentThread().interrupt();}
                        return List.of(stale);
                    }
                    resumedSignal.set(signal);
                    return List.of(fresh);
                },(offset,count)->{callbacks.incrementAndGet();delivered.countDown();});
                ref.set(window);
                window.replace(PageWindow.BLOCK+1,0,List.of(first));
                assertNull(window.get(PageWindow.BLOCK));
            });
            assertTrue("旧分页没有开始",firstRead.await(5,TimeUnit.SECONDS));
            device.runOnMainSync(()->{
                PageWindow window=ref.get();
                window.pauseReads();
                assertEquals(0,canceled.getCount());
                assertSame(first,window.get(0));
                assertNull(window.get(PageWindow.BLOCK));
                assertEquals(1,reads.get());
                window.resumeReads();
                assertNull(window.get(PageWindow.BLOCK));
            });
            assertTrue("恢复后新分页未返回",delivered.await(5,TimeUnit.SECONDS));
            device.runOnMainSync(()->{
                assertSame(fresh,ref.get().peek(PageWindow.BLOCK));
                assertEquals(1,callbacks.get());
                assertFalse(resumedSignal.get().isCanceled());
            });
        }finally{device.runOnMainSync(()->{if(ref.get()!=null)ref.get().close();});}
    }
}
