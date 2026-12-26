package dev.picbranch;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.Entry;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

public final class HomeSearchDeviceTest {
    @Rule public final DisplayPrefsRule display=new DisplayPrefsRule();

    @Test public void systemAndCustomAlbumsFilterVisibleTitlesAndLocationsSeparately() throws Exception {
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
            await(screen,"初始相册列表加载",a->shelf(a).loaded() && described(a,"首页相册")!=null);
            LibraryShelf.Album camera=new LibraryShelf.Album("media.camera","原相册名","external_primary / DCIM/Camera/",
                    3,null,1,0,"周末相册",null);
            LibraryShelf.Album downloads=new LibraryShelf.Album("media.downloads","下载","external_primary / Download/",
                    2,null,1);
            LibraryShelf.Album phone=new LibraryShelf.Album("local.trip","出行","primary:Pictures/2026/旅行",4,null,1);
            LibraryShelf.Album nas=new LibraryShelf.Album("smb.nas","nas.local/Media/冬季","nas.local/Media/冬季",8,null,1);
            screen.onActivity(a->{
                shelf(a).replace(List.of(camera,downloads),List.of(phone,nas),false,false);
                open(a);
                input(a,"ＤＣＩＭ 周末相册");
            });
            await(screen,"系统相册名称和显示位置",a->shelf(a).positionOf(camera.key)>=0 &&
                    shelf(a).positionOf(downloads.key)<0);
            screen.onActivity(a->input(a,"原相册名"));
            await(screen,"相册只匹配显示名称",a->shownText(a,"未找到匹配的相册"));
            screen.onActivity(a->a.selectTab(HomeNavigation.CUSTOM));
            await(screen,"换标签结束系统相册搜索",a->!editor(a).isShown() && shelf(a).positionOf(nas.key)>=0 &&
                    shelf(a).positionOf(phone.key)>=0);
            screen.onActivity(a->{open(a);input(a,"NAS.LOCAL/Media");});
            await(screen,"按 SMB 位置筛选",a->shelf(a).positionOf(nas.key)>=0 && shelf(a).positionOf(phone.key)<0);
            screen.onActivity(a->input(a,"Pictures/2026"));
            await(screen,"按本地位置筛选",a->shelf(a).positionOf(phone.key)>=0 && shelf(a).positionOf(nas.key)<0);
            screen.onActivity(MainActivity::onBackPressed);
            await(screen,"返回关闭搜索并恢复相册",a->!editor(a).isShown() && shelf(a).positionOf(phone.key)>=0 &&
                    shelf(a).positionOf(nas.key)>=0 && described(a,"添加连接")!=null);
        }
    }

    @Test public void historySearchKeepsGroupingAndExcludesUnavailableRecords() throws Exception {
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        Prefs prefs=new Prefs(app);
        boolean oldGrouping=prefs.groupHistoryByAlbum();
        String token=UUID.randomUUID().toString();
        String imported="local."+token,unavailable="media."+token;
        String coast="Content"+token,forest="Forest"+token,noAccess="content://media/external/images/media/0";
        SharedPreferences sources=app.getSharedPreferences("picture-sources",Context.MODE_PRIVATE);
        ViewingHistory history=App.get(app).history();
        AlbumPresentation names=new AlbumPresentation(app);
        try{
            sources.edit().putString(imported,fixtureTree(app,token))
                    .commit();
            names.setTitle(imported,null,"徒步相册");
            history.record(imported,"原始相册",entry(coast,"海岸.png"),1);
            history.record(imported,"原始相册",entry(forest,"树林.png"),1);
            history.record(unavailable,"不可访问相册",entry(noAccess,"未授权样片.png"),1);
            prefs.setGroupHistoryByAlbum(true);
            DeviceUi.foreground();
            try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
                screen.onActivity(a->a.selectTab(HomeNavigation.HISTORY));
                await(screen,"历史分组已加载",a->shownText(a,"徒步相册  ·  2 张"));
                screen.onActivity(a->{open(a);input(a,"海岸");});
                await(screen,"历史按文件名筛选并保留相册分组",a->thumbnailFillsHistoryRow(a,"海岸.png") &&
                        !shownText(a,"树林.png") && shownText(a,"徒步相册  ·  1 张"));
                screen.onActivity(a->input(a,"徒步相册"));
                await(screen,"历史按当前相册标题筛选",a->shownText(a,"树林.png") && shownText(a,"徒步相册  ·  2 张"));
                screen.onActivity(a->input(a,"未授权样片"));
                await(screen,"过滤未授权历史",a->shownText(a,"未找到匹配的历史记录"));
                screen.onActivity(a->{a.onBackPressed();assertTrue(described(a,"按图片").performClick());});
                screen.onActivity(a->{open(a);input(a,"树林");});
                await(screen,"按图片模式保持无分组",a->thumbnailFillsHistoryRow(a,"树林.png") && !shownText(a,"海岸.png") &&
                        !shownText(a,"徒步相册  ·  1 张"));
                screen.onActivity(a->((ViewGroup)historyTitle(a,"树林.png").getParent()).getChildAt(1).setVisibility(View.GONE));
                await(screen,"隐藏详情后历史行仍保留默认正方形",a->{
                    if(!thumbnailFillsHistoryRow(a,"树林.png"))return false;
                    View row=historyList(a).findContainingItemView(historyTitle(a,"树林.png"));
                    return row.getHeight()==Math.round(70*row.getResources().getDisplayMetrics().density);
                });
                int[] initialHeight={0};
                screen.onActivity(a->{
                    TextView label=historyTitle(a,"树林.png");
                    initialHeight[0]=historyList(a).findContainingItemView(label).getHeight();
                    label.setTextSize(TypedValue.COMPLEX_UNIT_PX,initialHeight[0]);
                });
                await(screen,"标题加大后，封面仍铺满增高的历史行",a->thumbnailFillsHistoryRow(a,"树林.png") &&
                        historyList(a).findContainingItemView(historyTitle(a,"树林.png")).getHeight()>initialHeight[0]);
            }
        }finally{
            history.remove(imported,coast);
            history.remove(imported,forest);
            history.remove(unavailable,noAccess);
            sources.edit().remove(imported).commit();
            names.setTitle(imported,null,null);
            prefs.setGroupHistoryByAlbum(oldGrouping);
        }
    }

    @Test public void settingSearchRestoresInputAndMatchesSynonymsAndSectionsFromBothEntries() throws Exception {
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
            screen.onActivity(a->{
                a.selectTab(HomeNavigation.SETTINGS);
                open(a);
                input(a,"胶片带");
            });
            await(screen,"设置关键词过滤真实选项",a->shownText(a,"底部胶片带") &&
                    shownText(a,"阅读与导航 › 翻页与显示") && !shownText(a,"软件字体"));
            screen.recreate();
            await(screen,"设置搜索状态重建",a->editor(a).isShown() && "胶片带".contentEquals(editor(a).getText()) &&
                    shownText(a,"底部胶片带") && shownText(a,"阅读与导航 › 翻页与显示") && !shownText(a,"软件字体"));
            screen.onActivity(a->input(a,"界面与性能"));
            await(screen,"设置按分组查询",a->shownText(a,"软件字体") &&
                    shownText(a,AppLanguage.text(R.string.pb_settings_scan_threads)) &&
                    !shownText(a,"阅读与导航"));
            screen.onActivity(a->input(a,"详情列表密度"));
            await(screen,"设置查找资源管理器子选项",a->shownText(a,"列表显示密度") &&
                    shownTextStartingWith(a,"二级资源管理器 › 详细信息") && !shownText(a,"软件字体"));
            screen.onActivity(a->assertTrue(described(a,"清除搜索").performClick()));
            await(screen,"清空保留输入框并恢复所有设置",a->editor(a).isShown() && shownText(a,"阅读与导航") &&
                    shownText(a,"软件字体"));
            screen.onActivity(MainActivity::onBackPressed);
            await(screen,"返回先恢复设置页工具栏",a->!editor(a).isShown() && described(a,"搜索")!=null &&
                    shownText(a,"软件字体"));
            screen.onActivity(MainActivity::onBackPressed);
            await(screen,"第二次返回才离开设置页",a->described(a,"首页相册")!=null && !shownText(a,"软件字体"));
        }
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(a->{open(a);input(a,"ＨＤＲ");});
            await(screen,"独立设置入口使用相同搜索",a->shownText(a,"显示 Ultra HDR") &&
                    shownText(a,"画质与背景 › 解码与采样") && !shownText(a,"软件字体"));
            screen.onActivity(SettingsActivity::onBackPressed);
            await(screen,"独立设置返回先关闭搜索",a->!editor(a).isShown() && described(a,"返回")!=null);
        }
    }

    @Test public void historyRestoresVisiblePhotoAfterAlbumReorderAndSearchRecreation()throws Exception{
        var ins=InstrumentationRegistry.getInstrumentation();
        Context ctx=ins.getTargetContext();
        App app=App.get(ctx);
        ViewingHistory original=app.history();
        String storage="history-anchor-"+UUID.randomUUID();
        Context isolated=new ContextWrapper(ctx){
            @Override public SharedPreferences getSharedPreferences(String ignored,int mode){return ctx.getSharedPreferences(storage,mode);}
        };
        ViewingHistory history=new ViewingHistory(isolated);
        var historyField=App.class.getDeclaredField("history");
        historyField.setAccessible(true);
        Prefs prefs=new Prefs(ctx);
        boolean oldGrouping=prefs.groupHistoryByAlbum();
        String first="local.A-"+storage,second="local.B-"+storage;
        SharedPreferences sources=ctx.getSharedPreferences("picture-sources",Context.MODE_PRIVATE);
        String tree=fixtureTree(ctx,storage);
        try{
            historyField.set(app,history);
            sources.edit().putString(first,tree).putString(second,tree).commit();
            prefs.setGroupHistoryByAlbum(true);
            for(int i=0;i<30;i++)history.record(first,"回看甲",entry("a"+i,"甲-"+i+".png"),1);
            for(int i=0;i<30;i++)history.record(second,"回看乙",entry("b"+i,"乙-"+i+".png"),1);
            DeviceUi.foreground();
            try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
                screen.onActivity(a->a.selectTab(HomeNavigation.HISTORY));
                await(screen,"两组回看历史均加载",a->historyList(a)!=null&&historyList(a).getAdapter().getItemCount()==62);
                // 乙20 是第十张图。组头占一个位置，故首屏稳定锚点为位置 10。
                int offset=-6;
                screen.onActivity(a->historyLayout(a).scrollToPositionWithOffset(10,offset));
                await(screen,"历史区域已滚到旧图",a->atHistoryAnchor(a,10,"乙-20.png",offset));
                screen.moveToState(Lifecycle.State.STARTED);
                history.record(first,"回看甲",entry("a1","甲-1.png"),1);
                screen.moveToState(Lifecycle.State.RESUMED);
                await(screen,"同一旧图跟随整个分组重排，偏移不变",a->atHistoryAnchor(a,41,"乙-20.png",offset));

                screen.onActivity(a->{open(a);input(a,"乙-3.png");});
                await(screen,"搜索只显示匹配照片及其组头",a->historyList(a)!=null &&
                        historyList(a).getAdapter().getItemCount()==2&&shownText(a,"乙-3.png"));
                screen.recreate();
                await(screen,"重建后恢复查询",a->editor(a).isShown()&&"乙-3.png".contentEquals(editor(a).getText())&&shownText(a,"乙-3.png"));
                screen.onActivity(MainActivity::onBackPressed);
                await(screen,"退出搜索回到原来深度",a->atHistoryAnchor(a,41,"乙-20.png",offset));
                int[] followingOffset={0};
                screen.onActivity(a->{
                    View neighbour=historyLayout(a).findViewByPosition(42);
                    assertNotNull(neighbour);
                    followingOffset[0]=historyLayout(a).getDecoratedTop(neighbour)-historyList(a).getPaddingTop();
                });
                screen.moveToState(Lifecycle.State.STARTED);
                history.record(second,"回看乙",entry("b20","乙-20.png"),1);
                screen.moveToState(Lifecycle.State.RESUMED);
                await(screen,"首个可见照片被提到最近区时仍保持原片段",a->historyList(a)!=null&&
                        historyLayout(a).findFirstVisibleItemPosition()>0&&
                        atHistoryRow(a,11,"乙-19.png",followingOffset[0]));
                screen.onActivity(a->historyLayout(a).scrollToPositionWithOffset(0,0));
                await(screen,"真实滚动回到最近记录",a->historyList(a)!=null && historyLayout(a).findFirstVisibleItemPosition()==0);
                screen.moveToState(Lifecycle.State.STARTED);
                history.record(second,"回看乙",entry("b1","乙-1.png"),1);
                screen.moveToState(Lifecycle.State.RESUMED);
                // HistoryPane hides previous rows while checking access after resume.
                await(screen,"顶部继续展示最新组和记录",a->historyList(a)!=null &&
                        historyLayout(a).findFirstVisibleItemPosition()==0&&shownText(a,"乙-1.png"));
            }
        }finally{
            historyField.set(app,original);
            sources.edit().remove(first).remove(second).commit();
            prefs.setGroupHistoryByAlbum(oldGrouping);
            ctx.deleteSharedPreferences(storage);
        }
    }

    @Test public void revokedTreeHidesWarmCoverAndHistoryUntilTheGrantReturns() throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        App app=App.get(context);
        String token=UUID.randomUUID().toString(),key="local."+token;
        String granted=fixtureTree(context,token);
        String revoked=android.provider.DocumentsContract.buildTreeDocumentUri(
                "com.android.externalstorage.documents","primary:PicBranchAudit-"+token).toString();
        SharedPreferences sources=context.getSharedPreferences("picture-sources",Context.MODE_PRIVATE);
        Entry image=entry("audit-"+token,"audit-"+token+".png");
        try(var index=new dev.picbranch.index.Index(context)){
            try{
                assertTrue(sources.edit().putString(key,granted).commit());
                assertTrue(app.catalog().canShowAlbum(key));
                index.scan(key,new dev.picbranch.core.Source(){
                    public String root(){return "root";}
                    public void list(String directory,dev.picbranch.core.Sink sink,dev.picbranch.core.Cancel cancel)
                            throws java.io.IOException{sink.accept(image);}
                    public java.io.InputStream open(String id){throw new UnsupportedOperationException();}
                    public void close(){}
                },()->{},()->{});
                app.history().record(key,"Offline audit",image,1);
                DeviceUi.foreground();
                try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
                    screen.onActivity(a->a.selectTab(HomeNavigation.CUSTOM));
                    await(screen,"离线且仍授权的封面",a->hasAlbum(a,key,true));
                    screen.onActivity(a->a.selectTab(HomeNavigation.HISTORY));
                    await(screen,"已授权历史可见",a->shownText(a,image.name));
                    // Switch the isolated record to an ungranted authority without changing
                    // its identity, index, history, or any real system grant.
                    screen.moveToState(Lifecycle.State.STARTED);
                    assertTrue(sources.edit().putString(key,revoked).commit());
                    screen.moveToState(Lifecycle.State.RESUMED);
                    await(screen,"历史刷新后不可见",a->historyList(a)!=null && !shownText(a,image.name));
                    screen.onActivity(a->a.selectTab(HomeNavigation.CUSTOM));
                    await(screen,"原封面已隐藏",a->hasAlbum(a,key,false));
                    assertFalse(app.catalog().canShowAlbum(key));
                    assertFalse(app.sources().homeReadableKeys().contains(key));
                    assertThrows(java.io.IOException.class,()->app.catalog().open(key,image.id));
                    assertEquals(1,index.count(key));
                    assertTrue(app.history().recent().stream().anyMatch(item->item.source().equals(key)));
                    screen.moveToState(Lifecycle.State.STARTED);
                    assertTrue(sources.edit().putString(key,granted).commit());
                    screen.moveToState(Lifecycle.State.RESUMED);
                    await(screen,"重新授权后恢复封面",a->hasAlbum(a,key,true));
                    screen.onActivity(a->a.selectTab(HomeNavigation.HISTORY));
                    await(screen,"重新授权后恢复历史",a->shownText(a,image.name));
                }
            }finally{
                app.history().remove(key,image.id);
                sources.edit().remove(key).commit();
                index.clear(key);
            }
        }
    }

    private static boolean hasAlbum(Activity activity,String key,boolean visible){
        return shelf(activity).importedAlbums().stream().anyMatch(album->key.equals(album.key)
                && album.readable==visible && (album.cover!=null)==visible);
    }

    private static String fixtureTree(Context context,String id){
        return android.provider.DocumentsContract.buildTreeDocumentUri(context.getPackageName()+".startupfixture",id).toString();
    }

    private static RecyclerView historyList(Activity activity){
        return (RecyclerView)described(activity,"看图历史列表");
    }

    private static LinearLayoutManager historyLayout(Activity activity){
        return (LinearLayoutManager)historyList(activity).getLayoutManager();
    }

    private static boolean atHistoryAnchor(Activity activity,int position,String title,int offset){
        return historyList(activity)!=null && historyLayout(activity).findFirstVisibleItemPosition()==position &&
                atHistoryRow(activity,position,title,offset);
    }

    private static boolean atHistoryRow(Activity activity,int position,String title,int offset){
        RecyclerView list=historyList(activity);
        LinearLayoutManager layout=(LinearLayoutManager)list.getLayoutManager();
        View child=layout.findViewByPosition(position);
        return child!=null && String.valueOf(child.getContentDescription()).startsWith(title+"，") &&
                layout.getDecoratedTop(child)-list.getPaddingTop()==offset;
    }

    @Test public void sixToolbarActionsFitA320DpHeader() throws Exception {
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
            screen.onActivity(a->{
                LibraryFrame frame=new LibraryFrame(a,"图枝");
                float density=a.getResources().getDisplayMetrics().density;
                int target=Math.round(48*density);
                ImageButton[] actions=new ImageButton[6];
                int[] icons={R.drawable.ic_home_grid,R.drawable.ic_home_list,R.drawable.ic_home_sort,
                        R.drawable.ic_home_display,R.drawable.ic_home_add,R.drawable.ic_search};
                for(int i=0;i<actions.length;i++){
                    actions[i]=a.iconButton(icons[i],"动作 "+i,()->{});
                    frame.actions.addView(actions[i],new LinearLayout.LayoutParams(target,target));
                }
                frame.title("图枝",false);
                int width=Math.round(320*density),height=Math.round(640*density);
                int w=View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY);
                int h=View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY);
                for(int layout=0;layout<2;layout++){
                    frame.measure(w,h);
                    frame.layout(0,0,width,height);
                }
                int iconSize=target-2*Math.round(12*density);
                for(ImageButton action:actions){
                    assertEquals(target,action.getWidth());
                    assertEquals(target,action.getHeight());
                    assertTrue(action.getLeft()>=0);
                    assertTrue(action.getRight()<=frame.actions.getWidth());
                    RectF glyph=new RectF(0,0,action.getDrawable().getIntrinsicWidth(),action.getDrawable().getIntrinsicHeight());
                    action.getImageMatrix().mapRect(glyph);
                    assertEquals(iconSize,glyph.width(),1f);
                    assertEquals(iconSize,glyph.height(),1f);
                }
            });
        }
    }

    private static Entry entry(String id,String name){return new Entry(id,name,"image/png",false,128,1);}
    private static ShelfAlbums shelf(Activity a){
        View view=find(a.getWindow().getDecorView(),v->"首页相册".contentEquals(String.valueOf(v.getContentDescription())));
        return (ShelfAlbums)((RecyclerView)view).getAdapter();
    }
    private static void open(Activity a){
        View button=described(a,"搜索");
        assertNotNull(button);
        assertTrue(button.performClick());
    }
    private static EditText editor(Activity a){return a.findViewById(R.id.pb_search_input);}
    private static void input(Activity a,String query){editor(a).setText(query);}
    private static boolean shownText(Activity a,String text){
        return find(a.getWindow().getDecorView(),v->v instanceof TextView label && v.isShown() &&
                text.contentEquals(label.getText()))!=null;
    }

    private static boolean thumbnailFillsHistoryRow(MainActivity activity,String name){
        RecyclerView listing=historyList(activity);
        if(listing==null)return false;
        View label=historyTitle(activity,name);
        if(label==null)return false;
        View row=listing.findContainingItemView(label);
        if(row==null || !(find(row,v->v instanceof ImageView) instanceof ImageView photo))return false;
        int square=Math.round(70*row.getResources().getDisplayMetrics().density);
        int labelsHeight=((View)label.getParent()).getHeight();
        int[] rowPosition=new int[2],photoPosition=new int[2];
        row.getLocationInWindow(rowPosition);
        photo.getLocationInWindow(photoPosition);
        boolean rtl=row.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL;
        int rowStart=rowPosition[0]+(rtl?row.getWidth():0);
        int photoStart=photoPosition[0]+(rtl?photo.getWidth():0);
        return photo.getHeight()==Math.max(square,labelsHeight) && photo.getHeight()==row.getHeight()
                && photoPosition[1]==rowPosition[1] && photoStart==rowStart && photo.getWidth()==square;
    }

    private static TextView historyTitle(MainActivity activity,String name){
        return (TextView)find(historyList(activity),
                v->v instanceof TextView title && title.isShown() && name.contentEquals(title.getText()));
    }
    private static boolean shownTextStartingWith(Activity a,String prefix){
        return find(a.getWindow().getDecorView(),v->v instanceof TextView label && v.isShown() &&
                label.getText().toString().startsWith(prefix))!=null;
    }
    private static View described(Activity a,String text){
        return find(a.getWindow().getDecorView(),v->v.isShown() && text.contentEquals(String.valueOf(v.getContentDescription())));
    }
    private static View find(View view,Predicate<View> accepts){
        if(accepts.test(view))return view;
        if(view instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){
            View found=find(group.getChildAt(i),accepts);
            if(found!=null)return found;
        }
        return null;
    }
    private static <A extends Activity> void await(ActivityScenario<A> screen,String phase,Predicate<A> check){
        long deadline=SystemClock.uptimeMillis()+8000;
        boolean[] ready={false};
        while(SystemClock.uptimeMillis()<deadline){
            screen.onActivity(a->ready[0]=check.test(a));
            if(ready[0])return;
            SystemClock.sleep(35);
        }
        fail(phase);
    }
}
