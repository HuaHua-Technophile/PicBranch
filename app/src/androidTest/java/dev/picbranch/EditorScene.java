package dev.picbranch;

import android.app.Activity;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.inspector.WindowInspector;
import androidx.test.platform.app.InstrumentationRegistry;
import static org.junit.Assert.*;

/** A scoped display-language override for optional localized documentation captures. */
public final class EditorScene implements AutoCloseable {
    private final IsolatedRunner runner=(IsolatedRunner)InstrumentationRegistry.getInstrumentation();
    private final android.content.Context app=runner.getTargetContext();
    private final String previous=AppLanguage.selection(app),mode=Appearance.mode(app);
    public final String language=InstrumentationRegistry.getArguments().getString("editLocale");
    public EditorScene(){
        assertEquals("dev.picbranch.audit",app.getPackageName());
        assertTrue(runner.requireDisplay()>0);
        if(language!=null){
            assertTrue(java.util.List.of("zh","en","es","pt","fr","ru","ja").contains(language));
            Appearance.mode(app,"light");
            AppLanguage.set(app,language.equals("zh")?"zh-Hans":language);
        }
    }
    public void ready(Activity activity,String name){
        if(language==null)return;
        assertEquals(language,AppLanguage.locale().getLanguage());
        int display=runner.requireDisplay();
        assertEquals(display,activity.getWindowManager().getDefaultDisplay().getDisplayId());
        assertTrue(WindowInspector.getGlobalWindowViews().stream().anyMatch(root->
                root.isShown() && root.hasWindowFocus() && root.getDisplay()!=null && root.getDisplay().getDisplayId()==display));
        Bundle status=new Bundle();
        status.putString("editorPreview",name+"-"+language);
        runner.sendStatus(2,status);
    }
    @Override public void close(){
        if(language!=null){Appearance.mode(app,mode);AppLanguage.set(app,previous);}
    }
}
