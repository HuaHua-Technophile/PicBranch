package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.rules.TestRule;
import org.junit.runner.Description;
import org.junit.runners.model.Statement;
import static org.junit.Assert.assertTrue;

/** Serializes instrumented UI cases that depend on or change global display preferences. */
public final class DisplayPrefsRule implements TestRule {
    private static final Object GATE=new Object();
    private static final String[] KEYS={"home","grid","explorerGrid","viewer","fit","orientation","tapTurn","scanThreads",
            "systemTimeline","customTimeline","includeFavorites","homeTraverseSystem","homeTraverseCustom","homeFeedGridSystem","homeFeedGridCustom",
            "rememberRotation","negative","monochrome","hue","brightness","homeShowLast","homeShowName",
            "homeShowLocation","homeShowCount","homeCrop","homeShade","homeColumns","homeShape","homeBackdrop","homeBackdropColor",
            "homeFieldOrder","homeListDensity","homeThumbnailSpacing","homeTitleSp","homeDetailSp","homeThumbnailTitleLines",
            "homeTitleSpGrid","homeDetailSpGrid","homeTitleSpList","homeDetailSpList",
            "homeShowSource","homeShowRecent","homeShowModified"};
    private static final Set<String> HOME_PROFILE_KEYS=modeKeys();
    private final boolean resetExplorer;

    public DisplayPrefsRule(){this(false);}

    DisplayPrefsRule(boolean resetExplorer){this.resetExplorer=resetExplorer;}

    private static Set<String> modeKeys(){
        Set<String> keys=new HashSet<>(Set.of("homeFieldModesMigrated"));
        for(String mode:new String[]{"Grid","List"}){
            keys.add("homeFieldOrder"+mode);
            keys.add("homeShowLast"+mode);
            for(Prefs.HomeField field:Prefs.HomeField.values())keys.add(field.key+mode);
        }
        return keys;
    }

    @Override public Statement apply(Statement test, Description description) {
        return new Statement() {
            @Override public void evaluate() throws Throwable {
                synchronized (GATE) {
                    ((IsolatedRunner)InstrumentationRegistry.getInstrumentation()).requireDisplay();
                    Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
                    SharedPreferences prefs=app.getSharedPreferences("display-preferences",Context.MODE_PRIVATE);
                    Map<String,?> before=prefs.getAll();
                    SharedPreferences render=app.getSharedPreferences("picture-render",Context.MODE_PRIVATE);
                    SharedPreferences reader=app.getSharedPreferences("reader-controls",Context.MODE_PRIVATE);
                    SharedPreferences textEffect=app.getSharedPreferences("text-effects",Context.MODE_PRIVATE);
                    SharedPreferences explorer=app.getSharedPreferences("explorer-display",Context.MODE_PRIVATE);
                    Map<String,?> oldRender=render.getAll(),oldReader=reader.getAll();
                    Map<String,?> oldTextEffect=textEffect.getAll();
                    Map<String,?> oldExplorer=resetExplorer?explorer.getAll():Map.of();
                    try {
                        assertTrue(render.edit().clear().commit());assertTrue(reader.edit().clear().commit());
                        if(resetExplorer)assertTrue(explorer.edit().clear().commit());
                        TextEffect.save(app,TextEffect.DEFAULT);
                        // Existing real albums may have saved rotations. Their records remain intact.
                        SharedPreferences.Editor defaults=prefs.edit();
                        for(String key:HOME_PROFILE_KEYS)defaults.remove(key);
                        assertTrue("未能预置测试显示设置",defaults
                                .putString("home","albums").putString("grid","grid")
                                .putBoolean("systemTimeline",false).putBoolean("customTimeline",false).putBoolean("includeFavorites",false)
                                .putBoolean("homeTraverseSystem",false).putBoolean("homeTraverseCustom",false)
                                .remove("homeFeedGridSystem").remove("homeFeedGridCustom")
                                .remove("explorerGrid")
                                .remove("homeShowLast").putBoolean("homeShowName",true)
                                .remove("homeShowLocation").putBoolean("homeShowCount",true).remove("homeFieldOrder")
                                .remove("homeListDensity").remove("homeThumbnailSpacing").remove("homeShowSource")
                                .remove("homeTitleSp").remove("homeDetailSp").remove("homeThumbnailTitleLines")
                                .remove("homeTitleSpGrid").remove("homeDetailSpGrid").remove("homeTitleSpList").remove("homeDetailSpList")
                                .remove("homeShowRecent").remove("homeShowModified")
                                .remove("homeShade").putBoolean("homeCrop",true).putInt("homeColumns",2).putString("homeShape","1:1")
                                .putString("homeBackdrop","theme").putInt("homeBackdropColor",0xff000000)
                                .putString("viewer","immersive").putString("fit","contain")
                                .putString("orientation","auto").putBoolean("tapTurn",true)
                                .putBoolean("rememberRotation",false).putBoolean("negative",false)
                                .putBoolean("monochrome",false).putInt("hue",0).putInt("brightness",0)
                                .commit());
                        test.evaluate();
                    } finally {
                        restoreAll(render,oldRender);restoreAll(reader,oldReader);restoreAll(textEffect,oldTextEffect);
                        if(resetExplorer)restoreAll(explorer,oldExplorer);
                        SharedPreferences.Editor restore=prefs.edit();
                        for (String key : KEYS) restoreValue(restore,key,before.get(key));
                        for(String key:HOME_PROFILE_KEYS)restoreValue(restore,key,before.get(key));
                        assertTrue("未能恢复测试前的显示设置",restore.commit());
                    }
                }
            }
        };
    }
    private static void restoreAll(SharedPreferences prefs,Map<String,?> values) {
        SharedPreferences.Editor edit=prefs.edit().clear();for(Map.Entry<String,?> e:values.entrySet())
            restoreValue(edit,e.getKey(),e.getValue());
        assertTrue(edit.commit());
    }

    @SuppressWarnings("unchecked")
    private static void restoreValue(SharedPreferences.Editor editor,String key,Object value) {
        if (value==null) editor.remove(key);
        else if (value instanceof String) editor.putString(key,(String)value);
        else if (value instanceof Boolean) editor.putBoolean(key,(Boolean)value);
        else if (value instanceof Integer) editor.putInt(key,(Integer)value);
        else if (value instanceof Long) editor.putLong(key,(Long)value);
        else if (value instanceof Float) editor.putFloat(key,(Float)value);
        else if (value instanceof Set) editor.putStringSet(key,new HashSet<>((Set<String>)value));
        else throw new AssertionError("Unexpected preference type for "+key);
    }
}
