package dev.picbranch;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Switch;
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
                Switch album=option(home,R.string.pb_settings_thumbnail_shade);
                assertFalse(album.isChecked());
                album.performClick();
                assertTrue(new Prefs(activity).homeShade());
                home.dismiss();
                edit[0]=ExplorerDisplayOptions.edit(activity,true,null,true,null);
            });
            instrumentation.waitForIdleSync();
            screen.onActivity(activity->{
                ExplorerDisplay explorer=new ExplorerDisplay(activity);
                ExplorerDisplayOptions.Session session=edit[0];
                Switch shade=option(session.dialog(),R.string.pb_settings_thumbnail_shade);
                assertFalse(shade.isChecked());
                shade.performClick();
                Switch overlay=option(session.dialog(),R.string.pb_settings_thumbnail_overlay);
                overlay.performClick();
                assertEquals(View.GONE,shade.getVisibility());
                overlay.performClick();
                assertEquals(View.VISIBLE,shade.getVisibility());
                assertTrue(shade.isChecked());
                Bundle state=session.saveIfOpen();
                assertNotNull(state);
                session.dialog().getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
                assertFalse(explorer.thumbnailShade());
                dialog[0]=ExplorerDisplayOptions.edit(activity,true,null,true,state).dialog();
            });
            instrumentation.waitForIdleSync();
            screen.onActivity(activity->{
                AlertDialog restored=dialog[0];
                assertTrue(option(restored,R.string.pb_settings_thumbnail_shade).isChecked());
                restored.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
            screen.onActivity(activity->{
                Prefs prefs=new Prefs(activity);
                assertTrue(new ExplorerDisplay(activity).thumbnailShade());
                dialog[0]=HomeDisplayOptions.show(activity,prefs,()->{});
            });
            instrumentation.waitForIdleSync();
            screen.onActivity(activity->{
                Prefs prefs=new Prefs(activity);
                AlertDialog home=dialog[0];
                assertTrue(option(home,R.string.pb_settings_thumbnail_shade).isChecked());
                home.getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
                assertFalse(prefs.homeShade());
                assertTrue(new ExplorerDisplay(activity).thumbnailShade());
                home.dismiss();
                dialog[0]=ExplorerDisplayOptions.show(activity,true,null,true);
            });
            instrumentation.waitForIdleSync();
            screen.onActivity(activity->{
                AlertDialog reopened=dialog[0];
                assertTrue(option(reopened,R.string.pb_settings_thumbnail_shade).isChecked());
                reopened.getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
            });
            instrumentation.waitForIdleSync();
            screen.onActivity(activity->{
                AlertDialog reopened=dialog[0];
                assertFalse(option(reopened,R.string.pb_settings_thumbnail_shade).isChecked());
                reopened.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
            screen.onActivity(activity->assertFalse(new ExplorerDisplay(activity).thumbnailShade()));
        }
    }

    private static Switch option(AlertDialog dialog,int label){
        var matches=new java.util.ArrayList<View>();
        dialog.getWindow().getDecorView().findViewsWithText(matches,AppLanguage.text(label),View.FIND_VIEWS_WITH_TEXT);
        for(View match:matches)if(match instanceof Switch control)return control;
        throw new AssertionError(AppLanguage.text(label));
    }
}
