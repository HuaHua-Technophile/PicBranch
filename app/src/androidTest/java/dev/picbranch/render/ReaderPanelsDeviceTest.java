package dev.picbranch.render;

import static dev.picbranch.AppLanguage.text;
import static org.junit.Assert.*;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.Prefs;
import dev.picbranch.R;
import dev.picbranch.SettingsActivity;
import dev.picbranch.ui.ReaderOptions;
import dev.picbranch.ui.ReaderSettings;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;

public final class ReaderPanelsDeviceTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test public void readerSectionsResetOnlyTheirControls() throws Exception {
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                ReaderOptions options=new ReaderOptions(host);
                Prefs prefs=new Prefs(host);
                prefs.setFit("cover");
                prefs.setViewer("filmstrip");
                prefs.setTapTurn(false);
                options.put("seconds",27);
                options.put("flow","vertical");
                options.put("slideLoop",true);
                options.put("caption",false);
                options.setKeepScreenOn(false);
                AlertDialog nav=ReaderSettings.show(host,options,()->{},ReaderSettings.Panel.NAVIGATION);
                try{
                    assertNotNull(label(nav,R.string.pb_settings_double_tap));
                    assertNull(label(nav,R.string.pb_settings_keep_screen_on));
                    assertNull(label(nav,R.string.pb_settings_default_zoom));
                    reset(nav);
                    assertEquals("pages",options.flow());
                    assertEquals("sides",options.single());
                    assertTrue(options.film());
                    assertFalse(options.caption());
                    assertEquals(27,options.seconds());
                }finally{nav.dismiss();}
                AlertDialog info=ReaderSettings.show(host,options,()->{},ReaderSettings.Panel.SCREEN);
                try{
                    assertNotNull(label(info,R.string.pb_settings_keep_screen_on));
                    assertNull(label(info,R.string.pb_settings_double_tap));
                    assertFalse(label(info,R.string.pb_settings_info_template).isShown());
                    label(info,R.string.pb_settings_show_immersive_info).performClick();
                    assertEquals(View.VISIBLE,label(info,R.string.pb_settings_info_template).getVisibility());
                    reset(info);
                    assertTrue(options.keepScreenOn());
                    assertTrue(options.caption());
                    assertFalse(options.film());
                    assertTrue(options.flag("slideLoop",false));
                }finally{info.dismiss();}
                options.put("flow","horizontal");
                AlertDialog slide=ReaderSettings.show(host,options,()->{},ReaderSettings.Panel.SLIDESHOW);
                try{
                    assertNotNull(label(slide,R.string.pb_settings_slide_progress));
                    assertNull(label(slide,R.string.pb_settings_keep_screen_on));
                    reset(slide);
                    assertEquals(5,options.seconds());
                    assertFalse(options.flag("slideLoop",false));
                    assertEquals("horizontal",options.flow());
                    assertEquals("cover",prefs.fit());
                }finally{slide.dismiss();}
            });
        }
    }

    @Test public void transformsAndZoomPersistAndResetSeparatelyFromQuality() throws Exception {
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                RenderOptions p=new RenderOptions(host);
                p.basic.setFit("cover");
                p.set("fixedScale",true);
                p.set("zoom",220);
                p.set("background","black");
                p.set("exif",false);
                AtomicInteger degrees=new AtomicInteger();
                AlertDialog effects=RenderSettings.showReaderAdjustments(host,p,()->{},()->{},degrees::get,degrees::set);
                try{
                    assertNotNull(label(effects,R.string.pb_settings_default_zoom));
                    assertNull(label(effects,R.string.pb_settings_exif_orientation));
                    label(effects,R.string.pb_reader_turn_left).performClick();
                    assertEquals(-90,degrees.get());
                    label(effects,R.string.pb_reader_turn_right).performClick();
                    assertEquals(90,degrees.get());
                    CheckBox x=(CheckBox)label(effects,R.string.pb_reader_flip_x);
                    CheckBox y=(CheckBox)label(effects,R.string.pb_reader_flip_y);
                    x.performClick();
                    assertTrue(p.flipX());
                    assertFalse(p.flipY());
                    y.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK,null);
                    assertTrue(y.isChecked());
                    assertTrue(new RenderOptions(host).flipY());
                }finally{effects.dismiss();}
                AlertDialog quality=RenderSettings.showQuality(host,p,()->{});
                try{
                    assertNotNull(label(quality,R.string.pb_settings_exif_orientation));
                    assertNull(label(quality,R.string.pb_settings_hue));
                    assertNull(label(quality,R.string.pb_settings_default_zoom));
                    reset(quality);
                    assertEquals("theme",p.background());
                    assertTrue(p.exif());
                    assertTrue(p.flipX());
                    assertTrue(p.flipY());
                    assertEquals(220,p.zoomPercent());
                    assertEquals("cover",p.basic.fit());
                }finally{quality.dismiss();}
                p.set("sampling","cubic");
                AlertDialog reopened=RenderSettings.showReaderAdjustments(host,p,()->{},()->{},degrees::get,degrees::set);
                try{
                    assertTrue(((CheckBox)label(reopened,R.string.pb_reader_flip_y)).isChecked());
                    reset(reopened);
                    assertEquals(0,degrees.get());
                    assertFalse(p.flipX());
                    assertFalse(p.flipY());
                    assertFalse(p.fixedScale());
                    assertEquals(100,p.zoomPercent());
                    assertEquals("contain",p.basic.fit());
                    assertEquals("cubic",p.sampling());
                }finally{reopened.dismiss();}
            });
        }
    }

    @Test public void liveSlidersFitAndPersistTouchKeysAndAccessibilityButRollbackCancel() throws Exception {
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                RenderOptions p=new RenderOptions(host);
                AlertDialog dialog=RenderSettings.showReaderAdjustments(host,p,()->{},()->{},()->0,d->{});
                try{
                    int[] ids={R.string.pb_settings_hue,R.string.pb_settings_brightness,R.string.pb_settings_gamma_correction,
                            R.string.pb_settings_contrast,R.string.pb_settings_saturation,R.string.pb_settings_red_channel,
                            R.string.pb_settings_green_channel,R.string.pb_settings_blue_channel};
                    float density=host.getResources().getDisplayMetrics().density;
                    for(int id:ids){
                        AdjustmentSlider row=(AdjustmentSlider)label(dialog,id).getParent();
                        layout(row,Math.round(density*176));
                        assertEquals(LinearLayout.VERTICAL,row.getOrientation());
                        layout(row,Math.round(density*400));
                        assertEquals(LinearLayout.HORIZONTAL,row.getOrientation());
                        SeekBar bar=slider(row);
                        assertTrue(text(id),bar.getHeight()>=Math.round(48*density));
                        assertTrue(text(id),bar.getWidth()>=Math.round(112*density));
                        assertEquals(text(id),bar.getContentDescription());
                    }
                    SeekBar bar=slider((View)label(dialog,R.string.pb_settings_brightness).getParent());
                    assertEquals(-100,bar.getMin());
                    assertTrue(bar.onKeyDown(KeyEvent.KEYCODE_PLUS,new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_PLUS)));
                    assertEquals(1,p.basic.brightness());
                    Bundle position=new Bundle();
                    position.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,-35f);
                    assertTrue(bar.performAccessibilityAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),position));
                    assertEquals(-35,p.basic.brightness());
                    long start=SystemClock.uptimeMillis();
                    touch(bar,start,MotionEvent.ACTION_DOWN,bar.getWidth()/2f);
                    touch(bar,start,MotionEvent.ACTION_MOVE,bar.getWidth()-1);
                    assertEquals(100,p.basic.brightness());
                    touch(bar,start,MotionEvent.ACTION_CANCEL,bar.getWidth()-1);
                    assertEquals(-35,bar.getProgress());
                    assertEquals(-35,p.basic.brightness());
                    start=SystemClock.uptimeMillis();
                    touch(bar,start,MotionEvent.ACTION_DOWN,bar.getWidth()/2f);
                    touch(bar,start,MotionEvent.ACTION_MOVE,1);
                    touch(bar,start,MotionEvent.ACTION_UP,1);
                    assertEquals(-100,p.basic.brightness());
                }finally{dialog.dismiss();}
                AlertDialog reopened=RenderSettings.showAdjustments(host,new RenderOptions(host),()->{},()->{});
                try{
                    assertEquals(-100,slider((View)label(reopened,R.string.pb_settings_brightness).getParent()).getProgress());
                }finally{reopened.dismiss();}
            });
        }
    }

    private static void layout(View v,int width){
        v.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),0);
        v.layout(0,0,width,v.getMeasuredHeight());
    }
    private static void touch(SeekBar bar,long down,int action,float x){
        MotionEvent event=MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,x,bar.getHeight()/2f,0);
        try{bar.onTouchEvent(event);}finally{event.recycle();}
    }
    private static SeekBar slider(View row){return (SeekBar)find(row,v->v instanceof SeekBar);}
    private static void reset(AlertDialog dialog){assertTrue(dialog.getButton(AlertDialog.BUTTON_NEUTRAL).performClick());}
    private static TextView label(AlertDialog dialog,int id){
        return (TextView)find(dialog.getWindow().getDecorView(),v->v instanceof TextView t && text(id).contentEquals(t.getText()));
    }
    private static View find(View v,Predicate<View> matches){
        if(matches.test(v))return v;
        if(v instanceof ViewGroup group){
            for(int i=0;i<group.getChildCount();i++){
                View child=find(group.getChildAt(i),matches);
                if(child!=null)return child;
            }
        }
        return null;
    }
}
