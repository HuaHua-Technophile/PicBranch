package dev.picbranch;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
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
        IsolatedRunner ins=(IsolatedRunner)InstrumentationRegistry.getInstrumentation();
        int displayId=ins.requireDisplay();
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
                    View tab=find(a.getWindow().getDecorView(),v->a.getString(R.string.pb_home_custom).equals(v.getContentDescription()));
                    assertNotNull(tab);assertTrue(tab.performClick());
                });
                for(int modeId:new int[]{R.string.pb_home_thumbnails,R.string.pb_home_album_list}){
                    String mode=AppLanguage.text(modeId);
                    Instrumentation.ActivityMonitor explorer=ins.addMonitor(ExplorerActivity.class.getName(),null,false);
                    try {
                    boolean tile=modeId==R.string.pb_home_thumbnails;
                    home.onActivity(a->{
                        View root=a.getWindow().getDecorView();
                        String expected=tile?"albums":"directories";
                        if(!expected.equals(prefs.home())){
                            View toggle=find(root,v->v.isShown() && mode.equals(v.getContentDescription()));
                            assertNotNull(toggle);
                            assertTrue(toggle.performClick());
                        }
                        assertEquals(expected,prefs.home());
                        View grid=a.findViewById(R.id.pb_home_view_toggle);
                        View selected=find(root,v->v.isShown() && mode.equals(v.getContentDescription()));
                        assertNotNull(selected);
                        assertSame(grid.getParent(),selected.getParent());
                        assertTrue(selected.isSelected());
                    });
                    waitUntil("可点击的真实画册或索引条目",()->{
                        boolean[] opened={false};
                        home.onActivity(a->{
                            RecyclerView list=(RecyclerView)find(a.getWindow().getDecorView(),v->
                                    v instanceof RecyclerView&&a.getString(R.string.pb_home_album_list_desc).equals(v.getContentDescription()));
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
                    assertTrue(AlbumEntry.fromShelf(dest.getIntent()));
                    assertFalse(dest.getIntent().hasExtra("openId"));
                    assertEquals("首页未自动恢复图片阅读",0,viewer.getHits());
                    // A shelf launch enters traversal. Verify its real contents before changing scope.
                    awaitExplorer(ins,displayId,dest,mode+" 遍历 192 张图片",decor->{
                        RecyclerView grid=(RecyclerView)find(decor,v->v instanceof RecyclerView list
                                && v.isShown() && list.getAdapter() instanceof ExplorerRows);
                        if(grid==null || grid.hasPendingAdapterUpdates())return false;
                        ExplorerRows rows=(ExplorerRows)grid.getAdapter();
                        if(!decor.findViewById(R.id.pb_explorer_scope).isSelected()
                                || rows.getItemCount()-rows.timeline().headers()!=192)return false;
                        String typeLabel=AppLanguage.text(R.string.pb_explorer_accessibility_separator)
                                +AppLanguage.text(R.string.pb_file_kind_image);
                        if(find(grid,v->v.isShown() && v.isClickable()
                                && String.valueOf(v.getContentDescription()).contains(typeLabel))==null)return false;
                        return decor.findViewById(R.id.pb_explorer_folder_mode).performClick();
                    });
                    awaitExplorer(ins,displayId,dest,mode+" 切回根目录并返回",decor->{
                        if(!decor.findViewById(R.id.pb_explorer_folder_mode).isSelected())return false;
                        String separator=AppLanguage.text(R.string.pb_explorer_accessibility_separator);
                        String label="b"+separator+AppLanguage.text(R.string.pb_file_kind_folder);
                        View folder=find(decor,v->v.isShown() && v.isClickable() &&
                                (label.equals(v.getContentDescription()) ||
                                 String.valueOf(v.getContentDescription()).startsWith(label+separator)));
                        View up=find(decor,v->v.isShown() && AppLanguage.text(R.string.pb_action_back).equals(v.getContentDescription()));
                        return folder!=null && up!=null && up.performClick();
                    });
                    waitUntil(mode+" 返回原首页",()->{
                        boolean[] resumed={false};
                        ins.runOnMainSync(()->resumed[0]=ActivityLifecycleMonitorRegistry.getInstance()
                                .getActivitiesInStage(Stage.RESUMED).contains(origin[0]) && origin[0].hasWindowFocus());
                        return resumed[0];
                    });
                    assertEquals(0,viewer.getHits());
                    assertEquals(last,history.get(key).id);
                    } finally {ins.removeMonitor(explorer);}
                }
            }
        }finally{
            ins.removeMonitor(viewer);
            prefs.setHome(oldMode);
            if(oldMark==null)history.clear(key);
            else history.record(key,oldMark.id,oldMark.position,oldMark.total,oldMark.folder,oldMark.direct);
        }
    }
    private static void awaitExplorer(IsolatedRunner ins,int displayId,Activity dest,String step,Predicate<View> action){
        waitUntil(step,()->{
            boolean[] ok={false};
            ins.runOnMainSync(()->{
                if(!ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).contains(dest)
                        || !dest.hasWindowFocus())return;
                View decor=dest.getWindow().getDecorView();
                assertEquals("dev.picbranch.audit",dest.getPackageName());
                assertEquals(displayId,ins.requireDisplay());
                assertEquals(displayId,decor.getDisplay().getDisplayId());
                if(find(decor,v->v instanceof ExplorerChrome bar && !bar.blocksAlbumTouches())!=null)
                    ok[0]=action.test(decor);
            });
            return ok[0];
        });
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
