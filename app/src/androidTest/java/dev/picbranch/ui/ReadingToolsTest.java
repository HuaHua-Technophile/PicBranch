package dev.picbranch.ui;

import dev.picbranch.AppLanguage;
import dev.picbranch.R;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.DeviceUi;
import dev.picbranch.Prefs;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public final class ReadingToolsTest {
    @org.junit.Rule public final dev.picbranch.DisplayPrefsRule displayPrefs = new dev.picbranch.DisplayPrefsRule();
    @Test public void legacyReaderOptionsOverrideAndResetStayScoped(){
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        Prefs old=new Prefs(app);
        old.setViewer("seek");
        old.setTapTurn(false);
        ReaderOptions options=new ReaderOptions(app);
        assertTrue(options.seek());
        assertFalse(options.film());
        assertEquals("tools",options.single());
        options.put("film",true);
        options.put("seek",false);
        options.put("single","sides");
        options.put("seconds",21);
        options.setKeepScreenOn(false);
        options=new ReaderOptions(app);
        assertTrue(options.film());
        assertFalse(options.seek());
        assertEquals("sides",options.single());
        assertFalse(options.keepScreenOn());
        options.resetNavigation();
        assertTrue(new Prefs(app).tapTurn());
        assertFalse(options.keepScreenOn());
        assertTrue(options.film());
        assertEquals(21,options.seconds());
        options.resetScreen();
        assertTrue(new ReaderOptions(app).keepScreenOn());
        assertEquals(21,options.seconds());
        options.resetSlideshow();
        assertEquals(5,new ReaderOptions(app).seconds());
    }

    @Test public void fourTransformsAndSourceDimensions() throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        byte[] file=UiImageFixture.png(0xff559977,480,240);
        assertArrayEquals(new int[]{480,240},OriginalSize.measure(context,new ByteArrayInputStream(file)));
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            ZoomImage image=new ZoomImage(context);
            image.layout(0,0,300,300);
            Bitmap decoded=Bitmap.createBitmap(200,100,Bitmap.Config.ARGB_8888);
            decoded.setDensity(context.getResources().getDisplayMetrics().densityDpi);
            image.setImageBitmap(decoded);
            size(image,"contain",0,300,150);
            size(image,"cover",0,600,300);
            size(image,"stretch",0,300,300);
            size(image,"width",0,300,150);
            size(image,"height",0,600,300);
            size(image,"contain",270,150,300);
            image.setImageDrawable(null); decoded.recycle();
        });
    }
    private static void size(ZoomImage i,String mode,int rotation,int w,int h) {
        i.render(mode,rotation,null,null);
        RectF r=new RectF(0,0,i.getDrawable().getIntrinsicWidth(),i.getDrawable().getIntrinsicHeight());
        i.getImageMatrix().mapRect(r);
        assertEquals(mode,w,r.width(),.05);
        assertEquals(mode,h,r.height(),.05);
        assertEquals(150,r.centerX(),.05);
        assertEquals(150,r.centerY(),.05);
    }

    @Test public void readerActionsKeepFullLabelsAndTouchTargetsAcrossLocales(){
        Context base=InstrumentationRegistry.getInstrumentation().getTargetContext();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            for(String tag:new String[]{"zh-Hans","en","es","pt","fr","ja","ru"}){
                for(float scale:new float[]{1f,2f}){
                    Configuration config=new Configuration();
                    config.setLocale(Locale.forLanguageTag(tag));
                    config.fontScale=scale;
                    Context context=base.createConfigurationContext(config);
                    float density=context.getResources().getDisplayMetrics().density;
                    int target=Math.round(48*density);
                    ReaderPageControls row=new ReaderPageControls(context);
                    int[] labels={R.string.pb_reader_send,R.string.pb_reader_delete,R.string.pb_reader_mark,
                            R.string.pb_reader_rename,R.string.pb_reader_effects,R.string.pb_reader_more};
                    String name="20261219_旅行照片_final_20261219_014420_00007.png";
                    String folder="Archive/旅行/山谷/2026/12/19/long-folder-name/序列/导出";
                    ReaderHeader header=new ReaderHeader(context,()->"photo",()->{});
                    header.show("photo",name,folder,true);
                    View info=header.getChildAt(1);
                    assertEquals(AppLanguage.text(R.string.pb_reader_exif_info),info.getContentDescription());
                    assertEquals(2,header.getChildCount());
                    for(int width:new int[]{384,320,720}){
                        int pixels=Math.round(width*density);
                        row.measure(View.MeasureSpec.makeMeasureSpec(pixels,View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
                        row.layout(0,0,pixels,row.getMeasuredHeight());
                        String scenario=tag+" "+scale+"x "+width+"dp";
                        header.measure(View.MeasureSpec.makeMeasureSpec(pixels-Math.round(78*density),View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(Math.round(640*density),View.MeasureSpec.AT_MOST));
                        header.layout(0,0,header.getMeasuredWidth(),header.getMeasuredHeight());
                        for(String value:new String[]{name,folder}){
                            TextView label=(TextView)find(header,v->v instanceof TextView t && value.contentEquals(t.getText()));
                            assertNotNull(scenario,label);
                            assertWholeText(scenario,label);
                        }
                        assertTrue(scenario,info.getWidth()>=target && info.getHeight()>=target);
                        int right=0;
                        for(int id:labels){
                            String full=context.getString(id==R.string.pb_reader_mark?R.string.pb_reader_short_favorite:
                                    id==R.string.pb_reader_rename?R.string.pb_reader_short_rename:id);
                            TextView button=(TextView)find(row,v->v instanceof TextView t && full.contentEquals(t.getText()));
                            assertNotNull(scenario+" "+full,button);
                            int description=id==R.string.pb_reader_more?R.string.pb_reader_tools_title:id;
                            assertEquals(scenario,context.getString(description),button.getContentDescription().toString());
                            row.writable(false);
                            boolean mutation=id==R.string.pb_reader_delete || id==R.string.pb_reader_rename;
                            assertEquals(scenario,mutation?View.GONE:View.VISIBLE,button.getVisibility());
                            row.writable(true);
                            assertEquals(scenario,View.VISIBLE,button.getVisibility());
                            assertTrue(scenario,button.getWidth()>=target && button.getHeight()>=target);
                            if(id==R.string.pb_reader_send)assertEquals(scenario,0,button.getLeft());
                            else if(id==R.string.pb_reader_more)assertEquals(scenario,pixels,button.getRight());
                            else{
                                assertTrue(scenario,button.getLeft()>=right);
                                right=button.getRight();
                            }
                            assertWholeText(scenario,button);
                        }
                    }
                    header.show("movie","clip.mp4",folder,false);
                    assertEquals(View.GONE,info.getVisibility());
                    header.show("photo",name,folder,true);
                    assertEquals(View.VISIBLE,info.getVisibility());
                }
            }
        });
    }

    @Test public void narrowReaderActionsScrollAsOneRowAndRecoverFixedEndsOnResize(){
        Context base=InstrumentationRegistry.getInstrumentation().getTargetContext();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            Configuration config=new Configuration();
            config.setLocale(Locale.FRENCH);
            config.fontScale=2f;
            Context context=base.createConfigurationContext(config);
            float density=context.getResources().getDisplayMetrics().density;
            int target=Math.round(48*density);
            ReaderPageControls controls=new ReaderPageControls(context);
            TextView send=(TextView)controls.getChildAt(0),more=(TextView)controls.getChildAt(2);
            for(int width:new int[]{160,720}){
                int pixels=Math.round(width*density);
                controls.measure(View.MeasureSpec.makeMeasureSpec(pixels,View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(Math.round(100*density),View.MeasureSpec.AT_MOST));
                controls.layout(0,0,pixels,controls.getMeasuredHeight());
                assertTrue(send.getWidth()>=target && more.getWidth()>=target);
                assertWholeText("send at "+width,send);
                assertWholeText("more at "+width,more);
                assertEquals(1,send.getLayout().getLineCount());
                assertEquals(1,more.getLayout().getLineCount());
                if(width==160){
                    assertEquals(1,controls.getChildCount());
                    android.widget.HorizontalScrollView viewport=(android.widget.HorizontalScrollView)controls.getChildAt(0);
                    assertSame(send.getParent(),more.getParent());
                    assertTrue(viewport.getChildAt(0).getWidth()>viewport.getWidth());
                    assertTrue(send.getLeft()>=viewport.getScrollX());
                    assertTrue(send.getRight()<=viewport.getScrollX()+viewport.getWidth());
                    viewport.scrollTo(more.getRight()-viewport.getWidth(),0);
                    assertTrue(more.getRight()<=viewport.getScrollX()+viewport.getWidth());
                }else{
                    assertEquals(3,controls.getChildCount());
                    assertSame(controls,send.getParent());
                    assertSame(controls,more.getParent());
                    assertTrue(controls.getChildAt(1).getWidth()>=target);
                    assertEquals(pixels,more.getRight());
                }
            }
        });
    }

    private static void assertWholeText(String scenario,TextView label){
        android.text.Layout layout=label.getLayout();
        assertTrue(scenario,layout!=null && layout.getLineCount()>0 && label.getWidth()>0);
        assertTrue(scenario,layout.getHeight()<=label.getHeight()-label.getCompoundPaddingTop()-label.getCompoundPaddingBottom());
        assertEquals(scenario,label.length(),layout.getLineEnd(layout.getLineCount()-1));
        for(int i=0;i<layout.getLineCount();i++){
            assertEquals(scenario,0,layout.getEllipsisCount(i));
            int available=label.getWidth()-label.getCompoundPaddingLeft()-label.getCompoundPaddingRight();
            assertTrue(scenario+" line "+i+" width "+layout.getLineMax(i)+"/"+available+" text "+label.getText(),
                    layout.getLineMax(i)<=available+1);
        }
    }

    @Test public void directOpenTapsStripSeekAndList() throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        DeviceUi.foreground();
        Prefs prefs=new Prefs(context);
        String oldGrid=prefs.grid(),oldViewer=prefs.viewer(),oldFit=prefs.fit();
        boolean oldTap=prefs.tapTurn();
        String key="reading-test."+UUID.randomUUID();
        try (Index index=new Index(context)) {
            seed(context,index,key);
            prefs.setGrid("grid"); prefs.setViewer("immersive"); prefs.setFit("contain"); prefs.setTapTurn(true);
            Intent launch=new Intent(context,GalleryActivity.class).putExtra("key",key)
                .putExtra("openId","id93").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try (ActivityScenario<GalleryActivity> screen=ActivityScenario.launch(launch)) {
                waitFor(screen,a->photo(a,93)!=null && shown(a,AppLanguage.text(R.string.pb_reader_tools_title))==null);
                screen.onActivity(a->tap(photo(a,93),.88f));
                waitFor(screen,a->photo(a,94)!=null);
                screen.onActivity(a->tap(photo(a,94),.5f));
                waitFor(screen,a->shown(a,AppLanguage.text(R.string.pb_reader_tools_title))!=null);
                changePrefs(screen,()->{ prefs.setViewer("filmstrip"); prefs.setTapTurn(false); });
                waitFor(screen,a->shown(a,AppLanguage.text(R.string.pb_reader_filmstrip_a11y))!=null && photo(a,94)!=null);
                screen.onActivity(a->tap(photo(a,94),.9f));
                waitFor(screen,a->photo(a,94)!=null && shown(a,AppLanguage.text(R.string.pb_reader_tools_title))==null);
                screen.onActivity(a->assertTrue(photo(a,94).performClick()));
                waitFor(screen,a->{
                    RecyclerView strip=(RecyclerView)shown(a,AppLanguage.text(R.string.pb_reader_filmstrip_a11y));
                    RecyclerView.ViewHolder item=strip==null?null:strip.findViewHolderForAdapterPosition(93);
                    return item!=null && item.itemView.performClick();
                });
                waitFor(screen,a->photo(a,93)!=null);
                changePrefs(screen,()->prefs.setViewer("seek"));
                waitFor(screen,a->shown(a,AppLanguage.text(R.string.pb_reader_photo_progress)) instanceof SeekBar);
                screen.onActivity(a->{
                    SeekBar seek=(SeekBar)shown(a,AppLanguage.text(R.string.pb_reader_photo_progress));
                    int original=GalleryDeviceTest.pager(a).getCurrentItem();
                    assertEquals(original,seek.getProgress());
                    long down=SystemClock.uptimeMillis();
                    PlaybackSeekBarTest.touch(seek,down,MotionEvent.ACTION_DOWN,.6f);
                    PlaybackSeekBarTest.touch(seek,down,MotionEvent.ACTION_MOVE,.85f);
                    assertNotEquals(original,seek.getProgress());
                    PlaybackSeekBarTest.touch(seek,down,MotionEvent.ACTION_CANCEL,.85f);
                    assertEquals(original,seek.getProgress());
                    assertEquals(original,GalleryDeviceTest.pager(a).getCurrentItem());
                    String count=AppLanguage.text(R.string.pb_reader_page_counter,original+1,seek.getMax()+1);
                    assertNotNull(find(a.getWindow().getDecorView(),v->v.isShown() && v instanceof TextView label
                            && count.contentEquals(label.getText())));
                    int p=seek.getPaddingLeft()+Math.round((seek.getWidth()-seek.getPaddingLeft()-seek.getPaddingRight())*.25f);
                    tap(seek,p/(float)seek.getWidth());
                });
                waitFor(screen,a->{
                    int selected=GalleryDeviceTest.pager(a).getCurrentItem();
                    return selected>=36 && selected<=43 && photo(a,selected)!=null;
                });
                int[] selected={0};
                StringBuilder viewport=new StringBuilder();
                screen.onActivity(a->{
                    selected[0]=GalleryDeviceTest.pager(a).getCurrentItem();
                    RecyclerView grid=GalleryDeviceTest.grid(a);
                    grid.addOnScrollListener(new RecyclerView.OnScrollListener(){
                        @Override public void onScrolled(RecyclerView list,int dx,int dy){
                            if(viewport.length()>400)return;
                            GridLayoutManager lm=(GridLayoutManager)list.getLayoutManager();
                            viewport.append(" [").append(lm.getSpanCount()).append(" cols ")
                                    .append(lm.findFirstVisibleItemPosition()).append("..").append(lm.findLastVisibleItemPosition())
                                    .append(" dy=").append(dy).append(']');
                        }
                    });
                    a.onBackPressed();
                });
                waitFor(screen,a->shown(a,AppLanguage.text(R.string.pb_reader_switch_list))!=null && shown(a,AppLanguage.text(R.string.pb_reader_switch_list)).performClick());
                try {
                    waitFor(screen,a->{
                        RecyclerView list=(RecyclerView)shown(a,AppLanguage.text(R.string.pb_reader_photo_list));
                        RecyclerView.ViewHolder selectedRow=list==null?null:list.findViewHolderForAdapterPosition(selected[0]);
                        return selectedRow!=null && thumbnailFillsRow(selectedRow.itemView);
                    });
                } catch (AssertionError e) {
                    String[] detail={"列表未显示"};
                    screen.onActivity(a->{
                        RecyclerView list=(RecyclerView)shown(a,AppLanguage.text(R.string.pb_reader_photo_list));
                        if(list==null)return;
                        GridLayoutManager lm=(GridLayoutManager)list.getLayoutManager();
                        detail[0]="selected="+selected[0]+" first="+lm.findFirstVisibleItemPosition()+" last="+lm.findLastVisibleItemPosition()
                            +" span="+lm.getSpanCount()+" count="+list.getAdapter().getItemCount();
                    });
                    throw new AssertionError("布局切换后的锚点 "+detail[0]+" 视口变化"+viewport,e);
                }
                screen.onActivity(a->{
                    View row=indexRow(a,selected[0]);
                    TextView title=(TextView)find(row,v->v instanceof TextView);
                    assertEquals(selected[0]+".png",title.getText().toString());
                    ((ViewGroup)title.getParent()).getChildAt(1).setVisibility(View.GONE);
                });
                waitFor(screen,a->{
                    View row=indexRow(a,selected[0]);
                    return row!=null && thumbnailFillsRow(row)
                            && row.getHeight()==Math.round(76*row.getResources().getDisplayMetrics().density);
                });
                int[] initialHeight={0};
                screen.onActivity(a->{
                    View row=indexRow(a,selected[0]);
                    initialHeight[0]=row.getHeight();
                    ((TextView)find(row,v->v instanceof TextView)).setTextSize(TypedValue.COMPLEX_UNIT_PX,initialHeight[0]);
                });
                waitFor(screen,a->{
                    View row=indexRow(a,selected[0]);
                    return row!=null && row.getHeight()>initialHeight[0] && thumbnailFillsRow(row);
                });
                // A remeasure used to pull the preceding row out of the toolbar padding
                // even without a scroll. Visibility alone doesn't catch a one-row drift.
                screen.onActivity(a->{
                    RecyclerView list=(RecyclerView)shown(a,AppLanguage.text(R.string.pb_reader_photo_list));
                    GridLayoutManager lm=(GridLayoutManager)list.getLayoutManager();
                    assertEquals("重测后列表首行 "+viewport,selected[0],lm.findFirstVisibleItemPosition());
                });
                screen.recreate();
                waitFor(screen,a->{
                    View row=indexRow(a,selected[0]);
                    return row!=null && !GalleryDeviceTest.pager(a).isShown() && thumbnailFillsRow(row)
                            && find(row,v->v instanceof TextView label && (selected[0]+".png").contentEquals(label.getText()))!=null;
                });
            }
        } finally {
            prefs.setGrid(oldGrid); prefs.setViewer(oldViewer); prefs.setFit(oldFit); prefs.setTapTurn(oldTap);
            try (Index db=new Index(context)) { db.clear(key); }
        }
    }
    private static View indexRow(GalleryActivity activity,int index){
        RecyclerView list=(RecyclerView)shown(activity,AppLanguage.text(R.string.pb_reader_photo_list));
        RecyclerView.ViewHolder row=list==null?null:list.findViewHolderForAdapterPosition(index);
        return row==null?null:row.itemView;
    }

    private static boolean thumbnailFillsRow(View row){
        if(!(find(row,v->v instanceof ImageView) instanceof ImageView photo) || photo.getDrawable()==null)return false;
        View title=find(row,v->v instanceof TextView);
        if(title==null)return false;
        int labelsHeight=((View)title.getParent()).getHeight();
        int square=Math.round(76*row.getResources().getDisplayMetrics().density);
        int[] rowPosition=new int[2],photoPosition=new int[2];
        row.getLocationInWindow(rowPosition);
        photo.getLocationInWindow(photoPosition);
        boolean rtl=row.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL;
        int rowStart=rowPosition[0]+(rtl?row.getWidth():0);
        int photoStart=photoPosition[0]+(rtl?photo.getWidth():0);
        return photo.getHeight()==Math.max(square,labelsHeight) && photo.getHeight()==row.getHeight()
                && photoPosition[1]==rowPosition[1] && photoStart==rowStart && photo.getWidth()==square;
    }

    private static void seed(Context c,Index index,String key) throws Exception {
        UiImageFixture.install(c,key,new AtomicReference<>(UiImageFixture.png(0xff226644,480,240)));
        index.scan(key,new Source() {
            public String root(){return "";}
            public void list(String id,Sink sink,Cancel cancel) throws IOException{
                for(int i=0;i<160;i++) sink.accept(new Entry("id"+i,i+".png","image/png",false,155,12));
            }
            public InputStream open(String id){throw new AssertionError();}
            public void close(){}
        },()->{},()->{});
    }
    private static void changePrefs(ActivityScenario<GalleryActivity> screen,Runnable change) {
        screen.moveToState(Lifecycle.State.CREATED); change.run(); screen.moveToState(Lifecycle.State.RESUMED);
    }
    private static ZoomImage photo(GalleryActivity a,int index) {
        ViewPager2 p=GalleryDeviceTest.pager(a);
        if(p==null || !p.isShown() || p.getCurrentItem()!=index || p.getScrollState()!=ViewPager2.SCROLL_STATE_IDLE) return null;
        RecyclerView.ViewHolder h=((RecyclerView)p.getChildAt(0)).findViewHolderForAdapterPosition(index);
        if(h==null) return null;
        ZoomImage image=(ZoomImage)find(h.itemView,v->v instanceof ZoomImage);
        return image!=null && image.getDrawable()!=null?image:null;
    }
    private static void tap(View v,float fraction) {
        long now=SystemClock.uptimeMillis();
        for(int event:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}) {
            MotionEvent e=MotionEvent.obtain(now,now+(event==MotionEvent.ACTION_UP?35:0),event,v.getWidth()*fraction,v.getHeight()*.5f,0);
            v.dispatchTouchEvent(e); e.recycle();
        }
    }
    private static View shown(GalleryActivity a,String label) {
        return find(a.getWindow().getDecorView(),v->v.isShown() && label.equals(v.getContentDescription()));
    }
    private static View find(View root,Predicate<View> check) {
        if(check.test(root)) return root;
        if(root instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)root;
            for(int i=0;i<group.getChildCount();i++) {
                View v=find(group.getChildAt(i),check); if(v!=null) return v;
            }
        }
        return null;
    }
    private static void waitFor(ActivityScenario<GalleryActivity> screen,Predicate<GalleryActivity> check) {
        GalleryDeviceTest.waitFor(screen,check);
    }
}
