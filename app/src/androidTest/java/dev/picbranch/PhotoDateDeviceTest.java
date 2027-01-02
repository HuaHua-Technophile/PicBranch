package dev.picbranch;

import static dev.picbranch.DeviceUi.findShown;

import android.os.SystemClock;
import android.view.View;
import android.view.inspector.WindowInspector;
import android.widget.EditText;
import android.widget.NumberPicker;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.PhotoSearch;
import java.util.function.Predicate;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

@SdkSuppress(minSdkVersion=29)
public final class PhotoDateDeviceTest {
    @Rule public DisplayPrefsRule prefs=new DisplayPrefsRule();


    private static void await(ActivityScenario<MainActivity> screen,Predicate<View> step){
        long deadline=SystemClock.uptimeMillis()+6000;
        int display=DeviceUi.verifiedDisplay();
        boolean[] done={false};
        while(!done[0] && SystemClock.uptimeMillis()<deadline){
            screen.onActivity(a->{
                assertEquals("dev.picbranch.audit",a.getPackageName());
                assertEquals(display,a.getWindowManager().getDefaultDisplay().getDisplayId());
                for(View root:WindowInspector.getGlobalWindowViews()){
                    if(root.getDisplay()==null || root.getDisplay().getDisplayId()!=display || !root.hasWindowFocus())continue;
                    if(step.test(root)){done[0]=true;return;}
                }
            });
            if(!done[0])SystemClock.sleep(45);
        }
        assertTrue("Date control on the focused virtual screen",done[0]);
    }

    private static void press(ActivityScenario<MainActivity> screen,int id){
        await(screen,root->{
            View button=root.findViewById(id);
            return button!=null && button.isShown() && button.isEnabled() && button.performClick();
        });
    }

    private static void verify(ActivityScenario<MainActivity> screen,String expected){
        await(screen,root->{
            EditText input=root.findViewById(R.id.pb_search_input);
            return input!=null && input.isShown() && expected.contentEquals(input.getText());
        });
    }

    @Test public void darkPixelSummaryRecoversFromOverflowAndCancelIsSilent()throws Exception{
        var app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String previous=Appearance.mode(app);
        try{
            for(String mode:new String[]{"dark","black"}){
                Appearance.mode(app,mode);
                DeviceUi.foreground();
                try(var screen=ActivityScenario.launch(SettingsActivity.class)){
                    screen.onActivity(host->{
                        assertFalse(Appearance.light(host));
                        var dialog=PhotoPixelDialog.show(host,null,value->fail("Cancel must not change the filter"));
                        EditText width=dialog.findViewById(R.id.pb_pixel_max_width);
                        width.setShowSoftInputOnFocus(false);
                        TextView summary=dialog.findViewById(R.id.pb_pixel_summary);
                        width.setText("2147483648");
                        assertTrue(summary.getText().toString().contains(AppLanguage.text(R.string.pb_pixel_invalid)));
                        width.setText("2160");
                        assertEquals("≤2160 × "+AppLanguage.text(R.string.pb_pixel_any),summary.getText().toString());
                        assertEquals(Appearance.color(host,R.color.pb_text),summary.getCurrentTextColor());
                        dialog.getButton(-2).performClick();
                    });
                }
            }
        }finally{Appearance.mode(app,previous);}
    }

    @Test public void exactPixelBoundsSurviveReopening()throws Exception{
        try(var scene=new EditorScene()){
            DeviceUi.foreground();
            try(var screen=ActivityScenario.launch(SettingsActivity.class)){
                android.app.AlertDialog[] dialog={null};
                var exact=new PhotoSearch.Pixels(1080,1080,0,0);
                var result=new java.util.concurrent.atomic.AtomicReference<PhotoSearch.Pixels>();
                screen.onActivity(a->dialog[0]=PhotoPixelDialog.show(a,exact,result::set));
                SystemClock.sleep(450);
                screen.onActivity(a->scene.ready(a,"pixel-filter"));
                if(scene.language!=null)SystemClock.sleep(1450);
                screen.onActivity(a->dialog[0].getButton(-1).performClick());
                assertEquals(exact,result.get());
            }
        }
    }

    @Test public void resolutionKeepsDateAndNameAndRejectsReversedBounds()throws Exception{
        DeviceUi.foreground();
        new Prefs(InstrumentationRegistry.getInstrumentation().getTargetContext()).setHomeTraversal(true,true);
        try(var screen=ActivityScenario.launch(MainActivity.class)){
            screen.onActivity(a->{
                a.selectTab(HomeNavigation.SYSTEM);
                a.<EditText>findViewById(R.id.pb_search_input).setShowSoftInputOnFocus(false);
            });
            press(screen,R.id.pb_toolbar_search);
            await(screen,root->{
                EditText input=root.findViewById(R.id.pb_search_input);
                if(input==null || !input.isShown())return false;
                input.setText("@2024 海_50%");
                return true;
            });
            press(screen,R.id.pb_search_pixels);
            await(screen,root->{
                EditText min=root.findViewById(R.id.pb_pixel_min_width);
                if(min==null)return false;
                EditText max=root.findViewById(R.id.pb_pixel_max_width);
                max.setShowSoftInputOnFocus(false);
                min.setText("1080");
                TextView summary=root.findViewById(R.id.pb_pixel_summary);
                assertEquals("≥1080 × "+AppLanguage.text(R.string.pb_pixel_any),summary.getText().toString());
                max.setText("720");
                assertTrue(summary.getText().toString().contains(AppLanguage.text(R.string.pb_pixel_inverted)));
                root.findViewById(android.R.id.button1).performClick();
                assertNotNull(max.getError());
                max.setText("1080");
                root.<EditText>findViewById(R.id.pb_pixel_min_height).setText("900");
                root.<EditText>findViewById(R.id.pb_pixel_max_height).setText("1920");
                assertNull(max.getError());
                assertEquals("1080 × 900–1920",summary.getText().toString());
                return root.findViewById(android.R.id.button1).performClick();
            });
            verify(screen,"@2024 海_50%");
            var bounds=new PhotoSearch.Pixels(1080,1080,900,1920);
            screen.onActivity(a->{
                EditText input=a.findViewById(R.id.pb_search_input);
                TopSearch search=(TopSearch)input.getParent();
                assertEquals(PhotoSearch.withPixels("@2024 海_50%",bounds),search.query());
                assertTrue(a.findViewById(R.id.pb_search_date).isSelected());
                assertTrue(a.findViewById(R.id.pb_search_pixels).isSelected());
                search.open(input.getHint().toString(),search.query(),false);
                assertEquals("@2024 海_50%",input.getText().toString());
            });
            press(screen,R.id.pb_search_date);
            press(screen,android.R.id.button3);
            verify(screen,"海_50%");
            press(screen,R.id.pb_search_pixels);
            await(screen,root->{
                EditText max=root.findViewById(R.id.pb_pixel_max_height);
                if(max==null)return false;
                assertEquals("1920",max.getText().toString());
                max.setText("2000");
                return root.findViewById(android.R.id.button2).performClick();
            });
            screen.onActivity(a->assertEquals(PhotoSearch.withPixels("海_50%",bounds),
                    ((TopSearch)a.findViewById(R.id.pb_search_input).getParent()).query()));
            press(screen,R.id.pb_search_pixels);
            press(screen,android.R.id.button3);
            verify(screen,"海_50%");
            screen.onActivity(a->assertFalse(a.findViewById(R.id.pb_search_pixels).isSelected()));
        }
    }

    @Test public void yearPickerRespectsCancelAndKeepsFilenameOnClear()throws Exception{
        DeviceUi.foreground();
        new Prefs(InstrumentationRegistry.getInstrumentation().getTargetContext()).setHomeTraversal(true,true);
        try(var screen=ActivityScenario.launch(MainActivity.class)){
            screen.onActivity(a->{
                a.selectTab(HomeNavigation.SYSTEM);
                ((EditText)a.findViewById(R.id.pb_search_input)).setShowSoftInputOnFocus(false);
            });
            press(screen,R.id.pb_toolbar_search);
            await(screen,root->{
                EditText input=root.findViewById(R.id.pb_search_input);
                if(input==null || !input.isShown())return false;
                input.setText("海_50%");
                return true;
            });
            press(screen,R.id.pb_search_date);
            press(screen,android.R.id.button2);
            verify(screen,"海_50%");
            press(screen,R.id.pb_search_date);
            await(screen,root->{
                View year=findShown(root,v->v instanceof TextView t && t.isClickable()
                        && t.getText().toString().startsWith(AppLanguage.text(R.string.pb_date_year)));
                return year!=null && year.performClick();
            });
            await(screen,root->{
                var year=(NumberPicker)findShown(root,v->v instanceof NumberPicker);
                if(year==null)return false;
                year.setValue(2024);
                return root.findViewById(android.R.id.button1).performClick();
            });
            press(screen,android.R.id.button1);
            verify(screen,"@2024 海_50%");
            press(screen,R.id.pb_search_date);
            press(screen,android.R.id.button3);
            verify(screen,"海_50%");
        }
    }
}
