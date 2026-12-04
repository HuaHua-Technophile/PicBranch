package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import java.util.Arrays;
import java.util.function.Consumer;

/** The reader and Settings use the same fit choices and illustrations. */
public final class DefaultZoomChoice {
    public static final String TITLE="默认缩放";
    private static final String[] LABELS={"适应图","填满并裁切","拉伸全屏","宽度占满","高度占满"};

    private DefaultZoomChoice(){}

    public static AlertDialog create(Activity host,String current,Consumer<String> save){
        return DialogChoice.create(host,TITLE,LABELS,indexOf(current),0,
                next->save.accept(Prefs.FIT[next]),i->SettingsIllustrations.zoom(host,Prefs.FIT[i]));
    }

    static String[] labels(){return LABELS.clone();}
    static String label(String value){return LABELS[indexOf(value)];}

    private static int indexOf(String value){return Math.max(0,Arrays.asList(Prefs.FIT).indexOf(value));}
}
