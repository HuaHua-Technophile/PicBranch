package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Build;
import android.util.TypedValue;
import java.util.Locale;

/** The app's text-size preference, applied on top of the Android accessibility setting. */
public enum InterfaceFontSize {
    EXTRA_SMALL(.80f), SMALL(.90f), MEDIUM(1f), LARGE(1.15f), EXTRA_LARGE(1.30f);

    private static final String KEY="fontSize";
    private final float multiplier;

    InterfaceFontSize(float multiplier){
        this.multiplier=multiplier;
    }

    /** Reference size of a 15sp settings label under the prospective configuration. */
    String measurement(Context context){
        Configuration override=new Configuration();
        override.fontScale=configurationScale(context.getApplicationContext().getResources().getConfiguration().fontScale);
        var metrics=context.createConfigurationContext(override).getResources().getDisplayMetrics();
        float px=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,15,metrics);
        float point=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_PT,1,metrics);
        return String.format(Locale.ROOT,"%.1fpt %dpx",px/point,Math.round(px));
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
