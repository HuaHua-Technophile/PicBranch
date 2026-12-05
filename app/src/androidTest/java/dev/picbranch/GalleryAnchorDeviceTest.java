package dev.picbranch;

import static org.junit.Assert.*;

import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.ui.GalleryActivity;
import dev.picbranch.ui.UiImageFixture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public final class GalleryAnchorDeviceTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test public void temporaryMediaLookupFailureKeepsTheRequestedPictureForRetry()throws Exception{
        DeviceUi.foreground();
        try(ExplorerStartupTest.Fixture fixture=new ExplorerStartupTest.Fixture(true)){
            fixture.setMediaLookupUnavailable(true);
            try(ActivityScenario<GalleryActivity> reader=launch(fixture)){
                assertRetryInsteadOfExit(reader);
                fixture.setMediaLookupUnavailable(false);
                reader.onActivity(a->assertTrue(retry(a).performClick()));
                await(reader,"首次重试打开原照片",GalleryAnchorDeviceTest::originalPhotoReady);

                reader.moveToState(Lifecycle.State.CREATED);
                fixture.setMediaLookupUnavailable(true);
                reader.moveToState(Lifecycle.State.RESUMED);
                assertRetryInsteadOfExit(reader);
                fixture.setMediaLookupUnavailable(false);
                reader.onActivity(a->assertTrue(retry(a).performClick()));
                await(reader,"恢复锚点失败后再次显示原照片",GalleryAnchorDeviceTest::originalPhotoReady);

                reader.moveToState(Lifecycle.State.CREATED);
                fixture.setMediaUnavailable(true);
                reader.moveToState(Lifecycle.State.RESUMED);
                assertRetryInsteadOfExit(reader);
                fixture.setMediaUnavailable(false);
                reader.onActivity(a->assertTrue(retry(a).performClick()));
                await(reader,"系统相册临时不可读时重新扫描后恢复原照片",GalleryAnchorDeviceTest::originalPhotoReady);
            }
        }
    }

    @Test public void confirmedMissingPhotoStillReturnsToExplorer()throws Exception{
        DeviceUi.foreground();
        try(ExplorerStartupTest.Fixture fixture=new ExplorerStartupTest.Fixture(true);
            ActivityScenario<GalleryActivity> reader=launch(fixture)){
            await(reader,"确认删除前已显示原照片",GalleryAnchorDeviceTest::originalPhotoReady);
            reader.moveToState(Lifecycle.State.CREATED);
            fixture.setMediaLookupUnavailable(true);
            reader.moveToState(Lifecycle.State.RESUMED);
            assertRetryInsteadOfExit(reader);
            fixture.setMediaLookupMissing(true);
            fixture.setMediaLookupUnavailable(false);
            reader.onActivity(a->assertTrue(retry(a).performClick()));
            long deadline=SystemClock.uptimeMillis()+5000;
            while(reader.getState()!=Lifecycle.State.DESTROYED && SystemClock.uptimeMillis()<deadline)SystemClock.sleep(25);
            assertEquals(Lifecycle.State.DESTROYED,reader.getState());
        }
    }

    private static ActivityScenario<GalleryActivity> launch(ExplorerStartupTest.Fixture fixture){
        UiImageFixture.install(fixture.appContext,fixture.mediaKey(),
                new AtomicReference<>(UiImageFixture.png(0xff28665b,32,48)));
        Intent intent=new Intent(fixture.appContext,GalleryActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("key",fixture.mediaKey()).putExtra("label","系统相册定位样片")
                .putExtra("fromExplorer",true).putExtra("openId",ExplorerStartupTest.MEDIA_ID)
                .putExtra(AlbumPresentation.SORT,BrowseOrder.DEFAULT.name()).putExtra(AlbumPresentation.DESC,true);
        return ActivityScenario.launch(intent);
    }

    private static void assertRetryInsteadOfExit(ActivityScenario<GalleryActivity> reader){
        await(reader,"暂时定位失败后保留看图页和中心重试",a->retry(a)!=null);
        reader.onActivity(a->{assertFalse(a.isFinishing());assertFalse(originalPhotoReady(a));});
    }

    private static View retry(GalleryActivity a){
        return find(a.getWindow().getDecorView(),v->v instanceof TextView text
                && "图片读取失败 · 重试".contentEquals(text.getText()) && v.isShown());
    }

    private static boolean originalPhotoReady(GalleryActivity a){
        return retry(a)==null && find(a.getWindow().getDecorView(),v->v instanceof ImageView image
                && image.isShown() && image.getDrawable()!=null
                && ExplorerStartupTest.MEDIA_NAME.equals(String.valueOf(image.getContentDescription())))!=null;
    }

    private static View find(View root,Predicate<View> predicate){
        if(predicate.test(root))return root;
        if(root instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){
            View match=find(group.getChildAt(i),predicate);
            if(match!=null)return match;
        }
        return null;
    }

    private static void await(ActivityScenario<GalleryActivity> reader,String description,Predicate<GalleryActivity> condition){
        boolean[] result={false};
        long deadline=SystemClock.uptimeMillis()+5000;
        while(!result[0] && reader.getState()==Lifecycle.State.RESUMED && SystemClock.uptimeMillis()<deadline){
            reader.onActivity(a->result[0]=condition.test(a));
            if(!result[0])SystemClock.sleep(25);
        }
        assertTrue(description,result[0]);
    }
}
