package dev.picbranch;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry;
import androidx.test.runner.lifecycle.Stage;
import dev.picbranch.ui.GalleryActivity;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

/** Choose -e library smb|local and prepare the documented 192-photo fixture. */
public class HomeModeTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test public void bothHomeViewsOpenTheSameExplorerEvenWithABookmark() throws Exception {
        Instrumentation ins=InstrumentationRegistry.getInstrumentation();
        String kind=InstrumentationRegistry.getArguments().getString("library","");
        boolean local=kind.equals("local");
        Assume.assumeTrue(local||kind.equals("smb"));
        Context c=ins.getTargetContext();
        App app=App.get(c);
        String key=local?app.sources().addLocal(DocumentsContract.buildTreeDocumentUri(
                "com.android.externalstorage.documents",FixtureGrantTest.ID)):
                app.sources().addSmb("127.0.0.1",18445,"GALLERY","album","","fixture","local-fixture".toCharArray());
        Prefs prefs=new Prefs(c);
        String oldMode=prefs.home();
        ReadingProgress history=new ReadingProgress(c);
        ReadingProgress.Mark oldMark=history.get(key);
        Instrumentation.ActivityMonitor viewer=ins.addMonitor(GalleryActivity.class.getName(),null,false);
        try {
            prefs.setHome("albums");
            app.catalog().refresh(key);
            waitUntil("192 项索引",()->{
                Catalog.State s=app.catalog().state(key);
                return s!=null&&!s.scanning&&s.count==192;
            });
            String last=(local?FixtureGrantTest.ID+"/":"")+"b/同名.jpg";
            int ordinal=app.catalog().position(key,last);
            assertTrue(ordinal>=0);
            history.record(key,last,ordinal,192);
            DeviceUi.foreground();
            try(ActivityScenario<MainActivity> home=ActivityScenario.launch(MainActivity.class)){
                MainActivity[] origin={null};home.onActivity(a->origin[0]=a);
                home.onActivity(a->{
                    View tab=find(a.getWindow().getDecorView(),v->"自定义相册".equals(v.getContentDescription()));
                    assertNotNull(tab);assertTrue(tab.performClick());
                });
                for(String mode:new String[]{"缩略图画册","相册列表"}){
                    Instrumentation.ActivityMonitor explorer=ins.addMonitor(ExplorerActivity.class.getName(),null,false);
                    try {
                    boolean tile=mode.equals("缩略图画册");
                    home.onActivity(a->{
                        View root=a.getWindow().getDecorView();
                        String expected=tile?"albums":"directories";
                        if(!expected.equals(prefs.home())){
                            View toggle=find(root,v->v.isShown() && mode.equals(v.getContentDescription()));
                            assertNotNull(toggle);
                            assertTrue(toggle.performClick());
                        }
                        assertEquals(expected,prefs.home());
                        View compactOrGrid=a.findViewById(R.id.pb_home_view_toggle);
                        CharSequence state=ViewCompat.getStateDescription(compactOrGrid);
                        if(state!=null)assertEquals(mode,state.toString());
                        else {
                            View selected=find(root,v->v.isShown() && mode.equals(v.getContentDescription()));
                            assertNotNull(selected);
                            assertTrue(selected.isSelected());
                        }
                    });
                    waitUntil("可点击的真实画册或索引条目",()->{
                        boolean[] opened={false};
                        home.onActivity(a->{
                            RecyclerView list=(RecyclerView)find(a.getWindow().getDecorView(),v->
                                    v instanceof RecyclerView&&"首页相册".contentEquals(String.valueOf(v.getContentDescription())));
                            if(list==null||!list.isShown())return;
                            int position=((ShelfAlbums)list.getAdapter()).positionOf(key);
                            if(position<0)return;
                            RecyclerView.ViewHolder holder=list.findViewHolderForAdapterPosition(position);
                            if(holder==null){list.scrollToPosition(position);return;}
                            if(holder.getBindingAdapterPosition()!=position || !(holder instanceof ShelfAlbums.AlbumHolder)
                                    || ((ShelfAlbums.AlbumHolder)holder).tiled!=tile)return;
                            View row=holder.itemView;
                            if(!key.equals(row.getTag()))return;
                            if(tile&&find(row,v->v instanceof ImageView&&((ImageView)v).getDrawable()!=null)==null)return;
                            opened[0]=row.performClick();
                        });
                        return opened[0];
                    });
                    Activity dest=ins.waitForMonitorWithTimeout(explorer,8000);
                    assertTrue(mode+" 打开资源管理器",dest instanceof ExplorerActivity);
                    assertEquals(key,dest.getIntent().getStringExtra("key"));
                    assertFalse(dest.getIntent().hasExtra("openId"));
                    assertEquals("首页未自动恢复图片阅读",0,viewer.getHits());
                    waitUntil(mode+" 资源管理器取得焦点并返回",()->{
                        boolean[] returned={false};
                        ins.runOnMainSync(()->{
                            for(Activity current:ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)){
                                if(!(current instanceof ExplorerActivity)||!current.hasWindowFocus()||
                                        !key.equals(current.getIntent().getStringExtra("key"))||current.getTaskId()!=dest.getTaskId())continue;
                                View decor=current.getWindow().getDecorView();
                                View rootEntry=find(decor,v->v.isShown()&&"b，文件夹".equals(v.getContentDescription()));
                                View up=find(decor,v->v.isShown()&&"返回".equals(v.getContentDescription()));
                                if(rootEntry!=null&&up!=null)returned[0]=up.performClick();
                                break;
                            }
                        });return returned[0];
                    });
                    waitUntil(mode+" 返回原首页",()->{
                        boolean[] resumed={false};
                        ins.runOnMainSync(()->resumed[0]=ActivityLifecycleMonitorRegistry.getInstance()
                                .getActivitiesInStage(Stage.RESUMED).contains(origin[0]) && origin[0].hasWindowFocus());
                        return resumed[0];
                    });
                    } finally {ins.removeMonitor(explorer);}
                }
            }
        }finally{
            ins.removeMonitor(viewer);
            prefs.setHome(oldMode);
            if(oldMark==null)history.clear(key);else history.record(key,oldMark.id,oldMark.position,oldMark.total);
        }
    }
    private static View find(View view,Predicate<View> matches) {
        if(matches.test(view))return view;
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++){
                View found=find(group.getChildAt(i),matches);if(found!=null)return found;
            }
        }
        return null;
    }
    private static void waitUntil(String step,BooleanSupplier test){
        long end=SystemClock.uptimeMillis()+16000;
        while(SystemClock.uptimeMillis()<end){if(test.getAsBoolean())return;SystemClock.sleep(50);}
        fail("未完成："+step);
    }
}
