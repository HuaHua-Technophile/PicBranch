package dev.picbranch.ui;

import static dev.picbranch.DeviceUi.findOrNull;

import dev.picbranch.AppLanguage;
import dev.picbranch.R;
import static org.junit.Assert.*;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.PixelCopy;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inspector.WindowInspector;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.viewpager2.widget.ViewPager2;
import dev.picbranch.App;
import dev.picbranch.Catalog;
import dev.picbranch.CompactShadow;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.EffectText;
import dev.picbranch.GlassPane;
import dev.picbranch.TextEffect;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Sink;
import dev.picbranch.core.Source;
import dev.picbranch.index.Index;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/** All geometry is measured on the actual, attached controls and the real decoded image. */
@RunWith(AndroidJUnit4.class)
public final class ViewerOverlayTest {
    @Rule public final DisplayPrefsRule visualDefaults=new DisplayPrefsRule();
    private final Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
    private final String key="overlay."+UUID.randomUUID();
    private final ReaderOptions options=new ReaderOptions(context);
    private static final int IMAGE_W=80, IMAGE_H=120;
    private static final int BASE=0xff28665b, LEFT=0xffce7330, RIGHT=0xff465fb1;
    private Index index;

    @Before public void fixture() throws Exception {
        options.put("film",true); options.put("seek",true);
        options.put("caption",false); options.put("transition","none");
        Bitmap bmp=Bitmap.createBitmap(IMAGE_W,IMAGE_H,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bmp); canvas.drawColor(BASE); Paint paint=new Paint();
        paint.setColor(LEFT);canvas.drawRect(8,30,30,90,paint);
        paint.setColor(RIGHT);canvas.drawRect(50,30,72,90,paint);
        ByteArrayOutputStream png=new ByteArrayOutputStream();
        assertTrue(bmp.compress(Bitmap.CompressFormat.PNG,100,png));bmp.recycle();
        UiImageFixture.install(context,key,new AtomicReference<>(png.toByteArray()));
        index=new Index(context);
        boolean demo=InstrumentationRegistry.getArguments().containsKey("editLocale");
        index.scan(key,new Source(){
            public String root(){return "";}
            public void list(String dir,Sink sink,Cancel cancel)throws IOException {
                for(int i=0;i<6;i++)sink.accept(new Entry("f"+i,(demo?"IMG_":"页")+i+".png","image/png",false,png.size(),3));
            }
            public InputStream open(String id){throw new AssertionError();}
            public void close(){}
        },()->{},()->{});
    }
    @After public void cleanup(){
        if(index!=null){index.clear(key);index.close();}
        new dev.picbranch.ReadingProgress(context).clear(key);
    }
    private ActivityScenario<GalleryActivity> open(boolean deep,boolean explorer)throws Exception {
        DeviceUi.foreground();
        Intent intent=new Intent(context,GalleryActivity.class).putExtra("key",key).putExtra("label",InstrumentationRegistry.getArguments().containsKey("editLocale")?"PicBranch":"覆盖验证")
                .putExtra("fromExplorer",explorer).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if(deep)intent.putExtra("openId","f2");
        return ActivityScenario.launch(intent);
    }

    private static void waitForHeaderIdle(ActivityScenario<GalleryActivity> screen){
        long[] stable={-1,0};
        GalleryDeviceTest.waitFor(screen,a->{
            View header=findOrNull(a.getWindow().getDecorView(),v->v instanceof ReaderHeader);
            long now=SystemClock.uptimeMillis();
            if(stable[0]!=header.getHeight() || header.isLayoutRequested()){
                stable[0]=header.getHeight();
                stable[1]=now;
            }
            return now-stable[1]>150;
        });
    }

    @Test public void readerHeaderInterpolatesBothDirectionsWithoutResizingPhoto()throws Exception{
        String deep="页3_旅行影像_20261220_北部山谷_沿湖栈道_黄昏时分_全景拼接_原始照片_长文件名_拍摄记录_最后一段.png";
        index.scan(key,new Source(){
            public String root(){return "";}
            public void list(String dir,Sink sink,Cancel cancel)throws IOException{
                for(int i=0;i<6;i++)sink.accept(new Entry("f"+i,i==3?deep:"页"+i+".png","image/png",false,200,3));
            }
            public InputStream open(String id){throw new AssertionError();}
            public void close(){}
        },()->{},()->{});
        try(ActivityScenario<GalleryActivity> screen=open(true,false)){
            ready(screen,false);
            reveal(screen);
            var trace=new java.util.concurrent.CopyOnWriteArrayList<Integer>();
            int[] frame=new int[3];
            screen.onActivity(a->{
                View header=findOrNull(a.getWindow().getDecorView(),v->v instanceof ReaderHeader);
                ViewPager2 pager=GalleryDeviceTest.pager(a);
                frame[0]=pager.getHeight();
                frame[1]=header.getHeight();
                trace.add(frame[1]);
                header.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
                    if(b-t!=ob-ot)trace.add(b-t);
                });
                pager.setCurrentItem(3,false);
            });
            GalleryDeviceTest.waitFor(screen,a->visible(a,deep)!=null && trace.size()>1);
            waitForHeaderIdle(screen);
            screen.onActivity(a->{
                assertEquals(frame[0],GalleryDeviceTest.pager(a).getHeight());
                frame[2]=trace.size();
                assertTrue(trace.get(frame[2]-1)>frame[1]);
                GalleryDeviceTest.pager(a).setCurrentItem(2,false);
            });
            GalleryDeviceTest.waitFor(screen,a->visible(a,"页2.png")!=null && trace.size()>frame[2]);
            waitForHeaderIdle(screen);
            android.util.Log.i("PBHeight","header "+trace+" split="+frame[2]);
            assertEquals(frame[1],(int)trace.get(trace.size()-1));
            if(android.animation.ValueAnimator.areAnimatorsEnabled()){
                assertTrue("expand "+trace,frame[2]>=3);
                assertTrue("collapse "+trace,trace.size()-frame[2]>=2);
            }
            screen.onActivity(a->{
                var pager=GalleryDeviceTest.pager(a);
                assertEquals(frame[0],pager.getHeight());
                pager.setCurrentItem(3,false);
            });
            SystemClock.sleep(95);
            screen.onActivity(a->GalleryDeviceTest.pager(a).setCurrentItem(2,false));
            waitForHeaderIdle(screen);
            screen.onActivity(a->{
                View header=findOrNull(a.getWindow().getDecorView(),v->v instanceof ReaderHeader);
                assertEquals(frame[1],header.getHeight());
                assertEquals(frame[0],GalleryDeviceTest.pager(a).getHeight());
                assertNotNull(visible(a,"页2.png"));
            });
        }
    }

    @Test public void immersiveStripSelectsWithoutRevealingTools()throws Exception{
        options.put("film",false);
        options.put("immersiveFilm",true);
        try(var scene=new dev.picbranch.EditorScene();var screen=open(true,true)){
            ready(screen,false);
            GalleryDeviceTest.waitFor(screen,a->filmstrip(a).findViewHolderForAdapterPosition(1)!=null);
            if(scene.language!=null){
                SystemClock.sleep(350);
                screen.onActivity(a->scene.ready(a,"immersive-strip"));
                SystemClock.sleep(950);
            }
            screen.onActivity(a->{
                assertTrue(filmstrip(a).isShown());
                assertNull(visible(a,AppLanguage.text(R.string.pb_reader_photo_progress)));
                assertNull(visible(a,AppLanguage.text(R.string.pb_reader_send)));
                assertTrue(filmstrip(a).findViewHolderForAdapterPosition(1).itemView.performClick());
            });
            GalleryDeviceTest.waitFor(screen,a->GalleryDeviceTest.pager(a).getCurrentItem()==1);
            screen.onActivity(a->assertTrue(GalleryDeviceTest.readerImage(a).performClick()));
            GalleryDeviceTest.waitFor(screen,a->!filmstrip(a).isShown()
                    && visible(a,AppLanguage.text(R.string.pb_reader_send))!=null);
        }
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void shuffleSwitchIsDirectlyAvailableInMore()throws Exception{
        options.put("random",false);
        try(var scene=new dev.picbranch.EditorScene();ActivityScenario<GalleryActivity> screen=open(true,true)){
            ready(screen,false);
            reveal(screen);
            screen.onActivity(a->assertTrue(visible(a,AppLanguage.text(R.string.pb_reader_tools_title)).performClick()));
            GalleryDeviceTest.waitFor(screen,a->{
                for(View root:WindowInspector.getGlobalWindowViews()){
                    if(!root.hasWindowFocus() || root.getDisplay()==null || root.getDisplay().getDisplayId()!=a.getWindowManager().getDefaultDisplay().getDisplayId())continue;
                    Switch toggle=(Switch)findOrNull(root,v->v instanceof Switch sw && v.isShown()
                            && AppLanguage.text(R.string.pb_settings_shuffle_pages).contentEquals(sw.getText()));
                    if(toggle==null)continue;
                    assertFalse(toggle.isChecked());
                    toggle.performClick();
                    assertTrue(options.random());
                    assertTrue(toggle.isChecked());
                    toggle.performClick();
                    assertFalse(options.random());
                    return true;
                }
                return false;
            });
            if(scene.language!=null){
                SystemClock.sleep(300);
                screen.onActivity(a->scene.ready(a,"reader-more"));
                SystemClock.sleep(950);
            }
        }
    }

    @Test @SdkSuppress(minSdkVersion=29)
    public void viewerKeepsScreenOnByDefaultAndRespectsTheSavedSwitch()throws Exception{
        try(ActivityScenario<GalleryActivity> screen=open(true,false)){
            ready(screen,false);
            screen.onActivity(a->assertTrue(keepsScreenOn(a)));
            reveal(screen);
            screen.onActivity(a->assertTrue(visible(a,AppLanguage.text(R.string.pb_reader_tools_title)).performClick()));
            GalleryDeviceTest.waitFor(screen,a->{
                for(View root:WindowInspector.getGlobalWindowViews()){
                    ListView list=(ListView)findOrNull(root,v->v instanceof ListView && v.isShown());
                    if(list==null)continue;
                    for(int i=0;i<list.getChildCount();i++){
                        int position=list.getFirstVisiblePosition()+i;
                        if(AppLanguage.text(R.string.pb_reader_screen).equals(list.getItemAtPosition(position)))
                            return list.performItemClick(list.getChildAt(i),position,list.getItemIdAtPosition(position));
                    }
                }
                return false;
            });
            GalleryDeviceTest.waitFor(screen,a->{
                for(View root:WindowInspector.getGlobalWindowViews()){
                    Switch toggle=(Switch)findOrNull(root,v->v instanceof Switch sw && v.isShown()
                            && AppLanguage.text(R.string.pb_settings_keep_screen_on).contentEquals(sw.getText()));
                    if(toggle==null)continue;
                    assertTrue(toggle.isChecked());
                    toggle.performClick();
                    assertFalse(toggle.isChecked());
                    assertFalse(keepsScreenOn(a));
                    return true;
                }
                return false;
            });
        }
        try(ActivityScenario<GalleryActivity> screen=open(true,false)){
            ready(screen,false);
            screen.onActivity(a->assertFalse(keepsScreenOn(a)));
        }
        options.put("sleep",false);
        try(ActivityScenario<GalleryActivity> screen=open(true,false)){
            ready(screen,false);
            screen.onActivity(a->assertTrue(keepsScreenOn(a)));
            screen.onActivity(GalleryActivity::onBackPressed);
            GalleryDeviceTest.waitFor(screen,a->GalleryDeviceTest.grid(a).isShown() && !keepsScreenOn(a));
        }
    }

    private static boolean keepsScreenOn(GalleryActivity activity){
        return (activity.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)!=0;
    }

    @Test public void holdingPhotoOpensControlsWhenTapsAreAssignedElsewhere()throws Exception{
        options.put("single","none");
        options.put("double","zoom");
        try(ActivityScenario<GalleryActivity> screen=open(true,false)){
            ready(screen,false);
            assertHidden(screen);
            screen.onActivity(a->assertNull(visible(a,AppLanguage.text(R.string.pb_reader_show_tools))));
            long down=SystemClock.uptimeMillis();
            screen.onActivity(a->readerTouch(GalleryDeviceTest.pager(a),down,android.view.MotionEvent.ACTION_DOWN,.5f));
            try{
                GalleryDeviceTest.waitFor(screen,a->visible(a,AppLanguage.text(R.string.pb_reader_tools_title))!=null);
            }finally{
                screen.onActivity(a->{
                    View pager=GalleryDeviceTest.pager(a);
                    readerTouch(pager,down,android.view.MotionEvent.ACTION_MOVE,.30f);
                    readerTouch(pager,down,android.view.MotionEvent.ACTION_MOVE,.12f);
                    readerTouch(pager,down,android.view.MotionEvent.ACTION_UP,.12f);
                });
            }
            screen.onActivity(a->{
                assertEquals(2,GalleryDeviceTest.pager(a).getCurrentItem());
                assertTrue(actualPhoto(a,false).performLongClick());
            });
            assertHidden(screen);
        }
    }

    private static void readerTouch(View view,long down,int action,float x){
        android.view.MotionEvent event=android.view.MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,
                view.getWidth()*x,view.getHeight()*.5f,0);
        try{view.dispatchTouchEvent(event);}finally{event.recycle();}
    }

    @Test public void singlePhotoBarsCastVisibleShadowsOntoThePhotoArea()throws Exception{
        try(ActivityScenario<GalleryActivity> screen=open(true,false)){
            ready(screen,false);
            screen.onActivity(activity->assertNull(visible(activity,AppLanguage.text(R.string.pb_reader_show_tools))));
            reveal(screen);
            View[] bars=new View[2];
            View[] shadow={null};
            Rect[] bands=new Rect[2];
            Rect[] distantBand={null};
            screen.onActivity(activity->{
                bars[0]=containingGlass(visible(activity,AppLanguage.text(R.string.pb_reader_exif_info)));
                bars[1]=containingGlass(visible(activity,AppLanguage.text(R.string.pb_reader_photo_progress)));
                shadow[0]=activity.findViewById(R.id.pb_reader_bottom_shadow);
                assertNotNull(shadow[0]);
                assertTrue(shadow[0].isShown());
                ViewGroup viewport=(ViewGroup)bars[0].getParent();
                viewport.setBackgroundColor(Color.WHITE);
                ((GlassPane.Scene)viewport.getChildAt(0)).setVisibility(View.INVISIBLE);
                float density=viewport.getResources().getDisplayMetrics().density;
                assertEquals(Math.round(CompactShadow.EDGE_DP*density),shadow[0].getHeight());
                int width=Math.round(density*16),near=Math.max(1,Math.round(density)),far=Math.round(4*density);
                for(int i=0;i<bars.length;i++){
                    View bar=bars[i];
                    int[] at=new int[2];
                    bar.getLocationInWindow(at);
                    int center=at[0]+bar.getWidth()/2;
                    int edge=i==0?at[1]+bar.getHeight():at[1];
                    bands[i]=new Rect(center-width,i==0?edge+near:edge-far,
                            center+width,i==0?edge+far:edge-near);
                    if(i==1){
                        int distance=shadow[0].getHeight();
                        distantBand[0]=new Rect(center-width,edge-distance-far,
                                center+width,edge-distance-near);
                    }
                }
            });
            double top=shadowContrast(screen,bars[0],bands[0]);
            double darker=shadowBrightness(screen,shadow[0],bands[1]);
            double distant=shadowBrightness(screen,shadow[0],distantBand[0]);
            screen.onActivity(activity->shadow[0].setAlpha(0));
            double bottom=shadowBrightness(screen,shadow[0],bands[1])-darker;
            double outside=shadowBrightness(screen,shadow[0],distantBand[0]);
            screen.onActivity(activity->shadow[0].setAlpha(1));
            String readings="Top contrast "+top+", bottom contrast "+bottom;
            var report=new android.os.Bundle();
            report.putString(android.app.Instrumentation.REPORT_KEY_STREAMRESULT,"\n"+readings+"\n");
            InstrumentationRegistry.getInstrumentation().sendStatus(2,report);
            assertTrue(readings,top>=.5 && bottom>=.5);
            assertEquals("The bottom shadow stops before the distant part of the photo",distant,outside,.1);
            screen.onActivity(activity->{
                ((ViewGroup)bars[0].getParent()).getChildAt(0).setVisibility(View.VISIBLE);
                assertTrue(actualPhoto(activity,false).performClick());
            });
            GalleryDeviceTest.waitFor(screen,activity->!shadow[0].isShown());
        }
    }

    private static View containingGlass(View child){
        assertNotNull(child);
        View view=child;
        while(!(view instanceof GlassPane) && view.getParent() instanceof View parent)view=parent;
        assertTrue(view instanceof GlassPane);
        return view;
    }

    private static double shadowContrast(ActivityScenario<GalleryActivity> screen,View bar,Rect band)throws Exception{
        double withShadow=shadowBrightness(screen,bar,band);
        float[] elevation={0};
        screen.onActivity(activity->{elevation[0]=bar.getElevation();bar.setElevation(0);});
        try{return shadowBrightness(screen,bar,band)-withShadow;}
        finally{screen.onActivity(activity->bar.setElevation(elevation[0]));}
    }

    private static double shadowBrightness(ActivityScenario<GalleryActivity> screen,View bar,Rect band)throws Exception{
        CountDownLatch drawn=new CountDownLatch(1);
        screen.onActivity(activity->bar.postOnAnimation(()->bar.postOnAnimation(drawn::countDown)));
        assertTrue(drawn.await(3,TimeUnit.SECONDS));
        Bitmap pixels=Bitmap.createBitmap(band.width(),band.height(),Bitmap.Config.ARGB_8888);
        int[] result={PixelCopy.ERROR_UNKNOWN};
        CountDownLatch received=new CountDownLatch(1);
        try{
            screen.onActivity(activity->PixelCopy.request(activity.getWindow(),band,pixels,status->{
                result[0]=status;
                received.countDown();
            },new Handler(Looper.getMainLooper())));
            assertTrue(received.await(3,TimeUnit.SECONDS));
            assertEquals(PixelCopy.SUCCESS,result[0]);
            int total=0;
            for(int y=0;y<pixels.getHeight();y++)for(int x=0;x<pixels.getWidth();x++)total+=Color.red(pixels.getPixel(x,y));
            return total/(double)(pixels.getWidth()*pixels.getHeight());
        }finally{pixels.recycle();}
    }

    @Test public void directOpenAndRotationLeavePhotoUnderBothOverlays()throws Exception{
        try(ActivityScenario<GalleryActivity> screen=open(true,false)){
            ready(screen,false);assertHidden(screen);
            Geometry hidden=measure(screen,false);
            assertPagedFit(hidden);assertMarkers(screen,hidden);
            reveal(screen);
            stable(screen,hidden,false);assertMarkers(screen,hidden);
            Geometry shown=measure(screen,false);
            android.os.Bundle observed=new android.os.Bundle();
            observed.putString(android.app.Instrumentation.REPORT_KEY_STREAMRESULT,
                    "\nsource=80x120 hiddenCanvas="+hidden.surface.toShortString()+
                    " shownCanvas="+shown.surface.toShortString()+" hiddenPhoto="+hidden.photo.toShortString()+
                    " shownPhoto="+shown.photo.toShortString()+"\n");
            InstrumentationRegistry.getInstrumentation().sendStatus(2,observed);
            int oldOrientation=context.getResources().getConfiguration().orientation;
            int next=oldOrientation==Configuration.ORIENTATION_PORTRAIT
                    ?ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE:ActivityInfo.SCREEN_ORIENTATION_PORTRAIT;
            screen.onActivity(a->a.setRequestedOrientation(next));
            GalleryDeviceTest.waitFor(screen,a->a.getResources().getConfiguration().orientation!=oldOrientation
                    && actualPhoto(a,false)!=null && visible(a,AppLanguage.text(R.string.pb_reader_filmstrip_a11y))!=null && visible(a,AppLanguage.text(R.string.pb_reader_photo_progress))!=null);
            Geometry rotated=measure(screen,false);assertPagedFit(rotated);
            // Resume the same picture with tools already open. A center tap hides them.
            screen.onActivity(a->singleCenterTap(actualPhoto(a,false)));
            GalleryDeviceTest.waitFor(screen,a->filmstrip(a).getAdapter()==null && visible(a,AppLanguage.text(R.string.pb_reader_photo_progress))==null);
            stable(screen,rotated,false);assertMarkers(screen,rotated);
        }
    }

    @Test public void globalTextEffectUpdatesOpenViewerWithoutMovingItsPhoto()throws Exception{
        TextEffect fine=TextEffect.DEFAULT.withLevel(TextEffect.Level.FINE);
        TextEffect.save(context,fine);
        try(ActivityScenario<GalleryActivity> screen=open(true,false)){
            ready(screen,false);
            reveal(screen);
            GalleryDeviceTest.waitFor(screen,a->{
                EffectText title=effectTitle(a,"页2.png");
                return title!=null && title.isLaidOut();
            });
            Geometry before=measure(screen,false);
            screen.onActivity(a->{
                EffectText title=effectTitle(a,"页2.png");
                float radius=title.getShadowRadius();
                assertTrue(radius>0);
                float textSize=title.getTextSize();

                TextEffect.save(a,fine.withLevel(TextEffect.Level.STRONG));
                assertTrue(title.getShadowRadius()>radius);

                TextEffect.save(a,fine.withMode(TextEffect.Mode.OUTLINE));
                assertEquals(0f,title.getShadowRadius(),0f);
                assertSame(title,effectTitle(a,"页2.png"));
                assertEquals(textSize,title.getTextSize(),0f);
            });
            stable(screen,before,false);
            assertMarkers(screen,before);
        }
    }

    private static EffectText effectTitle(GalleryActivity activity,String name){
        return (EffectText)findOrNull(activity.getWindow().getDecorView(),
                view->view instanceof EffectText label && label.isShown() && name.contentEquals(label.getText()));
    }

    @Test public void nativePhotoActionTogglesToolsWhenTapGesturesDisabled()throws Exception{
        options.put("flow","pages");
        options.put("single","none");
        options.put("double","none");
        try(ActivityScenario<GalleryActivity> screen=open(true,false)){
            ready(screen,false);assertHidden(screen);
            Geometry before=measure(screen,false);
            screen.onActivity(a->singleCenterTap(actualPhoto(a,false)));
            SystemClock.sleep(ViewConfiguration.getDoubleTapTimeout()+80);
            assertHidden(screen);

            screen.onActivity(a->{
                ZoomImage image=actualPhoto(a,false);
                int click=AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK.getId();
                assertTrue(image.createAccessibilityNodeInfo().getActionList().stream().anyMatch(action->
                        action.getId()==click && AppLanguage.text(R.string.pb_reader_tools_toggle).equals(String.valueOf(action.getLabel()))));
                assertTrue(image.performAccessibilityAction(click,null));
            });
            GalleryDeviceTest.waitFor(screen,a->{
                View send=visible(a,AppLanguage.text(R.string.pb_reader_send));
                return send!=null && send.isLaidOut() && send.getWidth()>0;
            });
            screen.onActivity(a->{
                View send=visible(a,AppLanguage.text(R.string.pb_reader_send));
                int target=Math.round(48*a.getResources().getDisplayMetrics().density);
                Rect visibleBounds=new Rect();
                assertTrue(send.getGlobalVisibleRect(visibleBounds));
                assertTrue(visibleBounds.width()>=target && visibleBounds.height()>=target);
                assertSame(containingGlass(send),containingGlass(visible(a,AppLanguage.text(R.string.pb_reader_tools_title))));
                assertSame(containingGlass(send),containingGlass(visible(a,AppLanguage.text(R.string.pb_reader_delete))));
                View info=visible(a,AppLanguage.text(R.string.pb_reader_exif_info));
                assertNotNull(info);
                assertTrue(info.getParent() instanceof ReaderHeader);
                assertNotSame(containingGlass(send),containingGlass(info));
                assertTrue(actualPhoto(a,false).performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK,null));
            });
            assertHidden(screen);stable(screen,before,false);
        }
    }

    @Test public void gridSelectionAndBothContinuousAxesKeepRowsInPlace()throws Exception{
        for(String axis:new String[]{"vertical","horizontal"}){
            options.put("flow",axis);
            try(ActivityScenario<GalleryActivity> screen=open(false,false)){
                GalleryDeviceTest.waitFor(screen,a->{
                    RecyclerView g=GalleryDeviceTest.grid(a);
                    if(g==null || !g.isShown())return false;
                    RecyclerView.ViewHolder tile=g.findViewHolderForAdapterPosition(2);
                    return tile!=null && AppLanguage.text(R.string.pb_reader_open_photo,"页2.png").equals(tile.itemView.getContentDescription()) && tile.itemView.performClick();
                });
                ready(screen,true);assertHidden(screen);
                Geometry before=measure(screen,true);
                assertEquals(before.window,before.surface);
                reveal(screen);stable(screen,before,true);
                screen.recreate();
                ready(screen,true);
                screen.onActivity(a->{assertNotNull(visible(a,AppLanguage.text(R.string.pb_reader_filmstrip_a11y)));assertNotNull(visible(a,AppLanguage.text(R.string.pb_reader_photo_progress)));});
            }
        }
    }
    @Test @SdkSuppress(minSdkVersion=29)
    public void rotatingPhotoReflowsBothContinuousAxes()throws Exception{
        for(String axis:new String[]{"vertical","horizontal"}){
            options.put("flow",axis);
            boolean horizontal=axis.equals("horizontal");
            try(ActivityScenario<GalleryActivity> screen=open(true,false)){
                ready(screen,true);
                Geometry before=measure(screen,true);
                reveal(screen);
                screen.onActivity(a->assertTrue(visible(a,AppLanguage.text(R.string.pb_reader_effects)).performClick()));
                GalleryDeviceTest.waitFor(screen,a->{
                    for(View root:WindowInspector.getGlobalWindowViews()){
                        View turn=findOrNull(root,v->v.isShown() && AppLanguage.text(R.string.pb_reader_rotate_right).equals(v.getContentDescription()));
                        if(turn==null)continue;
                        assertTrue(turn.performClick());
                        View done=findOrNull(root,v->v instanceof TextView t && AppLanguage.text(R.string.pb_action_done).contentEquals(t.getText()));
                        return done!=null && done.performClick();
                    }
                    return false;
                });
                GalleryDeviceTest.waitFor(screen,a->{
                    ZoomImage image=actualPhoto(a,true);
                    return image!=null && (horizontal?image.getWidth()>before.view.width()
                            :image.getHeight()<before.view.height());
                });
                if(!horizontal)assertCachedRowResizesAcrossAxes(screen);
            }
        }
    }

    private void assertCachedRowResizesAcrossAxes(ActivityScenario<GalleryActivity> screen){
        AtomicReference<RecyclerView.ViewHolder> original=new AtomicReference<>();
        screen.onActivity(a->{
            RecyclerView list=(RecyclerView)visible(a,AppLanguage.text(R.string.pb_reader_continuous_a11y));
            list.setItemViewCacheSize(12);
            original.set(list.findViewHolderForAdapterPosition(2));
            assertNotNull(original.get());
            list.smoothScrollToPosition(5);
        });
        GalleryDeviceTest.waitFor(screen,a->{
            RecyclerView list=(RecyclerView)visible(a,AppLanguage.text(R.string.pb_reader_continuous_a11y));
            return list.getScrollState()==RecyclerView.SCROLL_STATE_IDLE && list.findViewHolderForAdapterPosition(2)==null;
        });
        screen.moveToState(Lifecycle.State.STARTED);
        options.put("flow","horizontal");
        screen.moveToState(Lifecycle.State.RESUMED);
        screen.onActivity(a->{
            RecyclerView list=(RecyclerView)visible(a,AppLanguage.text(R.string.pb_reader_continuous_a11y));
            LinearLayoutManager layout=(LinearLayoutManager)list.getLayoutManager();
            assertEquals(RecyclerView.HORIZONTAL,layout.getOrientation());
            layout.scrollToPositionWithOffset(2,0);
        });
        GalleryDeviceTest.waitFor(screen,a->{
            RecyclerView list=(RecyclerView)visible(a,AppLanguage.text(R.string.pb_reader_continuous_a11y));
            RecyclerView.ViewHolder restored=list.findViewHolderForAdapterPosition(2);
            if(restored!=original.get())return false;
            ViewGroup.LayoutParams size=restored.itemView.getLayoutParams();
            return size.height==ViewGroup.LayoutParams.MATCH_PARENT && size.width>0;
        });
    }

    @Test public void explorerReusesExistingIndexAndBackFinishesReader()throws Exception{
        Catalog catalog=App.get(context).catalog();
        catalog.enter(key);
        long until=SystemClock.uptimeMillis()+6000;Catalog.State existing;
        do{existing=catalog.state(key);if(existing!=null&&!existing.scanning)break;SystemClock.sleep(20);}
        while(SystemClock.uptimeMillis()<until);
        assertNotNull(existing);assertEquals(6,existing.count);assertFalse(existing.scanning);
        long generation=existing.generation;
        try(ActivityScenario<GalleryActivity> screen=open(true,true)){
            ready(screen,false);assertHidden(screen);assertEquals(generation,catalog.state(key).generation);
            screen.onActivity(GalleryActivity::onBackPressed);
            awaitClosed(screen);
        }
    }
    @Test public void confirmedLossOfExplorerSelectionReturnsToCallingFolder()throws Exception{
        try(ActivityScenario<GalleryActivity> screen=open(true,true)){
            ready(screen,false);
            // Keep one sibling so a stale ordinal could still point to the wrong image.
            index.scan(key,new Source(){
                public String root(){return "";}
                public void list(String dir,Sink sink,Cancel cancel)throws IOException{
                    sink.accept(new Entry("f0","页0.png","image/png",false,10,3));
                }
                public InputStream open(String id){throw new AssertionError();}
                public void close(){}
            },()->{},()->{});
            App.get(context).catalog().refresh(key);
            awaitClosed(screen);
        }
    }
    private static void awaitClosed(ActivityScenario<GalleryActivity> screen){
        long until=SystemClock.uptimeMillis()+5000;
        while(screen.getState()!=Lifecycle.State.DESTROYED && SystemClock.uptimeMillis()<until)SystemClock.sleep(30);
        assertEquals("资源管理器入口应直接结束阅读页",Lifecycle.State.DESTROYED,screen.getState());
    }
    private static void reveal(ActivityScenario<GalleryActivity> screen){
        GalleryDeviceTest.waitFor(screen,a->GalleryDeviceTest.readerImage(a)!=null && GalleryDeviceTest.readerImage(a).performClick());
        GalleryDeviceTest.waitFor(screen,a->visible(a,AppLanguage.text(R.string.pb_reader_filmstrip_a11y))!=null && visible(a,AppLanguage.text(R.string.pb_reader_photo_progress))!=null
                && visible(a,AppLanguage.text(R.string.pb_reader_send))!=null && visible(a,AppLanguage.text(R.string.pb_reader_effects))!=null && visible(a,AppLanguage.text(R.string.pb_reader_tools_title))!=null);
        GalleryDeviceTest.waitFor(screen,a->{
            RecyclerView.ViewHolder selected=filmstrip(a).findViewHolderForAdapterPosition(2);
            return selected!=null && selected.itemView.isSelected();
        });
        screen.onActivity(a->{
            assertNull(visible(a,AppLanguage.text(R.string.pb_settings_previous_image)));
            assertNull(visible(a,AppLanguage.text(R.string.pb_settings_next_image)));
            assertNotNull(visible(a,AppLanguage.text(R.string.pb_reader_delete)));
            assertNotNull(visible(a,AppLanguage.text(R.string.pb_reader_mark)));
            assertNotNull(visible(a,AppLanguage.text(R.string.pb_reader_rename)));
        });
        // Include the platform's show-system-bars inset animation in the comparison.
        SystemClock.sleep(430);
    }
    private static void assertHidden(ActivityScenario<GalleryActivity> screen){
        screen.onActivity(a->{
            assertNull("收起胶片带时应释放缩略图列表",filmstrip(a).getAdapter());
            for(String control:new String[]{AppLanguage.text(R.string.pb_reader_filmstrip_a11y),AppLanguage.text(R.string.pb_reader_photo_progress),AppLanguage.text(R.string.pb_reader_exif_info),AppLanguage.text(R.string.pb_reader_send),AppLanguage.text(R.string.pb_reader_effects),AppLanguage.text(R.string.pb_reader_tools_title)})
                assertNull("首次打开应收起 "+control,visible(a,control));
        });
    }
    private static void singleCenterTap(View view){
        long now=SystemClock.uptimeMillis();
        for(int action:new int[]{android.view.MotionEvent.ACTION_DOWN,android.view.MotionEvent.ACTION_UP}){
            android.view.MotionEvent e=android.view.MotionEvent.obtain(now,now+(action==0?0:35),action,
                    view.getWidth()*.5f,view.getHeight()*.5f,0);
            try{view.dispatchTouchEvent(e);}finally{e.recycle();}
        }
    }
    private static void ready(ActivityScenario<GalleryActivity> screen,boolean continuous){
        GalleryDeviceTest.waitFor(screen,a->actualPhoto(a,continuous)!=null);
    }
    private static View visible(GalleryActivity a,String label){
        return findOrNull(a.getWindow().getDecorView(),v->v.isShown() && (label.equals(v.getContentDescription())
                || v instanceof TextView && label.contentEquals(((TextView)v).getText())));
    }
    private static ReaderFilmstrip filmstrip(GalleryActivity a){
        return (ReaderFilmstrip)findOrNull(a.getWindow().getDecorView(),v->v instanceof ReaderFilmstrip);
    }
    private static ZoomImage actualPhoto(GalleryActivity a,boolean continuous){
        RecyclerView list;
        if(continuous){list=(RecyclerView)visible(a,AppLanguage.text(R.string.pb_reader_continuous_a11y));if(list==null)return null;}
        else{
            ViewPager2 pager=GalleryDeviceTest.pager(a);
            if(pager==null||!pager.isShown()||pager.getCurrentItem()!=2)return null;
            list=(RecyclerView)pager.getChildAt(0);
        }
        RecyclerView.ViewHolder h=list.findViewHolderForAdapterPosition(2);
        if(h==null)return null;
        ZoomImage v=(ZoomImage)findOrNull(h.itemView,child->child instanceof ZoomImage);
        if(v==null || !v.isLaidOut() || !(v.getDrawable() instanceof BitmapDrawable d))return null;
        return d.getBitmap().getWidth()==IMAGE_W && d.getBitmap().getHeight()==IMAGE_H?v:null;
    }
    private static Rect bounds(View v){
        int[] at=new int[2];v.getLocationInWindow(at);
        return new Rect(at[0],at[1],at[0]+v.getWidth(),at[1]+v.getHeight());
    }
    private static final class Geometry {
        final Rect window,surface,view;
        final RectF photo;
        Geometry(GalleryActivity a,boolean continuous){
            window=bounds(a.getWindow().getDecorView());
            surface=bounds(continuous?visible(a,AppLanguage.text(R.string.pb_reader_continuous_a11y)):GalleryDeviceTest.pager(a));
            ZoomImage image=actualPhoto(a,continuous);assertNotNull(image);
            view=bounds(image);photo=new RectF(0,0,image.getDrawable().getIntrinsicWidth(),image.getDrawable().getIntrinsicHeight());
            image.getImageMatrix().mapRect(photo);photo.offset(view.left,view.top);
        }
    }
    private static Geometry measure(ActivityScenario<GalleryActivity> s,boolean stream){
        Geometry[] result={null};s.onActivity(a->result[0]=new Geometry(a,stream));return result[0];
    }
    private static void stable(ActivityScenario<GalleryActivity> s,Geometry before,boolean stream){
        Geometry after=measure(s,stream);
        assertEquals("应用窗口",before.window,after.window);assertEquals("阅读画布",before.surface,after.surface);
        assertEquals("原图视图",before.view,after.view);
        assertEquals(before.photo.left,after.photo.left,0.05f);assertEquals(before.photo.top,after.photo.top,0.05f);
        assertEquals(before.photo.right,after.photo.right,0.05f);assertEquals(before.photo.bottom,after.photo.bottom,0.05f);
    }
    private static void assertPagedFit(Geometry g){
        assertEquals(g.window,g.surface);assertEquals(g.window,g.view);
        float fit=Math.min(g.window.width()/(float)IMAGE_W,g.window.height()/(float)IMAGE_H);
        assertTrue("夹具应该放大小图",fit>1);
        assertEquals(IMAGE_W*fit,g.photo.width(),.1f);assertEquals(IMAGE_H*fit,g.photo.height(),.1f);
        assertEquals(g.window.exactCenterX(),g.photo.centerX(),.1f);assertEquals(g.window.exactCenterY(),g.photo.centerY(),.1f);
    }
    private static void assertMarkers(ActivityScenario<GalleryActivity> s,Geometry g)throws Exception{
        int y=(int)g.photo.centerY();int[] expected={LEFT,BASE,RIGHT};
        for(int i=0;i<3;i++){
            int x=Math.round(g.photo.left+g.photo.width()*(20+i*20)/IMAGE_W);
            long until=SystemClock.uptimeMillis()+4000;int actual=0;
            do{
                Bitmap one=Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888);CountDownLatch done=new CountDownLatch(1);
                int[] status={-1};
                s.onActivity(a->PixelCopy.request(a.getWindow(),new Rect(x-1,y-1,x+2,y+2),one,
                        code->{status[0]=code;done.countDown();},new Handler(Looper.getMainLooper())));
                assertTrue(done.await(1200,TimeUnit.MILLISECONDS));actual=one.getPixel(0,0);one.recycle();
                if(status[0]==PixelCopy.SUCCESS && near(expected[i],actual))break;
                SystemClock.sleep(32);
            }while(SystemClock.uptimeMillis()<until);
            assertTrue("窗口像素 "+x+","+y+" expected="+Integer.toHexString(expected[i])+" actual="+Integer.toHexString(actual),
                    near(expected[i],actual));
        }
    }
    private static boolean near(int a,int b){
        return Math.abs(Color.red(a)-Color.red(b))<=6 && Math.abs(Color.green(a)-Color.green(b))<=6
                && Math.abs(Color.blue(a)-Color.blue(b))<=6;
    }
}
