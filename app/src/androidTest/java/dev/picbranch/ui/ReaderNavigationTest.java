package dev.picbranch.ui;

import dev.picbranch.AppLanguage;
import dev.picbranch.R;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.ListView;
import android.widget.TextView;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.AlbumPresentation;
import dev.picbranch.Catalog;
import dev.picbranch.DeviceUi;
import dev.picbranch.Prefs;
import dev.picbranch.ReadingProgress;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.PhotoSearch;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion=29)
public final class ReaderNavigationTest {
    private Context context;
    private SharedPreferences raw;
    private Map<String,?> previous;
    private ReaderOptions options;
    private ReadingProgress marks;
    private String key;
    private Index index;
    @Before public void start() throws Exception {
        context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        raw=context.getSharedPreferences("reader-controls",Context.MODE_PRIVATE);
        previous=new HashMap<>(raw.getAll());raw.edit().clear().commit();
        options=new ReaderOptions(context);options.put("film",true);options.put("seek",true);
        options.put("transition","none");options.put("seconds",1);
        String rawKey=UUID.randomUUID().toString();key="nav-test."+rawKey;
        index=new Index(context);marks=new ReadingProgress(context);
        UiImageFixture.install(context,key,new AtomicReference<>(UiImageFixture.png(0xff547885,480,300)));
        seed(false);seed(true);
    }
    @After public void end() {
        if(index!=null){index.clear(key);index.close();}
        if(marks!=null && key!=null)marks.clear(key);
        if(raw!=null && previous!=null){
            SharedPreferences.Editor ed=raw.edit().clear();previous.forEach((k,v)->{
                if(v instanceof Boolean)ed.putBoolean(k,(boolean)v);
                else if(v instanceof Number)ed.putInt(k,((Number)v).intValue());
                else if(v instanceof String)ed.putString(k,(String)v);
            });ed.commit();
        }
    }
    private void seed(boolean extra)throws IOException {
        index.scan(key,new Source(){
            public String root(){return "";}
            public void list(String id,Sink s,Cancel cancel)throws IOException{
                if(id.isEmpty()){s.accept(new Entry("A","甲","",true,0,0));s.accept(new Entry("B","乙","",true,0,0));return;}
                for(int i=0;i<16;i++)s.accept(new Entry(id+i,id+i+".png","image/png",false,981,2));
                if(extra && id.equals("A"))s.accept(new Entry("A16","追加.png","image/png",false,981,2));
            }
            public InputStream open(String id){throw new AssertionError();}
            public void close(){}
        },()->{},()->{});
    }
    private ActivityScenario<GalleryActivity> open(String id){
        return open(id,null,false);
    }
    private ActivityScenario<GalleryActivity> open(String id,String parent,boolean direct){
        try { DeviceUi.foreground(); }
        catch(IOException e){throw new AssertionError("无法进入前台测试窗口",e);}
        return ActivityScenario.launch(new Intent(context,GalleryActivity.class).putExtra("key",key)
            .putExtra("label","导航夹具").putExtra("openId",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(AlbumPresentation.SCOPE,parent).putExtra(AlbumPresentation.DIRECT,direct));
    }
    private static void waitFor(ActivityScenario<GalleryActivity> s,Predicate<GalleryActivity> condition){
        GalleryDeviceTest.waitFor(s,condition);
    }
    private static View find(View root,Predicate<View> match){
        if(root==null || match.test(root))return root;
        if(root instanceof ViewGroup){ViewGroup g=(ViewGroup)root;for(int i=0;i<g.getChildCount();i++){
            View v=find(g.getChildAt(i),match);if(v!=null)return v;
        }}return null;
    }
    private static View label(GalleryActivity a,String value){
        return find(a.getWindow().getDecorView(),v->v.isShown() && (value.equals(v.getContentDescription())
            || v instanceof TextView && value.equals(((TextView)v).getText().toString())));
    }
    private void assertMark(ActivityScenario<GalleryActivity> s,String id){
        waitFor(s,a->{
            ReadingProgress.Mark m=marks.get(key);
            if(m==null || !m.id.equals(id) || m.total!=33)return false;
            ViewPager2 pager=GalleryDeviceTest.pager(a);
            RecyclerView list;
            if(pager.isShown()){
                if(pager.getCurrentItem()!=m.position)return false;
                list=(RecyclerView)pager.getChildAt(0);
            }else list=(RecyclerView)label(a,AppLanguage.text(R.string.pb_reader_continuous_a11y));
            if(list==null)return false;
            RecyclerView.ViewHolder holder=list.findViewHolderForAdapterPosition(m.position);
            return holder!=null && holder.itemView.getGlobalVisibleRect(new android.graphics.Rect()) &&
                find(holder.itemView,v->v instanceof ZoomImage && ((ZoomImage)v).getDrawable()!=null)!=null;
        });
    }
    private static void press(ActivityScenario<GalleryActivity> s,String label){
        waitFor(s,a->{
            if(!a.hasWindowFocus())return false;
            View target=label(a,label);
            if(target!=null)return target.performClick();
            View handle=GalleryDeviceTest.readerImage(a);
            if(handle!=null)handle.performClick();
            return false;
        });
    }
    private static void dialogEntry(ActivityScenario<GalleryActivity> s,String item){
        waitFor(s,a->{
            for(View r:WindowInspector.getGlobalWindowViews()){
                ListView list=(ListView)find(r,v->v instanceof ListView && v.isShown());
                if(list==null)continue;
                for(int j=0;j<list.getCount();j++)if(item.equals(list.getItemAtPosition(j)))
                    return list.performItemClick(list.getChildAt(j-list.getFirstVisiblePosition()),j,list.getItemIdAtPosition(j));
            }return false;
        });
    }
    private void settings(ActivityScenario<GalleryActivity> s,Runnable change){
        s.moveToState(Lifecycle.State.CREATED);change.run();s.moveToState(Lifecycle.State.RESUMED);
    }

    private static void dragUp(ActivityScenario<GalleryActivity> screen,boolean cancel){
        int[] point=new int[2];
        float[] travel=new float[1];
        waitFor(screen,a->a.hasWindowFocus() && GalleryDeviceTest.readerImage(a)!=null);
        screen.onActivity(a->{
            ZoomImage image=GalleryDeviceTest.readerImage(a);
            image.getLocationOnScreen(point);
            point[0]+=image.getWidth()/2;
            point[1]+=Math.round(image.getHeight()*.65f);
            travel[0]=image.getHeight()*.30f;
        });
        // IsolatedRunner dispatches only to the focused test activity on the verified display.
        var runner=(dev.picbranch.IsolatedRunner)InstrumentationRegistry.getInstrumentation();
        long start=SystemClock.uptimeMillis();
        for(int i=0;i<=10;i++){
            int action=i==0?MotionEvent.ACTION_DOWN:i<10?MotionEvent.ACTION_MOVE:
                    cancel?MotionEvent.ACTION_CANCEL:MotionEvent.ACTION_UP;
            MotionEvent event=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,
                    point[0],point[1]-travel[0]*i/10,0);
            try{runner.sendPointerSync(event);}finally{event.recycle();}
            if(i<10)SystemClock.sleep(12);
        }
        runner.waitForIdleSync();
    }

    private void awaitFittedImage(ActivityScenario<GalleryActivity> screen){
        assertMark(screen,"A0");
        // The 480 × 300 fixture retains its aspect ratio. A warm 256 × 256 crop
        // would reject even a valid swipe before the full image has arrived.
        waitFor(screen,a->{
            ZoomImage image=GalleryDeviceTest.readerImage(a);
            var drawable=image==null?null:image.getDrawable();
            return a.hasWindowFocus() && drawable!=null && drawable.getIntrinsicHeight()>0
                    && Math.abs(drawable.getIntrinsicWidth()/(float)drawable.getIntrinsicHeight()-1.6f)<.01f;
        });
    }

    private static void closeDetails(ActivityScenario<GalleryActivity> screen){
        waitFor(screen,a->{
            View title=setting(R.string.pb_reader_exif_info);
            return title!=null && title.hasWindowFocus() && !a.hasWindowFocus()
                    && title.getDisplay().getDisplayId()==a.getWindow().getDecorView().getDisplay().getDisplayId();
        });
        screen.onActivity(a->{
            View dialog=setting(R.string.pb_reader_exif_info).getRootView();
            assertTrue(dialog.findViewById(android.R.id.button2).performClick());
        });
        waitFor(screen,a->a.hasWindowFocus() && setting(R.string.pb_reader_exif_info)==null);
    }

    private static Object field(Object owner,String name)throws Exception {
        var f=owner.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(owner);
    }

    @Test public void dismissedDetailsDoNotBlockReaderLookups() throws Exception {
        exerciseDismissedDetails(false);
    }

    @Test public void dismissedQueuedDetailsNeverReopenSlowSource() throws Exception {
        exerciseDismissedDetails(true);
    }

    private void exerciseDismissedDetails(boolean ignoresInterrupt) throws Exception {
        assertEquals("dev.picbranch.audit",context.getPackageName());
        var gate=new java.util.concurrent.CountDownLatch(1);
        var started=new java.util.concurrent.CountDownLatch(1);
        var cancelledRead=new java.util.concurrent.CountDownLatch(1);
        var opened=new java.util.concurrent.atomic.AtomicInteger();
        var reads=new java.util.concurrent.atomic.AtomicInteger();
        var closed=new java.util.concurrent.atomic.AtomicInteger();
        var interrupted=new java.util.concurrent.atomic.AtomicInteger();
        var unit=java.util.concurrent.TimeUnit.MILLISECONDS;
        byte[] bytes=UiImageFixture.png(0xff547885,480,300);
        Source fake=new Source(){
            public String root(){return "";}
            public void list(String parent,Sink sink,Cancel cancel){throw new AssertionError("no enumeration");}
            public InputStream open(String id)throws IOException{
                if(!"A0".equals(id))throw new IOException("Synthetic image A0 only");
                opened.incrementAndGet();
                return new java.io.FilterInputStream(new java.io.ByteArrayInputStream(bytes)){
                    @Override public int read(byte[] b,int off,int len)throws IOException{
                        reads.incrementAndGet();
                        started.countDown();
                        try{
                            if(!gate.await(14000,unit))throw new IOException("fixture timeout");
                        }catch(InterruptedException e){
                            interrupted.incrementAndGet();
                            cancelledRead.countDown();
                            if(!ignoresInterrupt){
                                Thread.currentThread().interrupt();
                                throw new java.io.InterruptedIOException();
                            }
                            // Simulate a provider that clears interruption and finishes one block.
                            try{
                                if(!gate.await(14000,unit))throw new IOException("fixture timeout");
                            }catch(InterruptedException again){throw new java.io.InterruptedIOException();}
                        }
                        return super.read(b,off,Math.min(16,len));
                    }
                    @Override public void close()throws IOException{
                        closed.incrementAndGet();
                        super.close();
                    }
                };
            }
            public void close(){}
        };
        Prefs prefs=new Prefs(context);
        String oldFit=prefs.fit();
        prefs.setFit("contain");
        try(var screen=open("A0")){
            awaitFittedImage(screen);
            var activity=new AtomicReference<GalleryActivity>();
            screen.onActivity(activity::set);
            var queue=(java.util.concurrent.ExecutorService)field(activity.get(),"lookups");
            var metadata=(java.util.concurrent.ExecutorService)field(activity.get(),"exifReads");
            queue.submit(()->{}).get(2000,unit);
            var catalog=dev.picbranch.App.get(context).catalog();
            Object pool=field(catalog,"readers");
            var current=pool.getClass().getDeclaredField("current");
            current.setAccessible(true);
            var constructor=current.getType().getDeclaredConstructor(String.class,Source.class,long.class);
            constructor.setAccessible(true);
            Object synthetic=constructor.newInstance(key,fake,0L);
            synchronized(pool){
                assertNull("Use a clean isolated test process",current.get(pool));
                current.set(pool,synthetic);
            }
            try{
                for(int i=0;i<3;i++){
                    dragUp(screen,false);
                    if(i==0)assertTrue("EXIF did not reach synthetic stream",started.await(2400,unit));
                    closeDetails(screen);
                }
                var probe=queue.submit(()->{});
                probe.get(650,unit);
                assertTrue("No cancellation reached the active stream",cancelledRead.await(900,unit));
                // A barrier after the three reads checks both queued cancellation and worker reuse.
                var drained=metadata.submit(()->{return Thread.currentThread().isInterrupted();});
                if(!ignoresInterrupt)drained.get(900,unit);
                int closedBeforeRelease=closed.get(),cancelled=interrupted.get();
                gate.countDown();
                boolean leakedInterrupt=drained.get(3000,unit);
                String evidence="ignoresInterrupt="+ignoresInterrupt+" closedBeforeRelease="+closedBeforeRelease
                        +" interrupted="+cancelled+" opens="+opened.get()+" closes="+closed.get()+" reads="+reads.get();
                android.util.Log.i("ReaderDetails",evidence);
                assertFalse("Next lookup inherited cancellation: "+evidence,leakedInterrupt);
                assertEquals(evidence,opened.get(),closed.get());
                assertTrue(evidence,cancelled>0);
                if(ignoresInterrupt){
                    assertEquals("Dismissed queued tasks opened a stream: "+evidence,1,opened.get());
                    assertEquals("Read continued after dismissal: "+evidence,1,reads.get());
                }else{
                    assertEquals(evidence,opened.get(),closedBeforeRelease);
                }
                screen.onActivity(a->assertNull(setting(R.string.pb_reader_exif_info)));
                int previousOpens=opened.get();
                dragUp(screen,false);
                waitFor(screen,a->{
                    View title=setting(R.string.pb_reader_exif_info);
                    if(title==null || !title.hasWindowFocus())return false;
                    View dialog=title.getRootView();
                    return find(dialog,v->v instanceof TextView t && v.isShown() && "A0.png".contentEquals(t.getText()))!=null
                            && find(dialog,v->v instanceof TextView t && v.isShown() && t.getText().toString().contains("480 × 300"))!=null;
                });
                closeDetails(screen);
                assertEquals(previousOpens+1,opened.get());
                assertEquals(opened.get(),closed.get());
                assertMark(screen,"A0");
            }finally{
                gate.countDown();
                synchronized(pool){
                    if(current.get(pool)==synthetic)current.set(pool,null);
                }
            }
        }finally{gate.countDown();prefs.setFit(oldFit);}
    }

    @Test public void upwardSwipeOpensDetailsOnlyOnFittedPage() {
        Prefs prefs=new Prefs(context);
        String previousFit=prefs.fit();
        prefs.setFit("contain");
        try(var screen=open("A0")){
            awaitFittedImage(screen);
            dragUp(screen,true);
            screen.onActivity(a->{
                assertTrue(a.hasWindowFocus());
                assertNull(setting(R.string.pb_reader_exif_info));
                ZoomImage image=GalleryDeviceTest.readerImage(a);
                image.zoomAt(.5f,.5f);
                assertTrue(image.snapshot()[0]>1);
            });
            dragUp(screen,false);
            screen.onActivity(a->{
                assertTrue(a.hasWindowFocus());
                assertNull(setting(R.string.pb_reader_exif_info));
                GalleryDeviceTest.readerImage(a).restore(null);
            });
            dragUp(screen,false);
            closeDetails(screen);
            assertMark(screen,"A0");
        }finally{prefs.setFit(previousFit);}
    }

    @Test public void defaultZoomLivesInEffectsAndRetainsInlineSelection(){
        Prefs prefs=new Prefs(context);
        String previousFit=prefs.fit();
        prefs.setFit("cover");
        try(ActivityScenario<GalleryActivity> screen=open("A0")){
            assertMark(screen,"A0");
            openEffects(screen);
            waitFor(screen,a->checkedZoom(R.string.pb_settings_zoom_fill));
            waitFor(screen,a->pressSetting(R.string.pb_settings_zoom_height));
            waitFor(screen,a->checkedZoom(R.string.pb_settings_zoom_height) && "height".equals(prefs.fit()));
            waitFor(screen,a->pressSetting(R.string.pb_action_done));
            screen.recreate();
            assertMark(screen,"A0");
            openEffects(screen);
            waitFor(screen,a->checkedZoom(R.string.pb_settings_zoom_height));
            waitFor(screen,a->pressSetting(R.string.pb_action_reset));
            waitFor(screen,a->checkedZoom(R.string.pb_settings_zoom_fit) && "contain".equals(prefs.fit()));
            waitFor(screen,a->pressSetting(R.string.pb_action_done));
            assertMark(screen,"A0");
        }finally{prefs.setFit(previousFit);}
    }

    private static void openEffects(ActivityScenario<GalleryActivity> screen){
        press(screen,AppLanguage.text(R.string.pb_reader_effects));
    }

    private static View setting(int id){
        for(View window:WindowInspector.getGlobalWindowViews()){
            View match=find(window,v->v instanceof TextView text && v.isShown()
                    && AppLanguage.text(id).contentEquals(text.getText()));
            if(match!=null)return match;
        }
        return null;
    }
    private static boolean checkedZoom(int id){
        return setting(id) instanceof android.widget.RadioButton option && option.isChecked();
    }
    private static boolean pressSetting(int id){
        View item=setting(id);
        if(item==null || !item.isEnabled() || !item.isClickable())return false;
        item.performClick();
        // RadioButton can change checked state without a separate click listener.
        return true;
    }
    private static void step(ActivityScenario<GalleryActivity> screen,int direction){
        waitFor(screen,GalleryActivity::hasWindowFocus);
        screen.onActivity(a->GalleryDeviceTest.pageKey(a,direction));
    }

    @Test public void markFollowsPhotoAcrossTurnsAndRecreation(){
        String first=index.page(key,0,1).get(0).id;
        String next=index.page(key,1,1).get(0).id;
        try(ActivityScenario<GalleryActivity> screen=open(first)){
            assertMark(screen,first);
            press(screen,AppLanguage.text(R.string.pb_reader_mark));
            waitFor(screen,a->marked(a,true));
            step(screen,1);
            assertMark(screen,next);
            waitFor(screen,a->marked(a,false));
            screen.recreate();
            assertMark(screen,next);
            step(screen,-1);
            assertMark(screen,first);
            waitFor(screen,a->marked(a,true));
            press(screen,AppLanguage.text(R.string.pb_reader_marked));
            waitFor(screen,a->marked(a,false));
        }
    }

    private static boolean marked(GalleryActivity a,boolean expected){
        View button=label(a,AppLanguage.text(expected?R.string.pb_reader_marked:R.string.pb_reader_mark));
        return button!=null && button.isSelected()==expected;
    }

    @Test public void resolutionSearchKeepsOnlyMatchingPhotosAcrossTurnsAndRecreation()throws Exception{
        index.getWritableDatabase().execSQL("UPDATE images SET pixel_width=480,pixel_height=300,"
                +"taken=CASE WHEN id='A1' THEN 1 ELSE 1750000000000 END WHERE source=? AND id IN ('A1','A2','A10','A16','B2')",
                new Object[]{key});
        String query=PhotoSearch.withPixels("@2025 A",new PhotoSearch.Pixels(480,480,300,300));
        DeviceUi.foreground();
        Intent intent=new Intent(context,GalleryActivity.class).putExtra("key",key).putExtra("openId","A10")
                .putExtra("fromExplorer",true).putExtra(AlbumPresentation.SORT,BrowseOrder.NAME.name())
                .putExtra(AlbumPresentation.SCOPE,"A").putExtra(AlbumPresentation.DIRECT,true)
                .putExtra(Catalog.HOME_SEARCH,query).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try(var screen=ActivityScenario.<GalleryActivity>launch(intent)){
            assertDirectMark(screen,"A10",1,2);
            step(screen,-1);
            assertDirectMark(screen,"A2",0,2);
            screen.recreate();
            assertDirectMark(screen,"A2",0,2);
            step(screen,1);
            assertDirectMark(screen,"A10",1,2);
        }
    }

    @Test public void directFolderReadingKeepsItsRangeAndBookmarkAfterRecreation(){
        marks.record(key,"root-photo",0,2,null,true);
        ReadingProgress.Mark root=marks.get(key);
        assertTrue(root.direct);assertNull(root.folder);
        assertEquals(AppLanguage.text(R.string.pb_reading_progress,1,2),root.label(33));
        marks.record(key,"root-photo",0,2);
        assertFalse(marks.get(key).direct);
        options.put("boundary","wrap");
        var photos=index.browsePhotos(key,"A",true,BrowseOrder.DEFAULT,false,0,20);
        assertEquals(17,photos.size());
        String first=photos.get(0).id,last=photos.get(photos.size()-1).id;
        try(ActivityScenario<GalleryActivity> screen=open(last,"A",true)){
            assertDirectMark(screen,last,photos.size()-1,photos.size());
            step(screen,1);
            assertDirectMark(screen,first,0,photos.size());
            screen.recreate();
            assertDirectMark(screen,first,0,photos.size());
        }
    }

    private void assertDirectMark(ActivityScenario<GalleryActivity> screen,String id,int position,int total){
        waitFor(screen,activity->{
            ViewPager2 pager=GalleryDeviceTest.pager(activity);
            ReadingProgress.Mark mark=marks.get(key);
            return pager.isShown() && pager.getAdapter()!=null && pager.getAdapter().getItemCount()==total
                    && pager.getCurrentItem()==position && mark!=null && id.equals(mark.id)
                    && mark.position==position && mark.total==total && mark.direct && "A".equals(mark.folder);
        });
    }

    @Test public void pageKeyRecordsAnAlreadyDecodedPageAfterSliding(){
        options.put("transition","slide");
        String first=index.page(key,0,1).get(0).id;
        String second=index.page(key,1,1).get(0).id;
        try(ActivityScenario<GalleryActivity> screen=open(first)){
            assertMark(screen,first);
            screen.onActivity(a->{
                GalleryDeviceTest.pager(a).setOffscreenPageLimit(1);
                assertTrue(GalleryDeviceTest.readerImage(a).performClick());
            });
            waitFor(screen,a->{
                ViewPager2 pager=GalleryDeviceTest.pager(a);
                RecyclerView list=(RecyclerView)pager.getChildAt(0);
                RecyclerView.ViewHolder cached=list.findViewHolderForAdapterPosition(1);
                return pager.getCurrentItem()==0 && cached!=null
                        && find(cached.itemView,v->v instanceof ZoomImage photo && photo.getDrawable()!=null)!=null;
            });
            step(screen,1);
            assertMark(screen,second);
        }
    }

    @Test public void adjacentFilmstripSelectionMovesSmoothlyAndSettlesOnThePhoto(){
        String first=index.page(key,12,1).get(0).id;
        String next=index.page(key,13,1).get(0).id;
        try(ActivityScenario<GalleryActivity> screen=open(first)){
            assertMark(screen,first);
            waitFor(screen,a->GalleryDeviceTest.readerImage(a)!=null && GalleryDeviceTest.readerImage(a).performClick());
            waitFor(screen,a->filmstripCentered(a,12));
            boolean[] moving={false};
            screen.onActivity(a->{
                ReaderFilmstrip strip=(ReaderFilmstrip)label(a,AppLanguage.text(R.string.pb_reader_filmstrip_a11y));
                strip.addOnScrollListener(new RecyclerView.OnScrollListener(){
                    @Override public void onScrollStateChanged(RecyclerView recycler,int state){
                        if(state==RecyclerView.SCROLL_STATE_SETTLING)moving[0]=true;
                    }
                });
                GalleryDeviceTest.pageKey(a,1);
            });
            assertMark(screen,next);
            waitFor(screen,a->filmstripCentered(a,13));
            screen.onActivity(a->{
                assertEquals(android.animation.ValueAnimator.areAnimatorsEnabled(),moving[0]);
                GalleryDeviceTest.pageKey(a,1);
                GalleryDeviceTest.pageKey(a,-1);
            });
            assertMark(screen,next);
            waitFor(screen,a->filmstripCentered(a,13));
        }
    }

    private static boolean filmstripCentered(GalleryActivity a,int position){
        ReaderFilmstrip strip=(ReaderFilmstrip)label(a,AppLanguage.text(R.string.pb_reader_filmstrip_a11y));
        if(strip==null || strip.hasPendingAdapterUpdates() || strip.getScrollState()!=RecyclerView.SCROLL_STATE_IDLE)return false;
        RecyclerView.ViewHolder holder=strip.findViewHolderForAdapterPosition(position);
        return holder!=null && holder.itemView.isSelected()
                && Math.abs(holder.itemView.getLeft()+holder.itemView.getRight()-strip.getWidth())<=2;
    }

    @Test public void shuffleTransitionsVisitOnlyTheTwoEndpoints(){
        options.put("random",true);
        options.put("randomBack","history");
        String first=index.page(key,0,1).get(0).id;
        String only=InstrumentationRegistry.getArguments().getString("shuffleEffect");
        String[] effects=only==null?new String[]{"slide","fade","flip"}:new String[]{only};
        for(String effect:effects){
            options.put("transition",effect);
            try(ActivityScenario<GalleryActivity> screen=open(first)){
                assertMark(screen,first);
                waitFor(screen,a->GalleryDeviceTest.readerImage(a)!=null && GalleryDeviceTest.readerImage(a).performClick());
                String drawn=turn(screen,effect,1);
                assertNotEquals(first,drawn);
                assertEquals(first,turn(screen,effect,-1));
                assertEquals(drawn,turn(screen,effect,1));

                // Seed a verified long jump through the seek control and then follow history.
                int distant=marks.get(key).position<16?32:0;
                String last=index.page(key,distant,1).get(0).id;
                screen.onActivity(a->{
                    View seek=label(a,AppLanguage.text(R.string.pb_reader_photo_progress));
                    var args=new android.os.Bundle();
                    args.putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,distant);
                    assertTrue(seek.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo
                            .AccessibilityAction.ACTION_SET_PROGRESS.getId(),args));
                });
                assertMark(screen,last);
                assertEquals(drawn,turn(screen,effect,-1));
                assertEquals(last,turn(screen,effect,1));
            }
        }
    }

    private String turn(ActivityScenario<GalleryActivity> screen,String effect,int direction){
        ReadingProgress.Mark before=marks.get(key);
        String outgoingName=index.page(key,before.position,1).get(0).name;
        java.util.Set<Integer> visible=new java.util.LinkedHashSet<>();
        boolean[] animated={false};
        android.view.ViewTreeObserver.OnPreDrawListener[] probe={null};
        screen.onActivity(a->{
            ViewPager2 pager=GalleryDeviceTest.pager(a);
            RecyclerView list=(RecyclerView)pager.getChildAt(0);
            ViewGroup viewport=(ViewGroup)pager.getParent();
            View outgoing=viewport.getChildCount()>1?viewport.getChildAt(1):pager;
            probe[0]=()->{
                if(outgoing.isShown() && outgoing instanceof ViewGroup frame && frame.getChildCount()==1
                        && frame.getChildAt(0) instanceof ZoomImage image && image.getDrawable()!=null){
                    if(outgoingName.equals(image.getContentDescription()))visible.add(before.position);
                }
                for(int i=0;i<list.getChildCount();i++){
                    View page=list.getChildAt(i);
                    if(page.getAlpha()>0 && page.getGlobalVisibleRect(new android.graphics.Rect()))
                        visible.add(list.getChildAdapterPosition(page));
                }
                float x=pager.getTranslationX()*direction;
                animated[0]|=switch(effect){
                    case "fade" -> outgoing.getAlpha()>0 && outgoing.getAlpha()<1;
                    case "flip" -> x>0 && x<pager.getWidth() && pager.getRotationY()*direction<0;
                    default -> x>0 && x<pager.getWidth();
                };
                return true;
            };
            pager.getViewTreeObserver().addOnPreDrawListener(probe[0]);
            GalleryDeviceTest.pageKey(a,direction);
        });
        waitFor(screen,a->!before.id.equals(marks.get(key).id));
        ReadingProgress.Mark after=marks.get(key);
        assertMark(screen,after.id);
        screen.onActivity(a->{
            ViewPager2 pager=GalleryDeviceTest.pager(a);
            pager.getViewTreeObserver().removeOnPreDrawListener(probe[0]);
            assertEquals(0f,pager.getTranslationX(),0f);
            assertEquals(0f,pager.getRotationY(),0f);
            assertEquals(1f,pager.getAlpha(),0f);
        });
        String trace=effect+" "+before.position+" -> "+after.position+" visible="+visible;
        android.util.Log.i("ReaderTransitionTest",trace);
        for(int position:visible)assertTrue(trace,position==before.position || position==after.position);
        assertTrue("Both endpoints should be visible: "+trace,visible.contains(before.position)&&visible.contains(after.position));
        assertTrue("Missing or reversed transition: "+trace,animated[0]);
        return after.id;
    }


    @Test public void aSecondTurnDuringAnimationUsesTheNewlySettledHistory(){
        options.put("random",true);
        options.put("randomBack","history");
        options.put("transition","fade");
        String first=index.page(key,0,1).get(0).id;
        try(ActivityScenario<GalleryActivity> screen=open(first)){
            assertMark(screen,first);
            waitFor(screen,a->GalleryDeviceTest.readerImage(a)!=null && GalleryDeviceTest.readerImage(a).performClick());
            screen.onActivity(a->{
                GalleryDeviceTest.pageKey(a,1);
                GalleryDeviceTest.pageKey(a,-1);
            });
            waitFor(screen,a->marks.get(key).id.equals(first)
                    && GalleryDeviceTest.pager(a).getCurrentItem()==0
                    && !((ReaderPageTransition)GalleryDeviceTest.pager(a).getParent()).active());
            String drawn=turn(screen,"fade",1);
            assertNotEquals(first,drawn);
            assertEquals(first,turn(screen,"fade",-1));
        }
    }

    @Test public void shufflePreviousStopsAtTheFirstDisplayedPhotoAndNextReplaysActualHistory(){
        options.put("random",true);
        options.put("randomBack","draw"); // An installation can still have the retired preference.
        options.put("transition","none");
        try(ActivityScenario<GalleryActivity> screen=open("A0")){
            assertMark(screen,"A0");
            waitFor(screen,a->GalleryDeviceTest.readerImage(a)!=null && GalleryDeviceTest.readerImage(a).performClick());
            step(screen,-1);assertMark(screen,"A0");
            step(screen,1);
            waitFor(screen,a->!marks.get(key).id.equals("A0"));
            String second=marks.get(key).id;
            step(screen,1);
            waitFor(screen,a->!marks.get(key).id.equals(second));
            String third=marks.get(key).id;
            assertNotEquals("A0",third);
            step(screen,-1);assertMark(screen,second);
            step(screen,-1);assertMark(screen,"A0");
            step(screen,-1);assertMark(screen,"A0");
            step(screen,1);assertMark(screen,second);
            step(screen,1);assertMark(screen,third);
        }
    }

    @Test public void folderHistoryLoopAndTimedSequentialSlide(){
        options.put("boundary","folder");
        try(ActivityScenario<GalleryActivity> s=open("A15")){
            assertMark(s,"A15");
            waitFor(s,a->GalleryDeviceTest.readerImage(a)!=null && GalleryDeviceTest.readerImage(a).performClick());
            waitFor(s,a->label(a,AppLanguage.text(R.string.pb_reader_filmstrip_a11y))!=null && label(a,AppLanguage.text(R.string.pb_reader_photo_progress))!=null);
            step(s,1);assertMark(s,"A16"); // appended at slot 32
            step(s,1);assertMark(s,"B0");  // real next directory, not slot+1
            step(s,-1);assertMark(s,"A16");
            settings(s,()->options.put("boundary","wrap"));step(s,1);assertMark(s,"A0");
            step(s,-1);assertMark(s,"A16");
            settings(s,()->{options.put("random",true);options.put("randomBack","history");});
            step(s,1);
            waitFor(s,a->{ReadingProgress.Mark m=marks.get(key);return m!=null&&!m.id.equals("A16");});
            String chosen=marks.get(key).id;
            step(s,-1);assertMark(s,"A16");
            step(s,1);assertMark(s,chosen);
            settings(s,()->{options.put("slideRandom",false);options.put("slideLoop",true);});
            int ordinal=marks.get(key).position, next=(ordinal+1)%33;
            String expected=index.page(key,next,1).get(0).id;
            press(s,AppLanguage.text(R.string.pb_reader_tools_title));dialogEntry(s,AppLanguage.text(R.string.pb_reader_play_slideshow));assertMark(s,expected);
            waitFor(s,a->{
                View bar=label(a,AppLanguage.text(R.string.pb_reader_slideshow_progress)),seek=label(a,AppLanguage.text(R.string.pb_reader_photo_progress));
                if(bar==null || seek==null || !bar.isLaidOut())return false;
                View chrome=(View)seek.getParent();
                int[] playbackAt=new int[2],controlsAt=new int[2];
                bar.getLocationInWindow(playbackAt);chrome.getLocationInWindow(controlsAt);
                return playbackAt[1]+bar.getHeight()<=controlsAt[1]+1;
            });
            press(s,AppLanguage.text(R.string.pb_reader_tools_title));dialogEntry(s,AppLanguage.text(R.string.pb_reader_pause_slideshow));
            String stopped=marks.get(key).id;SystemClock.sleep(1150);
            assertEquals(stopped,marks.get(key).id);
        }
    }
    @Test public void continuousAxesCanRestBetweenImagesAndKeepTheBookmark(){
        options.put("flow","vertical");
        try(ActivityScenario<GalleryActivity> s=open("A9")){
            assertMark(s,"A9");
            for(String axis:new String[]{"vertical","horizontal"}){
                settings(s,()->options.put("flow",axis));
                boolean horizontal=axis.equals("horizontal");
                waitFor(s,a->{
                    RecyclerView r=(RecyclerView)label(a,AppLanguage.text(R.string.pb_reader_continuous_a11y));
                    if(r==null || r.isLayoutRequested() || GalleryDeviceTest.pager(a).isShown())return false;
                    LinearLayoutManager lm=(LinearLayoutManager)r.getLayoutManager();
                    View row=lm.findViewByPosition(lm.findFirstVisibleItemPosition());
                    if(row==null || lm.getOrientation()!=(horizontal?RecyclerView.HORIZONTAL:RecyclerView.VERTICAL))return false;
                    ViewGroup.LayoutParams bounds=row.getLayoutParams();
                    if(horizontal?bounds.width!=row.getWidth():bounds.height!=row.getHeight())return false;
                    return find(row,v->v instanceof ZoomImage photo && photo.getDrawable()!=null)!=null;
                });
                s.onActivity(a->{
                    assertNull("分页阅读器不得持有隐藏大图",GalleryDeviceTest.pager(a).getAdapter());
                    RecyclerView r=(RecyclerView)label(a,AppLanguage.text(R.string.pb_reader_continuous_a11y));
                    LinearLayoutManager lm=(LinearLayoutManager)r.getLayoutManager();
                    View row=lm.findViewByPosition(lm.findFirstVisibleItemPosition());
                    assertNotNull(row);
                    int viewport=horizontal?r.getWidth():r.getHeight();
                    int extent=horizontal?row.getWidth():row.getHeight();
                    int edge=horizontal?row.getRight():row.getBottom();
                    // Leave part of this image visible and expose the next one, even for rows larger than the viewport.
                    int delta=Math.max(0,edge-Math.min(viewport/3,extent/2));
                    r.scrollBy(horizontal?delta:0,horizontal?0:delta);
                });
                waitFor(s,a->{
                    RecyclerView r=(RecyclerView)label(a,AppLanguage.text(R.string.pb_reader_continuous_a11y));
                    LinearLayoutManager lm=(LinearLayoutManager)r.getLayoutManager();
                    int first=lm.findFirstVisibleItemPosition();View row=lm.findViewByPosition(first);
                    ReadingProgress.Mark saved=marks.get(key);
                    return row!=null && (horizontal?row.getLeft():row.getTop())<0 &&
                        lm.findLastVisibleItemPosition()>first && r.getScrollState()==RecyclerView.SCROLL_STATE_IDLE &&
                        saved!=null && saved.position==first;
                });
                ReadingProgress.Mark before=marks.get(key);s.recreate();assertMark(s,before.id);
            }
            ReadingProgress.Mark before=marks.get(key);
            settings(s,()->options.put("flow","pages"));
            waitFor(s,a->GalleryDeviceTest.pager(a).isShown() && GalleryDeviceTest.pager(a).getAdapter()!=null);
            assertMark(s,before.id);
            s.onActivity(a->{
                RecyclerView hidden=(RecyclerView)find(a.getWindow().getDecorView(),v->AppLanguage.text(R.string.pb_reader_continuous_a11y).equals(v.getContentDescription()));
                assertNull("隐藏长卷未释放大图",hidden.getAdapter());a.onBackPressed();
            });
            waitFor(s,a->GalleryDeviceTest.pager(a).getAdapter()==null && !GalleryDeviceTest.pager(a).isShown());
        }
    }
}
