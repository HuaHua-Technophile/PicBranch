package dev.picbranch.ui;

import static dev.picbranch.DeviceUi.find;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.widget.RadioButton;
import android.widget.Switch;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import dev.picbranch.AppLanguage;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.R;
import dev.picbranch.SettingsActivity;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ReaderIllustrationsDeviceTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

    @Test @androidx.test.filters.SdkSuppress(minSdkVersion=29)
    public void readingLayoutShowsBothIndicators()throws Exception{
        try(var scene=new dev.picbranch.EditorScene()){
            DeviceUi.foreground();
            try(var screen=ActivityScenario.launch(SettingsActivity.class)){
                AlertDialog[] dialog={null};
                screen.onActivity(host->{
                    ReaderOptions options=new ReaderOptions(host);
                    options.put("film",true);
                    options.put("seek",true);
                    options.put("flow","vertical");
                    dialog[0]=ReaderSettings.show(host,options,()->{},ReaderSettings.Panel.NAVIGATION);
                });
                android.os.SystemClock.sleep(500);
                screen.onActivity(host->{
                    View root=dialog[0].getWindow().getDecorView();
                    assertTrue(widget(root,RadioButton.class,R.string.pb_settings_flow_vertical).isChecked());
                    assertLayouts(root,true,true);
                    scene.ready(host,"reader-flow");
                });
                if(scene.language!=null)android.os.SystemClock.sleep(1450);
                screen.onActivity(host->dialog[0].dismiss());
            }
        }
    }

    @Test @androidx.test.filters.SdkSuppress(minSdkVersion=29)
    public void screenSettingsRestoreImmersiveFilmAndTurn()throws Exception{
        try(var scene=new dev.picbranch.EditorScene()){
            DeviceUi.foreground();
            try(var screen=ActivityScenario.launch(SettingsActivity.class)){
                AlertDialog[] dialog={null};
                screen.onActivity(host->{
                    ReaderOptions options=new ReaderOptions(host);
                    options.put("immersiveFilm",true);
                    options.put("landscapeTurn",2);
                    options.put("caption",false);
                    dialog[0]=ReaderSettings.show(host,options,()->{},ReaderSettings.Panel.SCREEN);
                });
                android.os.SystemClock.sleep(500);
                screen.onActivity(host->{
                    View root=dialog[0].getWindow().getDecorView();
                    assertTrue(widget(root,Switch.class,R.string.pb_immersive_film).isChecked());
                    assertTrue(widget(root,RadioButton.class,R.string.pb_reader_turn_right).isChecked());
                    scene.ready(host,"screen-options");
                });
                if(scene.language!=null)android.os.SystemClock.sleep(950);
                screen.onActivity(host->{
                    dialog[0].getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
                    assertEquals(0,new ReaderOptions(host).landscapeTurn());
                    assertFalse(new ReaderOptions(host).immersiveFilm());
                    dialog[0].dismiss();
                });
            }
        }
    }

    @Test public void readingSettingsDriveIllustrationsWithoutChangingTheirControls() throws Exception {
        DeviceUi.foreground();
        try(ActivityScenario<SettingsActivity> screen=ActivityScenario.launch(SettingsActivity.class)){
            screen.onActivity(host->{
                ReaderOptions options=new ReaderOptions(host);
                options.put("film",false);
                options.put("seek",false);
                options.put("flow","pages");
                options.put("random",false);
                options.put("caption",true);
                AlertDialog dialog=ReaderSettings.show(host,options,()->{});
                try{
                    View root=dialog.getWindow().getDecorView();
                    RadioButton paged=widget(root,RadioButton.class,R.string.pb_settings_flow_paged);
                    Switch film=widget(root,Switch.class,R.string.pb_settings_bottom_filmstrip);
                    Switch seek=widget(root,Switch.class,R.string.pb_settings_page_progress);
                    Bitmap neither=illustration(paged);
                    assertLayouts(root,false,false);
                    film.setChecked(true);
                    Bitmap onlyFilm=illustration(paged);
                    assertLayouts(root,true,false);
                    assertFalse(neither.sameAs(onlyFilm));
                    seek.setChecked(true);
                    Bitmap both=illustration(paged);
                    assertLayouts(root,true,true);
                    assertFalse(onlyFilm.sameAs(both));
                    film.setChecked(false);
                    Bitmap onlySeek=illustration(paged);
                    assertLayouts(root,false,true);
                    assertFalse(onlySeek.sameAs(both));
                    assertFalse(onlySeek.sameAs(neither));
                    assertFalse(onlyFilm.sameAs(onlySeek));
                    seek.setChecked(false);
                    assertTrue(neither.sameAs(illustration(paged)));
                    assertFalse(options.film());
                    assertFalse(options.seek());
                    Switch immersive=widget(root,Switch.class,R.string.pb_immersive_film);
                    assertFalse(immersive.isChecked());
                    assertTrue(immersive.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK,null));
                    widget(root,RadioButton.class,R.string.pb_reader_turn_right).performClick();
                    ReaderOptions reopened=new ReaderOptions(host);
                    assertTrue(reopened.immersiveFilm());
                    assertEquals(2,reopened.landscapeTurn());
                    assertFalse(reopened.film());

                    View shuffle=root.findViewById(R.id.pb_visual_random_back);
                    assertEquals(View.GONE,shuffle.getVisibility());
                    widget(root,Switch.class,R.string.pb_settings_shuffle_pages).setChecked(true);
                    assertEquals(View.VISIBLE,shuffle.getVisibility());
                    assertTrue(options.random());
                    widget(shuffle,TextView.class,R.string.pb_reader_keep_history_hint);
                    assertNull(find(shuffle,view->view.isClickable()));
                    widget(root,Switch.class,R.string.pb_settings_shuffle_pages).setChecked(false);
                    assertEquals(View.GONE,shuffle.getVisibility());
                    assertFalse(options.random());

                    View transition=root.findViewById(R.id.pb_visual_transition_sample);
                    assertEquals(View.VISIBLE,transition.getVisibility());
                    widget(root,RadioButton.class,R.string.pb_settings_flow_vertical).setChecked(true);
                    assertEquals(View.GONE,transition.getVisibility());
                    assertEquals(View.GONE,((View)transition.getParent()).getVisibility());
                    assertEquals("vertical",options.flow());
                    paged.setChecked(true);
                    assertEquals(View.VISIBLE,((View)transition.getParent()).getVisibility());
                    assertEquals(View.VISIBLE,transition.getVisibility());

                    View caption=root.findViewById(R.id.pb_visual_caption_sample);
                    ReaderCaptionView text=(ReaderCaptionView)find(caption,view->view instanceof ReaderCaptionView);
                    assertNotNull(text);
                    assertTrue(text.getContentDescription().toString().contains("Malaspina"));
                    widget(root,Switch.class,R.string.pb_settings_show_immersive_info).setChecked(false);
                    assertEquals(View.GONE,caption.getVisibility());
                    assertFalse(options.caption());
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
                    assertFalse(options.immersiveFilm());
                    assertEquals(0,options.landscapeTurn());
                }finally{dialog.dismiss();}
            });
        }
    }

    private static void assertLayouts(View root,boolean film,boolean seek){
        int bottom=40-(film?7:0)-(seek?4:0);
        for(int label:new int[]{R.string.pb_settings_flow_paged,R.string.pb_settings_flow_vertical,
                R.string.pb_settings_flow_horizontal}){
            Bitmap image=illustration(widget(root,RadioButton.class,label));
            int page=pixel(image,32,10);
            assertNotEquals(page,pixel(image,14,10));
            assertEquals(label==R.string.pb_settings_flow_horizontal,page==pixel(image,62,10));
            if(label==R.string.pb_settings_flow_horizontal)assertNotEquals(page,pixel(image,45,10));
            if(label==R.string.pb_settings_flow_vertical){
                assertEquals(page,pixel(image,32,bottom-3));
                boolean gap=false;
                for(int y=10;y<bottom-3;y++)if(pixel(image,22,y)!=page)gap=true;
                assertTrue(gap);
            }
        }
    }

    private static int pixel(Bitmap bitmap,int x,int y){
        return bitmap.getPixel(Math.round(x*bitmap.getWidth()/79f),Math.round(y*bitmap.getHeight()/44f));
    }

    private static Bitmap illustration(RadioButton choice){
        return ((BitmapDrawable)choice.getCompoundDrawables()[1]).getBitmap();
    }

    private static <V extends TextView> V widget(View root,Class<V> type,int label){
        String name=AppLanguage.text(label);
        V result=type.cast(find(root,view->type.isInstance(view) && name.contentEquals(((TextView)view).getText())));
        assertNotNull(name,result);
        return result;
    }

}
