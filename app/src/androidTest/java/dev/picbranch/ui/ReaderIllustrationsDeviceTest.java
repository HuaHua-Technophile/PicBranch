package dev.picbranch.ui;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.Switch;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import dev.picbranch.AppLanguage;
import dev.picbranch.DeviceUi;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.R;
import dev.picbranch.SettingsActivity;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

public final class ReaderIllustrationsDeviceTest {
    @Rule public final DisplayPrefsRule displayPrefs=new DisplayPrefsRule();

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
                    film.setChecked(true);
                    Bitmap onlyFilm=illustration(paged);
                    assertFalse(neither.sameAs(onlyFilm));
                    seek.setChecked(true);
                    Bitmap both=illustration(paged);
                    assertFalse(onlyFilm.sameAs(both));
                    film.setChecked(false);
                    Bitmap onlySeek=illustration(paged);
                    assertFalse(onlySeek.sameAs(both));
                    assertFalse(onlySeek.sameAs(neither));
                    assertFalse(onlyFilm.sameAs(onlySeek));
                    seek.setChecked(false);
                    assertTrue(neither.sameAs(illustration(paged)));
                    assertFalse(options.film());
                    assertFalse(options.seek());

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
                    assertEquals("vertical",options.flow());
                    paged.setChecked(true);
                    assertEquals(View.VISIBLE,transition.getVisibility());

                    View caption=root.findViewById(R.id.pb_visual_caption_sample);
                    ReaderCaptionView text=(ReaderCaptionView)find(caption,view->view instanceof ReaderCaptionView);
                    assertNotNull(text);
                    assertTrue(text.getContentDescription().toString().contains("Malaspina"));
                    widget(root,Switch.class,R.string.pb_settings_show_immersive_info).setChecked(false);
                    assertEquals(View.GONE,caption.getVisibility());
                    assertFalse(options.caption());
                }finally{dialog.dismiss();}
            });
        }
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

    private static View find(View view,Predicate<View> match){
        if(match.test(view))return view;
        if(view instanceof ViewGroup group){
            for(int i=0;i<group.getChildCount();i++){
                View child=find(group.getChildAt(i),match);
                if(child!=null)return child;
            }
        }
        return null;
    }
}
