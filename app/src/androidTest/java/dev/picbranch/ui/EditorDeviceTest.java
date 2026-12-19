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
            var uri=EditorSource.publish(context,sample,png,90);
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

    @Test public void editCancelUndoAndReopenPanels() throws Exception {
        var ins=InstrumentationRegistry.getInstrumentation();
        Context app=ins.getTargetContext();
        String key="edit-fixture."+UUID.randomUUID();
        var catalog=App.get(app).catalog();
        var readers=Catalog.class.getDeclaredField("readers");readers.setAccessible(true);
        var pool=readers.get(catalog);
        var connector=pool.getClass().getDeclaredField("connector");connector.setAccessible(true);
        Object previous=connector.get(pool);
        byte[] png=UiImageFixture.png(0xff178572,720,480);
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
        }finally{connector.set(pool,previous);}
    }
}
