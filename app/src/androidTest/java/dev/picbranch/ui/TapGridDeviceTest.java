package dev.picbranch.ui;

import android.app.AlertDialog;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import androidx.test.core.app.ActivityScenario;
import dev.picbranch.*;
import org.junit.*;
import static org.junit.Assert.*;

public final class TapGridDeviceTest {
    @Rule public DisplayPrefsRule display=new DisplayPrefsRule();
    private static View find(View v,Class<?> cls){
        if(cls.isInstance(v))return v;
        if(v instanceof ViewGroup g)for(int i=0;i<g.getChildCount();i++){
            View m=find(g.getChildAt(i),cls);
            if(m!=null)return m;
        }
        return null;
    }
    private static View foreground(int display){
        return android.view.inspector.WindowInspector.getGlobalWindowViews().stream()
                .filter(v->v.isShown()&&v.hasWindowFocus()&&v.getDisplay()!=null&&v.getDisplay().getDisplayId()==display)
                .findFirst().orElse(null);
    }
    @Test @androidx.test.filters.SdkSuppress(minSdkVersion=29)
    public void chooseGridFromPresetListAndChangeOneRegion()throws Exception{
        DeviceUi.foreground();
        try(var screen=ActivityScenario.launch(SettingsActivity.class)){
            int id=DeviceUi.verifiedDisplay();
            screen.onActivity(a->{
                ReaderOptions options=new ReaderOptions(a);
                options.put("single","sides");
                DialogChoice.show(a,ReaderSettings.singleTapChoice(a,options,()->{}));
            });
            SystemClock.sleep(400);
            screen.onActivity(a->{
                var list=(ListView)find(foreground(id),ListView.class);
                assertEquals(a.getString(R.string.tap_grid),list.getItemAtPosition(9));
                list.performItemClick(null,9,9);
            });
            SystemClock.sleep(500);
            screen.onActivity(a->{
                View window=foreground(id);
                var body=(ViewGroup)((ScrollView)find(window.getRootView().findViewById(android.R.id.custom),ScrollView.class)).getChildAt(0);
                assertTrue(((ViewGroup)body.getChildAt(1)).getChildAt(0).performClick());
            });
            SystemClock.sleep(400);
            screen.onActivity(a->{
                var list=(ListView)find(foreground(id),ListView.class);
                assertEquals(a.getString(R.string.pb_reader_delete),list.getItemAtPosition(ReaderTapLayout.Action.DELETE.ordinal()));
                assertEquals(a.getString(R.string.pb_reader_exif_info),list.getItemAtPosition(ReaderTapLayout.Action.INFO.ordinal()));
                list.performItemClick(null,ReaderTapLayout.Action.INFO.ordinal(),ReaderTapLayout.Action.INFO.ordinal());
            });
            SystemClock.sleep(400);
            screen.onActivity(a->{
                assertEquals("sides",new ReaderOptions(a).single());
                assertTrue(foreground(id).findViewById(android.R.id.button1).performClick());
            });
            SystemClock.sleep(250);
            screen.onActivity(a->assertEquals("grid:itnptnptn",new ReaderOptions(a).single()));
        }
    }
    @Test @androidx.test.filters.SdkSuppress(minSdkVersion=29)
    public void gridApplyCancelAndReset()throws Exception{
        try(EditorScene scene=new EditorScene()){
            DeviceUi.foreground();
            try(var screen=ActivityScenario.launch(SettingsActivity.class)){
                AlertDialog[] dialog={null};
                screen.onActivity(a->{
                    ReaderOptions p=new ReaderOptions(a);
                    p.put("single","sides");p.put("double","zoom");
                    dialog[0]=TapGrid.show(a,a.getString(R.string.pb_settings_single_tap_regions),
                            scene.language==null?"grid:ipfptnpzn":"grid:lifptnvqd",true,key->p.put("single",key));
                });
                SystemClock.sleep(650);
                screen.onActivity(a->scene.ready(a,"tap-grid"));
                if(scene.language!=null){
                    SystemClock.sleep(950);
                    screen.onActivity(a->dialog[0].dismiss());
                    return;
                }
                screen.onActivity(a->{
                    ReaderOptions p=new ReaderOptions(a);
                    assertEquals("sides",p.single());
                    assertTrue(dialog[0].getButton(-1).performClick());
                });
                SystemClock.sleep(200);
                screen.onActivity(a->{
                    ReaderOptions p=new ReaderOptions(a);
                    assertEquals("grid:ipfptnpzn",p.single());
                    assertEquals("zoom",p.twice());
                    dialog[0]=TapGrid.show(a,"Grid",p.single(),true,key->p.put("single",key));
                });
                SystemClock.sleep(180);
                screen.onActivity(a->{dialog[0].getButton(-3).performClick();dialog[0].getButton(-2).performClick();});
                SystemClock.sleep(160);
                screen.onActivity(a->{
                    ReaderOptions p=new ReaderOptions(a);
                    assertEquals("grid:ipfptnpzn",p.single());
                    dialog[0]=TapGrid.show(a,"Grid",p.single(),true,key->p.put("single",key));
                });
                SystemClock.sleep(180);
                screen.onActivity(a->{dialog[0].getButton(-3).performClick();dialog[0].getButton(-1).performClick();});
                SystemClock.sleep(180);
                screen.onActivity(a->assertEquals("sides",new ReaderOptions(a).single()));
            }
        }
    }
}
