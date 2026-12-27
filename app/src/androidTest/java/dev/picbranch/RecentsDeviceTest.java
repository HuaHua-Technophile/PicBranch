package dev.picbranch;

import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;

import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion=33)
public class RecentsDeviceTest {
    private Switch control(View root){
        if(root instanceof Switch s && s.getText().toString().equals(root.getContext().getString(R.string.hide_recents)))return s;
        if(root instanceof ViewGroup parent)for(int i=0;i<parent.getChildCount();i++){
            Switch match=control(parent.getChildAt(i));
            if(match!=null)return match;
        }
        return null;
    }

    @Test public void recentAppPrivacyRestoresOnRecreateAndResets(){
        var prefs=new Prefs(InstrumentationRegistry.getInstrumentation().getTargetContext());
        boolean original=prefs.hideRecents();
        try(var scene=new EditorScene()){
            prefs.hideRecents(false);
            DeviceUi.foreground();
            try(var screen=ActivityScenario.launch(SettingsActivity.class)){
                SystemClock.sleep(450);
                screen.onActivity(a->{
                    Switch s=control(a.getWindow().getDecorView());
                    assertNotNull(s);
                    assertFalse(s.isChecked());
                    assertTrue(s.isClickable());s.performClick();
                    assertTrue(new Prefs(a).hideRecents());
                    s.requestRectangleOnScreen(new android.graphics.Rect(0,0,s.getWidth(),s.getHeight()+160),true);
                });
                SystemClock.sleep(550);
                screen.onActivity(a->{
                    Switch s=control(a.getWindow().getDecorView());
                    assertTrue(s.isChecked());
                    assertTrue(s.getGlobalVisibleRect(new android.graphics.Rect()));
                    scene.ready(a,"recent-privacy");
                });
                if(scene.language!=null)SystemClock.sleep(1550);
                screen.recreate();
                screen.onActivity(a->{
                    Switch s=control(a.getWindow().getDecorView());
                    assertTrue(s.isChecked());
                    assertTrue(s.isClickable());s.performClick();
                    assertFalse(prefs.hideRecents());
                });
            }
        }catch(java.io.IOException e){throw new AssertionError(e);}
        finally{prefs.hideRecents(original);}
    }
}
