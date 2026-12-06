package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.Activity;
import android.app.AlertDialog;
import java.util.Arrays;
import java.util.function.Consumer;

/** The reader and Settings use the same fit choices and illustrations. */
public final class DefaultZoomChoice {
    public static String title(){return text(R.string.pb_settings_default_zoom);}
    private static final int[] LABELS={R.string.pb_settings_zoom_fit,R.string.pb_settings_zoom_fill,R.string.pb_settings_zoom_stretch,R.string.pb_settings_zoom_width,R.string.pb_settings_zoom_height};

    private DefaultZoomChoice(){}

    public static AlertDialog create(Activity host,String current,Consumer<String> save){
        return DialogChoice.create(host,title(),labels(),indexOf(current),0,
                next->save.accept(Prefs.FIT[next]),i->SettingsIllustrations.zoom(host,Prefs.FIT[i]));
    }

    static String[] labels(){return Arrays.stream(LABELS).mapToObj(id->text(id)).toArray(String[]::new);}
    static String label(String value){return text(LABELS[indexOf(value)]);}

    private static int indexOf(String value){return Math.max(0,Arrays.asList(Prefs.FIT).indexOf(value));}
}
