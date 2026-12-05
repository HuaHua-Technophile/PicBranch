package dev.picbranch;

import android.content.Context;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.ui.ReaderOptions;

/** Resets settings through their owners so library and reading records stay intact. */
public final class SettingsDefaults {
    public static final String LABEL="恢复默认值";

    private SettingsDefaults() {}

    static void resetAll(Context context,HomeBackground background){
        new Prefs(context).resetAll();
        new ExplorerDisplay(context).reset();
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
