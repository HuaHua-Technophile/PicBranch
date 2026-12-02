package dev.picbranch;

import android.Manifest;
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
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.source.Sources;
import dev.picbranch.source.SystemAlbum;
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
    @Test public void launchShowsApprovedSystemBucketCoverAndAlbumSpecificProgress()throws Exception{
        Assume.assumeTrue("1".equals(InstrumentationRegistry.getArguments().getString("systemFixture")));
        Instrumentation ins=InstrumentationRegistry.getInstrumentation();Context context=ins.getTargetContext();
        ContentResolver resolver=context.getContentResolver();
        String title="PicBranch-"+UUID.randomUUID();
        List<Uri> owned=new ArrayList<>();boolean adopted=false;String key=null;
        ReadingProgress marks=new ReadingProgress(context);
        Prefs options=new Prefs(context);
        boolean priorLast=options.homeShowLast();
        try{
            options.setHomeShowLast(true);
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
            for(SystemAlbum a:App.get(context).sources().systemAlbums())if(title.equals(a.label)){key=a.key;assertEquals(2,a.count);break;}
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
                        if(card!=null)ok[0]=find(card,v->v instanceof ImageView&&((ImageView)v).getDrawable()!=null)!=null &&
                                find(card,v->v instanceof TextView&&v.isShown()&&"上次 2 / 2".contentEquals(((TextView)v).getText()))!=null;});
                    SystemClock.sleep(40);
                }
                assertTrue("system album, actual cover and saved progress on launch",ok[0]);
                activity.onActivity(a->{
                    View menu=find(a.getWindow().getDecorView(),v->(title+"，画册选项").contentEquals(String.valueOf(v.getContentDescription())));
                    assertNotNull(menu);assertTrue(menu.performClick());
                });
                boolean chosen=false;long menuDeadline=SystemClock.uptimeMillis()+4200;
                while(!chosen && SystemClock.uptimeMillis()<menuDeadline){
                    android.view.accessibility.AccessibilityNodeInfo window=ins.getUiAutomation().getRootInActiveWindow();
                    if(window!=null)for(android.view.accessibility.AccessibilityNodeInfo node:
                            window.findAccessibilityNodeInfosByText("在封面显示阅读进度")){
                        if(!context.getPackageName().contentEquals(String.valueOf(node.getPackageName())))continue;
                        while(node!=null&&!node.isClickable())node=node.getParent();
                        if(node!=null&&node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)){chosen=true;break;}
                    }
                    if(!chosen)SystemClock.sleep(60);
                }
                assertTrue("画册菜单的进度开关",chosen);
                String albumKey=key;long end=SystemClock.uptimeMillis()+2000;
                while(marks.visible(albumKey)&&SystemClock.uptimeMillis()<end)SystemClock.sleep(30);
                assertFalse(marks.visible(albumKey));assertEquals(1,marks.get(albumKey).position);
            }
        }finally{
            options.setHomeShowLast(priorLast);
            if(adopted)ins.getUiAutomation().dropShellPermissionIdentity();
            if(key!=null){marks.clear(key);marks.setVisible(key,true);}
            for(Uri uri:owned)resolver.delete(uri,null,null);
        }
    }
    private static View find(View v,Predicate<View> test){
        if(test.test(v))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){View r=find(g.getChildAt(i),test);if(r!=null)return r;}}
        return null;
    }
}
