package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

/** The app's text-size preference, applied on top of the Android accessibility setting. */
public enum InterfaceFontSize {
    SMALL(R.string.pb_settings_size_small,0.90f),
    MEDIUM(R.string.pb_settings_size_medium,1f),
    LARGE(R.string.pb_settings_size_large,1.15f);

    private static final String KEY="fontSize";
    public final int labelId;
    public String label(){return text(labelId);}
    private final float multiplier;

    InterfaceFontSize(int labelId,float multiplier){
        this.labelId=labelId;this.multiplier=multiplier;
    }

    public static InterfaceFontSize get(Context context){
        String stored=preferences(context).getString(KEY,MEDIUM.name());
        for(InterfaceFontSize size:values())if(size.name().equals(stored))return size;
        return MEDIUM;
    }

    public static void set(Context context,InterfaceFontSize size){
        preferences(context).edit().putString(KEY,size.name()).apply();
    }

    public static void reset(Context context){
        preferences(context).edit().remove(KEY).apply();
    }

    float configurationScale(float systemScale){
        float scale=systemScale*multiplier;
        // Above Android's 200% accessibility range the nonlinear converter falls back to linear.
        return Build.VERSION.SDK_INT>=34 && systemScale<=2f?Math.min(scale,2f):scale;
    }

    private static SharedPreferences preferences(Context context){
        return context.getApplicationContext().getSharedPreferences("interface-presentation",Context.MODE_PRIVATE);
    }
}
