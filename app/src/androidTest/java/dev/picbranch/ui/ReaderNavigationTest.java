package dev.picbranch.ui;

import dev.picbranch.AppLanguage;
import dev.picbranch.R;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;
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
import dev.picbranch.DeviceUi;
import dev.picbranch.Prefs;
import dev.picbranch.SettingsDefaults;
import dev.picbranch.ReadingProgress;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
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
    private static void waitFor(ActivityScenario<GalleryActivity> s,Predicate<GalleryActivity> condition){GalleryDeviceTest.waitFor(s,condition);}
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

    @Test public void defaultZoomReopensWithItsSelectionAndSupportsCancelAndReset(){
        Prefs prefs=new Prefs(context);
        String previousFit=prefs.fit();
        prefs.setFit("cover");
        try(ActivityScenario<GalleryActivity> screen=open("A0")){
            assertMark(screen,"A0");
            press(screen,AppLanguage.text(R.string.pb_reader_display_and_rotate));dialogEntry(screen,AppLanguage.text(R.string.pb_settings_default_zoom));
            assertZoomOptions(screen,AppLanguage.text(R.string.pb_settings_zoom_fill));
            screen.recreate();
            assertZoomOptions(screen,AppLanguage.text(R.string.pb_settings_zoom_fill));
            pressZoomButton(screen,android.R.id.button2,AppLanguage.text(R.string.pb_action_cancel));
            waitFor(screen,a->zoomOptions()==null);
            assertEquals("cover",prefs.fit());
            assertMark(screen,"A0");

            press(screen,AppLanguage.text(R.string.pb_reader_display_and_rotate));dialogEntry(screen,AppLanguage.text(R.string.pb_settings_default_zoom));
            dialogEntry(screen,AppLanguage.text(R.string.pb_settings_zoom_height));
            waitFor(screen,a->zoomOptions()==null && "height".equals(prefs.fit()));
            press(screen,AppLanguage.text(R.string.pb_reader_display_and_rotate));dialogEntry(screen,AppLanguage.text(R.string.pb_settings_default_zoom));
            assertZoomOptions(screen,AppLanguage.text(R.string.pb_settings_zoom_height));
            pressZoomButton(screen,android.R.id.button3,SettingsDefaults.label());
            waitFor(screen,a->zoomOptions()==null && "contain".equals(prefs.fit()));
            assertMark(screen,"A0");
        }finally{prefs.setFit(previousFit);}
    }

    private static ListView zoomOptions(){
        for(View window:WindowInspector.getGlobalWindowViews()){
            View match=find(window,v->v instanceof ListView list && list.isShown() && list.getCount()==5
                    && AppLanguage.text(R.string.pb_settings_zoom_fit).equals(list.getItemAtPosition(0)));
            if(match instanceof ListView list)return list;
        }
        return null;
    }

    private static void assertZoomOptions(ActivityScenario<GalleryActivity> screen,String checked){
        waitFor(screen,a->{
            ListView list=zoomOptions();
            return list!=null && list.getCheckedItemPosition()>=0
                    && checked.equals(list.getItemAtPosition(list.getCheckedItemPosition()));
        });
    }

    private static void pressZoomButton(ActivityScenario<GalleryActivity> screen,int id,String label){
        waitFor(screen,a->{
            ListView list=zoomOptions();
            if(list==null)return false;
            View button=list.getRootView().findViewById(id);
            return button instanceof TextView text && label.contentEquals(text.getText()) && button.performClick();
        });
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
            assertDirectMark(screen,last,photos.size()-1);
            press(screen,AppLanguage.text(R.string.pb_settings_next_image));
            assertDirectMark(screen,first,0);
            screen.recreate();
            assertDirectMark(screen,first,0);
        }
    }

    private void assertDirectMark(ActivityScenario<GalleryActivity> screen,String id,int position){
        waitFor(screen,activity->{
            ViewPager2 pager=GalleryDeviceTest.pager(activity);
            ReadingProgress.Mark mark=marks.get(key);
            return pager.isShown() && pager.getAdapter()!=null && pager.getAdapter().getItemCount()==17
                    && pager.getCurrentItem()==position && mark!=null && id.equals(mark.id)
                    && mark.position==position && mark.total==17 && mark.direct && "A".equals(mark.folder);
        });
    }

    @Test public void nextButtonRecordsAnAlreadyDecodedPageAfterSliding(){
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
                View next=label(a,AppLanguage.text(R.string.pb_settings_next_image));
                return pager.getCurrentItem()==0 && next!=null && next.isEnabled() && cached!=null
                        && find(cached.itemView,v->v instanceof ZoomImage photo && photo.getDrawable()!=null)!=null;
            });
            screen.onActivity(a->assertTrue(label(a,AppLanguage.text(R.string.pb_settings_next_image)).performClick()));
            assertMark(screen,second);
        }
    }

    @Test public void shuffleTransitionsVisitOnlyTheTwoEndpoints(){
        options.put("random",true);
        options.put("randomBack","history");
        String first=index.page(key,0,1).get(0).id;
        for(String effect:new String[]{"slide","fade","flip"}){
            options.put("transition",effect);
            try(ActivityScenario<GalleryActivity> screen=open(first)){
                assertMark(screen,first);
                waitFor(screen,a->GalleryDeviceTest.readerImage(a)!=null && GalleryDeviceTest.readerImage(a).performClick());
                // From position zero, "previous" must travel against the numerical order.
                String drawn=turn(screen,effect,-1);
                assertNotEquals(first,drawn);
                assertEquals(first,turn(screen,effect,1));
                assertEquals(drawn,turn(screen,effect,-1));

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
            View button=label(a,AppLanguage.text(direction<0?R.string.pb_settings_previous_image:R.string.pb_settings_next_image));
            assertTrue(button.isEnabled() && button.performClick());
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
                View next=label(a,AppLanguage.text(R.string.pb_settings_next_image));
                View previous=label(a,AppLanguage.text(R.string.pb_settings_previous_image));
                assertTrue(next.performClick());
                assertTrue(previous.performClick());
            });
            waitFor(screen,a->marks.get(key).id.equals(first)
                    && GalleryDeviceTest.pager(a).getCurrentItem()==0
                    && !((ReaderPageTransition)GalleryDeviceTest.pager(a).getParent()).active());
            String drawn=turn(screen,"fade",1);
            assertNotEquals(first,drawn);
            assertEquals(first,turn(screen,"fade",-1));
        }
    }

    @Test public void previousAndNextBothDrawAndHistoryCanExtendBackwards(){
        options.put("random",true);
        assertEquals("draw",options.text("randomBack","draw"));
        try(ActivityScenario<GalleryActivity> s=open("A0")){
            assertMark(s,"A0");java.util.Set<String> visited=new java.util.HashSet<>();visited.add("A0");
            for(String direction:new String[]{AppLanguage.text(R.string.pb_settings_previous_image),AppLanguage.text(R.string.pb_settings_next_image),AppLanguage.text(R.string.pb_settings_previous_image),AppLanguage.text(R.string.pb_settings_next_image),AppLanguage.text(R.string.pb_settings_previous_image)}){
                String before=marks.get(key).id;press(s,direction);
                waitFor(s,a->{ReadingProgress.Mark m=marks.get(key);return m!=null && !before.equals(m.id);});
                String after=marks.get(key).id;assertTrue("抽到本轮已见图片",visited.add(after));assertMark(s,after);
            }
        }
        options.put("randomBack","history");
        try(ActivityScenario<GalleryActivity> s=open("A0")){
            assertMark(s,"A0");press(s,AppLanguage.text(R.string.pb_settings_previous_image));
            waitFor(s,a->{ReadingProgress.Mark m=marks.get(key);return m!=null&&!m.id.equals("A0");});
            String earlier=marks.get(key).id;assertMark(s,earlier);
            press(s,AppLanguage.text(R.string.pb_settings_next_image));assertMark(s,"A0");press(s,AppLanguage.text(R.string.pb_settings_previous_image));assertMark(s,earlier);
        }
    }
    @Test public void folderHistoryLoopAndTimedSequentialSlide(){
        options.put("boundary","folder");
        try(ActivityScenario<GalleryActivity> s=open("A15")){
            assertMark(s,"A15");
            waitFor(s,a->GalleryDeviceTest.readerImage(a)!=null && GalleryDeviceTest.readerImage(a).performClick());
            waitFor(s,a->label(a,AppLanguage.text(R.string.pb_reader_filmstrip_a11y))!=null && label(a,AppLanguage.text(R.string.pb_reader_photo_progress))!=null);
            press(s,AppLanguage.text(R.string.pb_settings_next_image));assertMark(s,"A16"); // appended at slot 32
            press(s,AppLanguage.text(R.string.pb_settings_next_image));assertMark(s,"B0");  // real next directory, not slot+1
            press(s,AppLanguage.text(R.string.pb_settings_previous_image));assertMark(s,"A16");
            settings(s,()->options.put("boundary","wrap"));press(s,AppLanguage.text(R.string.pb_settings_next_image));assertMark(s,"A0");
            press(s,AppLanguage.text(R.string.pb_settings_previous_image));assertMark(s,"A16");
            settings(s,()->{options.put("random",true);options.put("randomBack","history");});
            press(s,AppLanguage.text(R.string.pb_settings_next_image));
            waitFor(s,a->{ReadingProgress.Mark m=marks.get(key);return m!=null&&!m.id.equals("A16");});
            String chosen=marks.get(key).id;
            press(s,AppLanguage.text(R.string.pb_settings_previous_image));assertMark(s,"A16");
            press(s,AppLanguage.text(R.string.pb_settings_next_image));assertMark(s,chosen);
            settings(s,()->{options.put("slideRandom",false);options.put("slideLoop",true);});
            int ordinal=marks.get(key).position, next=(ordinal+1)%33;
            String expected=index.page(key,next,1).get(0).id;
            press(s,AppLanguage.text(R.string.pb_reader_display_and_rotate));dialogEntry(s,AppLanguage.text(R.string.pb_reader_play_slideshow));assertMark(s,expected);
            waitFor(s,a->{
                View bar=label(a,AppLanguage.text(R.string.pb_reader_slideshow_progress)),seek=label(a,AppLanguage.text(R.string.pb_reader_photo_progress));
                if(bar==null || seek==null || !bar.isLaidOut())return false;
                View chrome=(View)seek.getParent();
                int[] playbackAt=new int[2],controlsAt=new int[2];
                bar.getLocationInWindow(playbackAt);chrome.getLocationInWindow(controlsAt);
                return playbackAt[1]+bar.getHeight()<=controlsAt[1]+1;
            });
            press(s,AppLanguage.text(R.string.pb_reader_display_and_rotate));dialogEntry(s,AppLanguage.text(R.string.pb_reader_pause_slideshow));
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
