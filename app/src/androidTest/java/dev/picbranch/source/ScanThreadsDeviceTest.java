package dev.picbranch.source;

import android.app.Instrumentation;
import android.os.Bundle;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ScanThreadsDeviceTest {
    @Test public void compareSharedSessionAtOneTwoFourReaders()throws Exception{
        Assume.assumeTrue("smb".equals(InstrumentationRegistry.getArguments().getString("scanParallel")));
        dev.picbranch.DeviceUi.foreground();
        String configured=InstrumentationRegistry.getArguments().getString("scanRounds","3");
        int rounds=Integer.parseInt(configured);
        if(rounds!=1&&rounds!=3&&rounds!=5)throw new IllegalArgumentException("scanRounds must be 1, 3 or 5");
        java.util.concurrent.ScheduledExecutorService timer=java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
        Thread test=Thread.currentThread();
        timer.scheduleAtFixedRate(()->{
            StringBuilder state=new StringBuilder("scan heartbeat");
            for(java.util.Map.Entry<Thread,StackTraceElement[]> t:Thread.getAllStackTraces().entrySet()){
                if(t.getKey()!=test && !t.getKey().getName().equals("PicBranch-directory-reader"))continue;
                state.append("\n").append(t.getKey()==test?"coordinator":"reader").append(" ").append(t.getKey().getState());
                for(int i=0;i<Math.min(t.getValue().length,7);i++)state.append(" ").append(t.getValue()[i].getMethodName());
            }
            report(state.toString());
        },8,8,java.util.concurrent.TimeUnit.SECONDS);
        try{report(ScanFixtureBenchmark.run(18445,rounds,ScanThreadsDeviceTest::report));}
        finally{timer.shutdownNow();}
    }
    private static synchronized void report(String text){
        Bundle bundle=new Bundle();bundle.putString(Instrumentation.REPORT_KEY_STREAMRESULT,"\n"+text+"\n");
        InstrumentationRegistry.getInstrumentation().sendStatus(0,bundle);
    }
}
