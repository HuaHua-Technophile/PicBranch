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
