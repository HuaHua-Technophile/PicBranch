package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;

/** Shared contrast effect and the independently remembered strength of each mode. */
public record TextEffect(Mode mode,Level shadow,Level outline) {
    private static final String STORE="text-effects",MODE="mode",SHADOW="shadow",OUTLINE="outline";

    public enum Mode { SHADOW, OUTLINE }

    public enum Level {
        FINE(.75f,0xa8,.35f),
        STANDARD(1.25f,0xd0,.55f),
        PRONOUNCED(1.65f,0xe0,.75f),
        STRONG(2.1f,0xf0,.95f);

        final float shadowRadiusDp,outlineEdgeDp;
        final int shadowAlpha;

        Level(float shadowRadiusDp,int shadowAlpha,float outlineEdgeDp){
            this.shadowRadiusDp=shadowRadiusDp;
            this.shadowAlpha=shadowAlpha;
            this.outlineEdgeDp=outlineEdgeDp;
        }
    }

    public static final TextEffect DEFAULT=new TextEffect(Mode.SHADOW,Level.STANDARD,Level.STANDARD);

    public static synchronized TextEffect current(Context context){
        SharedPreferences preferences=preferences(context);
        if(preferences.contains(MODE))return parse(preferences.getString(MODE,null),
                preferences.getString(SHADOW,null),preferences.getString(OUTLINE,null));

        SharedPreferences legacy=context.getApplicationContext().getSharedPreferences("explorer-display",Context.MODE_PRIVATE);
        if(!legacy.contains("thumbnailTextEffect"))return DEFAULT;
        TextEffect migrated=parse(legacy.getString("thumbnailTextEffect",null),legacy.getString("thumbnailShadowStrength",null),
                legacy.getString("thumbnailOutlineStrength",null));
        save(context,migrated);
        return migrated;
    }

    public static synchronized void save(Context context,TextEffect effect){
        preferences(context).edit().putString(MODE,effect.mode.name()).putString(SHADOW,effect.shadow.name())
                .putString(OUTLINE,effect.outline.name()).apply();
    }

    public static void listen(Context context,SharedPreferences.OnSharedPreferenceChangeListener listener){
        preferences(context).registerOnSharedPreferenceChangeListener(listener);
    }

    public static void unlisten(Context context,SharedPreferences.OnSharedPreferenceChangeListener listener){
        preferences(context).unregisterOnSharedPreferenceChangeListener(listener);
    }

    private static SharedPreferences preferences(Context context){
        return context.getApplicationContext().getSharedPreferences(STORE,Context.MODE_PRIVATE);
    }

    static TextEffect parse(String mode,String shadow,String outline){
        return new TextEffect(read(mode,DEFAULT.mode),read(shadow,DEFAULT.shadow),read(outline,DEFAULT.outline));
    }

    private static <T extends Enum<T>> T read(String name,T fallback){
        if(name==null || name.equals(fallback.name()))return fallback;
        try{return Enum.valueOf(fallback.getDeclaringClass(),name);}
        catch(IllegalArgumentException invalid){return fallback;}
    }

    public Level level(){return mode==Mode.SHADOW?shadow:outline;}

    public TextEffect withMode(Mode value){return new TextEffect(value,shadow,outline);}

    public TextEffect withLevel(Level value){
        return mode==Mode.SHADOW?new TextEffect(mode,value,outline):new TextEffect(mode,shadow,value);
    }
}
