package dev.picbranch.ui;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Display;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.SeekBar;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public final class PlaybackSeekBarTest {
    @Test public void cancelledVideoPreviewRestoresPlaybackAndDiscreteInputStillCommits() {
        var instrumentation=InstrumentationRegistry.getInstrumentation();
        int id=Integer.parseInt(InstrumentationRegistry.getArguments().getString("virtualDisplayId","-1"));
        assertTrue(id>Display.DEFAULT_DISPLAY);
        Context context=instrumentation.getTargetContext();
        Display display=context.getSystemService(DisplayManager.class).getDisplay(id);
        assertNotNull(display);
        assertEquals("scrcpy",display.getName());
        instrumentation.runOnMainSync(()->{
            PlaybackSeekBar seek=new PlaybackSeekBar(context.createDisplayContext(display));
            seek.layout(0,0,1000,160);
            seek.setMax(10000);
            seek.setKeyProgressIncrement(100);
            VideoPosition position=new VideoPosition();
            position.restore(2000);
            List<Integer> commits=new ArrayList<>();
            int[] preview={0};
            seek.bind(()->{},value->preview[0]=value,value->{
                commits.add(value);
                position.requestSeek(value);
            },()->seek.setProgress(position.display(seek.getMax())));
            seek.setProgress(position.resume());
            long down=SystemClock.uptimeMillis();
            touch(seek,down,MotionEvent.ACTION_DOWN,.2f);
            touch(seek,down,MotionEvent.ACTION_MOVE,.8f);
            assertTrue(seek.dragging());
            assertTrue(preview[0]>6000);
            position.observe(2500);
            touch(seek,down,MotionEvent.ACTION_CANCEL,.8f);
            assertFalse(seek.dragging());
            assertEquals(2500,seek.getProgress());
            assertFalse(position.seeking());
            assertTrue(commits.isEmpty());

            down=SystemClock.uptimeMillis();
            touch(seek,down,MotionEvent.ACTION_DOWN,.2f);
            touch(seek,down,MotionEvent.ACTION_MOVE,.5f);
            seek.interruptDrag();
            touch(seek,down,MotionEvent.ACTION_UP,.6f);
            assertTrue(commits.isEmpty());

            down=SystemClock.uptimeMillis();
            touch(seek,down,MotionEvent.ACTION_DOWN,.25f);
            touch(seek,down,MotionEvent.ACTION_MOVE,.4f);
            touch(seek,down,MotionEvent.ACTION_UP,.5f);
            assertEquals(List.of(seek.getProgress()),commits);
            assertTrue(seek.onKeyDown(KeyEvent.KEYCODE_PLUS,new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_PLUS)));
            assertEquals(2,commits.size());
            assertEquals(commits.get(0)+100,position.resume());
            Bundle arguments=new Bundle();
            arguments.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,7500);
            assertTrue(seek.performAccessibilityAction(
                    AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),arguments));
            assertEquals(3,commits.size());
            assertEquals(7500,position.resume());
        });
    }

    static void touch(SeekBar bar,long down,int action,float fraction) {
        MotionEvent event=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,
                bar.getWidth()*fraction,bar.getHeight()*.5f,0);
        try { assertTrue(bar.dispatchTouchEvent(event)); }
        finally { event.recycle(); }
    }
}
