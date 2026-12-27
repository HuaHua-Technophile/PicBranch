package dev.picbranch;

import dev.picbranch.core.HomePhotoId;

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
    private static final String HOME_ORDER="homeFieldOrder",HOME_PROGRESS="homeShowLast";
    private static final String HOME_FIELD_MODES_MIGRATED="homeFieldModesMigrated";
    private static final Object HOME_FIELDS_LOCK=new Object();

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
    boolean hideRecents(){return settings.getBoolean("hideRecents",false);}
    void hideRecents(boolean hide){settings.edit().putBoolean("hideRecents",hide).apply();}
    private final SharedPreferences settings, rotations, imageMarks;
    private int lastHue = Integer.MIN_VALUE, lastBrightness;
    private boolean lastNegative, lastMonochrome;
    private ColorFilter lastFilter;

    public Prefs(Context context) {
        Context app = context.getApplicationContext();
        settings = app.getSharedPreferences("display-preferences",Context.MODE_PRIVATE);
        imageMarks = app.getSharedPreferences("image-marks",Context.MODE_PRIVATE);
        rotations = app.getSharedPreferences("image-rotations",Context.MODE_PRIVATE);
    }

    void listen(SharedPreferences.OnSharedPreferenceChangeListener listener){settings.registerOnSharedPreferenceChangeListener(listener);}
    void unlisten(SharedPreferences.OnSharedPreferenceChangeListener listener){settings.unregisterOnSharedPreferenceChangeListener(listener);}

    public String home() { return option("home",HOME); }

    boolean homeTraversal(boolean system){return settings.getBoolean(system?"homeTraverseSystem":"homeTraverseCustom",true);}
    void setHomeTraversal(boolean system,boolean traversal){
        settings.edit().putBoolean(system?"homeTraverseSystem":"homeTraverseCustom",traversal).apply();
    }
    boolean customTimeline(){return settings.getBoolean("customTimeline",false);}
    void setCustomTimeline(boolean enabled){settings.edit().putBoolean("customTimeline",enabled).apply();}
    boolean timeline(boolean system){return system?systemTimeline():customTimeline();}
    boolean systemTimeline(){return settings.getBoolean("systemTimeline",false);}
    void setSystemTimeline(boolean enabled){settings.edit().putBoolean("systemTimeline",enabled).apply();}
    boolean homeFeedGrid(boolean system){return settings.getBoolean(system?"homeFeedGridSystem":"homeFeedGridCustom",true);}
    void setHomeFeedGrid(boolean system,boolean grid){
        settings.edit().putBoolean(system?"homeFeedGridSystem":"homeFeedGridCustom",grid).apply();
    }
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
    public boolean homeShowLast(){return homeShowLast(homeGrid());}
    public boolean homeShowName(){return homeShows(HomeField.NAME);}
    public boolean homeShowLocation(){return homeShows(HomeField.LOCATION);}
    public boolean homeShowCount(){return homeShows(HomeField.COUNT);}
    static final boolean THUMBNAIL_SHADE_DEFAULT=true;
    boolean homeShade(){return settings.getBoolean("homeShade",THUMBNAIL_SHADE_DEFAULT);}
    void setHomeShade(boolean enabled){settings.edit().putBoolean("homeShade",enabled).apply();}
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
    boolean homeListUsesStats(){return homeShows(HomeField.RECENT,false) || homeShows(HomeField.MODIFIED,false);}
    String homeBackdrop(){return option("homeBackdrop",HOME_BACKDROPS);}
    int homeBackdropColor(){return settings.getInt("homeBackdropColor",0xff000000)|0xff000000;}
    List<HomeField> homeFieldOrder(){return homeFieldOrder(homeGrid());}
    List<HomeField> homeFieldOrder(boolean grid){
        migrateHomeFields();
        return HomeField.orderFrom(settings.getString(homeModeKey(HOME_ORDER,grid),""));
    }
    void setHomeFieldOrder(List<HomeField> order){
        setHomeFieldOrder(homeGrid(),order);
    }
    void setHomeFieldOrder(boolean grid,List<HomeField> order){
        synchronized(HOME_FIELDS_LOCK){
            migrateHomeFields();
            settings.edit().putString(homeModeKey(HOME_ORDER,grid),DisplayFieldOrder.encode(order)).apply();
        }
    }
    boolean homeShows(HomeField field){return homeShows(field,homeGrid());}
    boolean homeShows(HomeField field,boolean grid){
        migrateHomeFields();
        return settings.getBoolean(homeModeKey(field.key,grid),defaultHomeField(field,grid));
    }
    void setHomeShows(HomeField field,boolean visible){setHomeShows(field,homeGrid(),visible);}
    void setHomeShows(HomeField field,boolean grid,boolean visible){
        setHomeFieldPreference(field.key,grid,visible);
    }
    boolean homeShowLast(boolean grid){
        migrateHomeFields();
        return settings.getBoolean(homeModeKey(HOME_PROGRESS,grid),false);
    }
    public void setHomeShowLast(boolean value){setHomeShowLast(homeGrid(),value);}
    void setHomeShowLast(boolean grid,boolean value){setHomeFieldPreference(HOME_PROGRESS,grid,value);}

    private void setHomeFieldPreference(String key,boolean grid,boolean value){
        synchronized(HOME_FIELDS_LOCK){
            migrateHomeFields();
            settings.edit().putBoolean(homeModeKey(key,grid),value).apply();
        }
    }
    private boolean homeGrid(){return HOME[0].equals(home());}
    private static String homeModeKey(String key,boolean grid){return key+(grid?"Grid":"List");}
    private static boolean defaultHomeField(HomeField field,boolean grid){return field.defaultVisible || !grid && field==HomeField.LOCATION;}

    private void migrateHomeFields(){
        if(settings.getBoolean(HOME_FIELD_MODES_MIGRATED,false))return;
        synchronized(HOME_FIELDS_LOCK){
            if(settings.getBoolean(HOME_FIELD_MODES_MIGRATED,false))return;
            SharedPreferences.Editor snapshot=settings.edit();
            for(HomeField field:HomeField.values()){
                snapshot.putBoolean(homeModeKey(field.key,true),settings.getBoolean(field.key,defaultHomeField(field,true)));
                snapshot.putBoolean(homeModeKey(field.key,false),settings.getBoolean(field.key,defaultHomeField(field,false)));
            }
            String order=settings.getString(HOME_ORDER,"");
            boolean progress=settings.getBoolean(HOME_PROGRESS,false);
            snapshot.putString(homeModeKey(HOME_ORDER,true),order).putString(homeModeKey(HOME_ORDER,false),order);
            snapshot.putBoolean(homeModeKey(HOME_PROGRESS,true),progress).putBoolean(homeModeKey(HOME_PROGRESS,false),progress);
            snapshot.putBoolean(HOME_FIELD_MODES_MIGRATED,true).apply();
        }
    }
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

    void resetAll(){
        synchronized(HOME_FIELDS_LOCK){settings.edit().clear().apply();}
    }
    void resetHomeDisplay(){
        synchronized(HOME_FIELDS_LOCK){
            SharedPreferences.Editor edit=settings.edit().remove("home").remove(HOME_FIELD_MODES_MIGRATED);
            for(String key:new String[]{"homeColumns","homeShape","homeListDensity","homeCrop","homeShade",
                    "homeBackdrop","homeBackdropColor","homeThumbnailSpacing","homeTitleSp","homeDetailSp",
                    "homeThumbnailTitleLines","homeTitleSpGrid","homeDetailSpGrid","homeTitleSpList","homeDetailSpList"})edit.remove(key);
            for(HomeField field:HomeField.values())removeHomeFieldPreference(edit,field.key);
            removeHomeFieldPreference(edit,HOME_ORDER);
            removeHomeFieldPreference(edit,HOME_PROGRESS);
            edit.apply();
        }
    }
    private static void removeHomeFieldPreference(SharedPreferences.Editor edit,String key){
        edit.remove(key).remove(homeModeKey(key,true)).remove(homeModeKey(key,false));
    }
    public void resetReaderTap(){settings.edit().remove("tapTurn").apply();}
    public void resetReaderDisplay(){settings.edit().remove("viewer").apply();}
    public void resetReaderFit(){settings.edit().remove("fit").apply();}
    public void resetReadingControls(){settings.edit().remove("viewer").remove("fit").remove("tapTurn").apply();}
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

    boolean includeFavorites(){return settings.getBoolean("includeFavorites",false);}
    void setIncludeFavorites(boolean value){settings.edit().putBoolean("includeFavorites",value).apply();}

    List<HomePhotoId> favorites(){
        List<HomePhotoId> result=new java.util.ArrayList<>();
        for(Object value:imageMarks.getAll().values()){
            if(value instanceof String token){
                HomePhotoId photo=HomePhotoId.unpack(token);
                if(photo!=null)result.add(photo);
            }
        }
        return result;
    }

    // Older versions retained only a digest. Resolve it against readable source IDs,
    // leaving offline marks intact until the source is available again.
    java.util.Set<String> legacyMarks(){
        var keys=new java.util.HashSet<String>();
        imageMarks.getAll().forEach((key,value)->{if(Boolean.TRUE.equals(value))keys.add(key);});
        return keys;
    }
    void resolveMark(java.util.Set<String> keys,HomePhotoId photo){
        if(photo==null)return;
        String key=imageKey(photo.source(),photo.id());
        if(keys.remove(key) && imageMarks.contains(key))mark(photo.source(),photo.id(),true);
    }

    public boolean marked(String source,String id){
        return imageMarks.contains(imageKey(source,id));
    }
    public void mark(String source,String id,boolean on){
        String key=imageKey(source,id);
        if(on)imageMarks.edit().putString(key,new HomePhotoId(source,id).packed()).apply();
        else imageMarks.edit().remove(key).apply();
    }
    void markAll(List<HomePhotoId> items,boolean on){
        SharedPreferences.Editor edit=imageMarks.edit();
        for(HomePhotoId item:items){
            String key=imageKey(item.source(),item.id());
            if(on)edit.putString(key,item.packed());
            else edit.remove(key);
        }
        edit.apply();
    }
    void clearMarks(String source,java.util.Collection<String> ids){
        SharedPreferences.Editor edit=imageMarks.edit();
        for(String id:ids)edit.remove(imageKey(source,id));
        edit.apply();
    }
    void moveMark(String source,String oldId,String newId){
        moveMark(source,oldId,source,newId);
    }
    void moveMark(String source,String oldId,String target,String newId){
        if(source.equals(target) && oldId.equals(newId) || !marked(source,oldId))return;
        imageMarks.edit().remove(imageKey(source,oldId)).putString(imageKey(target,newId),new HomePhotoId(target,newId).packed()).apply();
    }

    public int rotation(String sourceKey,String imageId) {
        if (!rememberRotation()) return 0;
        return rotations.getInt(imageKey(sourceKey,imageId),0);
    }
    public void setRotation(String sourceKey,String imageId,int degrees) {
        if (degrees % 90 != 0) throw new IllegalArgumentException("Expected a quarter turn");
        if (!rememberRotation()) return;
        int angle = Math.floorMod(degrees,360);
        String key = imageKey(sourceKey,imageId);
        SharedPreferences.Editor edit=rotations.edit();
        if (angle==0) edit.remove(key);
        else edit.putInt(key,angle);
        edit.apply();
    }

    // Maintenance must include stored angles even while "remember rotation" is switched off.
    // Moving an unrotated image onto a previously used path must also clear that path's angle.
    void moveRotation(String source,String id,String target,String newId){
        if(source.equals(target) && id.equals(newId))return;
        SharedPreferences.Editor edit=rotations.edit();
        transferRotation(edit,imageKey(source,id),imageKey(target,newId));
        edit.apply();
    }

    private void transferRotation(SharedPreferences.Editor edit,String oldKey,String newKey){
        int angle=rotations.getInt(oldKey,0);
        if(angle!=0)edit.remove(oldKey).putInt(newKey,angle);
        else if(rotations.contains(newKey))edit.remove(newKey);
    }

    @FunctionalInterface interface PhotoIds {void forEach(java.util.function.Consumer<String> visit);}

    void moveFolderRotations(String source,String oldPath,String newPath,PhotoIds photos){
        if(oldPath.equals(newPath) || rotations.getAll().isEmpty())return;
        SharedPreferences.Editor edit=rotations.edit();
        photos.forEach(id->{
            String target=newPath+id.substring(oldPath.length());
            transferRotation(edit,imageKey(source,id),imageKey(source,target));
        });
        edit.apply();
    }

    void clearRotations(String source,java.util.Collection<String> ids){
        if(ids.isEmpty())return;
        SharedPreferences.Editor edit=rotations.edit();
        for(String id:ids)edit.remove(imageKey(source,id));
        edit.apply();
    }

    private static String imageKey(String source,String id) {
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
