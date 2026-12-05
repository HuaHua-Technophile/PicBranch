package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;

/** Spacing for app chrome and controls. The caller supplies the unscaled design inset. */
public enum UiSpacing {
    SUPER_COMPACT("狭窄", .50f),
    COMPACT("紧凑", .75f),
    STANDARD("标准", 1f),
    ROOMY("宽松", 1.25f);

    private static final String PREFS="interface-presentation";
    private static final String KEY="spacing";

    public final String label;
    private final float multiplier;

    UiSpacing(String label, float multiplier){
        this.label=label;
        this.multiplier=multiplier;
    }

    public static UiSpacing get(Context context){
        String stored=preferences(context).getString(KEY,STANDARD.name());
        for(UiSpacing value:values())if(value.name().equals(stored))return value;
        return STANDARD;
    }

    public static void set(Context context, UiSpacing value){
        preferences(context).edit().putString(KEY,value.name()).apply();
    }

    public int px(Context context,float standardDp){
        return px(context,0,standardDp);
    }

    public int px(Context context,float fixedDp,float insetDp){
        return Math.round(context.getResources().getDisplayMetrics().density*(fixedDp+scaledDp(insetDp)));
    }

    float scaledDp(float standardDp){return standardDp*multiplier;}

    public static int pxFor(Context context,float standardDp){
        return get(context).px(context,standardDp);
    }

    private static SharedPreferences preferences(Context context){
        return context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);
    }
}
