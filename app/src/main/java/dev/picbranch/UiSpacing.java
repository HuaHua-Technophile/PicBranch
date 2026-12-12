package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.content.SharedPreferences;

/** Spacing for app chrome and controls. The caller supplies the unscaled design inset. */
public enum UiSpacing {
    SUPER_COMPACT(R.string.pb_settings_spacing_tight, .50f),
    COMPACT(R.string.pb_settings_compact, .75f),
    STANDARD(R.string.pb_settings_standard, 1f),
    ROOMY(R.string.pb_settings_roomy, 1.25f);

    public static final int TOOLBAR_GUTTER_DP=8;

    private static final String PREFS="interface-presentation";
    private static final String KEY="spacing";

    public final int labelId;
    public String label(){return text(labelId);}
    private final float multiplier;

    UiSpacing(int labelId, float multiplier){
        this.labelId=labelId;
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
