package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.widget.LinearLayout;
import java.util.Arrays;

/** The reader and Settings use the same fit choices and illustrations. */
public final class DefaultZoomChoice {
    public static String title(){return text(R.string.pb_settings_default_zoom);}
    private static final int[] LABELS={R.string.pb_settings_zoom_fit,R.string.pb_settings_zoom_fill,R.string.pb_settings_zoom_stretch,R.string.pb_settings_zoom_width,R.string.pb_settings_zoom_height};

    private DefaultZoomChoice(){}

    public static void addTo(LinearLayout body,Runnable changed){
        var host=body.getContext();
        Prefs prefs=new Prefs(host);
        InlineChoice.addIllustrated(body,title(),R.drawable.ic_settings_zoom,labels(),indexOf(prefs.fit()),i->SettingsIllustrations.zoom(host,Prefs.FIT[i]),
                next->{prefs.setFit(Prefs.FIT[next]);changed.run();});
    }

    static String[] labels(){return Arrays.stream(LABELS).mapToObj(id->text(id)).toArray(String[]::new);}
    static String label(String value){return text(LABELS[indexOf(value)]);}

    private static int indexOf(String value){return Math.max(0,Arrays.asList(Prefs.FIT).indexOf(value));}
}
