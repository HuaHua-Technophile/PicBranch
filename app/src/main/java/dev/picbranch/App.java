package dev.picbranch;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;
import dev.picbranch.source.Sources;
import dev.picbranch.index.Index;

public final class App extends Application {
    private Sources sources;
    private Catalog catalog;
    private PhotoEpochs epochs;
    private HomeBackground homeBackground;
    private ViewingHistory history;

    @Override public void onCreate() {
        super.onCreate();
        Diagnostics.install(this);
        AppLanguage.initialize(this);
        ReaderShareProvider.cleanExpired(this);
        sources = new Sources(this);
        Prefs preferences=new Prefs(this);
        epochs=new PhotoEpochs(this);
        homeBackground = new HomeBackground(this);
        history = new ViewingHistory(this);
        catalog = new Catalog(sources,new Index(this),preferences::scanThreads,epochs,new ReadingProgress(this),history,preferences,PlaylistStore.get(this));
    }

    @Override public void onConfigurationChanged(Configuration configuration){
        super.onConfigurationChanged(configuration);
        AppLanguage.refreshLegacyResources();
    }

    public static App get(Context context) { return (App) context.getApplicationContext(); }
    public Sources sources() { return sources; }
    public Catalog catalog() { return catalog; }
    public PhotoEpochs epochs() { return epochs; }
    HomeBackground homeBackground() { return homeBackground; }
    public ViewingHistory history(){return history;}
}
