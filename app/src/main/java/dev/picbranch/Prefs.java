package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrixColorFilter;
import android.util.Base64;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.List;

/** Display preferences shared by the launcher, gallery and settings activity. */
public final class Prefs {
    static final String[] HOME = {"albums","directories"};
    static final String[] GRID = {"grid","list"};
    static final String[] VIEWER = {"immersive","filmstrip","seek"};
    static final String[] FIT = {"contain","cover","stretch","width","height"};
    static final String[] ORIENTATION = {"auto","portrait","landscape"};
    static final int DEFAULT_SCAN_THREADS=2;
    private static final String[] HOME_BACKDROPS = {"auto","theme","custom","blur","transparent"};

    enum HomeField {
        COUNT(R.string.pb_home_field_count,"homeShowCount",true),
        NAME(R.string.pb_home_field_name,"homeShowName",true),
        LOCATION(R.string.pb_home_field_location,"homeShowLocation",false),
        SOURCE(R.string.pb_home_field_source,"homeShowSource",false,true),
        RECENT(R.string.pb_home_field_recent,"homeShowRecent",false,true),
        MODIFIED(R.string.pb_home_field_modified,"homeShowModified",false,true);

        final int labelId;
        final String key;
        final boolean defaultVisible,listOnly;
        HomeField(int labelId,String key,boolean defaultVisible) {
            this(labelId,key,defaultVisible,false);
        }
        HomeField(int labelId,String key,boolean defaultVisible,boolean listOnly) {
            this.labelId=labelId;this.key=key;this.defaultVisible=defaultVisible;this.listOnly=listOnly;
        }
        String label(){return text(labelId);}

        static List<HomeField> orderFrom(String saved) {
            return DisplayFieldOrder.decode(List.of(values()),saved);
        }
    }

    static final String HOME_NAVIGATION_LABELS="homeNavigationLabels";
    private final SharedPreferences settings, rotations;
    private int lastHue = Integer.MIN_VALUE, lastBrightness;
    private boolean lastNegative, lastMonochrome;
    private ColorFilter lastFilter;

    public Prefs(Context context) {
        Context app = context.getApplicationContext();
        settings = app.getSharedPreferences("display-preferences",Context.MODE_PRIVATE);
        rotations = app.getSharedPreferences("image-rotations",Context.MODE_PRIVATE);
    }

    void listen(SharedPreferences.OnSharedPreferenceChangeListener listener){settings.registerOnSharedPreferenceChangeListener(listener);}
    void unlisten(SharedPreferences.OnSharedPreferenceChangeListener listener){settings.unregisterOnSharedPreferenceChangeListener(listener);}

    public String home() { return option("home",HOME); }
    boolean homeNavigationLabels(){return settings.getBoolean(HOME_NAVIGATION_LABELS,true);}
    void setHomeNavigationLabels(boolean shown){
        if(homeNavigationLabels()!=shown)settings.edit().putBoolean(HOME_NAVIGATION_LABELS,shown).apply();
    }
    boolean groupHistoryByAlbum(){return settings.getBoolean("groupHistoryByAlbum",false);}
    void setGroupHistoryByAlbum(boolean grouped){settings.edit().putBoolean("groupHistoryByAlbum",grouped).apply();}
    public String grid() { return option("grid",GRID); }
    String explorerGrid() { return settings.contains("explorerGrid")?option("explorerGrid",GRID):grid(); }
    public String viewer() { return option("viewer",VIEWER); }
    public String fit() {
        if("original".equals(settings.getString("fit","contain"))) setFit("contain");
        return option("fit",FIT);
    }
    public boolean homeShowLast(){return settings.getBoolean("homeShowLast",false);}
    public boolean homeShowName(){return homeShows(HomeField.NAME);}
    public boolean homeShowLocation(){return homeShows(HomeField.LOCATION);}
    public boolean homeShowCount(){return homeShows(HomeField.COUNT);}
    public boolean homeCrop(){return settings.getBoolean("homeCrop",true);}
    int homeColumns(){return Math.max(2,Math.min(4,settings.getInt("homeColumns",2)));}
    ThumbnailRatio homeShape(){return ThumbnailRatio.fromLabel(settings.getString("homeShape",null));}
    DisplayDensity homeDensity(){return DisplayDensity.fromName(settings.getString("homeListDensity",null));}
    DisplayFonts homeFonts(){return DisplayFonts.read(settings,"homeTitleSp","homeDetailSp");}
    int homeThumbnailTitleLines(){
        return ThumbnailTitle.clampLines(settings.getInt("homeThumbnailTitleLines",ThumbnailTitle.DEFAULT_LINES));
    }
    ThumbnailSpacing homeThumbnailSpacing(){
        ThumbnailSpacing saved=ThumbnailSpacing.saved(settings.getString("homeThumbnailSpacing",null));
        return saved==null?ThumbnailSpacing.STANDARD:saved;
    }
    boolean homeListUsesStats(){return homeShows(HomeField.RECENT) || homeShows(HomeField.MODIFIED);}
    String homeBackdrop(){return option("homeBackdrop",HOME_BACKDROPS);}
    int homeBackdropColor(){return settings.getInt("homeBackdropColor",0xff000000)|0xff000000;}
    List<HomeField> homeFieldOrder(){
        return HomeField.orderFrom(settings.getString("homeFieldOrder",""));
    }
    void setHomeFieldOrder(List<HomeField> order){
        settings.edit().putString("homeFieldOrder",DisplayFieldOrder.encode(order)).apply();
    }
    boolean homeShows(HomeField field){return settings.getBoolean(field.key,field.defaultVisible);}
    void setHomeShows(HomeField field,boolean visible){settings.edit().putBoolean(field.key,visible).apply();}
    public void setHomeShowLast(boolean v){settings.edit().putBoolean("homeShowLast",v).apply();}
    public void setHomeShowName(boolean v){setHomeShows(HomeField.NAME,v);}
    public void setHomeShowLocation(boolean v){setHomeShows(HomeField.LOCATION,v);}
    public void setHomeShowCount(boolean v){setHomeShows(HomeField.COUNT,v);}
    public void setHomeCrop(boolean v){settings.edit().putBoolean("homeCrop",v).apply();}
    void setHomeColumns(int v){settings.edit().putInt("homeColumns",Math.max(2,Math.min(4,v))).apply();}
    void setHomeShape(ThumbnailRatio v){settings.edit().putString("homeShape",v.label).apply();}
    void setHomeDensity(DisplayDensity v){settings.edit().putString("homeListDensity",v.name()).apply();}
    void setHomeFonts(boolean grid,DisplayFonts.Size value){
        DisplayFonts.writeMode(settings.edit(),"homeTitleSp","homeDetailSp",grid,value).apply();
    }
    void setHomeThumbnailTitleLines(int lines){
        settings.edit().putInt("homeThumbnailTitleLines",ThumbnailTitle.clampLines(lines)).apply();
    }
    void setHomeThumbnailSpacing(ThumbnailSpacing v){settings.edit().putString("homeThumbnailSpacing",v.name()).apply();}
    void setHomeBackdrop(String v){setOption("homeBackdrop",v,HOME_BACKDROPS);}
    void setHomeBackdropColor(int v){settings.edit().putInt("homeBackdropColor",v).apply();}
    public String orientation() { return option("orientation",ORIENTATION); }
    public int scanThreads() { return Math.max(1,Math.min(4,settings.getInt("scanThreads",DEFAULT_SCAN_THREADS))); }
    public void setScanThreads(int value) { settings.edit().putInt("scanThreads",Math.max(1,Math.min(4,value))).apply(); }
    public void setHome(String v) { setOption("home",v,HOME); }
    public void setGrid(String v) { setOption("grid",v,GRID); }
    void setExplorerGrid(String v) { setOption("explorerGrid",v,GRID); }
    public void setViewer(String v) { setOption("viewer",v,VIEWER); }
    public void setFit(String v) { setOption("fit","original".equals(v)?"contain":v,FIT); }
    public void setOrientation(String v) { setOption("orientation",v,ORIENTATION); }

    void resetAll(){settings.edit().clear().apply();}
    void resetHomeDisplay(){
        SharedPreferences.Editor edit=settings.edit().remove("home");
        for(String key:new String[]{"homeShowLast","homeColumns","homeShape","homeListDensity","homeCrop",
                "homeBackdrop","homeBackdropColor","homeFieldOrder","homeThumbnailSpacing","homeTitleSp","homeDetailSp",
                "homeThumbnailTitleLines","homeTitleSpGrid","homeDetailSpGrid","homeTitleSpList","homeDetailSpList"})edit.remove(key);
        for(HomeField field:HomeField.values())edit.remove(field.key);
        edit.apply();
    }
    public void resetReadingControls(){settings.edit().remove("viewer").remove("tapTurn").apply();}
    public void resetImageAdjustments(){
        settings.edit().remove("negative").remove("monochrome").remove("hue").remove("brightness").apply();
    }

    private String option(String key,String[] allowed) {
        String value = settings.getString(key,allowed[0]);
        return Arrays.asList(allowed).contains(value) ? value : allowed[0];
    }
    private void setOption(String key,String value,String[] allowed) {
        if (!Arrays.asList(allowed).contains(value)) throw new IllegalArgumentException("Unknown " + key);
        settings.edit().putString(key,value).apply();
    }
    public boolean tapTurn() { return settings.getBoolean("tapTurn",true); }
    public boolean rememberRotation() { return settings.getBoolean("rememberRotation",true); }
    public boolean negative() { return settings.getBoolean("negative",false); }
    public boolean monochrome() { return settings.getBoolean("monochrome",false); }
    public void setTapTurn(boolean value) { settings.edit().putBoolean("tapTurn",value).apply(); }
    public void setRememberRotation(boolean value) { settings.edit().putBoolean("rememberRotation",value).apply(); }
    public void setNegative(boolean value) { settings.edit().putBoolean("negative",value).apply(); }
    public void setMonochrome(boolean value) { settings.edit().putBoolean("monochrome",value).apply(); }
    public int hue() { return clamp(settings.getInt("hue",0),180); }
    public int brightness() { return clamp(settings.getInt("brightness",0),100); }
    public void setHue(int value) { settings.edit().putInt("hue",clamp(value,180)).apply(); }
    public void setBrightness(int value) { settings.edit().putInt("brightness",clamp(value,100)).apply(); }
    private static int clamp(int value,int range) { return Math.max(-range,Math.min(range,value)); }

    void resetColors() {
        settings.edit().remove("negative").remove("monochrome").remove("brightness").remove("hue").apply();
    }
    public synchronized ColorFilter colorFilter() {
        int h=hue(), b=brightness();
        boolean n=negative(), m=monochrome();
        if (h!=lastHue || b!=lastBrightness || n!=lastNegative || m!=lastMonochrome) {
            lastHue=h;
            lastBrightness=b;
            lastNegative=n;
            lastMonochrome=m;
            lastFilter = h==0 && b==0 && !n && !m ? null : new ColorMatrixColorFilter(ToneMatrix.of(h,b,n,m));
        }
        return lastFilter;
    }

    public int rotation(String sourceKey,String imageId) {
        if (!rememberRotation()) return 0;
        return rotations.getInt(rotationKey(sourceKey,imageId),0);
    }
    public void setRotation(String sourceKey,String imageId,int degrees) {
        if (degrees % 90 != 0) throw new IllegalArgumentException("Expected a quarter turn");
        if (!rememberRotation()) return;
        int angle = Math.floorMod(degrees,360);
        String key = rotationKey(sourceKey,imageId);
        SharedPreferences.Editor edit=rotations.edit();
        if (angle==0) edit.remove(key);
        else edit.putInt(key,angle);
        edit.apply();
    }
    private static String rotationKey(String source,String id) {
        try {
            MessageDigest hash=MessageDigest.getInstance("SHA-256");
            byte[] part=source.getBytes(StandardCharsets.UTF_8);
            hash.update(ByteBuffer.allocate(4).putInt(part.length).array());
            hash.update(part);
            return Base64.encodeToString(hash.digest(id.getBytes(StandardCharsets.UTF_8)),
                    Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING);
        } catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }
}
