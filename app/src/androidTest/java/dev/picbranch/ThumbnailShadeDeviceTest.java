package dev.picbranch;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Switch;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import androidx.test.core.app.ActivityScenario;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ThumbnailShadeDeviceTest {
    @Rule public DisplayPrefsRule previous=new DisplayPrefsRule(true);

    @Test public void albumAndExplorerShadeRespectDraftAndResetScopes() throws Exception {
        DeviceUi.foreground();
        try(ActivityScenario<MainActivity> screen=ActivityScenario.launch(MainActivity.class)){
            var instrumentation=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation();
            AlertDialog[] dialog=new AlertDialog[1];
            ExplorerDisplayOptions.Session[] edit=new ExplorerDisplayOptions.Session[1];
            screen.onActivity(a->dialog[0]=HomeDisplayOptions.show(a,new Prefs(a),()->{}));
            instrumentation.waitForIdleSync();
            screen.onActivity(activity->{
                AlertDialog home=dialog[0];
                CompoundButton album=option(home,R.string.pb_settings_thumbnail_shade);
                assertTrue(album.isChecked());
                touchLabel(album,MotionEvent.ACTION_CANCEL);
                assertTrue(new Prefs(activity).homeShade());
                touchLabel(album,MotionEvent.ACTION_UP);
            });
            instrumentation.waitForIdleSync();
            screen.onActivity(activity->{
                AlertDialog home=dialog[0];
                CompoundButton album=option(home,R.string.pb_settings_thumbnail_shade);
                assertFalse(new Prefs(activity).homeShade());
                for(int action:new int[]{KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP})
                    album.dispatchKeyEvent(new KeyEvent(action,KeyEvent.KEYCODE_ENTER));
                assertTrue(new Prefs(activity).homeShade());
                assertTrue(album.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK,null));
                assertFalse(new Prefs(activity).homeShade());
                home.dismiss();
                edit[0]=ExplorerDisplayOptions.edit(activity,true,null,true,null);
            });
            instrumentation.waitForIdleSync();
            screen.onActivity(activity->{
                ExplorerDisplay explorer=new ExplorerDisplay(activity);
                ExplorerDisplayOptions.Session session=edit[0];
                CompoundButton shade=option(session.dialog(),R.string.pb_settings_thumbnail_shade);
                assertTrue(shade.isChecked());
                assertTrue(shade.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK,null));
                CompoundButton overlay=option(session.dialog(),R.string.pb_settings_thumbnail_overlay);
                assertSame(overlay.getParent(),shade.getParent());
                assertTrue(overlay.getWidth()>0 && shade.getWidth()>0);
                assertTrue(overlay.getRight()<=shade.getLeft() || shade.getRight()<=overlay.getLeft());
                assertEquals(overlay.getTop()+overlay.getHeight()/2,shade.getTop()+shade.getHeight()/2,1);
                overlay.performClick();
                assertEquals(View.GONE,shade.getVisibility());
                overlay.performClick();
                assertEquals(View.VISIBLE,shade.getVisibility());
                assertFalse(shade.isChecked());
                Bundle state=session.saveIfOpen();
                assertNotNull(state);
                session.dialog().getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
                assertTrue(explorer.thumbnailShade());
                dialog[0]=ExplorerDisplayOptions.edit(activity,true,null,true,state).dialog();
            });
            instrumentation.waitForIdleSync();
            screen.onActivity(activity->{
                AlertDialog restored=dialog[0];
                assertFalse(option(restored,R.string.pb_settings_thumbnail_shade).isChecked());
                restored.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
            screen.onActivity(activity->{
                Prefs prefs=new Prefs(activity);
                assertFalse(new ExplorerDisplay(activity).thumbnailShade());
                dialog[0]=HomeDisplayOptions.show(activity,prefs,()->{});
            });
            instrumentation.waitForIdleSync();
            screen.onActivity(activity->{
                Prefs prefs=new Prefs(activity);
                AlertDialog home=dialog[0];
                assertFalse(option(home,R.string.pb_settings_thumbnail_shade).isChecked());
                home.getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
                assertTrue(prefs.homeShade());
                assertFalse(new ExplorerDisplay(activity).thumbnailShade());
                home.dismiss();
                dialog[0]=ExplorerDisplayOptions.show(activity,true,null,true);
            });
            instrumentation.waitForIdleSync();
            screen.onActivity(activity->{
                AlertDialog reopened=dialog[0];
                assertFalse(option(reopened,R.string.pb_settings_thumbnail_shade).isChecked());
                reopened.getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
            });
            instrumentation.waitForIdleSync();
            screen.onActivity(activity->{
                AlertDialog reopened=dialog[0];
                assertTrue(option(reopened,R.string.pb_settings_thumbnail_shade).isChecked());
                reopened.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
            screen.onActivity(activity->assertTrue(new ExplorerDisplay(activity).thumbnailShade()));
        }
    }

    @Test public void shadeSearchFollowsPlacementAndKeepsBothPreferencesIndependent() throws Exception {
        DeviceUi.foreground();
        try(var screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                var display=new ExplorerDisplay(host);
                var prefs=new Prefs(host);
                var root=host.getWindow().getDecorView();
                var panel=findPanel(root);
                assertNotNull(panel);
                String label=AppLanguage.text(R.string.pb_settings_thumbnail_shade);
                var store=host.getSharedPreferences("explorer-display",0);
                store.edit().putBoolean("thumbnailTextOverlay",false).apply();
                panel.search(label);
                var home=visibleChecks(panel,label);
                assertEquals(1,home.size());
                home.get(0).performClick();
                assertFalse(prefs.homeShade());
                assertTrue(display.thumbnailShade());
                store.edit().putBoolean("thumbnailTextOverlay",true).apply();
                var both=visibleChecks(panel,label);
                assertEquals(2,both.size());
                both.remove(home.get(0));
                assertEquals(1,both.size());
                assertTrue(both.get(0).isChecked());
                both.get(0).performClick();
                assertFalse(display.thumbnailShade());
                store.edit().putBoolean("thumbnailTextOverlay",false).apply();
                assertEquals(1,visibleChecks(panel,label).size());
                assertFalse(prefs.homeShade());
            });
        }
    }

    private static SettingsPanel findPanel(View view){
        if(view instanceof SettingsPanel panel)return panel;
        if(view instanceof android.view.ViewGroup group)for(int i=0;i<group.getChildCount();i++){
            SettingsPanel panel=findPanel(group.getChildAt(i));
            if(panel!=null)return panel;
        }
        return null;
    }

    private static java.util.List<CheckBox> visibleChecks(View root,String label){
        var matches=new java.util.ArrayList<View>();
        root.findViewsWithText(matches,label,View.FIND_VIEWS_WITH_TEXT);
        var results=new java.util.ArrayList<CheckBox>();
        for(View view:matches)if(view instanceof CheckBox check && check.isShown() && label.contentEquals(check.getText()))
            results.add(check);
        return results;
    }

    private static void touchLabel(CompoundButton control,int finish){
        assertTrue(control.getWidth()>0 && control.getHeight()>0);
        long down=android.os.SystemClock.uptimeMillis();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,finish}){
            MotionEvent e=MotionEvent.obtain(down,android.os.SystemClock.uptimeMillis(),action,
                    control.getWidth()*.25f,control.getHeight()*.5f,0);
            try{control.dispatchTouchEvent(e);}finally{e.recycle();}
        }
    }

    private static CompoundButton option(AlertDialog dialog,int label){
        var matches=new java.util.ArrayList<View>();
        dialog.getWindow().getDecorView().findViewsWithText(matches,AppLanguage.text(label),View.FIND_VIEWS_WITH_TEXT);
        for(View match:matches)if(match instanceof CompoundButton control){
            if(label==R.string.pb_settings_thumbnail_shade)assertTrue(control instanceof CheckBox);
            else assertTrue(control instanceof Switch);
            return control;
        }
        throw new AssertionError(AppLanguage.text(label));
    }
}
