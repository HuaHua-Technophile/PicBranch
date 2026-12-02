package dev.picbranch;

import android.app.Application;
import android.content.Context;
import dev.picbranch.source.Sources;
import dev.picbranch.index.Index;

public final class App extends Application {
    private Sources sources;
    private Catalog catalog;
    private PhotoEpochs epochs;
    private HomeBackground homeBackground;

    @Override public void onCreate() {
        super.onCreate();
        sources = new Sources(this);
        Prefs preferences=new Prefs(this);
        epochs=new PhotoEpochs(this);
        homeBackground = new HomeBackground(this);
        catalog = new Catalog(sources,new Index(this),preferences::scanThreads,epochs,new ReadingProgress(this));
    }

    public static App get(Context context) { return (App) context.getApplicationContext(); }
    public Sources sources() { return sources; }
    public Catalog catalog() { return catalog; }
    public PhotoEpochs epochs() { return epochs; }
    HomeBackground homeBackground() { return homeBackground; }
}
