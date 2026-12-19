package dev.picbranch.ui;

import android.content.Context;
import android.content.SharedPreferences;
import dev.picbranch.Prefs;

/** Reading controls shared by the gallery and the Settings entry point. */
public final class ReaderOptions {
    private static final String ALLOW_SCREEN_TIMEOUT = "sleep";

    private final SharedPreferences store;
    private final Prefs legacy;
    public ReaderOptions(Context context) {
        store=context.getApplicationContext().getSharedPreferences("reader-controls",Context.MODE_PRIVATE);
        legacy=new Prefs(context);
    }
    public void listen(SharedPreferences.OnSharedPreferenceChangeListener listener){store.registerOnSharedPreferenceChangeListener(listener);}
    public void unlisten(SharedPreferences.OnSharedPreferenceChangeListener listener){store.unregisterOnSharedPreferenceChangeListener(listener);}
    public String text(String key,String fallback) { return store.getString(key,fallback); }
    public boolean flag(String key,boolean fallback) { return store.getBoolean(key,fallback); }
    public int number(String key,int fallback) { return store.getInt(key,fallback); }
    public void put(String key,String value) { store.edit().putString(key,value).apply(); }
    public void put(String key,boolean value) { store.edit().putBoolean(key,value).apply(); }
    public void put(String key,int value) { store.edit().putInt(key,value).apply(); }
    public void reset(){store.edit().clear().apply();legacy.resetReadingControls();}
    void resetNavigation(){
        legacy.resetReaderTap();
        remove("flow","boundary","transition","random","single","double");
    }
    void resetScreen(){
        legacy.resetReaderDisplay();
        remove(ALLOW_SCREEN_TIMEOUT,"film","seek","caption","template","sep","custom");
    }
    void resetSlideshow(){remove("seconds","slideLoop","slideProgress","slideRandom");}
    private void remove(String... keys){
        SharedPreferences.Editor edit=store.edit();
        for(String key:keys)edit.remove(key);
        edit.apply();
    }
    public boolean film() { return flag("film",legacy.viewer().equals("filmstrip")); }
    public boolean seek() { return flag("seek",legacy.viewer().equals("seek")); }
    void inheritNavigation() { store.edit().remove("film").remove("seek").apply(); }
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
    public String template() {
        int n=number("template",0);
        return n>=0 && n<ReaderCaption.PATTERNS.length ? ReaderCaption.PATTERNS[n] : text("custom",ReaderCaption.PATTERNS[0]);
    }
    public String separator() { return text("sep",">"); }
}
