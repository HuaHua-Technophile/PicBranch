package dev.picbranch.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import dev.picbranch.Catalog;
import dev.picbranch.Prefs;
import dev.picbranch.source.MediaAlbumSource;

/** Reading controls shared by the gallery and the Settings entry point. */
public final class ReaderOptions {
    private static final String ALLOW_SCREEN_TIMEOUT = "sleep";

    private static final String SYSTEM_SHUFFLE="reader.systemShuffle";
    private final Bundle sessionShuffle;
    private final SharedPreferences store;
    private final Prefs legacy;
    public ReaderOptions(Context context) { this(context,null); }

    // A fresh system photo viewer starts in browse order. Only recreation inherits its switches.
    static ReaderOptions forGallery(Context context,String source,Bundle saved){
        if(!Catalog.SYSTEM_FEED.equals(source) && !MediaAlbumSource.isMedia(source))return new ReaderOptions(context);
        Bundle restored=saved==null?null:saved.getBundle(SYSTEM_SHUFFLE);
        return new ReaderOptions(context,restored==null?new Bundle():new Bundle(restored));
    }

    private ReaderOptions(Context context,Bundle sessionShuffle) {
        this.sessionShuffle=sessionShuffle;
        store=context.getApplicationContext().getSharedPreferences("reader-controls",Context.MODE_PRIVATE);
        legacy=new Prefs(context);
    }
    public void listen(SharedPreferences.OnSharedPreferenceChangeListener listener){store.registerOnSharedPreferenceChangeListener(listener);}
    public void unlisten(SharedPreferences.OnSharedPreferenceChangeListener listener){store.unregisterOnSharedPreferenceChangeListener(listener);}
    public String text(String key,String fallback) { return store.getString(key,fallback); }
    private boolean local(String key){
        return sessionShuffle!=null && ("random".equals(key) || "slideRandom".equals(key));
    }
    void saveShuffle(Bundle state){
        if(sessionShuffle!=null)state.putBundle(SYSTEM_SHUFFLE,new Bundle(sessionShuffle));
    }
    boolean clearSessionShuffle(){
        if(sessionShuffle==null)return false;
        sessionShuffle.clear();
        return true;
    }
    public boolean flag(String key,boolean fallback) {
        return local(key)?sessionShuffle.getBoolean(key,false):store.getBoolean(key,fallback);
    }
    public int number(String key,int fallback) { return store.getInt(key,fallback); }
    public void put(String key,String value) { store.edit().putString(key,value).apply(); }
    public void put(String key,boolean value) {
        if(local(key))sessionShuffle.putBoolean(key,value);
        else store.edit().putBoolean(key,value).apply();
    }
    public void put(String key,int value) { store.edit().putInt(key,value).apply(); }
    public void reset(){
        if(sessionShuffle==null)store.edit().clear().apply();
        else{
            clearSessionShuffle();
            SharedPreferences.Editor edit=store.edit();
            for(String key:store.getAll().keySet())if(!local(key))edit.remove(key);
            edit.apply();
        }
        legacy.resetReadingControls();
    }
    void resetNavigation(){
        legacy.resetReaderTap();
        remove("flow","boundary","transition","random","single","double");
    }
    void resetScreen(){
        legacy.resetReaderDisplay();
        remove(ALLOW_SCREEN_TIMEOUT,"film","immersiveFilm","landscapeTurn","seek","caption","template","sep","custom");
    }
    void resetSlideshow(){remove("seconds","slideLoop","slideProgress","slideRandom");}
    private void remove(String... keys){
        SharedPreferences.Editor edit=store.edit();
        for(String key:keys){
            if(local(key))sessionShuffle.remove(key);
            else edit.remove(key);
        }
        edit.apply();
    }
    public boolean film() { return flag("film",legacy.viewer().equals("filmstrip")); }
    public boolean immersiveFilm(){return flag("immersiveFilm",false);}
    public int landscapeTurn(){
        int value=number("landscapeTurn",0);
        return value==1 || value==2?value:0;
    }
    public boolean seek() { return flag("seek",legacy.viewer().equals("seek")); }
    public String flow() { return text("flow","pages"); }
    public boolean continuous() { return !"pages".equals(flow()); }
    public String boundary() { return text("boundary","none"); }
    public String transition() { return text("transition","slide"); }
    public boolean random() { return flag("random",false); }
    public boolean keepScreenOn() { return !flag(ALLOW_SCREEN_TIMEOUT,false); }
    public void setKeepScreenOn(boolean enabled) { put(ALLOW_SCREEN_TIMEOUT,!enabled); }
    public boolean caption() { return flag("caption",true); }
    public int seconds() { return Math.max(1,Math.min(300,number("seconds",5))); }
    public String single() { return text("single",legacy.tapTurn()?"sides":"tools"); }
    public String twice() { return text("double","zoom"); }
    boolean usesRandomPrevious(){
        char previous=ReaderTapLayout.Action.RANDOM_PREVIOUS.code;
        String first=single(),second=twice();
        return first.startsWith("grid:") && first.indexOf(previous,5)>=0
                || second.startsWith("grid:") && second.indexOf(previous,5)>=0;
    }
    public String template() {
        int n=number("template",0);
        return n>=0 && n<ReaderCaption.PATTERNS.length ? ReaderCaption.PATTERNS[n] : text("custom",ReaderCaption.PATTERNS[0]);
    }
    public String separator() { return text("sep",">"); }
}
