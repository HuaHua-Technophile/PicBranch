package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import java.text.NumberFormat;

/** The app's text-size preference, applied on top of the Android accessibility setting. */
public enum InterfaceFontSize {
    EXTRA_SMALL(.80f), SMALL(.90f), MEDIUM(1f), LARGE(1.15f), EXTRA_LARGE(1.30f);

    private static final String KEY="fontSize";
    private final float multiplier;

    InterfaceFontSize(float multiplier){
        this.multiplier=multiplier;
    }

    /** Nominal 15 sp label before system accessibility scaling. */
    String measurement(Context context){
        var numbers=NumberFormat.getNumberInstance(context.getResources().getConfiguration().getLocales().get(0));
        numbers.setMaximumFractionDigits(2);
        return numbers.format(15f*multiplier)+" sp";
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
