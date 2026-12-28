package dev.picbranch;

import android.Manifest;
import android.app.Activity;
import android.app.Instrumentation;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.source.Sources;
import dev.picbranch.source.SystemAlbum;
import dev.picbranch.ui.GalleryActivity;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion=34)
public class SystemShelfTest {
    @Rule public DisplayPrefsRule prefs=new DisplayPrefsRule();
    @Test public void deniedAccessShowsCenteredCardOnlyOnSystemShelf()throws Exception{
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        Sources sources=App.get(context).sources();
        Assume.assumeTrue(sources.explorerLibraryAccess()==Sources.LibraryAccess.NONE);
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
            View[] heading={null};
            long until=SystemClock.uptimeMillis()+5000;
            while(heading[0]==null && SystemClock.uptimeMillis()<until){
                screen.onActivity(a->heading[0]=find(a.getWindow().getDecorView(),v->v.isLaidOut() && v.isShown()
                        && v instanceof TextView text && "系统相册尚未授权".contentEquals(text.getText())));
                if(heading[0]==null)SystemClock.sleep(30);
            }
            assertNotNull("未授权卡片完成布局",heading[0]);
            screen.onActivity(a->{
                View card=(View)heading[0].getParent(),area=(View)card.getParent();
                assertEquals(area.getWidth()/2f,(card.getLeft()+card.getRight())/2f,1);
                float center=(area.getPaddingTop()+area.getHeight()-area.getPaddingBottom())/2f;
                assertEquals(center,(card.getTop()+card.getBottom())/2f,1);
                String label=sources.showSystemVideos()?"允许读取系统照片和视频":"允许读取系统相册";
                View action=find(card,v->v instanceof TextView text && label.contentEquals(text.getText()));
                assertNotNull(action);
                assertTrue(action.isShown() && action.isClickable());
                RecyclerView list=(RecyclerView)find(a.getWindow().getDecorView(),v->"首页相册".equals(v.getContentDescription()));
                assertEquals(0,list.getAdapter().getItemCount());
                a.selectTab(HomeNavigation.CUSTOM);
                assertFalse(card.isShown());
                a.selectTab(HomeNavigation.SYSTEM);
                assertTrue(card.isShown());
                ScrollView permission=(ScrollView)area.getParent();
                int width=Math.round(240*a.getResources().getDisplayMetrics().density);
                int viewport=Math.round(100*a.getResources().getDisplayMetrics().density);
                int height=permission.getPaddingTop()+viewport+permission.getPaddingBottom();
                permission.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
                permission.layout(0,0,width,height);
                assertTrue("The access card must remain scrollable in a short window",permission.canScrollVertically(1));
                permission.scrollTo(0,area.getHeight());
                assertTrue("The whole grant action fits after scrolling",
                        card.getTop()+action.getBottom()<=permission.getScrollY()+viewport);
            });
        }
    }

    @Test public void launchShowsApprovedSystemBucketCoverAndAlbumSpecificProgress()throws Exception{
        Assume.assumeTrue("1".equals(InstrumentationRegistry.getArguments().getString("systemFixture")));
        Instrumentation ins=InstrumentationRegistry.getInstrumentation();Context context=ins.getTargetContext();
        ContentResolver resolver=context.getContentResolver();
        String title="PicBranch-"+UUID.randomUUID();
        List<Uri> owned=new ArrayList<>();boolean adopted=false;String key=null;
        ReadingProgress marks=new ReadingProgress(context);
        Prefs options=new Prefs(context);
        boolean priorLast=options.homeShowLast(),priorCount=options.homeShowCount();
        try{
            options.setHomeShowLast(true);
            options.setHomeShowCount(true);
            for(int i=0;i<2;i++){
                ContentValues values=new ContentValues();values.put("_display_name","test-"+i+".png");
                values.put("mime_type","image/png");values.put("relative_path","Pictures/"+title+"/");values.put("is_pending",1);
                Uri uri=resolver.insert(MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),values);
                assertNotNull(uri);owned.add(uri);
                Bitmap bitmap=Bitmap.createBitmap(24,18,Bitmap.Config.ARGB_8888);bitmap.eraseColor(i==0?0xff156784:0xfff06835);
                try(OutputStream out=resolver.openOutputStream(uri)){assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));}
                bitmap.recycle();values.clear();values.put("is_pending",0);resolver.update(uri,values,null,null);
            }
            // Never grant full library access in this test. The provider exposes our newly owned images.
            if(App.get(context).sources().libraryAccess()==Sources.LibraryAccess.NONE){
                ins.getUiAutomation().adoptShellPermissionIdentity(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);adopted=true;
            }
            for(SystemAlbum a:App.get(context).sources().systemAlbums())if(title.equals(a.label())){key=a.key;assertEquals(2,a.count);break;}
            assertNotNull("new MediaStore album",key);marks.record(key,owned.get(0).toString(),1,2);
            String systemKey=key;
            DeviceUi.foreground();
            try(ActivityScenario<MainActivity> activity=ActivityScenario.launch(new Intent(context,MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
                boolean[] ok={false};long until=SystemClock.uptimeMillis()+10000;
                while(!ok[0]&&SystemClock.uptimeMillis()<until){
                    activity.onActivity(a->{View card=find(a.getWindow().getDecorView(),v->systemKey.equals(v.getTag()));
                        if(card==null){
                            View found=find(a.getWindow().getDecorView(),v->v instanceof androidx.recyclerview.widget.RecyclerView &&
                                    "首页相册".equals(v.getContentDescription()));
                            if(found!=null){
                                androidx.recyclerview.widget.RecyclerView shelf=(androidx.recyclerview.widget.RecyclerView)found;
                                int pos=((ShelfAlbums)shelf.getAdapter()).positionOf(systemKey);
                                if(pos>=0)shelf.scrollToPosition(pos);
                            }
                        }
                        if(card!=null)ok[0]=find(card,v->v instanceof ImageView image
                                && image.getDrawable()!=null)!=null &&
                                find(card,v->v instanceof TextView&&v.isShown()&&"2/2张".contentEquals(((TextView)v).getText()))!=null;});
                    SystemClock.sleep(40);
                }
                assertTrue("system album, actual cover and saved progress on launch",ok[0]);
                activity.onActivity(a->{
                    View card=find(a.getWindow().getDecorView(),v->systemKey.equals(v.getTag()));
                    assertNotNull(card);
                    assertTrue(card.performLongClick());
                });
                activity.onActivity(a->{
                    View toolbar=find(a.getWindow().getDecorView(),v->v instanceof SelectionBar && v.isShown());
                    assertNotNull("长按画册显示选择顶栏",toolbar);
                    View resume=find(toolbar,v->v.isShown() && v.isClickable()
                            && AppLanguage.text(R.string.pb_home_resume_reading).contentEquals(
                                    String.valueOf(v.getContentDescription())));
                    assertNotNull("选择顶栏保留继续阅读",resume);
                    assertTrue(toolbar.findViewById(R.id.pb_selection_exit).performClick());
                });
                String albumKey=key;
                assertEquals(1,marks.get(albumKey).position);
                if(App.get(context).history().recent().size()<100)
                    verifyHistory(ins,activity,albumKey,title,owned.get(0).toString());
            }
        }finally{
            options.setHomeShowLast(priorLast);
            options.setHomeShowCount(priorCount);
            if(adopted)ins.getUiAutomation().dropShellPermissionIdentity();
            if(key!=null){
                marks.clear(key);
                for(Uri uri:owned)App.get(context).history().remove(key,uri.toString());
            }
            for(Uri uri:owned)resolver.delete(uri,null,null);
        }
    }
    private static void verifyHistory(Instrumentation ins,ActivityScenario<MainActivity> screen,String key,String title,String id){
        Instrumentation.ActivityMonitor viewer=ins.addMonitor(GalleryActivity.class.getName(),null,false);
        try{
            screen.onActivity(a->a.gallery(key,title,id));
            Activity opened=ins.waitForMonitorWithTimeout(viewer,6000);
            assertTrue(opened instanceof GalleryActivity);
            long until=SystemClock.uptimeMillis()+8000;
            ViewingHistory history=App.get(ins.getTargetContext()).history();
            while(SystemClock.uptimeMillis()<until){
                if(history.recent().stream().anyMatch(v->key.equals(v.source()) && id.equals(v.picture().id)))break;
                SystemClock.sleep(40);
            }
            assertTrue("看图后写入浏览历史",history.recent().stream().anyMatch(v->key.equals(v.source()) && id.equals(v.picture().id)));
            ins.runOnMainSync(opened::finish);
        }finally{ins.removeMonitor(viewer);}
        long until=SystemClock.uptimeMillis()+6500;
        boolean[] clicked={false};
        while(!clicked[0] && SystemClock.uptimeMillis()<until){
            screen.onActivity(a->{
                if(!a.hasWindowFocus())return;
                View option=find(a.getWindow().getDecorView(),v->v.isShown() && "看图历史".equals(v.getContentDescription()));
                if(option!=null)clicked[0]=option.performClick();
            });
            if(!clicked[0])SystemClock.sleep(40);
        }
        assertTrue("从底栏进入看图历史",clicked[0]);
        viewer=ins.addMonitor(GalleryActivity.class.getName(),null,false);
        try{
            clicked[0]=false;
            until=SystemClock.uptimeMillis()+6000;
            while(!clicked[0] && SystemClock.uptimeMillis()<until){
                screen.onActivity(a->{
                    View record=find(a.getWindow().getDecorView(),v->v.isShown() && v.isClickable()
                            && String.valueOf(v.getContentDescription()).startsWith("test-0.png，"+title+"，"));
                    if(record!=null && record.isLaidOut()){
                        ThemeDeviceTest.assertPanelLightweight(record);
                        clicked[0]=record.performClick();
                    }
                });
                if(!clicked[0])SystemClock.sleep(40);
            }
            assertTrue("历史条目可直接打开图片",clicked[0]);
            Activity reopened=ins.waitForMonitorWithTimeout(viewer,6000);
            assertTrue(reopened instanceof GalleryActivity);
            assertEquals(id,reopened.getIntent().getStringExtra("openId"));
            ins.runOnMainSync(reopened::finish);
        }finally{ins.removeMonitor(viewer);}
    }
    private static View find(View v,Predicate<View> test){
        if(test.test(v))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){View r=find(g.getChildAt(i),test);if(r!=null)return r;}}
        return null;
    }
}
