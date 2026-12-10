package dev.picbranch;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.SeekBar;
import android.widget.Switch;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import dev.picbranch.ui.ReaderOptions;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

public final class SettingsControlsRegressionTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test public void scanThreadSliderCommitsKeyboardAndAccessibility()throws Exception {
        new Prefs(ApplicationProvider.getApplicationContext()).setScanThreads(1);
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                Prefs prefs=new Prefs(host);
                SeekBar slider=(SeekBar)find(host.getWindow().getDecorView(),view->
                        view instanceof SeekBar && AppLanguage.text(R.string.pb_settings_scan_threads)
                                .contentEquals(view.getContentDescription()));
                assertNotNull(slider);
                assertTrue(slider.onKeyDown(KeyEvent.KEYCODE_PLUS,new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_PLUS)));
                assertEquals("Keyboard adjustment must be saved",2,prefs.scanThreads());
                Bundle progress=new Bundle();
                progress.putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE,4f);
                assertTrue(slider.performAccessibilityAction(
                        AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId(),progress));
                assertEquals("Accessibility adjustment must be saved",4,prefs.scanThreads());

                slider.layout(0,0,Math.max(480,slider.getWidth()),Math.max(120,slider.getHeight()));
                float start=slider.getWidth()-slider.getPaddingRight()-1;
                float end=slider.getPaddingLeft()+1;
                long down=android.os.SystemClock.uptimeMillis();
                sendTouch(slider,down,MotionEvent.ACTION_DOWN,start);
                sendTouch(slider,down,MotionEvent.ACTION_MOVE,end);
                assertEquals(1,slider.getProgress());
                assertEquals("Moving the thumb must not save mid-gesture",4,prefs.scanThreads());
                sendTouch(slider,down,MotionEvent.ACTION_CANCEL,end);
                assertEquals("A cancelled drag restores the saved value",4,slider.getProgress());
                assertEquals(4,prefs.scanThreads());

                down=android.os.SystemClock.uptimeMillis();
                sendTouch(slider,down,MotionEvent.ACTION_DOWN,start);
                sendTouch(slider,down,MotionEvent.ACTION_MOVE,end);
                sendTouch(slider,down,MotionEvent.ACTION_UP,end);
                assertEquals("Release commits the dragged value",1,prefs.scanThreads());
            });
        }
    }

    @Test public void searchSwitchPersistsChangesFromTheNativeCheckedListener()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                ReaderOptions reader=new ReaderOptions(host);
                View root=host.getWindow().getDecorView();
                SettingsPanel settings=(SettingsPanel)find(root,view->view instanceof SettingsPanel);
                assertNotNull(settings);
                String name=AppLanguage.text(R.string.pb_settings_bottom_filmstrip);
                settings.search(name);
                Switch toggle=(Switch)find(root,view->view instanceof Switch option && name.contentEquals(option.getText()));
                assertNotNull(toggle);
                boolean before=reader.film();
                // Switch drags change the checked state without dispatching a click.
                toggle.setChecked(!before);
                assertEquals(!before,reader.film());
            });
        }
    }

    @Test public void labeledSegmentsShrinkAfterWideLayout()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                android.widget.LinearLayout body=new android.widget.LinearLayout(host);
                SegmentedChoice group=InlineChoice.addSegmentedStrip(body,"Badge",
                        new String[]{"Icon","Text"},0,
                        new int[]{R.drawable.ic_explorer_folder,R.drawable.ic_text_outline},index->{});
                float density=host.getResources().getDisplayMetrics().density;
                int wide=Math.round(400*density),narrow=Math.round(220*density);
                group.measure(View.MeasureSpec.makeMeasureSpec(wide,View.MeasureSpec.EXACTLY),0);
                group.layout(0,0,wide,group.getMeasuredHeight());
                group.measure(View.MeasureSpec.makeMeasureSpec(narrow,View.MeasureSpec.EXACTLY),0);
                assertEquals("Stretched padding must not become part of the minimum width",
                        narrow,group.getMeasuredWidth());
            });
        }
    }

    private static void sendTouch(SeekBar slider,long down,int action,float x){
        MotionEvent event=MotionEvent.obtain(down,android.os.SystemClock.uptimeMillis(),action,x,slider.getHeight()/2f,0);
        try{
            slider.onTouchEvent(event);
        }finally{
            event.recycle();
        }
    }

    private static View find(View view,Predicate<View> matches){
        if(view.getVisibility()!=View.VISIBLE)return null;
        if(matches.test(view))return view;
        if(view instanceof ViewGroup group){
            for(int i=0;i<group.getChildCount();i++){
                View result=find(group.getChildAt(i),matches);
                if(result!=null)return result;
            }
        }
        return null;
    }
}
