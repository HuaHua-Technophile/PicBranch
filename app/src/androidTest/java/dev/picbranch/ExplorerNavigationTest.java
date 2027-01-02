package dev.picbranch;

import static dev.picbranch.DeviceUi.find;

import android.app.AlertDialog;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.PixelCopy;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.EditorInfo;
import android.view.inspector.WindowInspector;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.Switch;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.core.*;
import dev.picbranch.index.Index;
import dev.picbranch.ui.GalleryActivity;
import dev.picbranch.ui.UiImageFixture;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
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

    @Test public void selectionRestoresByIdentityAndRejectsReplacements()throws Exception{
        byte[] png=UiImageFixture.png(0xff408560,100,80);
        UiImageFixture.install(ctx,key,new AtomicReference<>(png));
        Entry first=file("a","one.png",png.length),second=file("b","two.png",png.length);
        Bundle saved=new Bundle();
        ExplorerSelectionState.save(saved,key,null,"",false,false,List.of(first,second));
        assertNull(ExplorerSelectionState.read(saved,key,null,"changed",false,false));
        var pending=ExplorerSelectionState.read(saved,key,null,"",false,false);
        assertNotNull(pending);
        assertTrue(pending.resolve((id,folder)->id.equals("a")?first:file("b","two.png",png.length+1)).isEmpty());
        assertTrue(pending.resolve((id,folder)->id.equals("a")?first:null).isEmpty());
        Entry replaced=new Entry("b","two.png","image/png",false,png.length,7,null,null,88,-1,-1);
        assertTrue(pending.resolve((id,folder)->id.equals("a")?first:replaced).isEmpty());
        Bundle duplicate=new Bundle();
        ExplorerSelectionState.save(duplicate,key,null,"",false,false,List.of(first,first));
        assertNull(ExplorerSelectionState.read(duplicate,key,null,"",false,false));
        assertEquals(List.of(first,second),pending.resolve((id,folder)->id.equals("a")?first:second));
        try(Index db=new Index(ctx)){
            db.scan(key,new Source(){
                public String root(){return "root";}
                public void list(String path,Sink sink,Cancel cancel)throws IOException{
                    sink.accept(first);sink.accept(second);
                }
                public InputStream open(String id){return new java.io.ByteArrayInputStream(png);}
                public void close(){}
            },()->{},()->{});
            DeviceUi.foreground();
            try(ActivityScenario<ExplorerActivity> screen=ActivityScenario.launch(new Intent(ctx,ExplorerActivity.class)
                    .putExtra("key",key).putExtra("label","Atlas").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
                await(screen,"selection fixture",a->action(a,"one.png")!=null && action(a,"two.png")!=null);
                screen.onActivity(a->assertTrue(action(a,"two.png").performLongClick()));
                await(screen,"checked before recreation",a->action(a,"two.png").createAccessibilityNodeInfo().isChecked());
                screen.recreate();
                await(screen,"checked after recreation",a->action(a,"two.png")!=null
                        && action(a,"two.png").createAccessibilityNodeInfo().isChecked());
                screen.onActivity(a->{
                    assertFalse(action(a,"one.png").createAccessibilityNodeInfo().isChecked());
                    a.onBackPressed();
                    assertFalse(action(a,"two.png").createAccessibilityNodeInfo().isCheckable());
                });
            }finally{db.clear(key);}
        }
    }

    @Test public void fileOperationResultIsDeliveredOnlyToTheCurrentScreen() throws Exception {
        ExplorerMutation request=new ExplorerMutation(ctx);
        Entry missing=file("missing","未建立索引.png",0);
        AtomicInteger obsoleteCalls=new AtomicInteger();
        AtomicReference<ExplorerMutation.Result> received=new AtomicReference<>();
        CountDownLatch delivered=new CountDownLatch(1);
        ins.runOnMainSync(()->{
            request.receiver(result->obsoleteCalls.incrementAndGet());
            request.submit(key,missing,null,false);
            assertTrue(request.busy());
            assertSame(missing,request.deleting());
            request.receiver(null);
        });
        ins.runOnMainSync(()->request.receiver(result->{
            assertNull(request.deleting());
            received.set(result);
            delivered.countDown();
        }));
        assertTrue("界面重建后收到原操作结果",delivered.await(5,TimeUnit.SECONDS));
        assertEquals(0,obsoleteCalls.get());
        assertEquals("missing",received.get().entry().id);
        assertNull(received.get().consent());
        assertNull("失败的删除不会回报成功项目",received.get().deleted());
        assertNotNull(received.get().error());
        ins.runOnMainSync(()->{
            assertFalse(request.busy());
            request.receiver(result->obsoleteCalls.incrementAndGet());
            assertEquals("操作结果至多交付一次",0,obsoleteCalls.get());
            request.receiver(null);
        });
    }

    @Test public void customTimelineFollowsSubtreeAndKeepsHeadersOutOfMediaPositions() throws Exception {
        Prefs prefs=new Prefs(ctx);
        prefs.setCustomTimeline(true);
        prefs.setExplorerGrid("grid");
        new AlbumPresentation(ctx).sort(key,BrowseOrder.MODIFIED,false);
        byte[] png=UiImageFixture.png(0xff408560,120,80);
        UiImageFixture.install(ctx,key,new AtomicReference<>(png));
        long first=1700000000000L,last=first+3*86400000L;
        try(Index db=new Index(ctx)){
            db.scan(key,new Source(){
                public String root(){return "root";}
                public void list(String dir,Sink sink,Cancel cancel) throws IOException{
                    if(dir.equals(root())){
                        sink.accept(new Entry("branch","Branch","",true,0,0));
                        sink.accept(file("outside","outside.png",png.length));
                    }else if(dir.equals("branch")){
                        sink.accept(new Entry("nested","Nested","",true,0,0));
                        sink.accept(new Entry("a","a.png","image/png",false,png.length,first));
                        sink.accept(new Entry("b","b.png","image/png",false,png.length,first));
                    }else sink.accept(new Entry("c","c.png","image/png",false,png.length,last));
                }
                public InputStream open(String id){return new java.io.ByteArrayInputStream(png);}
                public void close(){}
            },()->{},()->{});
            try{
                PhotoTimeline filtered=App.get(ctx).catalog().timeline(key,"branch",false,BrowseOrder.MODIFIED,false,"c.png",null);
                assertEquals(1,filtered.count);
                assertEquals(last,filtered.date(0));
                DeviceUi.foreground();
                try(ActivityScenario<ExplorerActivity> screen=ActivityScenario.launch(new Intent(ctx,ExplorerActivity.class)
                        .putExtra("key",key).putExtra("label","Atlas").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
                    await(screen,"目录模式不插日期标题",a->recycler(a).getAdapter().getItemCount()==2 && action(a,"Branch")!=null);
                    screen.onActivity(a->assertTrue(action(a,"Branch").performClick()));
                    await(screen,"进入子目录",a->action(a,"Nested")!=null);
                    screen.onActivity(a->assertTrue(a.findViewById(R.id.pb_explorer_scope).performClick()));
                    Predicate<ExplorerActivity> grouped=a->{
                        RecyclerView list=recycler(a);
                        var days=((ExplorerRows)list.getAdapter()).timeline();
                        return list.getAdapter().getItemCount()==5 && days.count==3 && days.headers()==2
                                && days.header(0) && days.header(3) && days.date(0)==first && days.date(3)==last
                                && days.media(4)==2 && action(a,"outside.png")==null && action(a,"a.png")!=null;
                    };
                    await(screen,"按修改时间分两天显示本目录和下级三张图",grouped);
                    screen.onActivity(a->{
                        RecyclerView list=recycler(a);
                        View title=list.findViewHolderForAdapterPosition(0).itemView;
                        assertTrue(ViewCompat.isAccessibilityHeading(title));
                        assertTrue(title.isClickable());
                        assertTrue(title.getContentDescription().toString().contains(a.getString(R.string.pb_group_select)));
                        assertEquals(((GridLayoutManager)list.getLayoutManager()).getSpanCount(),
                                ((GridLayoutManager.LayoutParams)title.getLayoutParams()).getSpanSize());
                        assertTrue(a.findViewById(R.id.pb_explorer_list_mode).performClick());
                    });
                    await(screen,"详情列表保留分组",a->grouped.test(a) && ((GridLayoutManager)recycler(a).getLayoutManager()).getSpanCount()==1);
                    screen.recreate();
                    await(screen,"重建保留当前范围和日期",grouped);
                    screen.onActivity(ExplorerActivity::onBackPressed);
                    await(screen,"返回目录后移除日期标题",a->action(a,"Nested")!=null && recycler(a).getAdapter().getItemCount()==3);
                }
            }finally{
                db.clear(key);
                ctx.getSharedPreferences("album-presentation",Context.MODE_PRIVATE).edit()
                        .remove("order."+key).remove("desc."+key).apply();
            }
        }
    }

    @Test public void folderAndViewerBackPreserveLocationAndDeepPagesSurviveLayoutSwitch() throws Exception {
        Prefs prefs=new Prefs(ctx);
        prefs.setGrid("list");
        assertEquals("升级前继承已有视图", "list",prefs.explorerGrid());
        prefs.setExplorerGrid("grid");
        byte[] png=UiImageFixture.png(0xff408560,120,80);
        String branch="#q/64",child="#q/72";
        UiImageFixture.install(ctx,key,new AtomicReference<>(png));
        try(Index db=new Index(ctx)){
            db.scan(key,new Source(){
                public String root(){return "opaque-root";}
                public void list(String dir,Sink sink,Cancel cancel) throws IOException{
                    if(dir.equals(root())){
                        sink.accept(new Entry("#q/13","A层","",true,0,0));
                        sink.accept(new Entry(branch,"B层","",true,0,0));
                        sink.accept(new Entry("root-note","00-索引说明.txt","text/plain",false,32,8));
                        for(int i=0;i<152;i++)sink.accept(file("photo-"+i,String.format(Locale.ROOT,"样片%03d.png",i),png.length));
                    }else if(dir.equals(child)){
                        sink.accept(file(child+";photo","下级.png",png.length));
                    }else{
                        if(dir.equals(branch))sink.accept(new Entry(child,"下级","",true,0,0));
                        sink.accept(file(dir+";photo","同名.png",png.length));
                    }
                }
                public InputStream open(String id){throw new UnsupportedOperationException();}
                public void close(){}
            },()->{},()->{});
            try{
                DeviceUi.foreground();
                try(ActivityScenario<ExplorerActivity> screen=ActivityScenario.launch(new Intent(ctx,ExplorerActivity.class)
                        .putExtra("key",key).putExtra("label","测试画册").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
                    await(screen,"根目录与图片",a->recycler(a).getAdapter().getItemCount()==155 && action(a,"B层，文件夹")!=null);
                    await(screen,"首行初始位于悬浮栏下方",a->firstRowBelowChrome(a,true));
                    screen.onActivity(a->{
                        RecyclerView list=recycler(a);
                        ExplorerChrome chrome=chrome(a);
                        assertTraversalAction(a,"查看整册的图片","按文件夹",false);
                        View scope=a.findViewById(R.id.pb_explorer_scope);
                        View folders=a.findViewById(R.id.pb_explorer_folder_mode);
                        View back=action(a,"返回"),search=action(a,"搜索");
                        assertNotNull(back);assertNotNull(search);
                        View scopeGroup=(View)scope.getParent();
                        ViewGroup toolbar=(ViewGroup)scopeGroup.getParent();
                        assertSame(toolbar,back.getParent());assertSame(toolbar,search.getParent());
                        View grid=a.findViewById(R.id.pb_explorer_grid_mode),details=a.findViewById(R.id.pb_explorer_list_mode);
                        assertViewPair(chrome,grid,details);
                        assertViewPair(chrome,folders,scope);
                        assertNull("范围状态只用顶栏图标呈现",find(chrome,v->v.isShown() && v instanceof TextView text &&
                                Set.of("按文件夹","遍历图片","遍历媒体").contains(text.getText().toString())));
                        assertNotSame("玻璃与文件独立叠放",chrome.getParent(),list.getParent());
                        assertFalse("滚动时允许内容进入顶栏背后",list.getClipToPadding());
                        list.scrollBy(0,toDp(list,24));
                    });
                    await(screen,"滚动时首行进入悬浮栏后方",a->firstRowBelowChrome(a,false));
                    screen.onActivity(a->((GridLayoutManager)recycler(a).getLayoutManager()).scrollToPositionWithOffset(0,0));
                    await(screen,"回到顶部时保留首行间距",a->firstRowBelowChrome(a,true));
                    screen.onActivity(a->assertTrue(ViewCompat.isAccessibilityHeading(action(a,"当前位置，测试画册"))));
                    screen.onActivity(a->assertTrue(action(a,"B层，文件夹").performClick()));
                    await(screen,"子目录",a->recycler(a).getAdapter().getItemCount()==2 &&
                            action(a,"同名.png，图片")!=null && action(a,"下级，文件夹")!=null);
                    screen.onActivity(a->{
                        assertTraversalAction(a,"查看此文件夹及其子文件夹的图片","按文件夹",false);
                        View scope=a.findViewById(R.id.pb_explorer_scope);
                        View scopeGroup=(View)scope.getParent();
                        ViewGroup toolbar=(ViewGroup)scopeGroup.getParent();
                        View viewport=(View)chrome(a).getParent();
                        int width=View.MeasureSpec.makeMeasureSpec(viewport.getWidth(),View.MeasureSpec.EXACTLY);
                        int previousHeight=viewport.getHeight();
                        assertTrue(action(a,"搜索").performClick());
                        // Use the same measured space that a short split window or landscape IME leaves.
                        int verticalInsets=viewport.getPaddingTop()+viewport.getPaddingBottom();
                        viewport.measure(width,View.MeasureSpec.makeMeasureSpec(verticalInsets+toDp(viewport,200),View.MeasureSpec.EXACTLY));
                        assertNotNull("搜索框和退出始终可达",action(a,"关闭搜索"));
                        assertNull(action(a,"当前位置，B层"));
                        assertNull(action(a,"查看此文件夹及其子文件夹的图片"));
                        assertNull(action(a,"按文件夹"));
                        viewport.measure(width,View.MeasureSpec.makeMeasureSpec(
                                Math.max(previousHeight,verticalInsets+toDp(viewport,300)),View.MeasureSpec.EXACTLY));
                        assertNotNull("恢复空间后路径重新显示",action(a,"当前位置，B层"));
                        assertSame("搜索复用同一个范围组",scope,action(a,"查看此文件夹及其子文件夹的图片"));
                        assertNotSame(toolbar,scopeGroup.getParent());
                        a.onBackPressed();
                        assertSame(toolbar,scopeGroup.getParent());
                        viewport.requestLayout();
                    });
                    await(screen,"收起搜索后保留原有子目录",a->action(a,"搜索")!=null && action(a,"同名.png，图片")!=null);
                    openAndCheckScope(screen,"同名.png，图片",branch+";photo",branch,true,1);
                    await(screen,"从普通看图返回原文件夹",a->a.hasWindowFocus() && action(a,"下级，文件夹")!=null);
                    screen.onActivity(a->assertTrue(action(a,"下级，文件夹").performClick()));
                    await(screen,"路径包含真实层级",a->action(a,"当前位置，下级")!=null &&
                            action(a,"返回 B层")!=null && action(a,"返回 测试画册")!=null &&
                            action(a,"下级.png，图片")!=null);
                    screen.onActivity(a->{
                        View current=action(a,"当前位置，下级");
                        assertFalse("当前路径项只显示文字",current.isClickable());
                        assertTrue(ViewCompat.isAccessibilityHeading(current));
                    });
                    screen.onActivity(a->assertTrue(action(a,"返回 B层").performClick()));
                    await(screen,"面包屑跳回祖先",a->action(a,"当前位置，B层")!=null && action(a,"下级，文件夹")!=null);
                    screen.onActivity(a->assertTrue(action(a,"查看此文件夹及其子文件夹的图片").performClick()));
                    await(screen,"递归平铺当前子目录",a->recycler(a).getAdapter().getItemCount()==2 &&
                            action(a,"当前位置，B层")!=null && action(a,"返回文件夹展示")!=null &&
                            action(a,"同名.png，图片，位置：当前文件夹")!=null &&
                            action(a,"下级.png，图片，位置：下级")!=null &&
                            action(a,"样片000.png，图片")==null && action(a,"下级，文件夹")==null);
                    screen.onActivity(a->assertTraversalAction(a,"返回文件夹展示","遍历图片",true));
                    openAndCheckScope(screen,"同名.png，图片，位置：当前文件夹",branch+";photo",branch,false,2);
                    await(screen,"返回同一平铺子目录",a->a.hasWindowFocus() && action(a,"下级.png，图片")!=null);
                    screen.recreate();
                    await(screen,"重建时恢复同一真实路径和遍历模式",a->action(a,"当前位置，B层")!=null &&
                            action(a,"返回文件夹展示")!=null && action(a,"下级.png，图片，位置：下级")!=null);
                    screen.onActivity(a->{
                        assertTraversalAction(a,"返回文件夹展示","遍历图片",true);
                        assertTrue(action(a,"返回文件夹展示").performClick());
                    });
                    await(screen,"平铺返回原子目录",a->action(a,"下级，文件夹")!=null && action(a,"同名.png，图片")!=null);
                    screen.onActivity(a->assertTraversalAction(a,"查看此文件夹及其子文件夹的图片","按文件夹",false));
                    screen.onActivity(a->assertTrue(action(a,"返回 测试画册").performClick()));
                    await(screen,"回到根目录",a->action(a,"A层，文件夹")!=null && recycler(a).getAdapter().getItemCount()==155);
                    screen.onActivity(a->assertFalse(action(a,"当前位置，测试画册").isClickable()));
                    screen.onActivity(a->assertTrue(action(a,"查看整册的图片").performClick()));
                    await(screen,"根目录平铺全册",a->recycler(a).getAdapter().getItemCount()==155 &&
                            action(a,"样片000.png，图片")!=null && action(a,"A层，文件夹")==null);
                    screen.onActivity(ExplorerActivity::onBackPressed);
                    await(screen,"全册平铺返回根目录并完成布局",a->{
                        RecyclerView r=recycler(a);
                        Catalog.State state=App.get(a).catalog().state(key);
                        return r.getAdapter().getItemCount()==155 && action(a,"A层，文件夹")!=null &&
                                !r.hasPendingAdapterUpdates() && !r.isLayoutRequested() && state!=null && !state.scanning;
                    });
                    AlbumPresentation presentation=new AlbumPresentation(ctx);
                    BrowseOrder order=presentation.order(key);
                    boolean descending=presentation.descending(key);
                    int deepPosition=db.explorerPosition(key,null,false,false,order,descending,"photo-120",false);
                    assertTrue("测试项位于首页之后",deepPosition>=64);
                    assertEquals("混合目录包含额外普通文件",db.browsePosition(key,null,false,order,descending,
                            "photo-120",false)+1,deepPosition);
                    assertEquals("全文件排名与分页返回同一图片","photo-120",
                            db.explorerPage(key,null,false,false,order,descending,deepPosition,1).get(0).id);
                    scrollToVisiblePage(screen,deepPosition);
                    await(screen,"深页缩略图",a->{
                        RecyclerView.ViewHolder holder=recycler(a).findViewHolderForAdapterPosition(deepPosition);
                        return holder!=null && String.valueOf(holder.itemView.getContentDescription()).startsWith("样片120.png，图片");
                    });
                    int[] anchor={0};
                    screen.onActivity(a->{
                        anchor[0]=firstVisible(a);
                        assertTrue(action(a,"搜索").performClick());
                        a.<EditText>findViewById(R.id.pb_search_input).setText("样片120");
                    });
                    await(screen,"从深页查找时使用独立结果列表",a->recycler(a).getAdapter().getItemCount()==1 &&
                            action(a,"样片120.png，图片")!=null);
                    screen.onActivity(ExplorerActivity::onBackPressed);
                    await(screen,"关闭搜索后保留原深页",a->firstVisible(a)==anchor[0] &&
                            action(a,"样片120.png，图片")!=null && action(a,"搜索")!=null);
                    screen.onActivity(a->assertTrue(action(a,"查看整册的图片").performClick()));
                    await(screen,"切换遍历后使用该模式自己的位置",a->action(a,"返回文件夹展示")!=null &&
                            firstVisible(a)==0 && recycler(a).getAdapter().getItemCount()==155);
                    screen.onActivity(a->assertTrue(action(a,"返回文件夹展示").performClick()));
                    await(screen,"切回文件夹后恢复深页",a->firstVisible(a)==anchor[0] && action(a,"样片120.png，图片")!=null);
                    screen.onActivity(a->assertTrue(action(a,"切换为文件列表").performClick()));
                    await(screen,"切列表保留首项",a->{
                        RecyclerView r=recycler(a);GridLayoutManager l=(GridLayoutManager)r.getLayoutManager();
                        return "资源管理器列表".contentEquals(r.getContentDescription()) && l.getSpanCount()==1 &&
                           l.findFirstVisibleItemPosition()==anchor[0] && r.findViewHolderForAdapterPosition(anchor[0])!=null;
                    });
                    screen.recreate();
                    await(screen,"重建后保留深页",a->((GridLayoutManager)recycler(a).getLayoutManager()).findFirstVisibleItemPosition()==anchor[0]);
                    assertEquals("albums",prefs.home());
                    assertEquals("二级切换视图不改查看器偏好","list",prefs.grid());
                    runExplorerCommand(screen,"切换为缩略图");
                    assertEquals("grid",prefs.explorerGrid());
                    assertEquals("list",prefs.grid());
                }
            }finally{db.clear(key);new ReadingProgress(ctx).clear(key);}
        }
    }

    @Test public void traversalActionIsHiddenInSystemAlbumsAndCoverSelection()throws Exception{
        DeviceUi.foreground();
        String album="external_primary\u0000-1\u0000DCIM/"+key+"/";
        String mediaKey="media."+Base64.getUrlEncoder().withoutPadding().encodeToString(album.getBytes(StandardCharsets.UTF_8));
        try(Index db=new Index(ctx)){
            try{
                for(boolean pickingCover:new boolean[]{false,true}){
                    Intent intent=new Intent(ctx,ExplorerActivity.class).putExtra("key",pickingCover?key:mediaKey)
                            .putExtra("label","样片").putExtra(AlbumPresentation.PICK_COVER,pickingCover)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try(ActivityScenario<ExplorerActivity> screen=ActivityScenario.launch(intent)){
                        await(screen,"专用相册顶栏完成布局",a->chrome(a)!=null && chrome(a).isLaidOut());
                        screen.onActivity(a->{
                            View scope=a.findViewById(R.id.pb_explorer_scope);
                            assertNotNull(scope);
                            assertEquals(View.GONE,((View)scope.getParent()).getVisibility());
                            assertFalse(a.findViewById(R.id.pb_explorer_folder_mode).isShown());
                            assertTrue(a.findViewById(R.id.pb_explorer_grid_mode).isShown());
                            assertNotNull(action(a,"搜索"));
                        });
                    }
                }
            }finally{
                App.get(ctx).catalog().cancel(mediaKey);
                App.get(ctx).catalog().cancel(key);
                db.clear(mediaKey);
                db.clear(key);
            }
        }
    }
    private static void scrollToVisiblePage(ActivityScenario<ExplorerActivity> screen,int target){
        boolean[] reached={false};
        // Each scroll must advance the viewport. Bound the number of steps by the maximum row count.
        for(int step=0;step<=target && !reached[0];step++){
            screen.onActivity(a->{
                RecyclerView list=recycler(a);
                GridLayoutManager layout=(GridLayoutManager)list.getLayoutManager();
                int first=layout.findFirstVisibleItemPosition(),last=layout.findLastVisibleItemPosition();
                assertTrue("滚动前位置已布局",first>=0 && last>=first);
                if(last>=target){assertTrue("深页目标仍在当前视口",first<=target);reached[0]=true;return;}
                View row=layout.findViewByPosition(first);
                assertNotNull(row);
                int remainingRows=(target-last+layout.getSpanCount()-1)/layout.getSpanCount();
                int distance=Math.min(list.getHeight()/2,layout.getDecoratedMeasuredHeight(row)*remainingRows);
                assertTrue("滚动距离为正",distance>0);
                list.scrollBy(0,distance);
                assertTrue("列表实际向深页滚动",layout.findLastVisibleItemPosition()>last);
            });
        }
        assertTrue("实际滚动到分页目标",reached[0]);
    }
    @Test public void legacyDisplayDraftRestoresBothLayoutsWithoutSaving() throws IOException {
        ExplorerDisplay display=new ExplorerDisplay(ctx);
        ExplorerDisplay.FieldLayout priorGrid=display.fieldLayout(true),priorList=display.fieldLayout(false);
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
            screen.onActivity(activity->{
                Bundle legacy=new Bundle();
                legacy.putBoolean("grid",false);
                legacy.putBoolean("modeChosen",true);
                String[] storedFields={"EXTENSION","TAKEN"};
                String storedOrder="TAKEN,NAME,SIZE";
                legacy.putStringArray("fields",storedFields);
                legacy.putString("order",storedOrder);
                ExplorerDisplayOptions.Session session=ExplorerDisplayOptions.edit(activity,true,null,true,legacy);
                Bundle restored=session.saveIfOpen();
                assertNotNull(restored);
                assertFalse(restored.getBoolean("grid"));
                assertArrayEquals(storedFields,restored.getStringArray("gridFields"));
                assertArrayEquals(storedFields,restored.getStringArray("listFields"));
                String order=DisplayFieldOrder.encode(DisplayFieldOrder.decode(ExplorerDisplay.DEFAULT_FIELD_ORDER,storedOrder));
                assertEquals(order,restored.getString("gridOrder"));
                assertEquals(order,restored.getString("listOrder"));
                assertTrue(session.dialog().getButton(AlertDialog.BUTTON_NEGATIVE).performClick());
                assertEquals(priorGrid,display.fieldLayout(true));
                assertEquals(priorList,display.fieldLayout(false));
            });
        }
    }

    @SdkSuppress(minSdkVersion=29)
    @Test public void directoryShowsFilesWhileVideoTraversalAndMetadataAreOptional() throws Exception {
        ExplorerDisplay display=new ExplorerDisplay(ctx);
        ExplorerDisplay.FieldLayout priorGrid=display.fieldLayout(true),priorList=display.fieldLayout(false);
        DisplayFonts priorFonts=display.fonts();
        int priorColumns=display.thumbnailColumns();
        DisplayDensity priorDensity=display.density();
        ThumbnailRatio priorRatio=display.thumbnailRatio();
        boolean priorVideos=display.includeVideos();
        boolean priorOverlay=display.thumbnailOverlay();
        ThumbnailSpacing priorSpacing=display.savedSpacing();
        int priorTitleLines=display.thumbnailTitleLines();
        List<ExplorerDisplay.Field> detailOrder=DisplayFieldOrder.decode(ExplorerDisplay.DEFAULT_FIELD_ORDER,
                "MODIFIED,LOCATION,NAME");
        List<ExplorerDisplay.Field> thumbnailOrder=DisplayFieldOrder.decode(ExplorerDisplay.DEFAULT_FIELD_ORDER,
                "LOCATION,MODIFIED,NAME");
        String sub="slice";
        byte[] png=UiImageFixture.png(0xff408560,120,80);
        UiImageFixture.install(ctx,key,new AtomicReference<>(png));
        new Prefs(ctx).setExplorerGrid("list");
        Set<ExplorerDisplay.Field> activeFields=Set.of(ExplorerDisplay.Field.NAME,ExplorerDisplay.Field.EXTENSION,
                ExplorerDisplay.Field.MODIFIED,ExplorerDisplay.Field.CREATED,ExplorerDisplay.Field.TAKEN,ExplorerDisplay.Field.LOCATION);
        var textSize=new DisplayFonts.Size(18,14);
        display.save(new ExplorerDisplay.FieldLayout(activeFields,thumbnailOrder),
                new ExplorerDisplay.FieldLayout(activeFields,detailOrder),new DisplayFonts(textSize,textSize),
                false,3,DisplayDensity.STANDARD,ThumbnailRatio.SQUARE,true,null,1);
        try(Index db=new Index(ctx)){
            db.scan(key,new Source(){
                @Override public String root(){return "root";}
                @Override public void list(String dir,Sink sink,Cancel cancel) throws IOException{
                    if(dir.equals(root())){
                        sink.accept(new Entry(sub,"子目录","",true,-1,-1));
                        sink.accept(file("root-photo","风景.png",png.length));
                        sink.accept(new Entry("note","说明.txt","text/plain",false,200,1_740_247_200_000L));
                        sink.accept(new Entry("movie","短片.mp4","video/mp4",false,300,1_740_247_200_000L));
                    }else sink.accept(new Entry("clip","深层.mp4","video/mp4",false,500,1_740_247_200_000L));
                }
                @Override public InputStream open(String id){throw new UnsupportedOperationException();}
                @Override public void close(){}
            },()->{},()->{});
            try{
                DeviceUi.foreground();
                try(ActivityScenario<ExplorerActivity> screen=ActivityScenario.launch(new Intent(ctx,ExplorerActivity.class)
                        .putExtra("key",key).putExtra("label","混合样片").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
                    await(screen,"目录列出实际普通文件、视频和图片",a->recycler(a).getAdapter().getItemCount()==4 &&
                            action(a,"说明.txt，文本文档")!=null && action(a,"短片.mp4，视频")!=null &&
                            action(a,"风景.png，图片")!=null && action(a,"子目录，文件夹")!=null);
                    screen.onActivity(a->{
                        View note=action(a,"说明.txt，文本文档");
                        String description=String.valueOf(note.getContentDescription());
                        assertTrue(description.contains("，修改 "));
                        assertFalse(description.contains(".txt · 修改 "));
                        assertFalse(description.contains("创建 "));
                        assertFalse(description.contains("拍摄 "));
                        TextView name=(TextView)find(note,v->v instanceof TextView text && "说明.txt".contentEquals(text.getText()));
                        assertNotNull(name);
                        assertNull(fileLabel(note,"文本文档"));
                        assertTrue(metadataBeforeName(note,name,1_740_247_200_000L,false));
                        assertEquals(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,18,a.getResources().getDisplayMetrics()),
                                name.getTextSize(),.5f);
                        assertTrue(note.performClick());
                    });
                    await(screen,"普通文件打开信息面板",a->dialogText("文件详情")!=null && dialogText("关闭")!=null);
                    screen.onActivity(a->assertTrue(dialogText("关闭").performClick()));
                    screen.onActivity(a->assertTrue(action(a,"查看整册的图片").performClick()));
                    await(screen,"默认遍历仅列图片",a->recycler(a).getAdapter().getItemCount()==1 &&
                            action(a,"风景.png，图片")!=null && action(a,"短片.mp4，视频")==null && action(a,"说明.txt，文本文档")==null);
                    runExplorerCommand(screen,"显示设置");
                    moveFieldUp(screen,"所在目录");
                    screen.onActivity(a->assertTrue(dialogText("取消").performClick()));
                    await(screen,"取消字段排序",a->dialogText("应用")==null);
                    assertEquals(detailOrder,display.fieldOrder(false));
                    assertEquals(thumbnailOrder,display.fieldOrder(true));
                    runExplorerCommand(screen,"显示设置");
                    await(screen,"遍历显示设置可编辑",a->dialogText("画册显示视频") instanceof Switch &&
                            dialogText("应用")!=null && dialogText("紧凑")!=null);
                    moveFieldUp(screen,"所在目录");
                    screen.onActivity(a->{
                        Switch videos=(Switch)dialogText("画册显示视频");
                        assertFalse(videos.isChecked());videos.setChecked(true);
                        var density=(android.widget.RadioButton)dialogText("紧凑");
                        density.performClick();
                        assertTrue("选中紧凑详情密度",density.isChecked());
                        assertNull(dialogText("4 列"));
                        displayMode("缩略图");
                    });
                    await(screen,"缩略图选项已装载",a->dialogText("4 列") instanceof android.widget.RadioButton);
                    screen.onActivity(a->{
                        var columns=(android.widget.RadioButton)dialogText("4 列");
                        columns.performClick();
                        assertTrue("选中四列缩略图",columns.isChecked());
                        var ratio=(android.widget.RadioButton)dialogText("3:4");
                        ratio.performClick();
                        assertTrue("选中 3:4",ratio.isChecked());
                        displayMode("详细信息");
                    });
                    await(screen,"回到列表密度选项",a->dialogText("紧凑") instanceof android.widget.RadioButton);
                    screen.recreate();
                    await(screen,"重建恢复未提交的资源管理器显示草稿",a->dialogText("紧凑") instanceof android.widget.RadioButton option
                            && option.isChecked() && dialogText("画册显示视频") instanceof Switch videos && videos.isChecked());
                    assertFalse("重建不会自动发布草稿",display.includeVideos());
                    assertEquals(detailOrder,display.fieldOrder(false));
                    assertEquals(thumbnailOrder,display.fieldOrder(true));
                    screen.onActivity(a->assertTrue(dialogText("应用").performClick()));
                    await(screen,"开启后同一范围混显视频",a->recycler(a).getAdapter().getItemCount()==3 &&
                            action(a,"返回文件夹展示")!=null && action(a,"短片.mp4，视频，位置：当前文件夹")!=null &&
                            action(a,"深层.mp4，视频，位置：子目录")!=null && action(a,"说明.txt，文本文档")==null);
                    assertEquals(ExplorerDisplay.Field.LOCATION,display.fieldOrder(false).get(0));
                    assertEquals(thumbnailOrder,display.fieldOrder(true));
                    screen.onActivity(a->{
                        assertTraversalAction(a,"返回文件夹展示","遍历媒体",true);
                        View video=action(a,"深层.mp4，视频，位置：子目录");
                        assertNotNull("路径按保存顺序插入图文详情",find(video,v->v instanceof TextView text &&
                                text.getText().toString().startsWith("子目录 · 修改 ")));
                    });
                    screen.onActivity(a->assertTrue(action(a,"返回文件夹展示").performClick()));
                    await(screen,"返回目录仍可浏览普通文件",a->recycler(a).getAdapter().getItemCount()==4 &&
                            action(a,"说明.txt，文本文档")!=null);
                    screen.onActivity(a->assertTraversalAction(a,"查看整册的图片和视频","按文件夹",false));
                    await(screen,"紧凑详情列表已完成布局",a->{
                        View tile=action(a,"说明.txt，文本文档"),photo=action(a,"风景.png，图片");
                        return tile!=null && photo!=null && photo.isLaidOut() && tile.isLaidOut()
                                && !recycler(a).isLayoutRequested() && !recycler(a).hasPendingAdapterUpdates();
                    });
                    screen.onActivity(a->{
                        View tile=action(a,"说明.txt，文本文档");
                        View photo=action(a,"风景.png，图片");
                        assertNotNull(tile);assertNotNull(photo);
                        View thumb=find(photo,v->v instanceof ListRowThumbnail);
                        View descriptions=find(photo,v->v instanceof ExplorerCaption);
                        // Row actions now live in the selection toolbar. The whole tile is the target.
                        boolean selectable=photo.isClickable() && photo.isLongClickable()
                                && photo.createAccessibilityNodeInfo().getActionList().stream().anyMatch(op->
                                op.getId()==AccessibilityNodeInfo.ACTION_LONG_CLICK &&
                                AppLanguage.text(R.string.pb_action_multiselect).contentEquals(String.valueOf(op.getLabel())));
                        ImageView icon=(ImageView)find(tile,v->v instanceof ImageView && !(v instanceof ImageButton));
                        TextView name=fileLabel(tile,"说明.txt");
                        int square=toDp(tile,DisplayDensity.COMPACT.squareDp);
                        assertEquals(DisplayDensity.COMPACT,display.density());
                        assertNotNull(thumb);assertNotNull(descriptions);
                        assertEquals("紧凑缩略图宽度",square,thumb.getWidth());
                        assertEquals("缩略图与内容同高",Math.max(square,descriptions.getHeight()),thumb.getHeight());
                        assertEquals(0,thumb.getLeft());assertEquals(0,thumb.getTop());
                        assertEquals(photo.getHeight(),thumb.getBottom());
                        assertTrue("整行可长按选择",selectable);
                        assertTrue(photo.getHeight()>=toDp(tile,48));
                        assertNotNull(icon);assertEquals(ImageView.ScaleType.CENTER_INSIDE,icon.getScaleType());
                        assertNotNull(name);
                        assertEquals("紧凑文件名 17sp",TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,17,
                                name.getResources().getDisplayMetrics()),name.getTextSize(),.5f);
                        assertEquals("标签间隔跟随界面间距",UiSpacing.pxFor(a,DisplayDensity.COMPACT.labelGapDp),
                                ((View)name.getParent()).getPaddingStart());
                    });
                    runExplorerCommand(screen,"显示设置");
                    await(screen,"从设置切换实际视图",a->dialogText("缩略图") instanceof android.widget.RadioButton);
                    screen.onActivity(a->{displayMode("缩略图");assertTrue(dialogText("应用").performClick());});
                    await(screen,"四列缩略图按 3:4 显示",a->((GridLayoutManager)recycler(a).getLayoutManager()).getSpanCount()==4
                            && hasThumbnailRatio(a,ThumbnailRatio.CLASSIC) && gridStyle(a,"风景.png",ThumbnailSpacing.NONE,16));
                    screen.onActivity(a->{
                        View video=action(a,"短片.mp4，视频"),photo=action(a,"风景.png，图片");
                        TextView badge=fileLabel(video,"视频");
                        assertNotNull(badge);
                        assertTrue(badge.isShown());
                        var params=(FrameLayout.LayoutParams)badge.getLayoutParams();
                        assertEquals(android.view.Gravity.TOP|android.view.Gravity.END,params.gravity);
                        assertTrue(video.performLongClick());
                        assertEquals(android.view.Gravity.TOP|android.view.Gravity.START,params.gravity);
                        assertTrue(video.createAccessibilityNodeInfo().isChecked());
                        assertTrue(a.findViewById(R.id.pb_selection_exit).performClick());
                        assertEquals(android.view.Gravity.TOP|android.view.Gravity.END,params.gravity);
                        assertNull(fileLabel(photo,"视频"));
                    });
                    runExplorerCommand(screen,"显示设置");
                    await(screen,"可调整缩略图比例",a->dialogText("2:3")!=null && dialogText("应用")!=null);
                    screen.onActivity(a->{
                        var ratio=(android.widget.RadioButton)dialogText("2:3");
                        ratio.performClick();
                        assertTrue("选中 2:3",ratio.isChecked());
                        displayMode("详细信息");
                    });
                    await(screen,"列表密度已装载",a->dialogText("宽松") instanceof android.widget.RadioButton);
                    screen.onActivity(a->{
                        ((android.widget.RadioButton)dialogText("宽松")).performClick();
                        displayMode("缩略图");
                        assertTrue(dialogText("应用").performClick());
                    });
                    await(screen,"列表宽松模式独立于缩略图字号和间距",a->hasThumbnailRatio(a,ThumbnailRatio.PORTRAIT)
                            && gridStyle(a,"风景.png",ThumbnailSpacing.NONE,16));
                    screen.recreate();
                    await(screen,"重建后保持四列和 2:3",a->((GridLayoutManager)recycler(a).getLayoutManager()).getSpanCount()==4
                            && hasThumbnailRatio(a,ThumbnailRatio.PORTRAIT) && gridStyle(a,"风景.png",ThumbnailSpacing.NONE,16));
                    assertEquals(18,display.titleSp());assertEquals(14,display.detailSp());
                    await(screen,"缩略图叠字位于图片框内",a->onThumbnail(a,"风景.png","风景.png"));
                    runExplorerCommand(screen,"显示设置");
                    await(screen,"可关闭叠字",a->dialogText("文字叠在缩略图上") instanceof Switch);
                    moveFieldUp(screen,"文件名");
                    showFieldRows(screen);
                    await(screen,"文件名和扩展名同一可排序行",a->dialogText("文件名")!=null && dialogText("扩展名")!=null);
                    screen.onActivity(a->{
                        View order=dialogText("文件名／扩展名 · 修改时间 · 拍摄时间 · 创建时间");
                        assertNotNull("排序同步到示意",order);
                        assertTrue(order.getGlobalVisibleRect(new android.graphics.Rect()));
                        var name=(android.widget.CheckBox)dialogText("文件名");
                        var suffix=(android.widget.CheckBox)dialogText("扩展名");
                        assertSame(name.getParent(),suffix.getParent());
                        View lines=dialogView(v->AppLanguage.text(DisplayFieldOptions.TITLE_LINES_LABEL).contentEquals(String.valueOf(v.getContentDescription())));
                        assertTrue(lines instanceof android.widget.RadioGroup);
                        var fields=(RecyclerView)dialogView(v->v instanceof DisplayFieldOptions<?>);
                        assertSame(fields.findContainingItemView(name),fields.findContainingItemView(lines));
                        assertTrue(name.isChecked());
                        assertTrue(suffix.isChecked());
                        suffix.performClick();
                        assertFalse(suffix.isChecked());
                        assertNotNull("勾选同步到示意",dialogText("文件名 · 修改时间 · 拍摄时间 · 创建时间"));
                        ViewGroup choices=(ViewGroup)lines;
                        assertEquals(3,choices.getChildCount());
                        for(int i=0;i<choices.getChildCount();i++){
                            View option=choices.getChildAt(i);
                            assertTrue(option.isShown() && option.isClickable());
                            assertTrue(option.getHeight()>=Math.round(48*a.getResources().getDisplayMetrics().density));
                            assertTrue(option.getWidth()>=Math.round(27*a.getResources().getDisplayMetrics().density));
                            assertEquals(name.getParent()==null?0:((View)name.getParent()).getTop(),lines.getTop(),1);
                        }
                        var option=(android.widget.RadioButton)choices.getChildAt(2);
                        option.performClick();
                        assertTrue(option.isChecked());
                        assertEquals(1,display.thumbnailTitleLines());
                    });
                    showFieldHeader(screen);
                    screen.onActivity(a->{
                        ((Switch)dialogText("文字叠在缩略图上")).setChecked(false);
                        ((android.widget.RadioButton)dialogText("极窄")).performClick();
                        assertTrue(dialogText("应用").performClick());
                    });
                    await(screen,"关闭后文件名回到图片下方并保留自选间距",a->!onThumbnail(a,"风景.png","风景") &&
                            hasThumbnailRatio(a,ThumbnailRatio.PORTRAIT) && gridStyle(a,"风景",ThumbnailSpacing.EXTRA_NARROW,16));
                    screen.onActivity(a->{
                        View photo=action(a,"风景.png，图片");
                        TextView title=fileLabel(photo,"风景");
                        assertNotNull(title);
                        View caption=(View)title.getParent();
                        assertSame("标题移出图片框",photo,caption.getParent());
                        assertTrue("标题位于图片下方",caption.getTop()>=((ViewGroup)photo).getChildAt(0).getBottom());
                        assertEquals(3,title.getMaxLines());
                        assertFalse(metadataBeforeName(photo,title,7,true));
                    });
                    assertEquals(ExplorerDisplay.Field.NAME,display.fieldOrder(true).get(1));
                    assertFalse(display.fields(true).contains(ExplorerDisplay.Field.EXTENSION));
                    assertTrue(display.fields(false).contains(ExplorerDisplay.Field.EXTENSION));
                    runExplorerCommand(screen,"显示设置");
                    await(screen,"准备从详细信息模式恢复默认值",a->dialogText("详细信息") instanceof android.widget.RadioButton);
                    screen.onActivity(a->{displayMode("详细信息");assertTrue(dialogText("应用").performClick());});
                    await(screen,"已应用详细信息模式",a->((GridLayoutManager)recycler(a).getLayoutManager()).getSpanCount()==1);
                    runExplorerCommand(screen,"显示设置");
                    await(screen,"资源管理器提供当前面板重置",a->displayReset(a)!=null);
                    screen.onActivity(a->assertTrue(displayReset(a).performClick()));
                    await(screen,"字段和缩略图设置重新布局为默认值",a->dialogText("文字叠在缩略图上") instanceof Switch option
                            && option.isChecked());
                    screen.onActivity(a->{
                        assertTrue(dialogText("取消").performClick());
                        assertEquals("list",new Prefs(a).explorerGrid());
                        assertFalse(display.thumbnailOverlay());
                        assertEquals(ThumbnailSpacing.EXTRA_NARROW,display.thumbnailSpacing());
                        assertEquals(3,display.thumbnailTitleLines());
                    });
                    runExplorerCommand(screen,"显示设置");
                    await(screen,"可以提交默认值",a->displayReset(a)!=null);
                    screen.onActivity(a->{
                        assertTrue(displayReset(a).performClick());
                        assertTrue(dialogText("应用").performClick());
                    });
                    await(screen,"应用后恢复默认缩略图布局并隐藏扩展名",a->onThumbnail(a,"风景.png","风景") && hasThumbnailRatio(a,ThumbnailRatio.SQUARE)
                            && gridStyle(a,"风景",ThumbnailSpacing.NONE,13));
                    assertEquals(ExplorerDisplay.DEFAULT_FIELD_LAYOUT,display.fieldLayout(true));
                    assertEquals(ExplorerDisplay.DEFAULT_FIELD_LAYOUT,display.fieldLayout(false));
                    assertEquals(1,display.thumbnailTitleLines());
                }
            }finally{db.clear(key);}
        }finally{display.save(priorGrid,priorList,priorFonts,priorVideos,priorColumns,priorDensity,priorRatio,priorOverlay,priorSpacing,priorTitleLines);}
    }

    private static void displayMode(String label){
        var mode=(android.widget.RadioButton)dialogText(label);
        assertNotNull(mode);
        mode.performClick();
        assertTrue(mode.isChecked());
    }

    private static void showFieldRows(ActivityScenario<ExplorerActivity> screen){
        await(screen,"显示共享字段排序控件",a->dialogView(v->v instanceof DisplayFieldOptions<?>)!=null);
        scrollFields(screen,1);
    }

    private static void showFieldHeader(ActivityScenario<ExplorerActivity> screen){
        scrollFields(screen,0);
        await(screen,"排序后回到显示设置顶部",a->dialogText("画册显示视频")!=null);
    }

    private static void scrollFields(ActivityScenario<ExplorerActivity> screen,int position){
        screen.onActivity(a->{
            RecyclerView fields=(RecyclerView)dialogView(v->v instanceof DisplayFieldOptions<?>);
            ((LinearLayoutManager)fields.getLayoutManager()).scrollToPositionWithOffset(position,0);
        });
    }

    private static void moveFieldUp(ActivityScenario<ExplorerActivity> screen,String field){
        showFieldRows(screen);
        String title=AppLanguage.text(R.string.pb_settings_reorder_field,field);
        Predicate<View> handle=v->title.equals(v.getContentDescription());
        await(screen,field+"排序手柄",a->dialogView(handle)!=null);
        screen.onActivity(a->assertTrue(dialogView(handle).performClick()));
        await(screen,"打开"+field+"排序菜单",a->dialogText(title)!=null && dialogText("上移")!=null);
        screen.onActivity(a->{
            View option=dialogText("上移");
            ListView choices=(ListView)option.getParent();
            int index=choices.getPositionForView(option);
            assertTrue(choices.performItemClick(option,index,choices.getItemIdAtPosition(index)));
        });
        await(screen,"字段移动后返回设置",a->dialogText(title)==null);
        showFieldHeader(screen);
    }

    private static boolean metadataBeforeName(View tile,TextView name,long modified,boolean thumbnail){
        // A narrow thumbnail may use the compact label or a complete date without its time.
        var date=new java.util.Date(modified);
        String stamp=DisplayDates.dateTime(java.text.DateFormat.SHORT).format(date);
        String day=DisplayDates.date(java.text.DateFormat.SHORT).format(date);
        String full=AppLanguage.text(R.string.pb_explorer_preview_modified,stamp);
        List<String> allowed=thumbnail?List.of(full,AppLanguage.text(R.string.pb_explorer_compact_modified,stamp),
                AppLanguage.text(R.string.pb_explorer_compact_modified,day)):List.of(full);
        View metadata=find(tile,v->v.isShown() && v instanceof TextView text && allowed.contains(text.getText().toString()));
        assertNotNull("时间字段须完整匹配 "+allowed,metadata);
        ViewGroup labels=(ViewGroup)name.getParent();
        assertSame(labels,metadata.getParent());
        return labels.indexOfChild(metadata)<labels.indexOfChild(name);
    }

    private static boolean onThumbnail(ExplorerActivity activity,String filename,String caption){
        View tile=action(activity,filename);
        if(tile==null)return false;
        View label=find(tile,v->v instanceof TextView name && caption.contentEquals(name.getText()));
        return label instanceof TextView name && name.getShadowRadius()>0 && ((View)name.getParent()).getBackground()==null
                && ((View)name.getParent()).getParent() instanceof FrameLayout;
    }

    private static boolean gridStyle(ExplorerActivity activity,String filename,ThumbnailSpacing spacing,int titleSp){
        View tile=action(activity,"风景.png，图片");
        if(tile==null)return false;
        TextView name=fileLabel(tile,filename);
        // The app-wide spacing scales non-zero seams but leaves the 1px no-gap seam intact.
        int gap=spacing==ThumbnailSpacing.NONE?1:Math.max(1,UiSpacing.pxFor(activity,spacing.gapDp));
        return name!=null && textSizeIs(name,titleSp) && tile.getPaddingTop()+tile.getPaddingBottom()==gap
                && gridEdgesAndSeams(recycler(activity),spacing==ThumbnailSpacing.NONE?0:gap,gap);
    }

    private static boolean gridEdgesAndSeams(RecyclerView list,int edge,int gap){
        if(list.isLayoutRequested() || list.getPaddingLeft()!=0 || list.getPaddingRight()!=0)return false;
        int columns=((GridLayoutManager)list.getLayoutManager()).getSpanCount();
        int expectedStart=edge,lastEnd=0;
        for(int column=0;column<columns;column++){
            RecyclerView.ViewHolder holder=list.findViewHolderForAdapterPosition(column);
            if(holder==null)return false;
            View tile=holder.itemView;
            int start=list.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?list.getWidth()-tile.getRight():tile.getLeft();
            if(start!=expectedStart || tile.getPaddingStart()!=0 || tile.getPaddingEnd()!=0)return false;
            lastEnd=start+tile.getWidth();
            expectedStart=lastEnd+gap;
        }
        return list.getWidth()-lastEnd==edge;
    }

    @Test public void listGapSurvivesDensityEditsTallDetailsAndReturningFromTheGrid()throws Exception{
        ExplorerDisplay display=new ExplorerDisplay(ctx);
        var previousGrid=display.fieldLayout(true);
        var previousDetails=display.fieldLayout(false);
        var previousFonts=display.fonts();
        var previousDensity=display.density();
        int previousColumns=display.thumbnailColumns(),previousLines=display.thumbnailTitleLines();
        boolean previousVideos=display.includeVideos(),previousOverlay=display.thumbnailOverlay();
        var previousRatio=display.thumbnailRatio();
        var previousThumbnailSpacing=display.savedSpacing();
        SharedPreferences presentation=ctx.getSharedPreferences("interface-presentation",Context.MODE_PRIVATE);
        String previousSpacing=presentation.getString("spacing",null);
        var noText=new ExplorerDisplay.FieldLayout(Set.of(),ExplorerDisplay.DEFAULT_FIELD_ORDER);
        var richText=new ExplorerDisplay.FieldLayout(Set.of(ExplorerDisplay.Field.NAME,
                ExplorerDisplay.Field.EXTENSION,ExplorerDisplay.Field.SIZE,ExplorerDisplay.Field.MODIFIED,
                ExplorerDisplay.Field.CREATED,ExplorerDisplay.Field.ACCESSED,ExplorerDisplay.Field.CHANGED),
                ExplorerDisplay.DEFAULT_FIELD_ORDER);
        var largeFonts=DisplayFonts.DEFAULT.withMode(false,new DisplayFonts.Size(22,18));
        byte[] png=UiImageFixture.png(0xff408560,120,80);
        UiImageFixture.install(ctx,key,new AtomicReference<>(png));
        new Prefs(ctx).setExplorerGrid("list");
        UiSpacing.set(ctx,UiSpacing.STANDARD);
        display.save(previousGrid,noText,DisplayFonts.DEFAULT,false,3,DisplayDensity.STANDARD,
                ThumbnailRatio.SQUARE,true,ThumbnailSpacing.NONE,1);
        try(Index db=new Index(ctx)){
            db.scan(key,new Source(){
                public String root(){return "seam-fixture";}
                public void list(String dir,Sink sink,Cancel cancel)throws IOException{
                    long time=1_740_247_200_000L;
                    for(int i=0;i<8;i++)sink.accept(new Entry("seam-"+i,"Image "+i+".png","image/png",false,
                            png.length,time,root(),null,time,time,time));
                }
                public InputStream open(String id){throw new UnsupportedOperationException();}
                public void close(){}
            },()->{},()->{});
            try{
                DeviceUi.foreground();
                try(ActivityScenario<ExplorerActivity> screen=ActivityScenario.launch(new Intent(ctx,ExplorerActivity.class)
                        .putExtra("key",key).putExtra("label","List spacing").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
                    await(screen,"标准档无文字照片的实际间距",a->listGap(a,DisplayDensity.STANDARD,false));
                    for(DisplayDensity density:new DisplayDensity[]{DisplayDensity.COMPACT,DisplayDensity.ROOMY,DisplayDensity.STANDARD}){
                        runExplorerCommand(screen,AppLanguage.text(R.string.pb_settings_display_action));
                        await(screen,"打开列表密度设置",a->densityOption(density)!=null);
                        screen.onActivity(a->{
                            RadioButton button=densityOption(density);
                            button.performClick();
                            assertTrue(button.isChecked());
                        });
                        await(screen,"顶部列表预览随选定密度更新",a->previewGap(a,density));
                        screen.onActivity(a->assertTrue(dialogText(AppLanguage.text(R.string.pb_action_apply)).performClick()));
                        await(screen,"保存后真实缩略图使用相同间距",a->display.density()==density && listGap(a,density,false));
                    }

                    screen.moveToState(Lifecycle.State.CREATED);
                    display.save(previousGrid,richText,largeFonts,false,3,DisplayDensity.STANDARD,
                            ThumbnailRatio.SQUARE,true,ThumbnailSpacing.NONE,1);
                    screen.moveToState(Lifecycle.State.RESUMED);
                    await(screen,"大字号且多字段增高后仍为同一个间隔",a->listGap(a,DisplayDensity.STANDARD,true));
                    for(int pass=0;pass<2;pass++){
                        runExplorerCommand(screen,AppLanguage.text(R.string.pb_explorer_switch_grid));
                        await(screen,"列表留白不进入缩略图网格",a->{
                            RecyclerView files=recycler(a);
                            if(files.isLayoutRequested() || ((GridLayoutManager)files.getLayoutManager()).getSpanCount()!=3)return false;
                            RecyclerView.ViewHolder fourth=files.findViewHolderForAdapterPosition(3);
                            return fourth!=null && files.getLayoutManager().getDecoratedTop(fourth.itemView)==fourth.itemView.getTop();
                        });
                        runExplorerCommand(screen,AppLanguage.text(R.string.pb_explorer_switch_list));
                        await(screen,"返回列表仍只有原来的一份行距",a->listGap(a,DisplayDensity.STANDARD,true));
                    }
                }
            }finally{db.clear(key);}
        }finally{
            display.save(previousGrid,previousDetails,previousFonts,previousVideos,previousColumns,previousDensity,
                    previousRatio,previousOverlay,previousThumbnailSpacing,previousLines);
            SharedPreferences.Editor restore=presentation.edit();
            if(previousSpacing==null)restore.remove("spacing");
            else restore.putString("spacing",previousSpacing);
            restore.apply();
        }
    }

    private static RadioButton densityOption(DisplayDensity density){
        return (RadioButton)dialogView(v->v instanceof RadioButton button && density.label().contentEquals(button.getText()));
    }

    private static boolean previewGap(ExplorerActivity a,DisplayDensity density){
        DisplaySample<?> preview=(DisplaySample<?>)dialogView(v->v instanceof DisplaySample<?>);
        if(preview==null || !preview.isLaidOut() || preview.isLayoutRequested())return false;
        ViewGroup first=(ViewGroup)preview.getChildAt(0);
        int square=toDp(preview,density.squareDp);
        if(first.getHeight()!=square || first.getChildAt(0).getWidth()!=square)return false;
        View second=preview.getChildAt(1);
        if(second.getHeight()==0)return a.getResources().getConfiguration().screenHeightDp<490;
        return first.getTop()==0 && second.getTop()-first.getBottom()==toDp(preview,3+density.ordinal()*3)
                && preview.getHeight()==second.getBottom();
    }

    private static boolean listGap(ExplorerActivity activity,DisplayDensity density,boolean grown){
        RecyclerView files=recycler(activity);
        if(files==null || files.isLayoutRequested() || ((GridLayoutManager)files.getLayoutManager()).getSpanCount()!=1)return false;
        RecyclerView.ViewHolder before=files.findViewHolderForAdapterPosition(0),after=files.findViewHolderForAdapterPosition(1);
        if(before==null || after==null)return false;
        View first=before.itemView,second=after.itemView;
        View firstCover=decodedListCover(first),secondCover=decodedListCover(second);
        int square=toDp(files,density.squareDp),gap=toDp(files,3+density.ordinal()*3);
        return firstCover!=null && secondCover!=null && !first.isLayoutRequested() && !second.isLayoutRequested()
                && firstCover.getWidth()==square && secondCover.getWidth()==square
                && firstCover.getHeight()==first.getHeight() && secondCover.getHeight()==second.getHeight()
                && (grown?first.getHeight()>square && second.getHeight()>square:first.getHeight()==square && second.getHeight()==square)
                && first.getTop()==files.getPaddingTop()
                && second.getTop()-first.getBottom()==gap
                && first.getTop()==files.getLayoutManager().getDecoratedTop(first)
                && second.getTop()-files.getLayoutManager().getDecoratedTop(second)==gap;
    }

    private static View decodedListCover(View row){
        View cover=find(row,v->v instanceof ListRowThumbnail);
        if(cover==null)return null;
        return find(cover,v->v instanceof ImageView image && image.getDrawable()!=null)==null?null:cover;
    }

    @SdkSuppress(minSdkVersion=29)
    @Test public void toolbarShadowSurvivesBrowseBreadcrumbAndSearch()throws Exception{
        SharedPreferences presentation=ctx.getSharedPreferences("interface-presentation",Context.MODE_PRIVATE);
        String previousSpacing=presentation.getString("spacing",null);
        byte[] png=UiImageFixture.png(0xff408560,120,80);
        UiImageFixture.install(ctx,key,new AtomicReference<>(png));
        UiSpacing.set(ctx,UiSpacing.STANDARD);
        try(Index db=new Index(ctx)){
            db.scan(key,new Source(){
                public String root(){return "shadow-root";}
                public void list(String dir,Sink sink,Cancel cancel)throws IOException{
                    if(dir.equals(root()))sink.accept(new Entry("shadow-dir","Shadow folder","",true,-1,-1));
                    else sink.accept(file("shadow-photo","Shadow photo.png",png.length));
                }
                public InputStream open(String id){throw new UnsupportedOperationException();}
                public void close(){}
            },()->{},()->{});
            try{
                DeviceUi.foreground();
                try(ActivityScenario<ExplorerActivity> screen=ActivityScenario.launch(new Intent(ctx,ExplorerActivity.class)
                        .putExtra("key",key).putExtra("label","Shadow album").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
                    await(screen,"根目录首行稳定在顶栏下方",a->firstRowBelowChrome(a,true));
                    assertToolbarShadow(screen);
                    screen.onActivity(a->{
                        View folder=recycler(a).findViewHolderForAdapterPosition(0).itemView;
                        assertTrue(folder.performClick());
                    });
                    String crumb=AppLanguage.text(R.string.pb_explorer_path_here,"Shadow folder");
                    await(screen,"展开目录面包屑后保留首行空间",a->action(a,crumb)!=null && firstRowBelowChrome(a,true));
                    assertToolbarShadow(screen);

                    runExplorerCommand(screen,AppLanguage.text(R.string.pb_action_search));
                    await(screen,"搜索和面包屑同时完成布局",a->{
                        EditText input=a.findViewById(R.id.pb_search_input);
                        return input!=null && input.isShown() && input.isLaidOut() && action(a,crumb)!=null;
                    });
                    screen.onActivity(a->((EditText)a.findViewById(R.id.pb_search_input)).onEditorAction(EditorInfo.IME_ACTION_SEARCH));
                    await(screen,"搜索状态首行仍可避让顶栏",a->action(a,crumb)!=null && firstRowBelowChrome(a,true));
                    assertToolbarShadow(screen);
                }
            }finally{db.clear(key);}
        }finally{
            SharedPreferences.Editor restore=presentation.edit();
            if(previousSpacing==null)restore.remove("spacing");
            else restore.putString("spacing",previousSpacing);
            restore.apply();
        }
    }

    private static void assertToolbarShadow(ActivityScenario<ExplorerActivity> screen)throws Exception{
        ViewGroup[] viewport={null};
        View[] scene={null};
        Drawable[] previousBackground={null};
        int[] previousVisibility={View.VISIBLE};
        Rect band=new Rect();
        screen.onActivity(a->{
            ExplorerChrome chrome=chrome(a);
            View pane=chrome.getChildAt(0);
            RecyclerView files=recycler(a);
            viewport[0]=(ViewGroup)chrome.getParent();
            assertFalse("顶栏容器允许玻璃阴影溢出",chrome.getClipChildren());
            assertFalse("窗口内容不会裁去顶栏下方阴影",viewport[0].getClipChildren());
            assertTrue("系统安全区继续限制内容",viewport[0].getClipToPadding());
            assertTrue(pane.getElevation()>0 && pane.isHardwareAccelerated());

            int[] glassAt=new int[2],filesAt=new int[2];
            pane.getLocationInWindow(glassAt);
            files.getLocationInWindow(filesAt);
            int bottom=glassAt[1]+pane.getHeight();
            int groove=filesAt[1]+files.getPaddingTop()-bottom;
            assertEquals(toDp(chrome,6),groove);
            int middle=glassAt[0]+pane.getWidth()/2,side=toDp(chrome,16);
            int top=bottom+Math.max(1,toDp(chrome,1));
            band.set(middle-side,top,middle+side,Math.min(bottom+groove,top+toDp(chrome,3)));
            assertTrue(band.height()>0);

            // Hold the sampled backdrop constant without changing the viewer's layout or preferences.
            previousBackground[0]=viewport[0].getBackground();
            scene[0]=(GlassPane.Scene)files.getParent().getParent();
            previousVisibility[0]=scene[0].getVisibility();
            viewport[0].setBackgroundColor(Color.WHITE);
            scene[0].setVisibility(View.INVISIBLE);
        });
        try{
            double opened=shadowBandBrightness(screen,viewport[0],band,false);
            double clipped=shadowBandBrightness(screen,viewport[0],band,true);
            assertTrue("未裁切的阴影带应更暗。实际 "+opened+"，裁切对照 "+clipped,clipped-opened>=1.0);
        }finally{
            screen.onActivity(a->{
                viewport[0].setClipChildren(false);
                viewport[0].setBackground(previousBackground[0]);
                scene[0].setVisibility(previousVisibility[0]);
            });
        }
    }

    private static double shadowBandBrightness(ActivityScenario<ExplorerActivity> screen,ViewGroup viewport,Rect band,
                                               boolean clip)throws Exception{
        CountDownLatch frames=new CountDownLatch(1);
        screen.onActivity(a->{
            viewport.setClipChildren(clip);
            viewport.invalidate();
            viewport.postOnAnimation(()->viewport.postOnAnimation(frames::countDown));
        });
        assertTrue("等待硬件合成更新",frames.await(3,TimeUnit.SECONDS));
        Bitmap pixels=Bitmap.createBitmap(band.width(),band.height(),Bitmap.Config.ARGB_8888);
        CountDownLatch received=new CountDownLatch(1);
        AtomicInteger result=new AtomicInteger(PixelCopy.ERROR_UNKNOWN);
        try{
            screen.onActivity(a->PixelCopy.request(a.getWindow(),band,pixels,status->{
                result.set(status);
                received.countDown();
            },new Handler(Looper.getMainLooper())));
            assertTrue(received.await(3,TimeUnit.SECONDS));
            assertEquals(PixelCopy.SUCCESS,result.get());
            long channels=0;
            for(int y=0;y<pixels.getHeight();y++)for(int x=0;x<pixels.getWidth();x++){
                int pixel=pixels.getPixel(x,y);
                channels+=Color.red(pixel)+Color.green(pixel)+Color.blue(pixel);
            }
            return channels/(3d*pixels.getWidth()*pixels.getHeight());
        }finally{pixels.recycle();}
    }

    private static TextView fileLabel(View tile,String filename){
        return (TextView)find(tile,v->v instanceof TextView text && v.isShown() && filename.contentEquals(text.getText()));
    }

    private static boolean textSizeIs(TextView label,int sp){
        return Math.abs(label.getTextSize()-TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,sp,
                label.getResources().getDisplayMetrics()))<.5f;
    }


    @Test public void compactExplorerToolbarKeepsSearchAndScanCancelReachable() throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(activity->{
                AtomicInteger cancellations=new AtomicInteger();
                AtomicReference<Boolean> selected=new AtomicReference<>();
                AtomicReference<Boolean> traversed=new AtomicReference<>();
                ExplorerChrome bar=new ExplorerChrome(activity,()->{},selected::set,()->{},
                        cancellations::incrementAndGet,traversed::set,()->{},position->{},()->{},()->{},query->{},()->{},
                        ()->{},()->{});
                ExplorerChrome.Model idle=toolbarModel(false);
                bar.render(idle);
                layoutToolbar(bar,680);
                int idleHeight=bar.getHeight();
                bar.render(new ExplorerChrome.Model(List.of("Atlas"),false,"Name",false,
                        false,true,false,true,false,"",false,R.string.pb_scan_reading_capture,R.drawable.ic_explorer_refresh));
                layoutToolbar(bar,680);
                assertEquals(idleHeight,bar.getHeight());
                assertEquals(View.VISIBLE,bar.scanStatus.getVisibility());
                assertNull(bar.findViewById(R.id.pb_visual_explorer_scan));
                var placement=(android.widget.FrameLayout.LayoutParams)bar.scanStatus.getLayoutParams();
                assertEquals(android.view.Gravity.BOTTOM|android.view.Gravity.LEFT,placement.gravity);
                bar.render(idle);
                layoutToolbar(bar,680);
                assertEquals(View.GONE,bar.scanStatus.getVisibility());
                View toolbar=bar.findViewById(R.id.pb_explorer_toolbar);
                View grid=bar.findViewById(R.id.pb_explorer_grid_mode),list=bar.findViewById(R.id.pb_explorer_list_mode);
                View folders=bar.findViewById(R.id.pb_explorer_folder_mode),scope=bar.findViewById(R.id.pb_explorer_scope);
                View pane=bar.getChildAt(0);
                assertTrue(pane.getLeft()>0 && pane.getTop()>0 && pane.getWidth()<bar.getWidth());
                Outline outline=new Outline();
                pane.getOutlineProvider().getOutline(pane,outline);
                assertTrue(outline.getRadius()>0);
                assertToolbarControl(bar,visibleToolbarAction(bar,R.string.pb_settings_display_action));
                View refresh=bar.findViewById(R.id.pb_explorer_refresh);
                View display=bar.findViewById(R.id.pb_explorer_display),sort=bar.findViewById(R.id.pb_explorer_sort);
                View back=visibleToolbarAction(bar,R.string.pb_action_back),search=visibleToolbarAction(bar,R.string.pb_action_search);
                View selection=bar.findViewById(R.id.pb_selection_start);
                for(int width:new int[]{384,360,320,220}){
                    layoutToolbar(bar,width);
                    Rect paneBounds=toolbarBounds(bar,pane);
                    Rect rowBounds=toolbarBounds(bar,toolbar);
                    int edge=rowBounds.left;
                    for(View button:new View[]{back,scope,folders,grid,list,sort,display,refresh,selection,search}){
                        assertToolbarControl(bar,button,width==220?20:30);
                        Rect bounds=toolbarBounds(bar,button);
                        assertTrue(bounds.left>=edge && bounds.right<=rowBounds.right);
                        assertEquals(rowBounds.top,bounds.top);
                        if(button!=back && button!=search)assertTrue(Math.abs(button.getWidth()-sort.getWidth())<=1);
                        edge=bounds.right;
                    }
                    assertEquals(rowBounds.right-toolbar.getPaddingRight(),edge);
                    assertTrue("Back uses part of the leading inset",toolbarBounds(bar,back).left<rowBounds.left+toolbar.getPaddingLeft());
                    int uniformCell=(toolbar.getWidth()-toolbar.getPaddingLeft()-toolbar.getPaddingRight()-search.getWidth())/9;
                    assertTrue("Both groups gain width in a fitted row",grid.getWidth()>=uniformCell && scope.getWidth()>=uniformCell);
                    assertTrue(paneBounds.left>0 && paneBounds.top>0 && paneBounds.right<bar.getWidth());
                    assertFalse(toolbar.canScrollHorizontally(1));
                    assertFalse(toolbar.canScrollHorizontally(-1));
                    assertEquals(toolbarBounds(bar,list).bottom,toolbarBounds(bar,bar.findViewById(R.id.pb_explorer_path_scroll)).top);
                    assertSame(toolbar,selection.getParent());
                    assertEquals(rowBounds.top,toolbarBounds(bar,selection).top);
                    Rect position=toolbarBounds(bar,refresh);
                    bar.render(toolbarModel(true));
                    layoutToolbar(bar,width);
                    assertSame(refresh,visibleToolbarAction(bar,R.string.pb_explorer_cancel_scan));
                    assertEquals(position,toolbarBounds(bar,refresh));
                    bar.render(idle);
                }
                layoutToolbar(bar,320);
                assertToolbarControl(bar,visibleToolbarAction(bar,R.string.pb_action_search),30);
                assertModeGroupsInRow(bar,folders,scope,grid,list);
                assertTrue(grid.isSelected());
                assertFalse(list.isSelected());
                assertTrue(folders.isSelected());
                assertFalse(scope.isSelected());
                assertTrue(list.performClick());
                assertEquals(Boolean.TRUE,selected.get());
                bar.render(new ExplorerChrome.Model(List.of("Atlas"),true,"Name",false,
                        false,true,false,true,false,"",false));
                assertFalse(grid.isSelected());
                assertTrue(list.isSelected());
                assertTrue(scope.performClick());
                assertEquals(Boolean.TRUE,traversed.get());
                bar.render(new ExplorerChrome.Model(List.of("Atlas"),true,"Name",false,
                        false,true,true,true,false,"",false));
                assertTrue(list.isSelected() && scope.isSelected());
                assertFalse(grid.isSelected() || folders.isSelected());
                assertTrue(folders.performClick());
                assertEquals(Boolean.FALSE,traversed.get());
                assertTrue(grid.performClick());
                assertEquals(Boolean.FALSE,selected.get());

                bar.render(toolbarModel(true));
                for(int width:new int[]{384,360,320}){
                    layoutToolbar(bar,width);
                    assertModeGroupsInRow(bar,folders,scope,grid,list);
                    assertToolbarControl(bar,visibleToolbarAction(bar,R.string.pb_explorer_cancel_scan),30);
                }
                View cancel=visibleToolbarAction(bar,R.string.pb_explorer_cancel_scan);
                assertTrue(cancel.performClick());
                assertEquals(1,cancellations.get());
                assertTrue(scope.performClick());
                assertTrue(list.performClick());
                assertEquals(Boolean.TRUE,traversed.get());
                assertEquals(Boolean.TRUE,selected.get());
                bar.render(new ExplorerChrome.Model(List.of("Atlas"),true,"Name",false,
                        true,true,true,true,false,"",false));

                bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                layoutToolbar(bar,220);
                int edge=toolbarBounds(bar,toolbar).right;
                for(View button:new View[]{back,scope,folders,grid,list,sort,display,refresh,selection,search}){
                    assertToolbarControl(bar,button,20);
                    Rect bounds=toolbarBounds(bar,button);
                    assertTrue(bounds.right<=edge && bounds.left>=pane.getLeft());
                    edge=bounds.left;
                }
                assertEquals(toolbarBounds(bar,toolbar).left+toolbar.getPaddingLeft(),edge);
                Rect narrowRefresh=toolbarBounds(bar,refresh);
                bar.render(toolbarModel(false));
                layoutToolbar(bar,220);
                assertEquals(narrowRefresh,toolbarBounds(bar,refresh));
                bar.render(toolbarModel(true));
                layoutToolbar(bar,220);
                assertEquals(narrowRefresh,toolbarBounds(bar,refresh));
                assertEquals(grid.getLeft(),list.getRight());
                assertEquals(scope.getLeft(),folders.getRight());
                assertToolbarControl(bar,visibleToolbarAction(bar,R.string.pb_explorer_cancel_scan),20);
                bar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

                bar.openSearch("Search","海岸",false);
                layoutToolbar(bar,320);
                assertToolbarControl(bar,visibleToolbarAction(bar,R.string.pb_search_close));
                assertViewPair(bar,folders,scope);
                View cancelInSearch=visibleToolbarAction(bar,R.string.pb_explorer_cancel_scan);
                assertToolbarControl(bar,cancelInSearch);
                assertTrue(cancelInSearch.performClick());
                assertEquals(2,cancellations.get());
                assertEquals("海岸",bar.query());

                layoutToolbar(bar,220);
                assertToolbarControl(bar,visibleToolbarAction(bar,R.string.pb_search_close));
                assertToolbarControl(bar,bar.findViewById(R.id.pb_search_date));
                assertToolbarControl(bar,visibleToolbarAction(bar,R.string.pb_explorer_cancel_scan));
                assertViewPair(bar,folders,scope);
                View editor=bar.findViewById(R.id.pb_search_input);
                assertTrue(editor.getWidth()>=toDp(editor,48));
                assertTrue(toolbarBounds(bar,folders).top>=toolbarBounds(bar,editor).bottom);
                assertFalse(Rect.intersects(toolbarBounds(bar,scope),toolbarBounds(bar,cancelInSearch)));

                layoutToolbar(bar,160);
                assertToolbarControl(bar,visibleToolbarAction(bar,R.string.pb_search_close),36);
                assertToolbarControl(bar,bar.findViewById(R.id.pb_search_date),36);
                assertToolbarControl(bar,cancelInSearch,36);
                assertViewPair(bar,folders,scope);
                assertFalse(Rect.intersects(toolbarBounds(bar,scope),toolbarBounds(bar,cancelInSearch)));
                assertEquals("海岸",bar.query());

                bar.compactSearch(true);
                layoutToolbar(bar,160);
                assertToolbarControl(bar,selection,36);
                assertFalse(Rect.intersects(toolbarBounds(bar,selection),toolbarBounds(bar,cancelInSearch)));
                assertEquals("海岸",bar.query());
                bar.compactSearch(false);

                bar.render(idle);
                layoutToolbar(bar,320);
                assertNull(visibleToolbarAction(bar,R.string.pb_explorer_cancel_scan));
                assertEquals("海岸",bar.query());
                bar.closeSearch();
                layoutToolbar(bar,560);
                assertSame(toolbar,selection.getParent());
                assertToolbarControl(bar,visibleToolbarAction(bar,R.string.pb_action_refresh));
                assertToolbarControl(bar,visibleToolbarAction(bar,R.string.pb_action_search));
                assertModeGroupsInRow(bar,folders,scope,grid,list);
            });
        }
    }

    @SdkSuppress(minSdkVersion=29)
    @Test public void compactPathKeepsTheCurrentFolderAndEveryAncestorReachable()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            ExplorerChrome[] chrome={null};
            AtomicInteger jumped=new AtomicInteger(-1);
            List<String> crumbs=List.of("Atlas","Upper branch","Parent",
                    "A long current folder name with several words");
            screen.onActivity(activity->{
                chrome[0]=new ExplorerChrome(activity,()->{},mode->{},()->{},()->{},scope->{},()->{},
                        jumped::set,()->{},()->{},query->{},()->{},()->{},()->{});
                activity.setContentView(chrome[0]);
                chrome[0].render(pathModel(crumbs,false,"4 items"));
            });
            screen.onActivity(activity->{
                ExplorerChrome bar=chrome[0];
                layoutToolbar(bar,220);
                HorizontalScrollView address=bar.findViewById(R.id.pb_explorer_path_scroll);
                TextView current=bar.findViewById(R.id.pb_explorer_path_current);
                TextView count=bar.findViewById(R.id.pb_explorer_count);
                assertEquals(crumbs.get(3),current.getText().toString());
                assertTrue(current.getWidth()>=toDp(current,48));
                assertEquals(1,current.getLineCount());
                assertEquals(activity.ink(R.color.pb_accent),current.getCurrentTextColor());
                assertEquals("4 items",count.getText().toString());
                assertTrue(Rect.intersects(new Rect(0,toolbarBounds(bar,address).top,bar.getWidth(),
                        toolbarBounds(bar,address).bottom),toolbarBounds(bar,count)));
                assertFalse(current.isClickable());
                assertFalse(current.isFocusable());
                assertTrue(ViewCompat.isAccessibilityHeading(current));
                assertTrue("A deep path starts scrolled to the current folder",address.canScrollHorizontally(-1));
                assertFalse(address.canScrollHorizontally(1));
                address.scrollTo(0,0);
                assertTrue(address.canScrollHorizontally(1));
                View root=visibleToolbarActionDescription(bar,AppLanguage.text(R.string.pb_explorer_path_back,crumbs.get(0)));
                View upper=visibleToolbarActionDescription(bar,AppLanguage.text(R.string.pb_explorer_path_back,crumbs.get(1)));
                assertTrue(root.performClick());
                assertEquals(0,jumped.get());
                assertTrue(upper.performClick());
                assertEquals(1,jumped.get());
                View parent=visibleToolbarActionDescription(bar,AppLanguage.text(R.string.pb_explorer_path_back,crumbs.get(2)));
                assertTrue(parent.performClick());
                assertEquals(2,jumped.get());
                bar.render(pathModel(crumbs,false,"123 items"));
                layoutToolbar(bar,220);
                assertSame(current,bar.findViewById(R.id.pb_explorer_path_current));
                assertEquals("Count updates keep the manually selected position",0,address.getScrollX());
                bar.render(pathModel(crumbs,true,"123 photos"));
                assertTrue(current.isClickable());
                assertTrue(current.performClick());
                assertEquals(3,jumped.get());
                List<String> deeper=new java.util.ArrayList<>(crumbs);
                deeper.add("Another folder");
                bar.render(pathModel(deeper,false,"1 item"));
                layoutToolbar(bar,220);
                assertTrue(address.canScrollHorizontally(-1));
                assertFalse(address.canScrollHorizontally(1));
                bar.render(pathModel(List.of("Atlas"),false,"5 items"));
                layoutToolbar(bar,220);
                assertEquals("Atlas",bar.<TextView>findViewById(R.id.pb_explorer_path_current).getText().toString());
                assertFalse(address.canScrollHorizontally(-1));
                assertFalse(address.canScrollHorizontally(1));
                String longCount="999999 изображений";
                bar.render(pathModel(crumbs,false,longCount));
                layoutToolbar(bar,320);
                assertTrue("Long localized counts keep the address reachable",address.getWidth()>=toDp(address,58));
                assertTrue(address.canScrollHorizontally(-1));
                assertEquals(longCount,count.getTooltipText());
                assertEquals(longCount,count.createAccessibilityNodeInfo().getText());
            });
        }
    }

    private static ExplorerChrome.Model pathModel(List<String> crumbs,boolean traversing,String count){
        return new ExplorerChrome.Model(crumbs,false,"Name",false,false,true,traversing,crumbs.size()==1,false,count,false);
    }

    private static void assertViewPair(ExplorerChrome bar,View grid,View list){
        assertToolbarControl(bar,grid,30);
        assertToolbarControl(bar,list,30);
        assertSame(grid.getParent(),list.getParent());
        assertEquals(grid.getTop(),list.getTop());
        assertTrue(grid.getRight()==list.getLeft() || list.getRight()==grid.getLeft());
    }

    private static void assertModeGroupsInRow(ExplorerChrome bar,View folders,View scope,View grid,View list){
        assertViewPair(bar,folders,scope);
        assertViewPair(bar,grid,list);
        Rect first=toolbarBounds(bar,(View)folders.getParent());
        Rect second=toolbarBounds(bar,(View)grid.getParent());
        assertEquals(first.top,second.top);
        assertFalse(Rect.intersects(first,second));
    }

    private static ExplorerChrome.Model toolbarModel(boolean scanning){
        return new ExplorerChrome.Model(List.of("Atlas"),false,"Name",false,
                scanning,true,false,true,false,"",false);
    }

    private static void layoutToolbar(ExplorerChrome bar,int widthDp){
        int width=toDp(bar,widthDp);
        bar.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        bar.layout(0,0,width,bar.getMeasuredHeight());
    }

    private static View visibleToolbarAction(ExplorerChrome bar,int text){
        return visibleToolbarActionDescription(bar,AppLanguage.text(text));
    }

    private static View visibleToolbarActionDescription(ExplorerChrome bar,String description){
        return find(bar,view->description.equals(view.getContentDescription()) && visibleInBar(bar,view));
    }

    private static boolean visibleInBar(ExplorerChrome bar,View child){
        for(View ancestor=child;ancestor!=bar;ancestor=(View)ancestor.getParent()){
            if(ancestor.getVisibility()!=View.VISIBLE)return false;
        }
        return true;
    }

    private static void assertToolbarControl(ExplorerChrome bar,View control){
        assertToolbarControl(bar,control,48);
    }

    private static void assertToolbarControl(ExplorerChrome bar,View control,int minWidth){
        assertNotNull(control);
        assertTrue(visibleInBar(bar,control) && control.isEnabled() && control.isClickable());
        assertTrue(control.getWidth()>=toDp(control,minWidth) && control.getHeight()>=toDp(control,48));
        if(control instanceof ChromeIconButton)assertTrue("The glyph has room to render",
                control.getWidth()-control.getPaddingLeft()-control.getPaddingRight()>=toDp(control,Math.min(23,minWidth)));
        Rect bounds=toolbarBounds(bar,control);
        assertTrue("The full touch target is inside the viewport",bounds.left>=0 && bounds.right<=bar.getWidth());
    }

    private static Rect toolbarBounds(ExplorerChrome bar,View control){
        Rect bounds=new Rect(0,0,control.getWidth(),control.getHeight());
        bar.offsetDescendantRectToMyCoords(control,bounds);
        return bounds;
    }

    private static void runExplorerCommand(ActivityScenario<ExplorerActivity> screen,String label){
        screen.onActivity(activity->{
            View direct=action(activity,label);
            assertNotNull("Direct toolbar action "+label,direct);
            assertTrue(label,direct.performClick());
        });
    }

    private static int toDp(View view,int units){return Math.round(view.getResources().getDisplayMetrics().density*units);}

    private static boolean hasThumbnailRatio(ExplorerActivity activity,ThumbnailRatio ratio){
        View tile=action(activity,"风景.png，图片");
        if(tile==null)return false;
        View icon=find(tile,v->v instanceof ImageView && !(v instanceof ImageButton));
        return icon!=null && icon.getWidth()>0 && icon.getHeight()==ratio.heightFor(icon.getWidth());
    }

    @Test public void searchKeepsCurrentScopeAndViewerOrder() throws Exception {
        ExplorerDisplay display=new ExplorerDisplay(ctx);
        ExplorerDisplay.FieldLayout priorGrid=display.fieldLayout(true),priorList=display.fieldLayout(false);
        boolean videos=display.includeVideos();
        var searchFields=new ExplorerDisplay.FieldLayout(Set.of(ExplorerDisplay.Field.NAME,ExplorerDisplay.Field.LOCATION),priorGrid.order());
        display.save(searchFields,priorList,display.fonts(),false,display.thumbnailColumns(),display.density(),
                display.thumbnailRatio(),display.thumbnailOverlay(),display.savedSpacing(),display.thumbnailTitleLines());
        String child="guide";
        byte[] png=UiImageFixture.png(0xff408560,120,80);
        UiImageFixture.install(ctx,key,new AtomicReference<>(png));
        new Prefs(ctx).setExplorerGrid("grid");
        try(Index db=new Index(ctx)){
            db.scan(key,new Source(){
                @Override public String root(){return "root";}
                @Override public void list(String dir,Sink sink,Cancel cancel) throws IOException{
                    if(dir.equals(root())){
                        sink.accept(new Entry(child,"说明目录","",true,-1,-1));
                        sink.accept(new Entry("notes","说明.txt","text/plain",false,35,7));
                        sink.accept(file("coast","海岸.png",png.length));
                        sink.accept(file("snow","雪线.png",png.length));
                    }else sink.accept(file("sub-photo","说明深图.png",png.length));
                }
                @Override public InputStream open(String id){throw new UnsupportedOperationException();}
                @Override public void close(){}
            },()->{},()->{});
            try{
                DeviceUi.foreground();
                try(ActivityScenario<ExplorerActivity> screen=ActivityScenario.launch(new Intent(ctx,ExplorerActivity.class)
                        .putExtra("key",key).putExtra("label","搜索样片").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
                    await(screen,"资源管理器基础目录",a->recycler(a).getAdapter().getItemCount()==4 &&
                            action(a,"说明目录，文件夹")!=null && action(a,"搜索")!=null);
                    AlbumPresentation presentation=new AlbumPresentation(ctx);
                    runExplorerCommand(screen,AppLanguage.text(R.string.pb_explorer_sort_description,
                            presentation.order(key).label(),AppLanguage.text(presentation.descending(key)
                                    ?R.string.pb_sort_descending:R.string.pb_sort_ascending)));
                    await(screen,"在资源管理器打开排序弹窗",a->dialogText("恢复默认值")!=null && dialogText("应用")!=null);
                    screen.moveToState(Lifecycle.State.CREATED);
                    screen.moveToState(Lifecycle.State.RESUMED);
                    await(screen,"离开时关闭排序，恢复后显示原目录",a->dialogText("应用")==null && a.hasWindowFocus()
                            && recycler(a).getAdapter().getItemCount()==4 && action(a,"搜索")!=null);
                    screen.onActivity(a->{
                        assertTrue(action(a,"搜索").performClick());
                        EditText input=a.findViewById(R.id.pb_search_input);
                        input.setText("不匹配");input.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
                        input.setText("说明");input.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
                    });
                    await(screen,"当前层搜索只列匹配的文件和目录",a->recycler(a).getAdapter().getItemCount()==2 &&
                            action(a,"说明.txt，文本文档")!=null && action(a,"说明目录，文件夹")!=null &&
                            action(a,"说明深图.png，图片")==null);
                    screen.moveToState(Lifecycle.State.CREATED);
                    screen.moveToState(Lifecycle.State.RESUMED);
                    await(screen,"停止再恢复后重开当前搜索",a->recycler(a).getAdapter().getItemCount()==2 &&
                            "说明".contentEquals(a.<EditText>findViewById(R.id.pb_search_input).getText()) &&
                            action(a,"说明.txt，文本文档")!=null);
                    boolean[] pathVisible=new boolean[1];
                    screen.onActivity(a->pathVisible[0]=action(a,"当前位置，搜索样片")!=null);
                    screen.recreate();
                    await(screen,"旋转后保存查询和位置",a->{
                        EditText input=a.findViewById(R.id.pb_search_input);
                        return input.isShown() && "说明".contentEquals(input.getText()) &&
                                (action(a,"当前位置，搜索样片")!=null)==pathVisible[0] &&
                                recycler(a).getAdapter().getItemCount()==2 &&
                                action(a,"说明目录，文件夹")!=null && action(a,"说明.txt，文本文档")!=null;
                    });
                    screen.onActivity(a->assertTrue(action(a,"说明目录，文件夹").performClick()));
                    await(screen,"打开匹配文件夹时清空搜索",a->action(a,"搜索")!=null &&
                            action(a,"当前位置，说明目录")!=null && action(a,"说明深图.png，图片")!=null);
                    screen.onActivity(a->assertTrue(action(a,"返回 搜索样片").performClick()));
                    await(screen,"回到父层保留未过滤列表",a->action(a,"海岸.png，图片")!=null);
                    screen.onActivity(a->{
                        assertTrue(action(a,"搜索").performClick());
                        a.<EditText>findViewById(R.id.pb_search_input).setText("海岸");
                    });
                    await(screen,"搜索匹配一张照片",a->recycler(a).getAdapter().getItemCount()==1 &&
                            action(a,"海岸.png，图片")!=null);
                    openAndCheckScope(screen,"海岸.png，图片","coast",null,true,2);
                    await(screen,"返回搜索保留查询",a->a.hasWindowFocus() && action(a,"海岸.png，图片")!=null &&
                            action(a,"关闭搜索")!=null);
                    screen.onActivity(ExplorerActivity::onBackPressed);
                    await(screen,"返回键先关闭搜索",a->action(a,"搜索")!=null && recycler(a).getAdapter().getItemCount()==4);
                    screen.onActivity(a->assertTrue(action(a,"查看整册的图片").performClick()));
                    await(screen,"遍历范围已打开",a->action(a,"返回文件夹展示")!=null && action(a,"说明深图.png，图片")!=null);
                    screen.onActivity(a->{
                        assertTrue(action(a,"搜索").performClick());
                        EditText input=a.findViewById(R.id.pb_search_input);
                        input.setText("说明");
                        input.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
                    });
                    await(screen,"遍历搜索仅列当前子树图片且搜索栏进场完成",a->{
                        View scope=action(a,"返回文件夹展示");
                        return recycler(a).getAdapter().getItemCount()==1 && action(a,"说明深图.png，图片，位置：说明目录")!=null
                                && action(a,"说明.txt，文本文档")==null && scope!=null && scope.isLaidOut()
                                && !scope.isLayoutRequested() && ((View)scope.getParent()).getTranslationX()==0f;
                    });
                    screen.onActivity(a->{
                        assertTraversalAction(a,"返回文件夹展示","遍历图片",true);
                        View scope=a.findViewById(R.id.pb_explorer_folder_mode);
                        View editor=a.findViewById(R.id.pb_search_input);
                        int[] scopeAt=new int[2],editorAt=new int[2];
                        scope.getLocationOnScreen(scopeAt);editor.getLocationOnScreen(editorAt);
                        assertEquals("搜索输入和范围按钮同排",editorAt[1]+editor.getHeight()/2,
                                scopeAt[1]+scope.getHeight()/2,1);
                        assertTrue(scope.performClick());
                    });
                    await(screen,"切换范围时关闭搜索",a->action(a,"搜索")!=null && action(a,"说明.txt，文本文档")!=null);
                }
            }finally{db.clear(key);new ReadingProgress(ctx).clear(key);}
        }finally{display.save(priorGrid,priorList,display.fonts(),videos,display.thumbnailColumns(),display.density(),
                display.thumbnailRatio(),display.thumbnailOverlay(),display.savedSpacing(),display.thumbnailTitleLines());}
    }
    private void openAndCheckScope(ActivityScenario<ExplorerActivity> screen,String label,String imageId,
                                   String scope,boolean direct,int count){
        Instrumentation.ActivityMonitor monitor=ins.addMonitor(GalleryActivity.class.getName(),null,false);
        try{
            screen.onActivity(a->assertTrue(action(a,label).performClick()));
            GalleryActivity gallery=(GalleryActivity)ins.waitForMonitorWithTimeout(monitor,6000);
            assertNotNull(gallery);
            assertEquals(imageId,gallery.getIntent().getStringExtra("openId"));
            assertEquals(scope,gallery.getIntent().getStringExtra(AlbumPresentation.SCOPE));
            assertEquals(direct,gallery.getIntent().getBooleanExtra(AlbumPresentation.DIRECT,false));
            assertTrue(gallery.getIntent().getBooleanExtra("fromExplorer",false));
            long end=SystemClock.uptimeMillis()+7000;boolean[] ready={false};
            while(SystemClock.uptimeMillis()<end&&!ready[0]){
                ins.runOnMainSync(()->{
                    ViewPager2 pager=(ViewPager2)find(gallery.getWindow().getDecorView(),v->v instanceof ViewPager2);
                    if(pager==null || !pager.isShown() || pager.getAdapter()==null
                            || pager.getAdapter().getItemCount()!=count)return;
                    String filename=label.substring(0,label.indexOf('，'));
                    View image=dev.picbranch.ui.GalleryDeviceTest.visibleReaderImage(gallery);
                    // The viewer now exposes its tool toggle on the current photo, not a separate handle.
                    ready[0]=image instanceof ImageView photo && photo.getDrawable()!=null
                            && filename.contentEquals(String.valueOf(image.getContentDescription()))
                            && image.createAccessibilityNodeInfo().getActionList().stream().anyMatch(op->
                            op.getId()==AccessibilityNodeInfo.ACTION_CLICK && AppLanguage.text(R.string.pb_reader_tools_toggle)
                            .contentEquals(String.valueOf(op.getLabel())));
                });
                SystemClock.sleep(40);
            }
            ins.runOnMainSync(gallery::onBackPressed);
            assertTrue("查看器继续使用二级页选中的范围",ready[0]);
        }finally{ins.removeMonitor(monitor);}
    }
    private static Entry file(String id,String name,int size){return new Entry(id,name,"image/png",false,size,7);}

    private static void assertTraversalAction(ExplorerActivity activity,String description,String state,boolean selected){
        View scope=activity.findViewById(R.id.pb_explorer_scope);
        View folders=activity.findViewById(R.id.pb_explorer_folder_mode);
        assertNotNull(scope);
        assertNotNull(folders);
        assertSame(selected?folders:scope,action(activity,description));
        assertSame(selected?scope:folders,action(activity,state));
        assertScopeChoice(scope,selected);
        assertScopeChoice(folders,!selected);
    }

    private static void assertScopeChoice(View scope,boolean selected){
        assertTrue(scope instanceof ImageButton button && button.getDrawable()!=null);
        assertTrue(scope.isAttachedToWindow() && scope.isLaidOut() && scope.isShown());
        int target=toDp(scope,48);
        assertTrue(scope.getWidth()>=toDp(scope,30) && scope.getHeight()>=target);
        Rect visible=new Rect();
        boolean inViewport=scope.getLocalVisibleRect(visible);
        View row=(View)scope.getParent();
        assertTrue("范围按钮保留完整可见的触控区，边界 "+visible+"，实际 "+scope.getWidth()+"×"+scope.getHeight()
                        +"，期望 "+target+"，所在行宽 "+row.getWidth()+"，所在行横移 "+row.getTranslationX(),
                inViewport && visible.width()>=scope.getWidth() && visible.height()>=scope.getHeight());
        AccessibilityNodeInfo node=scope.createAccessibilityNodeInfo();
        assertTrue(node.isClickable() && node.isFocusable());
        assertEquals(selected,node.isSelected());
        assertTrue(node.isCheckable());
        assertEquals(selected,node.isChecked());
    }
    private static RecyclerView recycler(ExplorerActivity a){return (RecyclerView)find(a.getWindow().getDecorView(),v->v instanceof RecyclerView);}
    private static ExplorerChrome chrome(ExplorerActivity a){return (ExplorerChrome)find(a.getWindow().getDecorView(),v->v instanceof ExplorerChrome);}
    private static boolean firstRowBelowChrome(ExplorerActivity activity,boolean expected){
        RecyclerView list=recycler(activity);
        RecyclerView.ViewHolder first=list.findViewHolderForAdapterPosition(0);
        ExplorerChrome chrome=chrome(activity);
        if(first==null || !chrome.isLaidOut() || list.isLayoutRequested())return false;
        int[] item=new int[2],bar=new int[2];
        first.itemView.getLocationOnScreen(item);chrome.getLocationOnScreen(bar);
        boolean below=item[1]>=bar[1]+chrome.getHeight();
        return below==expected && item[1]+first.itemView.getHeight()>bar[1]+chrome.getHeight();
    }
    private static int firstVisible(ExplorerActivity a){
        return ((GridLayoutManager)recycler(a).getLayoutManager()).findFirstVisibleItemPosition();
    }
    private static View action(android.app.Activity a,String label){
        return find(a.getWindow().getDecorView(),v->{
            String actual=String.valueOf(v.getContentDescription());
            return v.isShown() && (actual.equals(label) || actual.startsWith(label+AppLanguage.text(R.string.pb_explorer_accessibility_separator)));
        });
    }
    private static View displayReset(ExplorerActivity activity){
        // ExplorerChrome also owns a hidden "reset" action for the cover picker. It finishes
        // the activity and must never be clicked instead of the display dialog's neutral action.
        View panel=dialogView(v->v instanceof DisplayModePanel && v.isShown() && v.hasWindowFocus());
        if(panel==null || panel.getDisplay()==null || panel.getDisplay().getDisplayId()!=DeviceUi.verifiedDisplay()
                || panel.getRootView()==activity.getWindow().getDecorView())return null;
        View reset=panel.getRootView().findViewById(android.R.id.button3);
        return reset instanceof TextView text && reset.isShown() && reset.isEnabled() && reset.isClickable()
                && SettingsDefaults.label().contentEquals(text.getText())?reset:null;
    }
    private static View dialogText(String label){
        return dialogView(v->v.isShown() && v instanceof TextView text && label.contentEquals(text.getText()));
    }
    private static View dialogView(Predicate<View> test){
        for(View root:WindowInspector.getGlobalWindowViews()){
            View found=find(root,test);
            if(found!=null)return found;
        }
        return null;
    }
    private static void await(ActivityScenario<ExplorerActivity> screen,String step,Predicate<ExplorerActivity> ready){
        long end=SystemClock.uptimeMillis()+7000;boolean[] ok={false};
        while(SystemClock.uptimeMillis()<end){
            try{screen.onActivity(a->ok[0]=ready.test(a));}
            catch(NullPointerException failure){
                throw new AssertionError("检查步骤 "+step+"，Activity 状态 "+screen.getState(),failure);
            }
            if(ok[0])return;SystemClock.sleep(35);
        }
        String[] viewport={""};
        screen.onActivity(a->{
            RecyclerView r=recycler(a);
            if(r==null)return;
            var layout=(GridLayoutManager)r.getLayoutManager();
            var visible=new java.util.ArrayList<String>();
            for(int i=0;i<Math.min(16,r.getChildCount());i++){
                View item=r.getChildAt(i);
                visible.add(r.getChildAdapterPosition(item)+":"+item.getContentDescription());
            }
            viewport[0]="，范围 "+layout.findFirstVisibleItemPosition()+"–"+layout.findLastVisibleItemPosition()+
                    "，项目 "+r.getAdapter().getItemCount()+"，待布局 "+r.hasPendingAdapterUpdates()+"/"+r.isLayoutRequested()+
                    "，绑定 "+visible;
        });
        fail("未完成 "+step+viewport[0]);
    }
}
