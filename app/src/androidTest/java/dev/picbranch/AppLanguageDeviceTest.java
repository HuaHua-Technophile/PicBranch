package dev.picbranch;

import android.content.Context;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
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
                awaitSelection(context,"");
            }
        }finally{
            AppLanguage.set(context,original);
        }
    }


    @Test public void languageOptionsAreAtTheBottomAndSearchableByAnOption(){
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String original=AppLanguage.selection(context);
        try{
            AppLanguage.set(context,"en");
            awaitText(R.string.pb_language_title,"App language");
            try(ActivityScenario<SettingsActivity> settings=ActivityScenario.launch(SettingsActivity.class)){
                awaitTitle(settings,"App language");
                settings.onActivity(activity->{
                    View root=activity.getWindow().getDecorView();
                    View language=findText(root,"App language");
                    View reset=findText(root,AppLanguage.text(R.string.pb_settings_reset_app));
                    assertNotNull(language);
                    assertNotNull(reset);
                    SettingsPanel panel=settingsParent(language);
                    Rect languageBounds=new Rect(0,0,language.getWidth(),language.getHeight());
                    Rect resetBounds=new Rect(0,0,reset.getWidth(),reset.getHeight());
                    panel.offsetDescendantRectToMyCoords(language,languageBounds);
                    panel.offsetDescendantRectToMyCoords(reset,resetBounds);
                    assertTrue("Language options follow the rest of Settings",languageBounds.top>=resetBounds.bottom);
                    assertFullChoice(root);
                    assertTrue(((RadioButton)findText(root,"English")).isChecked());
                    assertColumns(languageChoices(root),3);

                    View search=findDescription(root,AppLanguage.text(R.string.pb_action_search));
                    assertNotNull(search);
                    assertTrue(search.performClick());
                    EditText input=activity.findViewById(R.id.pb_search_input);
                    input.setText("日本語");
                    input.onEditorAction(EditorInfo.IME_ACTION_SEARCH);
                    assertFalse("Non-matching settings are not visible",reset.isShown());
                    assertFullChoice(root);
                });
            }
        }finally{
            AppLanguage.set(context,original);
        }
    }

    private static SettingsPanel settingsParent(View child){
        while(child.getParent() instanceof View parent){
            if(parent instanceof SettingsPanel panel)return panel;
            child=parent;
        }
        throw new AssertionError("Language setting is not in the SettingsPanel");
    }

    private static void assertFullChoice(View root){
        RadioGroup choices=languageChoices(root);
        assertTrue(findText(choices,AppLanguage.text(R.string.pb_language_system)) instanceof RadioButton);
        for(String name:AppLanguage.AUTONYMS){
            if(!name.isEmpty())assertTrue(name,findText(choices,name) instanceof RadioButton);
        }
    }

    @Test public void chineseLanguageChoicesUseFourColumnsAtPhoneWidth(){
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        String original=AppLanguage.selection(context);
        try{
            AppLanguage.set(context,"zh-Hans");
            awaitText(R.string.pb_language_title,"应用语言");
            try(ActivityScenario<SettingsActivity> settings=ActivityScenario.launch(SettingsActivity.class)){
                awaitTitle(settings,"应用语言");
                settings.onActivity(activity->assertColumns(languageChoices(activity.getWindow().getDecorView()),4));
            }
        }finally{
            AppLanguage.set(context,original);
        }
    }

    private static RadioGroup languageChoices(View root){
        View heading=findText(root,AppLanguage.text(R.string.pb_language_title));
        assertNotNull("Language card heading",heading);
        ViewGroup card=(ViewGroup)heading.getParent();
        for(int index=0;index<card.getChildCount();index++){
            if(card.getChildAt(index) instanceof RadioGroup options)return options;
        }
        throw new AssertionError("Language heading has no choice group");
    }

    private static void assertColumns(RadioGroup options,int minimumColumns){
        int width=Math.round(320*options.getResources().getDisplayMetrics().density);
        int minimum=Math.round(48*options.getResources().getDisplayMetrics().density);
        options.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        int left=options.getLeft(),top=options.getTop();
        options.layout(left,top,left+width,top+options.getMeasuredHeight());
        assertEquals(AppLanguage.AUTONYMS.length,options.getChildCount());
        int firstRowTop=options.getChildAt(0).getTop();
        int firstRowCount=0;
        for(int index=0;index<options.getChildCount();index++){
            View option=options.getChildAt(index);
            assertTrue(option.getWidth()>=minimum && option.getHeight()>=minimum);
            if(option.getTop()==firstRowTop)firstRowCount++;
        }
        assertTrue("At least "+minimumColumns+" choices per row at 320 dp; actual "+firstRowCount,firstRowCount>=minimumColumns);
        options.requestLayout();
    }

    private static View findDescription(View root,String description){
        ArrayList<View> found=new ArrayList<>();
        root.findViewsWithText(found,description,View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
        for(View child:found){
            if(child.isShown() && description.contentEquals(String.valueOf(child.getContentDescription())))return child;
        }
        return null;
    }

    private static void choose(SettingsActivity activity,String name){
        RadioGroup options=languageChoices(activity.getWindow().getDecorView());
        ArrayList<View> found=new ArrayList<>();
        options.findViewsWithText(found,name,View.FIND_VIEWS_WITH_TEXT);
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

    private static void awaitSelection(Context context,String expected){
        long deadline=SystemClock.elapsedRealtime()+5000;
        while(SystemClock.elapsedRealtime()<deadline){
            if(expected.equals(AppLanguage.selection(context)))return;
            SystemClock.sleep(30);
        }
        assertEquals(expected,AppLanguage.selection(context));
    }

    private static void awaitTitle(ActivityScenario<SettingsActivity> scenario,String title){
        AtomicBoolean changed=new AtomicBoolean();
        long deadline=SystemClock.elapsedRealtime()+5000;
        do{
            scenario.onActivity(activity->{
                View match=findText(activity.getWindow().getDecorView(),title);
                changed.set(match!=null && match.getHeight()>0);
            });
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
