package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.ui.ReaderOptions;

/** Restores application defaults and shelf order. Per-album presentation and reading records stay separate. */
public final class SettingsDefaults {
    public static String label(){return text(R.string.pb_action_reset);}

    private SettingsDefaults() {}

    static void resetAll(Context context,HomeBackground background){
        new Prefs(context).resetAll();
        new ExplorerDisplay(context).reset();
        TextEffect.save(context,TextEffect.DEFAULT);
        new ReaderOptions(context).reset();
        new RenderOptions(context).reset();
        Appearance.reset(context);
        UiFonts.reset(context);
        UiSpacing.set(context,UiSpacing.STANDARD);
        InterfaceFontSize.reset(context);
        new AlbumPresentation(context).resetShelfOrder();
        background.reset();
    }
}
