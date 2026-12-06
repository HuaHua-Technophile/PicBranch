package dev.picbranch.ui;

import dev.picbranch.AppLanguage;
import dev.picbranch.R;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import dev.picbranch.ChromeIconButton;
import dev.picbranch.DeviceUi;
import dev.picbranch.core.Entry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class VideoControlsDeviceTest {
    @Test public void failedVideoShowsOneReachableRetryAndKeepsSpeedAvailable()throws Exception{
        DeviceUi.foreground();
        Context context=ApplicationProvider.getApplicationContext();
        Entry missing=new Entry("missing","视频验收.mp4","video/mp4",false,0,0);
        Intent intent=VideoActivity.openIntent(context,"local."+UUID.randomUUID(),missing)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try(ActivityScenario<VideoActivity> screen=ActivityScenario.launch(intent)){
            awaitError(screen);
            screen.onActivity(activity->{
                View root=activity.getWindow().getDecorView();
                View back=matching(root,v->AppLanguage.text(R.string.pb_action_back).equals(v.getContentDescription())).get(0);
                assertTrue(back instanceof ChromeIconButton);
                assertTrue(((ChromeIconButton)back).getDrawable().isAutoMirrored());

                View status=matching(root,v->hasText(v,AppLanguage.text(R.string.pb_reader_video_failed))).get(0);
                List<View> retries=matching(root,v->hasText(v,AppLanguage.text(R.string.pb_action_retry)));
                assertEquals(1,retries.size());
                View retry=retries.get(0);
                assertSame(status.getParent(),retry.getParent());
                assertTrue(((View)retry.getParent()).getParent() instanceof ScrollView);
                assertTrue(retry.isEnabled());
                Rect visible=new Rect();
                assertTrue(retry.getGlobalVisibleRect(visible));
                assertTrue(visible.height()>=Math.round(48*activity.getResources().getDisplayMetrics().density));
                assertTrue(matching(root,v->hasText(v,AppLanguage.text(R.string.pb_reader_video_speed,"1×"))).get(0).isEnabled());
                assertTrue(matching(root,v->v instanceof SeekBar).isEmpty());

                assertTrue(retry.performClick());
                assertTrue(hasText(status,AppLanguage.text(R.string.pb_reader_video_loading)));
                assertFalse(retry.isShown());
            });
            awaitError(screen);
        }
    }

    private static void awaitError(ActivityScenario<VideoActivity> screen){
        boolean[] ready={false};
        long until=SystemClock.uptimeMillis()+8000;
        while(SystemClock.uptimeMillis()<until){
            screen.onActivity(activity->ready[0]=!matching(activity.getWindow().getDecorView(),v->hasText(v,AppLanguage.text(R.string.pb_action_retry))
                    && v.getWidth()>0 && v.getHeight()>0).isEmpty());
            if(ready[0])return;
            SystemClock.sleep(30);
        }
        fail("Video failure controls did not finish layout");
    }

    private static boolean hasText(View view,String label){return view instanceof TextView text&&label.contentEquals(text.getText());}

    private static List<View> matching(View root,Predicate<View> predicate){
        List<View> found=new ArrayList<>();
        collect(root,predicate,found);
        return found;
    }

    private static void collect(View view,Predicate<View> predicate,List<View> found){
        if(!view.isShown())return;
        if(predicate.test(view))found.add(view);
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++)collect(group.getChildAt(i),predicate,found);
    }
}
