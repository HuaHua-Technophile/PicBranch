package dev.picbranch;

import android.content.Context;
import android.os.SystemClock;
import android.view.View;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.core.LocalizedIOException;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import static org.junit.Assert.*;

public final class AppLanguageDeviceTest {
    @Test public void allSevenLanguagesResolveChromeAndSafeErrors(){
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String original=AppLanguage.selection(context);
        String[][] cases={
                {"zh-Hans","系统相册","取消"},
                {"en","System albums","Cancel"},
                {"es","Álbumes del sistema","Cancelar"},
                {"pt","Álbuns do sistema","Cancelar"},
                {"fr","Albums système","Annuler"},
                {"ja","システムアルバム","キャンセル"},
                {"ru","Системные альбомы","Отмена"}
        };
        try{
            for(String[] item:cases){
                AppLanguage.set(context,item[0]);
                awaitText(R.string.pb_home_system,item[1]);
                assertEquals(item[2],AppLanguage.text(R.string.pb_action_cancel));
                assertEquals(item[0],AppLanguage.selectedOption(context));
                assertEquals(item[2],AppLanguage.error(new LocalizedIOException(R.string.pb_action_cancel),
                        R.string.pb_action_back));
                assertEquals(item[2],AppLanguage.error(new IllegalStateException("private diagnostic"),
                        R.string.pb_action_cancel));
                if(item[0].equals("ru")){
                    assertEquals("1 результат",AppLanguage.quantity(R.plurals.pb_explorer_result_count,1,1));
                    assertEquals("2 результата",AppLanguage.quantity(R.plurals.pb_explorer_result_count,2,2));
                    assertEquals("5 результатов",AppLanguage.quantity(R.plurals.pb_explorer_result_count,5,5));
                }
            }
        }finally{
            AppLanguage.set(context,original);
        }
    }

    @Test public void languageControlsApplyAndCanReturnToSystem(){
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String original=AppLanguage.selection(context);
        try{
            AppLanguage.set(context,"en");
            awaitText(R.string.pb_language_title,"App language");
            try(ActivityScenario<SettingsActivity> settings=ActivityScenario.launch(SettingsActivity.class)){
                settings.onActivity(activity->choose(activity,"Español"));
                awaitText(R.string.pb_action_cancel,"Cancelar");
                assertEquals("es",AppLanguage.selectedOption(context));
                awaitTitle(settings,"Idioma de la aplicación");
                settings.onActivity(activity->choose(activity,AppLanguage.text(R.string.pb_language_system)));
                assertEquals("",AppLanguage.selection(context));
            }
        }finally{
            AppLanguage.set(context,original);
        }
    }

    private static void choose(SettingsActivity activity,String name){
        ArrayList<View> found=new ArrayList<>();
        activity.getWindow().getDecorView().findViewsWithText(found,name,View.FIND_VIEWS_WITH_TEXT);
        for(View view:found){
            if(view instanceof android.widget.RadioButton option && name.contentEquals(option.getText())){
                assertTrue(option.performClick());
                return;
            }
        }
        fail("Language option missing: "+name);
    }

    private static void awaitText(int id,String expected){
        long deadline=SystemClock.elapsedRealtime()+5000;
        while(SystemClock.elapsedRealtime()<deadline){
            if(expected.equals(AppLanguage.text(id)))return;
            SystemClock.sleep(30);
        }
        assertEquals(expected,AppLanguage.text(id));
    }

    private static void awaitTitle(ActivityScenario<SettingsActivity> scenario,String title){
        AtomicBoolean changed=new AtomicBoolean();
        long deadline=SystemClock.elapsedRealtime()+5000;
        do{
            scenario.onActivity(activity->changed.set(findText(activity.getWindow().getDecorView(),title)!=null));
            if(changed.get())return;
            SystemClock.sleep(30);
        }while(SystemClock.elapsedRealtime()<deadline);
        assertTrue("Settings should update after choosing Spanish",changed.get());
    }

    private static View findText(View root,String target){
        ArrayList<View> found=new ArrayList<>();
        root.findViewsWithText(found,target,View.FIND_VIEWS_WITH_TEXT);
        for(View view:found){
            if(view instanceof TextView label && target.contentEquals(label.getText()))return label;
        }
        return null;
    }
}
