package dev.picbranch.render;

import static org.junit.Assert.*;
import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.DeviceUi;
import dev.picbranch.MainActivity;
import java.util.HashSet;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class BackgroundChoicesDeviceTest {
    @Test public void cardsDrawThreeDifferentFillsAndPersistSelection()throws Exception{
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String prefix="backdrop-test-"+UUID.randomUUID();
        Context isolated=new ContextWrapper(app){
            @Override public Context getApplicationContext(){return this;}
            @Override public SharedPreferences getSharedPreferences(String name,int mode){return app.getSharedPreferences(prefix+name,mode);}
        };
        RenderOptions opts=new RenderOptions(isolated);opts.set("color",0xffa42d82);
        AlertDialog[] dialog={null};AtomicInteger signals=new AtomicInteger();DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(new Intent(app,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))){
            try{
                screen.onActivity(a->dialog[0]=RenderSettings.show(a,opts,signals::incrementAndGet));
                long end=SystemClock.uptimeMillis()+5000;boolean[] laidOut={false};
                while(!laidOut[0] && SystemClock.uptimeMillis()<end){
                    screen.onActivity(a->{View v=card(dialog[0],"模糊");laidOut[0]=v!=null && v.isLaidOut()&&v.getWidth()>0;});
                    if(!laidOut[0])SystemClock.sleep(30);
                }
                assertTrue("背景小样未完成布局",laidOut[0]);
                screen.onActivity(a->{
                    ViewGroup custom=card(dialog[0],"自定义"),auto=card(dialog[0],"自动取色"),blur=card(dialog[0],"模糊");
                    View input=find(dialog[0].getWindow().getDecorView(),v->"RGB 颜色".equals(v.getContentDescription()));
                    assertNotNull(input);
                    assertFalse(input.isShown());
                    int before=signals.get();
                    assertTrue(custom.performClick());assertTrue(custom.isSelected());assertEquals("custom",opts.background());
                    assertTrue(input.isShown());
                    assertEquals("自定义色填充",java.util.Collections.singleton(0xffa42d82),paperColors(custom));
                    assertTrue(auto.performClick());assertFalse(custom.isSelected());assertTrue(auto.isSelected());assertEquals("auto",opts.background());
                    assertFalse(input.isShown());
                    HashSet<Integer> dominant=paperColors(auto);
                    assertEquals("取色背景应为同一主色",1,dominant.size());assertFalse(dominant.contains(0xffa42d82));
                    assertTrue(blur.performClick());assertTrue(blur.isSelected());assertFalse(auto.isSelected());
                    assertEquals("blur",new RenderOptions(isolated).background());
                    assertTrue("模糊背景应保留照片的空间色彩变化",paperColors(blur).size()>3);
                    View reset=find(dialog[0].getWindow().getDecorView(),v->v instanceof TextView
                            && "跟随主题".contentEquals(((TextView)v).getText()));
                    assertTrue(reset.performClick());assertEquals("theme",opts.background());assertFalse(blur.isSelected());
                    assertTrue(signals.get()>=before+4);
                });
            }finally{screen.onActivity(a->{if(dialog[0]!=null)dialog[0].dismiss();});}
        }finally{
            for(String name:new String[]{"picture-render","display-preferences","image-rotations"})app.deleteSharedPreferences(prefix+name);
        }
    }
    private static ViewGroup card(AlertDialog d,String name){return (ViewGroup)find(d.getWindow().getDecorView(),
            v->("看图背景，"+name).equals(v.getContentDescription()));}
    private static HashSet<Integer> paperColors(ViewGroup card){
        View sample=card.getChildAt(0);Bitmap bitmap=Bitmap.createBitmap(sample.getWidth(),sample.getHeight(),Bitmap.Config.ARGB_8888);
        try{sample.draw(new Canvas(bitmap));HashSet<Integer> pixels=new HashSet<>();
            for(int x=1;x<bitmap.getWidth();x+=Math.max(1,bitmap.getWidth()/11)){
                pixels.add(bitmap.getPixel(x,2));pixels.add(bitmap.getPixel(x,bitmap.getHeight()-3));}
            return pixels;
        }finally{bitmap.recycle();}
    }
    private static View find(View root,Predicate<View> check){
        if(check.test(root))return root;
        if(root instanceof ViewGroup){ViewGroup g=(ViewGroup)root;for(int i=0;i<g.getChildCount();i++){
            View child=find(g.getChildAt(i),check);if(child!=null)return child;}}
        return null;
    }
}
