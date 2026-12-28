package dev.picbranch.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.*;
import dev.picbranch.core.*;
import java.io.*;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.UUID;
import org.junit.*;
import static org.junit.Assert.*;

public final class EditorDeviceTest {
    @Rule public DisplayPrefsRule isolation=new DisplayPrefsRule();
    @Test public void snapshotCropAndMutableReplay() throws Exception {
        assertFalse(CropTools.convex(new float[]{.49f,.49f,.51f,0,.51f,.51f,0,.51f}));
        float[] unit={0,0,1,0,1,1,0,1};
        assertTrue(CropTools.convex(unit));
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        EditorSource source=EditorSource.read(new ByteArrayInputStream(UiImageFixture.png(Color.RED,600,400)));
        RectF box=new RectF(.25f,0,.75f,1);
        var crop=new CropTools.Transform(unit,new int[3],box);
        box.setEmpty();
        Bitmap out=EditorSource.render(source.decode(app,600),List.of(crop,
                b->b.copy(Bitmap.Config.ARGB_8888,false),b->{b.setPixel(0,0,Color.BLUE);return b;}));
        assertEquals(300,out.getWidth());assertEquals(400,out.getHeight());
        assertEquals(Color.RED,out.getPixel(299,399));assertEquals(Color.BLUE,out.getPixel(0,0));
        Bitmap original=source.decode(app,300);
        assertEquals(300,original.getWidth());assertEquals(Color.RED,original.getPixel(0,0));
    }

    @Test @androidx.test.filters.SdkSuppress(minSdkVersion=29)
    public void exportedCopiesReopenAndMatchTheSelectedFormat() throws Exception {
        var context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("dev.picbranch.audit",context.getPackageName());
        var resolver=context.getContentResolver();
        Bitmap sample=Bitmap.createBitmap(132,88,Bitmap.Config.ARGB_8888);
        sample.eraseColor(Color.BLUE);
        for(boolean png:new boolean[]{true,false}){
            var uri=EditorExport.publish(context,sample,png,90);
            try {
                assertEquals(png?"image/png":"image/jpeg",resolver.getType(uri));
                try(InputStream stream=resolver.openInputStream(uri)){
                    Bitmap read=BitmapFactory.decodeStream(stream);
                    assertEquals(132,read.getWidth());assertEquals(88,read.getHeight());
                    assertTrue(Color.blue(read.getPixel(17,32))>250);
                }
            } finally {
                assertEquals(1,resolver.delete(uri,null,null));
            }
        }
        assertEquals(Color.BLUE,sample.getPixel(17,32));
    }

    private static View find(View v,String name){
        if(name.contentEquals(String.valueOf(v.getContentDescription())) ||
                v instanceof TextView t && name.contentEquals(t.getText()))return v;
        if(v instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++){
            View result=find(g.getChildAt(i),name);if(result!=null)return result;
        }
        return null;
    }
    private static void click(ActivityScenario<EditorActivity> scenario,int label){
        long until=SystemClock.uptimeMillis()+5000;
        boolean[] done={false};
        while(!done[0] && SystemClock.uptimeMillis()<until){
            scenario.onActivity(a->{
                if(!a.hasWindowFocus() || a.current()==null)return;
                View v=find(a.getWindow().getDecorView(),a.getString(label));
                if(v!=null && v.isShown() && v.isEnabled() && v.isClickable())done[0]=v.performClick();
            });
            SystemClock.sleep(65);
        }
        assertTrue("Missing editor control "+label,done[0]);
    }

    private static void withEditor(java.util.function.Consumer<ActivityScenario<EditorActivity>> test) throws Exception {
        var ins=InstrumentationRegistry.getInstrumentation();
        Context app=ins.getTargetContext();
        String key="edit-fixture."+UUID.randomUUID();
        var catalog=App.get(app).catalog();
        var readers=Catalog.class.getDeclaredField("readers");readers.setAccessible(true);
        var pool=readers.get(catalog);
        var connector=pool.getClass().getDeclaredField("connector");connector.setAccessible(true);
        Object previous=connector.get(pool);
        byte[] png;
        if(InstrumentationRegistry.getArguments().containsKey("editLocale")){
            try(InputStream in=app.getResources().openRawResource(R.drawable.pb_preview_malaspina);
                ByteArrayOutputStream copy=new ByteArrayOutputStream()){
                byte[] data=new byte[8192];
                for(int n;(n=in.read(data))!=-1;)copy.write(data,0,n);
                png=copy.toByteArray();
            }
        }else png=UiImageFixture.png(0xff178572,720,480);
        Source sample=new Source(){
            public String root(){return "";}
            public void list(String d,Sink sink,Cancel cancel){}
            public InputStream open(String name){return new ByteArrayInputStream(png);}
            public void close(){}
        };
        Object fixture=Proxy.newProxyInstance(connector.getType().getClassLoader(),new Class[]{connector.getType()},
                (proxy,method,args)->{if(!key.equals(args[0]))throw new IOException();return sample;});
        DeviceUi.foreground();
        connector.set(pool,fixture);
        try(var scenario=ActivityScenario.<EditorActivity>launch(new Intent(app,EditorActivity.class)
                .putExtra("key",key).putExtra("id","fixture.png").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
            test.accept(scenario);
        }finally{connector.set(pool,previous);}
    }

    @Test public void narrowEditorHeaderScrollsToSaveAndMoreWithoutClippingLabels()throws Exception{
        withEditor(screen->{
            click(screen,android.R.string.cancel);
            screen.onActivity(a->{
                View decor=a.getWindow().getDecorView();
                TextView save=(TextView)find(decor,a.getString(R.string.ed_save));
                View more=find(decor,a.getString(R.string.pb_action_more));
                assertNotNull(save);
                assertNotNull(more);
                ViewGroup header=(ViewGroup)more.getParent();
                assertSame(header,save.getParent());
                android.widget.HorizontalScrollView viewport=(android.widget.HorizontalScrollView)header.getParent();
                int width=a.dp(160);
                viewport.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
                viewport.layout(0,0,width,viewport.getMeasuredHeight());
                assertTrue(header.getWidth()>viewport.getWidth());
                assertTrue(save.getWidth()>=a.dp(64));
                assertEquals(0,save.getLayout().getEllipsisCount(0));
                assertEquals(save.getText().length(),save.getLayout().getLineEnd(0));
                viewport.scrollTo(more.getRight()-viewport.getWidth(),0);
                assertTrue(more.getRight()<=viewport.getScrollX()+viewport.getWidth());
                assertTrue(more.getWidth()>=a.dp(48));
            });
        });
    }

    @Test public void autoLightSupportsTouchCancelKeysAndAccessibleStrength()throws Exception{
        withEditor(scenario->{
            click(scenario,R.string.ed_adjust);
            long deadline=SystemClock.uptimeMillis()+5000;
            boolean[] ready={false};
            while(!ready[0] && SystemClock.uptimeMillis()<deadline){
                scenario.onActivity(a->{
                    View auto=find(a.panel,a.getString(R.string.ed_auto_light));
                    ready[0]=a.hasWindowFocus() && auto instanceof android.widget.Button && auto.isShown()
                            && auto.getGlobalVisibleRect(new Rect());
                });
                if(!ready[0])SystemClock.sleep(40);
            }
            assertTrue("Auto light is missing from the first adjustment group",ready[0]);
            scenario.onActivity(a->{
                assertEquals(DeviceUi.verifiedDisplay(),a.panel.getDisplay().getDisplayId());
                View auto=find(a.panel,a.getString(R.string.ed_auto_light));
                assertTrue(auto.performClick());
                PlaybackSeekBar bar=(PlaybackSeekBar)find(a.panel,a.getString(R.string.ed_auto_light));
                assertEquals(100,bar.getProgress());
                assertTrue(a.hasDraft.getAsBoolean());
                android.os.Bundle args=new android.os.Bundle();
                args.putFloat(android.view.accessibility.AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,55);
                assertTrue(bar.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo
                        .AccessibilityAction.ACTION_SET_PROGRESS.getId(),args));
                assertEquals(55,bar.getProgress());
                assertTrue(bar.onKeyDown(KeyEvent.KEYCODE_DPAD_RIGHT,
                        new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_DPAD_RIGHT)));
                int before=bar.getProgress();
                assertTrue(before>55);
                long down=SystemClock.uptimeMillis();
                for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,MotionEvent.ACTION_CANCEL}){
                    MotionEvent e=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,
                            bar.getWidth()*(action==MotionEvent.ACTION_DOWN?.6f:.15f),bar.getHeight()/2f,0);
                    try{bar.dispatchTouchEvent(e);}finally{e.recycle();}
                    if(action==MotionEvent.ACTION_MOVE)assertTrue(bar.getProgress()<before);
                }
                assertEquals(before,bar.getProgress());
                assertTrue(auto.performClick());
                assertEquals(0,bar.getProgress());
                assertFalse(a.hasDraft.getAsBoolean());
                assertTrue(auto.performClick());
                assertEquals(100,bar.getProgress());
            });
            click(scenario,android.R.string.cancel);
            scenario.onActivity(a->assertFalse(a.hasDraft.getAsBoolean()));
        });
    }

    @Test @androidx.test.filters.SdkSuppress(minSdkVersion=29)
    public void previewAndCopyOptionsStayOnTheSamePhoto()throws Exception{
        try(var scene=new EditorScene()){
            withEditor(screen->{
                click(screen,R.string.ed_adjust);
                click(screen,R.string.ed_auto_light);
                snapshot(screen,scene,"editor-light");
                click(screen,android.R.string.ok);
                click(screen,R.string.ed_mark);
                click(screen,R.string.ed_mosaic);
                click(screen,R.string.markup_solid_mask);
                screen.onActivity(a->{
                    assertTrue(a.hasWindowFocus());
                    assertEquals(DeviceUi.verifiedDisplay(),a.getWindowManager().getDefaultDisplay().getDisplayId());
                    MarkupBoard board=(MarkupBoard)a.stage.getChildAt(1);
                    long t=SystemClock.uptimeMillis();
                    for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP}){
                        boolean first=action==MotionEvent.ACTION_DOWN;
                        MotionEvent event=MotionEvent.obtain(t,t+(first?0:16),action,board.getWidth()*(first?.09f:.48f),
                                board.getHeight()*(first?.78f:.87f),0);
                        try{board.dispatchTouchEvent(event);}finally{event.recycle();}
                    }
                    assertTrue(board.canUndo());
                });
                snapshot(screen,scene,"editor-mask");
                click(screen,android.R.string.cancel);
                click(screen,R.string.ed_save);
                snapshot(screen,scene,"editor-copy");
                screen.onActivity(a->assertFalse(a.hasWindowFocus()));
            });
        }
    }

    private static void snapshot(ActivityScenario<EditorActivity> screen,EditorScene scene,String name){
        SystemClock.sleep(scene.language==null?300:780);
        screen.onActivity(a->{assertNotNull(a.current());scene.ready(a,name);});
        if(scene.language!=null)SystemClock.sleep(1600);
    }

    @Test public void confirmedPreviewIsNotReplayedOnEveryAdjustment()throws Exception{
        var calls=new java.util.concurrent.atomic.AtomicInteger();
        withEditor(screen->{
            click(screen,android.R.string.cancel);
            screen.onActivity(a->a.commit(b->{calls.incrementAndGet();b.eraseColor(Color.BLUE);return b;}));
            click(screen,R.string.ed_adjust);
            screen.onActivity(a->a.preview(b->{b.setPixel(0,0,Color.RED);return b;}));
            long deadline=SystemClock.uptimeMillis()+3000;
            boolean[] ready={false};
            while(!ready[0]&&SystemClock.uptimeMillis()<deadline){
                screen.onActivity(a->ready[0]=a.current().getPixel(0,0)==Color.RED);
                SystemClock.sleep(25);
            }
            assertTrue(ready[0]);
            assertEquals(1,calls.get());
            click(screen,android.R.string.cancel);
            screen.onActivity(a->assertEquals(Color.BLUE,a.current().getPixel(0,0)));
            click(screen,R.string.ed_undo);
            screen.onActivity(a->assertNotEquals(Color.BLUE,a.current().getPixel(0,0)));
        });
    }

    @Test public void damagedInputIsRejectedBeforeExport()throws Exception{
        for(byte[] bytes:new byte[][]{new byte[0],{(byte)0xff,(byte)0xd8,0,0},
                {(byte)0x89,80,78,71,13,10,26,10}}){
            assertThrows(IOException.class,()->EditorSource.read(new ByteArrayInputStream(bytes)));
        }
        assertThrows(IOException.class,()->EditorSource.read(new InputStream(){
            @Override public int read()throws IOException{throw new IOException("offline");}
        }));
    }

    @Test public void cropCornersSupportKeysAndAccessibility()throws Exception{
        withEditor(scenario->{
            long until=SystemClock.uptimeMillis()+5000;
            boolean[] ready={false};
            while(!ready[0] && SystemClock.uptimeMillis()<until){
                scenario.onActivity(a->ready[0]=a.hasWindowFocus() && a.current()!=null
                        && a.stage.getChildCount()>1 && a.stage.getChildAt(1).getWidth()>0);
                SystemClock.sleep(40);
            }
            assertTrue("Crop controls unavailable",ready[0]);
            scenario.onActivity(a->{
                CropTools crop=(CropTools)a.stage.getChildAt(1);
                assertTrue(crop.isFocusable());
                assertFalse(a.hasDraft.getAsBoolean());
                assertTrue(crop.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_DPAD_RIGHT)));
                assertTrue(a.hasDraft.getAsBoolean());
                assertTrue(find(a.getWindow().getDecorView(),a.getString(R.string.ed_undo)).performClick());
                assertFalse(a.hasDraft.getAsBoolean());
                var node=crop.createAccessibilityNodeInfo();
                int click=android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK;
                assertTrue(crop.performAccessibilityAction(click,null));
                var left=node.getActionList().stream().filter(action->
                        a.getString(R.string.crop_left).equals(action.getLabel())).findFirst().get();
                assertTrue(crop.performAccessibilityAction(left.getId(),null));
                assertTrue(a.hasDraft.getAsBoolean());
                for(int i=0;i<3;i++)assertTrue(crop.performAccessibilityAction(click,null));
                assertTrue(androidx.core.view.ViewCompat.getStateDescription(crop).toString()
                        .contains(a.getResources().getStringArray(R.array.crop_corners)[0]));
                assertTrue(find(a.getWindow().getDecorView(),a.getString(R.string.ed_warp)).performClick());
                assertTrue(crop.performAccessibilityAction(click,null));
                assertTrue(crop.performAccessibilityAction(left.getId(),null));
            });
            click(scenario,android.R.string.cancel);
            scenario.onActivity(a->assertEquals(720,a.current().getWidth()));
        });
    }

    @Test public void cropPreviewSurvivesShortWindow() throws Exception {
        withEditor(scenario->{
            long until=SystemClock.uptimeMillis()+5000;
            boolean[] ready={false};
            while(!ready[0] && SystemClock.uptimeMillis()<until){
                scenario.onActivity(a->ready[0]=a.hasWindowFocus() && a.current()!=null && a.stage.isLaidOut());
                SystemClock.sleep(40);
            }
            assertTrue("Editor preview unavailable",ready[0]);
            scenario.onActivity(a->{
                View area=(View)a.stage.getParent();
                View root=(View)area.getParent();
                for(int height:new int[]{320,280,176,640}){
                    int w=a.dp(640)+root.getPaddingLeft()+root.getPaddingRight();
                    int h=a.dp(height)+root.getPaddingTop()+root.getPaddingBottom();
                    for(int pass=0;pass<2;pass++){
                        root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
                        root.layout(0,0,w,h);
                    }
                    String msg="window="+height+"dp, preview="+area.getHeight()+"px, stage="+a.stage.getHeight()+"px";
                    assertTrue(msg,area.getHeight()>=a.dp(height<200?24:80));
                    assertTrue(msg,a.stage.getHeight()>0 && a.stage.getHeight()<=area.getHeight());
                    assertTrue(msg,a.panel.getHeight()>0);
                    View tools=(View)a.panel.getParent().getParent();
                    assertEquals(msg,height<640,tools.canScrollVertically(1) || tools.canScrollVertically(-1));
                    if(height==640)assertTrue(msg,area.getHeight()>=a.dp(240));
                }
            });
        });
    }

    @Test @androidx.test.filters.SdkSuppress(minSdkVersion=30)
    public void exportDialogChangesFormatAndCancelsWithoutChangingTheEdit()throws Exception{
        withEditor(scenario->{
            click(scenario,R.string.ed_rotate);
            click(scenario,android.R.string.ok);
            click(scenario,R.string.ed_save);
            var dialog=new java.util.concurrent.atomic.AtomicReference<View>();
            long deadline=SystemClock.uptimeMillis()+5000;
            while(dialog.get()==null && SystemClock.uptimeMillis()<deadline){
                scenario.onActivity(a->{
                    for(View root:android.view.inspector.WindowInspector.getGlobalWindowViews()){
                        if(root.hasWindowFocus() && root.getDisplay().getDisplayId()==a.getDisplay().getDisplayId()
                                && find(root,a.getString(R.string.ed_export_format))!=null)dialog.set(root);
                    }
                });
                SystemClock.sleep(30);
            }
            assertNotNull(dialog.get());
            scenario.onActivity(a->{
                View root=dialog.get();
                assertTrue(root.hasWindowFocus());
                find(root,"JPEG").performClick();
                View quality=find(root,a.getString(R.string.ed_export_quality));
                assertTrue(quality.isShown());
                var high=(android.widget.RadioButton)find(root,"95%");
                assertSame(quality.getParent(),high.getParent().getParent());
                assertTrue(((View)quality.getParent()).getParent() instanceof android.widget.HorizontalScrollView);
                high.performClick();
                assertTrue(high.isChecked());
                find(root,"PNG").performClick();
                assertFalse(quality.isShown());
                var webp=(android.widget.RadioButton)find(root,a.getString(R.string.ed_export_webp));webp.performClick();assertTrue(webp.isChecked());
                assertFalse(quality.isShown());
                find(root,"JPEG").performClick();
                assertTrue(high.isChecked() && high.isShown());
                assertTrue(root.findViewById(android.R.id.button2).performClick());
            });
            click(scenario,R.string.ed_undo);
            scenario.onActivity(a->assertEquals(720,a.current().getWidth()));
        });
    }

    @Test public void editCancelUndoAndReopenPanels() throws Exception {
        withEditor(scenario->{
            click(scenario,R.string.ed_rotate);click(scenario,android.R.string.ok);
            scenario.onActivity(a->assertEquals(480,a.current().getWidth()));
            click(scenario,R.string.ed_undo);
            scenario.onActivity(a->assertEquals(720,a.current().getWidth()));
            click(scenario,R.string.ed_redo);
            click(scenario,R.string.ed_crop);click(scenario,R.string.ed_rotate);click(scenario,android.R.string.cancel);
            scenario.onActivity(a->assertEquals(480,a.current().getWidth()));
            for(int label:new int[]{R.string.ed_watermark,R.string.ed_filter,R.string.ed_adjust,R.string.ed_draw,R.string.ed_mosaic}){
                if(label==R.string.ed_draw || label==R.string.ed_mosaic)click(scenario,R.string.ed_mark);
                click(scenario,label);click(scenario,android.R.string.cancel);
            }
            click(scenario,R.string.ed_save);
            SystemClock.sleep(110);scenario.onActivity(a->assertFalse(a.hasWindowFocus()));
        });
    }
}
