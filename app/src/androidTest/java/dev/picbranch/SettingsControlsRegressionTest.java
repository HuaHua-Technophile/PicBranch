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

            });
            // Let the framework finish its animated accessibility adjustment before a new gesture.
            android.os.SystemClock.sleep(350);
            screen.onActivity(host->{
                Prefs prefs=new Prefs(host);
                SeekBar slider=(SeekBar)find(host.getWindow().getDecorView(),view->
                        view instanceof SeekBar && AppLanguage.text(R.string.pb_settings_scan_threads)
                                .contentEquals(view.getContentDescription()));
                assertTrue(slider.isLaidOut());
                float start=slider.getWidth()-slider.getPaddingRight()-1;
                float end=slider.getPaddingLeft()+1;
                long down=android.os.SystemClock.uptimeMillis();
                sendTouch(slider,down,MotionEvent.ACTION_DOWN,start);
                int before=slider.getThumb().getBounds().centerX();
                sendTouch(slider,down,MotionEvent.ACTION_MOVE,end);
                assertTrue("thumb "+before+" -> "+slider.getThumb().getBounds()+" progress="+slider.getProgress(),slider.getThumb().getBounds().centerX()<before);
                // The semantic position has moved, but the visible thumb starts at the previous stop.
                if(android.animation.ValueAnimator.areAnimatorsEnabled())assertThumbAt(slider,slider.getWidth()-slider.getPaddingRight());
                assertEquals(1,slider.getProgress());
                assertEquals(AppLanguage.text(R.string.pb_settings_threads_one),readout(slider));
                assertEquals("Moving the thumb must not save mid-gesture",4,prefs.scanThreads());
                sendTouch(slider,down,MotionEvent.ACTION_CANCEL,end);
                assertEquals("A cancelled drag restores the saved value",4,slider.getProgress());
                assertEquals(4,prefs.scanThreads());
                assertEquals(AppLanguage.text(R.string.pb_settings_threads_four),readout(slider));

                down=android.os.SystemClock.uptimeMillis();
                sendTouch(slider,down,MotionEvent.ACTION_DOWN,start);
                sendTouch(slider,down,MotionEvent.ACTION_MOVE,end);
                sendTouch(slider,down,MotionEvent.ACTION_UP,end);
                assertEquals("Release commits the dragged value",1,prefs.scanThreads());
            });
            android.os.SystemClock.sleep(350);
            screen.onActivity(host->{
                SeekBar slider=(SeekBar)find(host.getWindow().getDecorView(),view->
                        view instanceof SeekBar && AppLanguage.text(R.string.pb_settings_scan_threads)
                                .contentEquals(view.getContentDescription()));
                assertThumbAt(slider,slider.getPaddingLeft());
            });
        }
    }

    private static void assertThumbAt(SeekBar slider,int x){
        var pixels=android.graphics.Bitmap.createBitmap(slider.getWidth(),slider.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
        try{
            slider.draw(new android.graphics.Canvas(pixels));
            // Sample inside the thumb, above both the track and the tick.
            int y=slider.getHeight()/2-slider.getThumbOffset()/2;
            assertEquals("Visible thumb at x="+x,Appearance.color(slider.getContext(),R.color.pb_accent),pixels.getPixel(x,y));
        }finally{pixels.recycle();}
    }

    @Test public void reparentedSliderDeliversCommittedSettlement()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                int[] saved={1},settled={0};
                var row=SettingsSlider.row(host,"Test",1,4,1,value->saved[0]=value);
                SettingsSlider.onSettled(row,()->settled[0]++);
                var root=(ViewGroup)host.findViewById(android.R.id.content);
                root.addView(row);
                SeekBar slider=(SeekBar)find(row,v->v instanceof SeekBar);
                try{
                    row.measure(View.MeasureSpec.makeMeasureSpec(root.getWidth(),View.MeasureSpec.EXACTLY),0);
                    row.layout(0,0,root.getWidth(),row.getMeasuredHeight());
                    assertTrue(slider.onKeyDown(KeyEvent.KEYCODE_PLUS,new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_PLUS)));
                    assertEquals(2,saved[0]);
                    if(android.animation.ValueAnimator.areAnimatorsEnabled())assertEquals(0,settled[0]);
                    long down=android.os.SystemClock.uptimeMillis();
                    float right=slider.getWidth()-slider.getPaddingRight();
                    sendTouch(slider,down,MotionEvent.ACTION_DOWN,slider.getPaddingLeft());
                    sendTouch(slider,down,MotionEvent.ACTION_MOVE,right);
                    assertEquals(4,slider.getProgress());
                    assertEquals(2,saved[0]);
                }finally{
                    root.removeView(row);
                }
                assertEquals("Detaching a committed adjustment must settle once",1,settled[0]);
                assertEquals("The interrupted gesture must restore the committed value",2,slider.getProgress());
            });
        }
    }

    @Test public void fontSliderCancelsDragAndPersistsKeyboardAndTouch()throws Exception {
        android.content.Context app=ApplicationProvider.getApplicationContext();
        InterfaceFontSize previous=InterfaceFontSize.get(app);
        InterfaceFontSize.set(app,InterfaceFontSize.MEDIUM);
        try{
            DeviceUi.foreground();
            try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
                screen.onActivity(host->{
                    SeekBar bar=fontSlider(host);
                    assertEquals(3,bar.getProgress());
                    assertEquals("15 sp",readout(bar));
                    float start=bar.getWidth()/2f,end=bar.getWidth()-bar.getPaddingRight();
                    long down=android.os.SystemClock.uptimeMillis();
                    sendTouch(bar,down,MotionEvent.ACTION_DOWN,start);
                    sendTouch(bar,down,MotionEvent.ACTION_MOVE,end);
                    assertEquals(5,bar.getProgress());
                    assertEquals(InterfaceFontSize.EXTRA_LARGE.measurement(host),readout(bar));
                    assertEquals(InterfaceFontSize.MEDIUM,InterfaceFontSize.get(host));
                    sendTouch(bar,down,MotionEvent.ACTION_CANCEL,end);
                    assertEquals(3,bar.getProgress());
                    assertEquals("15 sp",readout(bar));
                    assertEquals(InterfaceFontSize.MEDIUM,InterfaceFontSize.get(host));
                    assertTrue(bar.onKeyDown(KeyEvent.KEYCODE_PLUS,new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_PLUS)));
                    assertEquals(InterfaceFontSize.LARGE,InterfaceFontSize.get(host));
                });
            }
            try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
                screen.onActivity(host->{
                    SeekBar bar=fontSlider(host);
                    assertEquals(4,bar.getProgress());
                    long down=android.os.SystemClock.uptimeMillis();
                    sendTouch(bar,down,MotionEvent.ACTION_DOWN,bar.getPaddingLeft());
                    sendTouch(bar,down,MotionEvent.ACTION_UP,bar.getPaddingLeft());
                    assertEquals(InterfaceFontSize.EXTRA_SMALL,InterfaceFontSize.get(host));
                });
            }
            try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
                screen.onActivity(host->assertEquals(1,fontSlider(host).getProgress()));
            }
        }finally{InterfaceFontSize.set(app,previous);}
    }

    private static String readout(SeekBar slider){
        ViewGroup row=(ViewGroup)slider.getParent();
        android.widget.TextView label=(android.widget.TextView)row.getChildAt(2);
        assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO,label.getImportantForAccessibility());
        assertEquals(label.getText().toString(),String.valueOf(androidx.core.view.ViewCompat.getStateDescription(slider)));
        return label.getText().toString();
    }

    private static SeekBar fontSlider(android.app.Activity host){
        return (SeekBar)find(host.getWindow().getDecorView(),view->view instanceof SeekBar
                && AppLanguage.text(R.string.pb_settings_app_font_size).contentEquals(view.getContentDescription()));
    }

    @Test public void displaySlidersSnapToPresetsAndKeepLegacySizesUntilCommit()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                for(DisplayTextSize type:DisplayTextSize.values()){
                    int[] sizes=type==DisplayTextSize.NAME?new int[]{12,14,15,18,22}:new int[]{10,11,12,15,18};
                    int[] saved={13};
                    var body=new android.widget.LinearLayout(host);
                    body.setOrientation(android.widget.LinearLayout.VERTICAL);
                    type.addTo(body,13,value->saved[0]=value);
                    var root=(ViewGroup)host.findViewById(android.R.id.content);
                    root.addView(body);
                    try{
                        int width=View.MeasureSpec.makeMeasureSpec(root.getWidth(),View.MeasureSpec.EXACTLY);
                        body.measure(width,0);
                        body.layout(0,0,root.getWidth(),body.getMeasuredHeight());
                        SeekBar bar=(SeekBar)find(body,v->v instanceof SeekBar);
                        assertEquals("13 sp",String.valueOf(androidx.core.view.ViewCompat.getStateDescription(bar)));
                        float left=bar.getPaddingLeft(),right=bar.getWidth()-bar.getPaddingRight();
                        long down=android.os.SystemClock.uptimeMillis();
                        sendTouch(bar,down,MotionEvent.ACTION_DOWN,right);
                        for(int step=0;step<5;step++){
                            sendTouch(bar,down,MotionEvent.ACTION_MOVE,left+step*(right-left)/4);
                            assertEquals(step+1,bar.getProgress());
                            assertEquals(sizes[step]+" sp",readout(bar));
                            assertEquals(13,saved[0]);
                        }
                        sendTouch(bar,down,MotionEvent.ACTION_CANCEL,right);
                        assertEquals("13 sp",String.valueOf(androidx.core.view.ViewCompat.getStateDescription(bar)));
                        assertEquals(13,saved[0]);
                        float nearest=left+(bar.getProgress()-1)*(right-left)/4;
                        down=android.os.SystemClock.uptimeMillis();
                        if(type==DisplayTextSize.NAME){
                            HomeDisplayOptionsTest.setStep(bar,bar.getProgress());
                        }else{
                            sendTouch(bar,down,MotionEvent.ACTION_DOWN,nearest);
                            sendTouch(bar,down,MotionEvent.ACTION_UP,nearest);
                        }
                        assertEquals(12,saved[0]);
                        assertTrue(bar.onKeyDown(KeyEvent.KEYCODE_PLUS,new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_PLUS)));
                        assertEquals(type==DisplayTextSize.NAME?14:15,saved[0]);
                    }finally{root.removeView(body);}
                }
            });
        }
    }

    @Test public void favoritesSearchSwitchPersistsAndCancelsTouch()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                assertFalse(new Prefs(host).includeFavorites());
                SettingsPanel panel=(SettingsPanel)find(host.getWindow().getDecorView(),v->v instanceof SettingsPanel);
                panel.search(AppLanguage.text(R.string.pb_favorites));
            });
            screen.onActivity(host->{
                Switch toggle=favoritesSwitch(host);
                assertFalse(toggle.isChecked());
                assertTrue(toggle.getWidth()>0);
                float x=toggle.getWidth()/2f;
                long down=android.os.SystemClock.uptimeMillis();
                sendTouch(toggle,down,MotionEvent.ACTION_DOWN,x);
                sendTouch(toggle,down,MotionEvent.ACTION_CANCEL,x);
                assertFalse(toggle.isChecked());
                assertFalse(new Prefs(host).includeFavorites());
                down=android.os.SystemClock.uptimeMillis();
                sendTouch(toggle,down,MotionEvent.ACTION_DOWN,x);
                sendTouch(toggle,down,MotionEvent.ACTION_UP,x);
            });
            screen.onActivity(host->{
                Switch toggle=favoritesSwitch(host);
                assertTrue(toggle.isChecked());
                assertTrue(new Prefs(host).includeFavorites());
                for(int action:new int[]{KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP})
                    toggle.dispatchKeyEvent(new KeyEvent(action,KeyEvent.KEYCODE_ENTER));
                assertFalse(toggle.isChecked());
                assertFalse(new Prefs(host).includeFavorites());
                assertTrue(toggle.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK,null));
                assertTrue(new Prefs(host).includeFavorites());
            });
            screen.recreate();
            screen.onActivity(host->{
                assertTrue(favoritesSwitch(host).isChecked());
                assertTrue(new Prefs(host).includeFavorites());
            });
        }
    }

    private static Switch favoritesSwitch(SettingsActivity host){
        String name=AppLanguage.text(R.string.pb_include_favorites);
        Switch toggle=(Switch)find(host.getWindow().getDecorView(),v->v instanceof Switch s && name.contentEquals(s.getText()));
        assertNotNull(toggle);
        return toggle;
    }

    @Test @androidx.test.filters.SdkSuppress(minSdkVersion=29)
    public void shuffleShortcutVisibleInViewerSection()throws Exception{
        try(var scene=new EditorScene()){
            DeviceUi.foreground();
            try(var screen=ActivityScenario.launch(SettingsActivity.class)){
                String title=AppLanguage.text(R.string.pb_settings_shuffle_pages);
                android.os.SystemClock.sleep(350);
                screen.onActivity(host->{
                    View toggle=find(host.getWindow().getDecorView(),v->v instanceof Switch sw && title.contentEquals(sw.getText()));
                    assertNotNull(toggle);
                    toggle.requestRectangleOnScreen(new android.graphics.Rect(0,0,toggle.getWidth(),toggle.getHeight()*5),true);
                });
                android.os.SystemClock.sleep(350);
                screen.onActivity(host->{
                    View toggle=find(host.getWindow().getDecorView(),v->v instanceof Switch sw && title.contentEquals(sw.getText()));
                    assertTrue(toggle.getGlobalVisibleRect(new android.graphics.Rect()));
                    scene.ready(host,"viewer-settings");
                });
                if(scene.language!=null)android.os.SystemClock.sleep(950);
            }
        }
    }

    @Test public void shuffleShortcutSharesSearchStateAndReset()throws Exception{
        DeviceUi.foreground();
        String title=AppLanguage.text(R.string.pb_settings_shuffle_pages);
        Predicate<View> matches=v->v instanceof Switch s && title.contentEquals(s.getText());
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                View root=host.getWindow().getDecorView();
                SettingsPanel panel=(SettingsPanel)find(root,v->v instanceof SettingsPanel);
                ReaderOptions options=new ReaderOptions(host);
                Switch shortcut=(Switch)find(panel,matches);
                assertNotNull(shortcut);
                assertFalse(shortcut.isChecked());
                assertTrue(shortcut.getWidth()>0);
                float x=shortcut.getWidth()/2f;
                long down=android.os.SystemClock.uptimeMillis();
                sendTouch(shortcut,down,MotionEvent.ACTION_DOWN,x);
                sendTouch(shortcut,down,MotionEvent.ACTION_CANCEL,x);
                assertFalse(options.random());
                down=android.os.SystemClock.uptimeMillis();
                sendTouch(shortcut,down,MotionEvent.ACTION_DOWN,x);
                sendTouch(shortcut,down,MotionEvent.ACTION_UP,x);
            });
            screen.onActivity(host->{
                SettingsPanel panel=(SettingsPanel)find(host.getWindow().getDecorView(),v->v instanceof SettingsPanel);
                ReaderOptions options=new ReaderOptions(host);
                assertTrue(options.random());
                Switch shortcut=(Switch)find(panel,matches);
                panel.search(AppLanguage.text(R.string.pb_settings_shuffle_back));
                Switch result=(Switch)find(panel,matches);
                assertNotSame(shortcut,result);
                assertTrue(result.isChecked());
                assertTrue(result.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK,null));
                assertFalse(options.random());
                panel.search("");
                assertFalse(shortcut.isChecked());
                for(int action:new int[]{KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP})
                    shortcut.dispatchKeyEvent(new KeyEvent(action,KeyEvent.KEYCODE_ENTER));
                assertTrue(options.random());
            });
            screen.recreate();
            screen.onActivity(host->{
                Switch shortcut=(Switch)find(host.getWindow().getDecorView(),matches);
                assertTrue(shortcut.isChecked());
                new ReaderOptions(host).reset();
                assertFalse(shortcut.isChecked());
                assertFalse(host.getSharedPreferences("reader-controls",0).contains("random"));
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

    @Test public void narrowingChoiceStripKeepsTheCurrentValueVisible()throws Exception{
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                android.widget.LinearLayout body=new android.widget.LinearLayout(host);
                android.widget.RadioGroup group=InlineChoice.addHorizontal(body,"Options",
                        new String[]{"Automatic","Portrait","Landscape"},2,null,index->{});
                android.widget.HorizontalScrollView viewport=(android.widget.HorizontalScrollView)((View)group.getParent()).getParent();
                float density=host.getResources().getDisplayMetrics().density;
                View choice=group.getChildAt(2);
                for(int width:new int[]{720,160}){
                    int pixels=Math.round(width*density);
                    viewport.measure(View.MeasureSpec.makeMeasureSpec(pixels,View.MeasureSpec.EXACTLY),0);
                    viewport.layout(0,0,pixels,viewport.getMeasuredHeight());
                    assertEquals(choice.getId(),group.getCheckedRadioButtonId());
                    assertTrue(group.getLeft()+choice.getLeft()>=viewport.getScrollX());
                    assertTrue(group.getLeft()+choice.getRight()<=viewport.getScrollX()+viewport.getWidth());
                }
            });
        }
    }

    private static void sendTouch(View slider,long down,int action,float x){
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
