package dev.picbranch;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.*;
import dev.picbranch.index.Index;
import dev.picbranch.ui.GalleryActivity;
import dev.picbranch.ui.UiImageFixture;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ExplorerNavigationTest {
    @Rule public DisplayPrefsRule displayPrefs=new DisplayPrefsRule();
    private final Instrumentation ins=InstrumentationRegistry.getInstrumentation();
    private final Context ctx=ins.getTargetContext();
    private final String key="explorer-fixture."+UUID.randomUUID();

    @Test public void folderAndViewerBackPreserveLocationAndDeepPagesSurviveLayoutSwitch() throws Exception {
        new Prefs(ctx).setGrid("grid");
        byte[] png=UiImageFixture.png(0xff408560,120,80);
        UiImageFixture.install(ctx,key,new AtomicReference<>(png));
        try(Index db=new Index(ctx)){
            db.scan(key,new Source(){
                public String root(){return "opaque-root";}
                public void list(String dir,Sink sink,Cancel cancel) throws IOException{
                    if(dir.equals(root())){
                        sink.accept(new Entry("#q/13","A层","",true,0,0));
                        sink.accept(new Entry("#q/64","B层","",true,0,0));
                        for(int i=0;i<152;i++)sink.accept(file("photo-"+i,String.format(Locale.ROOT,"样片%03d.png",i),png.length));
                    }else sink.accept(file(dir+";photo","同名.png",png.length));
                }
                public InputStream open(String id){throw new UnsupportedOperationException();}
                public void close(){}
            },()->{},()->{});
            try{
                DeviceUi.foreground();
                try(ActivityScenario<ExplorerActivity> screen=ActivityScenario.launch(new Intent(ctx,ExplorerActivity.class)
                        .putExtra("key",key).putExtra("label","测试画册").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
                    await(screen,"根目录与图片",a->recycler(a).getAdapter().getItemCount()==154 && action(a,"B层，文件夹")!=null);
                    screen.onActivity(a->assertTrue(action(a,"B层，文件夹").performClick()));
                    await(screen,"子目录",a->recycler(a).getAdapter().getItemCount()==1 && action(a,"同名.png，图片")!=null);
                    screen.onActivity(a->assertTrue(action(a,"查看画册所有子目录的图片").performClick()));
                    await(screen,"递归平铺全册",a->recycler(a).getAdapter().getItemCount()==154 &&
                            action(a,"样片000.png，图片")!=null);
                    screen.onActivity(ExplorerActivity::onBackPressed);
                    await(screen,"全册返回原子目录",a->recycler(a).getAdapter().getItemCount()==1 && action(a,"同名.png，图片")!=null);
                    Instrumentation.ActivityMonitor monitor=ins.addMonitor(GalleryActivity.class.getName(),null,false);
                    try{
                        screen.onActivity(a->assertTrue(action(a,"同名.png，图片").performClick()));
                        GalleryActivity gallery=(GalleryActivity)ins.waitForMonitorWithTimeout(monitor,6000);
                        assertNotNull(gallery);assertEquals("#q/64;photo",gallery.getIntent().getStringExtra("openId"));
                        assertTrue(gallery.getIntent().getBooleanExtra("fromExplorer",false));
                        long end=SystemClock.uptimeMillis()+7000;boolean[] ready={false};
                        while(SystemClock.uptimeMillis()<end&&!ready[0]){
                            ins.runOnMainSync(()->ready[0]=action(gallery,"显示看图工具")!=null);SystemClock.sleep(40);
                        }
                        assertTrue("从资源管理器点图应沉浸看图",ready[0]);ins.runOnMainSync(gallery::onBackPressed);
                    }finally{ins.removeMonitor(monitor);}
                    await(screen,"返回同一子目录",a->a.hasWindowFocus() && action(a,"同名.png，图片")!=null);
                    screen.recreate();
                    await(screen,"旋转恢复层级",a->action(a,"同名.png，图片")!=null);
                    screen.onActivity(ExplorerActivity::onBackPressed);
                    await(screen,"回到根目录",a->action(a,"A层，文件夹")!=null && recycler(a).getAdapter().getItemCount()==154);
                    screen.onActivity(a->((GridLayoutManager)recycler(a).getLayoutManager()).scrollToPositionWithOffset(122,0));
                    await(screen,"深页缩略图",a->action(a,"样片120.png，图片")!=null);
                    int[] anchor={0};
                    screen.onActivity(a->{anchor[0]=((GridLayoutManager)recycler(a).getLayoutManager()).findFirstVisibleItemPosition();
                        assertTrue(action(a,"切换为文件列表").performClick());});
                    await(screen,"切列表保留首项",a->{
                        RecyclerView r=recycler(a);GridLayoutManager l=(GridLayoutManager)r.getLayoutManager();
                        return "资源管理器列表".contentEquals(r.getContentDescription()) && l.getSpanCount()==1 &&
                           l.findFirstVisibleItemPosition()==anchor[0] && r.findViewHolderForAdapterPosition(anchor[0])!=null;
                    });
                    screen.recreate();
                    await(screen,"重建后保留深页",a->((GridLayoutManager)recycler(a).getLayoutManager()).findFirstVisibleItemPosition()==anchor[0]);
                    assertEquals("albums",new Prefs(ctx).home());
                }
            }finally{db.clear(key);new ReadingProgress(ctx).clear(key);}
        }
    }
    private static Entry file(String id,String name,int size){return new Entry(id,name,"image/png",false,size,7);}
    private static RecyclerView recycler(ExplorerActivity a){return (RecyclerView)find(a.getWindow().getDecorView(),v->v instanceof RecyclerView);}
    private static View action(android.app.Activity a,String label){
        return find(a.getWindow().getDecorView(),v->v.isShown()&&label.contentEquals(String.valueOf(v.getContentDescription())));
    }
    private static View find(View v,Predicate<View> test){
        if(test.test(v))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View result=find(g.getChildAt(i),test);if(result!=null)return result;}}
        return null;
    }
    private static void await(ActivityScenario<ExplorerActivity> screen,String step,Predicate<ExplorerActivity> ready){
        long end=SystemClock.uptimeMillis()+7000;boolean[] ok={false};
        while(SystemClock.uptimeMillis()<end){
            screen.onActivity(a->ok[0]=ready.test(a));if(ok[0])return;SystemClock.sleep(35);
        }fail("未完成 "+step);
    }
}
