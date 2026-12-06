package dev.picbranch;

import android.app.AlertDialog;
import android.os.Bundle;
import dev.picbranch.SettingsSearchCatalog.Panel;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.render.RenderSettings;
import dev.picbranch.ui.ReaderOptions;
import dev.picbranch.ui.ReaderSettings;

/** Shared panel routing for normal settings links and results returned by search. */
final class SettingsDestinations {
    private final BranchActivity host;
    private final Prefs prefs;
    private final RenderOptions render;
    private final Runnable homeChanged,readerChanged,renderChanged;
    private ExplorerDisplayOptions.Session explorer;

    SettingsDestinations(BranchActivity host,Prefs prefs,RenderOptions render,Runnable homeChanged,
                         Runnable readerChanged,Runnable renderChanged){
        this.host=host;
        this.prefs=prefs;
        this.render=render;
        this.homeChanged=homeChanged;
        this.readerChanged=readerChanged;
        this.renderChanged=renderChanged;
    }

    AlertDialog open(Panel panel,Boolean grid,Bundle draft){
        return switch(panel){
            case HOME -> HomeDisplayOptions.show(host,prefs,true,homeChanged,grid);
            case EXPLORER -> {
                explorer=ExplorerDisplayOptions.edit(host,true,null,grid,draft);
                yield explorer.dialog();
            }
            case READER -> ReaderSettings.show(host,new ReaderOptions(host),readerChanged);
            case RENDER -> RenderSettings.show(host,render,renderChanged);
            case ADJUSTMENTS -> RenderSettings.showAdjustments(host,render,renderChanged,()->{});
            case TEXT_EFFECT -> TextEffectSettings.show(host);
        };
    }

    Bundle saveDraft(AlertDialog dialog){
        return explorer!=null && explorer.dialog()==dialog?explorer.saveIfOpen():null;
    }

    void dismissed(AlertDialog dialog){
        if(explorer!=null && explorer.dialog()==dialog)explorer=null;
    }

    static int icon(Panel panel){
        return switch(panel){
            case HOME -> R.drawable.ic_settings_home;
            case EXPLORER -> R.drawable.ic_settings_file_browser;
            case READER -> R.drawable.ic_settings_reader;
            case RENDER -> R.drawable.ic_settings_quality;
            case ADJUSTMENTS -> R.drawable.ic_settings_image_adjustments;
            case TEXT_EFFECT -> R.drawable.ic_display_caption;
        };
    }
}
