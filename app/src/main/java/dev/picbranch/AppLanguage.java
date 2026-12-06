package dev.picbranch;

import android.app.LocaleManager;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.LocaleList;
import androidx.annotation.PluralsRes;
import androidx.annotation.StringRes;
import dev.picbranch.core.LocalizedIOException;
import java.util.Locale;

/** Resolves the app resource locale for activity chrome and non-view presenters. */
public final class AppLanguage {
    static final String[] TAGS={"", "zh-Hans", "en", "es", "pt", "fr", "ja", "ru"};
    static final String[] AUTONYMS={"", "简体中文", "English", "Español", "Português", "Français", "日本語", "Русский"};
    private static final String FILE="app-language";
    private static final String KEY="locale";
    private static volatile Context app;
    private static volatile Resources legacyResources;

    private AppLanguage(){}

    static void initialize(Context context){
        app=context.getApplicationContext();
        if(Build.VERSION.SDK_INT>=33){
            // Carry a choice made before LocaleManager across an OS upgrade.
            var previous=app.getSharedPreferences(FILE,Context.MODE_PRIVATE);
            String saved=previous.getString(KEY,"");
            if(!saved.isEmpty()){
                if(selection(app).isEmpty())set(app,saved);
                previous.edit().remove(KEY).apply();
            }
        }else refreshLegacyResources();
    }

    static void refreshLegacyResources(){
        Context context=app;
        if(context==null || Build.VERSION.SDK_INT>=33)return;
        LocaleList locales=legacyOverride(context);
        if(locales.isEmpty()){
            legacyResources=null;
        }else{
            Configuration override=new Configuration();
            override.setLocales(locales);
            legacyResources=context.createConfigurationContext(override).getResources();
        }
    }

    static String selection(Context context){
        if(Build.VERSION.SDK_INT>=33){
            LocaleList locales=context.getSystemService(LocaleManager.class).getApplicationLocales();
            return locales.isEmpty()?"":locales.get(0).toLanguageTag();
        }
        return context.getSharedPreferences(FILE,Context.MODE_PRIVATE).getString(KEY,"");
    }

    static String selectedOption(Context context){
        String selected=selection(context);
        if(selected.isEmpty())return "";
        String language=Locale.forLanguageTag(selected).getLanguage();
        for(int i=1;i<TAGS.length;i++){
            if(Locale.forLanguageTag(TAGS[i]).getLanguage().equals(language))return TAGS[i];
        }
        return "";
    }

    /** Android 13+ recreates affected activities. Older versions apply a base context override. */
    static boolean set(Context context,String tag){
        if(selection(context).equals(tag))return false;
        if(Build.VERSION.SDK_INT>=33){
            context.getSystemService(LocaleManager.class).setApplicationLocales(LocaleList.forLanguageTags(tag));
        }else{
            context.getSharedPreferences(FILE,Context.MODE_PRIVATE).edit().putString(KEY,tag).apply();
            refreshLegacyResources();
        }
        return true;
    }

    static LocaleList legacyOverride(Context context){
        return Build.VERSION.SDK_INT>=33?LocaleList.getEmptyLocaleList():LocaleList.forLanguageTags(selection(context));
    }

    public static Locale locale(){
        if(app==null)return Locale.getDefault();
        LocaleList locales=resources().getConfiguration().getLocales();
        return locales.isEmpty()?Locale.getDefault():locales.get(0);
    }

    public static String text(@StringRes int id,Object... args){
        return args.length==0?resources().getString(id):resources().getString(id,args);
    }

    public static String quantity(@PluralsRes int id,int count,Object... args){
        return args.length==0?resources().getQuantityString(id,count):resources().getQuantityString(id,count,args);
    }

    public static String error(Throwable failure,@StringRes int fallback){
        if(failure instanceof LocalizedIOException known && known.resource()!=0){
            return text(known.resource(),known.arguments());
        }
        return text(fallback);
    }

    private static Resources resources(){
        Resources legacy=legacyResources;
        return legacy!=null?legacy:app.getResources();
    }
}
