package dev.picbranch.render;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import dev.picbranch.Prefs;

/** A single display-only configuration. The original four adjustment controls retain their existing storage. */
public final class RenderOptions {
    final SharedPreferences values;
    public final Prefs basic;
    public RenderOptions(Context c) {
        values=c.getApplicationContext().getSharedPreferences("picture-render",Context.MODE_PRIVATE);
        basic=new Prefs(c);
    }
    public void listen(SharedPreferences.OnSharedPreferenceChangeListener listener){values.registerOnSharedPreferenceChangeListener(listener);}
    public void unlisten(SharedPreferences.OnSharedPreferenceChangeListener listener){values.unregisterOnSharedPreferenceChangeListener(listener);}
    public String background(){return values.getString("background","theme");}
    public String transparency(){return values.getString("transparency","checker");}
    public String sampling(){return values.getString("sampling","linear");}
    public String filter(){return values.getString("filter","none");}
    public int color(){return values.getInt("color",Color.BLACK)|0xff000000;}
    public boolean usesCustomColor(){return "custom".equals(background()) || "custom".equals(transparency());}
    public boolean exif(){return values.getBoolean("exif",true);}
    public boolean hdr(){return values.getBoolean("hdr",false);}
    public static boolean supportsUltraHdr(){
        return android.os.Build.VERSION.SDK_INT>=android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE;
    }
    public boolean wide(){return values.getBoolean("wide",false);}
    public boolean legacyPixels(){
        return android.os.Build.VERSION.SDK_INT<33 && (!sampling().equals("linear") || gamma()!=100 || !filter().equals("none"));
    }
    public String decodeKey(){return "v1:"+(exif()?1:0)+":"+(hdr()?1:0)+":"+(wide()?1:0)+":"+(legacyPixels()?1:0);}
    public boolean fixedScale(){return flag("fixedScale");}
    public boolean fixedPosition(){return flag("fixedPosition");}
    public int zoomPercent(){return number("zoom",100,10,800);}
    public int anchor(){return number("anchor",4,0,8);}
    public int gamma(){return number("gamma",100,20,300);}
    public boolean flipX(){return flag("flipX");}
    public boolean flipY(){return flag("flipY");}
    public boolean flag(String key){return values.getBoolean(key,false);}
    public boolean hasAdjustments(){
        return basic.colorFilter()!=null || !filter().equals("none") || gamma()!=100 || flipX() || flipY()
                || flag("sepia") || number("contrast",100,0,200)!=100 || number("saturation",100,0,200)!=100
                || number("red",100,0,200)!=100 || number("green",100,0,200)!=100 || number("blue",100,0,200)!=100;
    }
    public int number(String key,int initial,int min,int max){return Math.max(min,Math.min(max,values.getInt(key,initial)));}
    public void set(String key,int v){values.edit().putInt(key,v).apply();}
    public void set(String key,boolean v){values.edit().putBoolean(key,v).apply();}
    public void set(String key,String v){values.edit().putString(key,v).apply();}

    public void resetAdjustments() {
        remove("gamma","contrast","saturation","red","green","blue","flipX","flipY","sepia");
        basic.resetImageAdjustments();
    }
    void resetEffects(){
        resetAdjustments();
        remove("fixedScale","fixedPosition","zoom","anchor");
        basic.resetReaderFit();
    }
    void resetQuality(){
        remove("background","color","transparency","exif","wide","hdr","filter","sampling");
    }
    private void remove(String... keys){
        SharedPreferences.Editor edit=values.edit();
        for(String key:keys)edit.remove(key);
        edit.apply();
    }
    public void reset(){values.edit().clear().apply();basic.resetImageAdjustments();}
    /** Order: saturation, sepia, original hue/gray/negative/brightness, contrast, RGB gains. */
    public ColorFilter colorFilter(ColorFilter original) {
        float sat=number("saturation",100,0,200)/100f;
        float contrast=number("contrast",100,0,200)/100f;
        float r=number("red",100,0,200)/100f,g=number("green",100,0,200)/100f,b=number("blue",100,0,200)/100f;
        boolean sepia=flag("sepia");
        if(sat==1 && contrast==1 && r==1 && g==1 && b==1 && !sepia) return original;
        ColorMatrix matrix=new ColorMatrix(), tmp=new ColorMatrix();
        matrix.setSaturation(sat);
        if(sepia) matrix.postConcat(new ColorMatrix(new float[]{
                .393f,.769f,.189f,0,0,.349f,.686f,.168f,0,0,.272f,.534f,.131f,0,0,0,0,0,1,0}));
        if(original instanceof ColorMatrixColorFilter) {
            ((ColorMatrixColorFilter)original).getColorMatrix(tmp); matrix.postConcat(tmp);
        }
        float offset=127.5f*(1-contrast);
        matrix.postConcat(new ColorMatrix(new float[]{
                r*contrast,0,0,0,r*offset,0,g*contrast,0,0,g*offset,
                0,0,b*contrast,0,b*offset,0,0,0,1,0}));
        return new ColorMatrixColorFilter(matrix);
    }
}
