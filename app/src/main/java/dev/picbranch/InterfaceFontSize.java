package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

/** The app's text-size preference, applied on top of the Android accessibility setting. */
public enum InterfaceFontSize {
    SMALL("小",0.90f),
    MEDIUM("中",1f),
    LARGE("大",1.15f);

    private static final String KEY="fontSize";
    public final String label;
    private final float multiplier;

    InterfaceFontSize(String label,float multiplier){
        this.label=label;this.multiplier=multiplier;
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
