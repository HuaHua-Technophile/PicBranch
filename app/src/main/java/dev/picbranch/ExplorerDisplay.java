package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Explorer view preferences, with independent field choices and ordering for each mode. */
public final class ExplorerDisplay {
    private static final String STORE="explorer-display";
    private static final String FIELDS="fields",TITLE_SIZE="titleSize",DETAIL_SIZE="detailSize",VIDEOS="videos";
    private static final String COLUMNS="thumbnailColumns",DENSITY="listDensity",RATIO="thumbnailRatio",OVERLAY="thumbnailTextOverlay";
    private static final String SPACING="thumbnailSpacing",FOLDER_MARKER="folderMarker";
    private static final String FIELD_ORDER="fieldOrder",FILE_NAME="showFileName";
    private static final String THUMBNAIL_TITLE_LINES="thumbnailTitleLines";
    static final int TITLE_DEFAULT=DisplayTextSize.NAME.defaultSp,DETAIL_DEFAULT=DisplayTextSize.DETAIL.defaultSp,COLUMNS_DEFAULT=3;
    static final boolean VIDEOS_DEFAULT=false,OVERLAY_DEFAULT=true;
    static final ThumbnailSpacing SPACING_DEFAULT=ThumbnailSpacing.NONE;

    enum FolderMarker {
        ICON(R.string.pb_explorer_folder_marker_icon), TEXT(R.string.pb_explorer_folder_marker_text);

        private final int labelId;
        FolderMarker(int labelId){this.labelId=labelId;}
        String label(){return AppLanguage.text(labelId);}
        static FolderMarker fromName(String name){return TEXT.name().equals(name)?TEXT:ICON;}
    }

    public enum Field {
        EXTENSION(2,R.string.pb_file_extension), SIZE(4,R.string.pb_file_size_full), MODIFIED(8,R.string.pb_file_modified_time),
        TAKEN(16,R.string.pb_file_taken_time), CREATED(32,R.string.pb_file_created_time), ACCESSED(64,R.string.pb_file_accessed_time),
        CHANGED(128,R.string.pb_file_attributes_changed), LOCATION(256,R.string.pb_file_location), NAME(0,R.string.pb_file_name);

        private final int bit;
        private final int labelRes;
        Field(int bit,int labelRes){this.bit=bit;this.labelRes=labelRes;}
        public int labelId(){return labelRes;}
        public String label(){return AppLanguage.text(labelRes);}
    }

    static final Set<Field> DEFAULT_FIELDS=Collections.unmodifiableSet(EnumSet.of(Field.SIZE,Field.MODIFIED,Field.LOCATION,Field.NAME));
    static final List<Field> DEFAULT_FIELD_ORDER=List.of(Field.SIZE,Field.MODIFIED,Field.TAKEN,
            Field.CREATED,Field.ACCESSED,Field.CHANGED,Field.LOCATION,Field.NAME);
    static final FieldLayout DEFAULT_FIELD_LAYOUT=new FieldLayout(DEFAULT_FIELDS,DEFAULT_FIELD_ORDER);

    record FieldLayout(Set<Field> selected,List<Field> order){
        FieldLayout {
            var copy=EnumSet.noneOf(Field.class);
            copy.addAll(selected);
            selected=Collections.unmodifiableSet(copy);
            order=List.copyOf(order);
        }

        List<Field> visibleOrder(){
            var visible=new ArrayList<>(order);
            visible.removeIf(field->field!=Field.NAME && !selected.contains(field));
            return visible;
        }
    }

    private final SharedPreferences settings;

    public ExplorerDisplay(Context context){
        settings=context.getApplicationContext().getSharedPreferences(STORE,Context.MODE_PRIVATE);
    }

    void listen(SharedPreferences.OnSharedPreferenceChangeListener listener){settings.registerOnSharedPreferenceChangeListener(listener);}
    void unlisten(SharedPreferences.OnSharedPreferenceChangeListener listener){settings.unregisterOnSharedPreferenceChangeListener(listener);}

    FieldLayout fieldLayout(boolean grid){
        String suffix=fieldSuffix(grid);
        // Old installations had one shared field profile. Either new profile can start from it.
        if(!settings.contains(FIELDS+suffix))suffix="";
        String key=FIELDS+suffix;
        int mask=settings.getInt(key,0);
        EnumSet<Field> fields=settings.contains(key)?EnumSet.noneOf(Field.class):EnumSet.copyOf(DEFAULT_FIELDS);
        for(Field field:Field.values())if((mask&field.bit)!=0)fields.add(field);
        if(settings.getBoolean(FILE_NAME+suffix,true))fields.add(Field.NAME);else fields.remove(Field.NAME);
        return new FieldLayout(fields,DisplayFieldOrder.decode(DEFAULT_FIELD_ORDER,settings.getString(FIELD_ORDER+suffix,"")));
    }

    public Set<Field> fields(boolean grid){return fieldLayout(grid).selected();}
    List<Field> fieldOrder(boolean grid){return fieldLayout(grid).order();}
    List<Field> visibleFieldOrder(boolean grid){return fieldLayout(grid).visibleOrder();}

    private static String fieldSuffix(boolean grid){
        return grid?"Grid":"List";
    }

    DisplayFonts fonts(){return DisplayFonts.read(settings,TITLE_SIZE,DETAIL_SIZE);}
    public int titleSp(){return fonts().list().title();}
    public int detailSp(){return fonts().list().detail();}
    public boolean includeVideos(){return settings.getBoolean(VIDEOS,VIDEOS_DEFAULT);}
    boolean thumbnailShade(){return settings.getBoolean("thumbnailShade",Prefs.THUMBNAIL_SHADE_DEFAULT);}
    void setThumbnailShade(boolean enabled){settings.edit().putBoolean("thumbnailShade",enabled).apply();}
    boolean thumbnailOverlay(){return settings.getBoolean(OVERLAY,OVERLAY_DEFAULT);}
    FolderMarker folderMarker(){return FolderMarker.fromName(settings.getString(FOLDER_MARKER,null));}
    int thumbnailTitleLines(){
        return ThumbnailTitle.clampLines(settings.getInt(THUMBNAIL_TITLE_LINES,ThumbnailTitle.DEFAULT_LINES));
    }
    int thumbnailColumns(){return clamp(settings.getInt(COLUMNS,COLUMNS_DEFAULT),2,4);}
    void setThumbnailColumns(int columns){settings.edit().putInt(COLUMNS,clamp(columns,2,4)).apply();}
    ThumbnailRatio thumbnailRatio(){return ThumbnailRatio.fromLabel(settings.getString(RATIO,null));}
    DisplayDensity density(){return DisplayDensity.fromName(settings.getString(DENSITY,null));}
    ThumbnailSpacing savedSpacing(){return ThumbnailSpacing.saved(settings.getString(SPACING,null));}
    ThumbnailSpacing thumbnailSpacing(){
        ThumbnailSpacing spacing=savedSpacing();
        return spacing==null?SPACING_DEFAULT:spacing;
    }
    static int thumbnailTextSp(int base){return Math.max(9,base-2);}
    void reset(){settings.edit().clear().apply();}

    void save(Set<Field> fields,int titleSp,int detailSp,boolean includeVideos){
        save(fields,titleSp,detailSp,includeVideos,thumbnailColumns(),density());
    }
    void save(Set<Field> fields,int titleSp,int detailSp,boolean includeVideos,int columns,DisplayDensity density){
        save(fields,titleSp,detailSp,includeVideos,columns,density,thumbnailRatio());
    }
    void save(Set<Field> fields,int titleSp,int detailSp,boolean includeVideos,int columns,DisplayDensity density,ThumbnailRatio ratio){
        save(fields,titleSp,detailSp,includeVideos,columns,density,ratio,thumbnailOverlay());
    }
    void save(Set<Field> fields,int titleSp,int detailSp,boolean includeVideos,int columns,DisplayDensity density,ThumbnailRatio ratio,
              boolean overlay){
        save(fields,titleSp,detailSp,includeVideos,columns,density,ratio,overlay,savedSpacing());
    }
    void save(Set<Field> fields,int titleSp,int detailSp,boolean includeVideos,int columns,DisplayDensity density,ThumbnailRatio ratio,
              boolean overlay,ThumbnailSpacing spacing){
        save(fields,titleSp,detailSp,includeVideos,columns,density,ratio,overlay,spacing,fieldOrder(true));
    }
    void save(Set<Field> fields,int titleSp,int detailSp,boolean includeVideos,int columns,DisplayDensity density,ThumbnailRatio ratio,
              boolean overlay,ThumbnailSpacing spacing,List<Field> fieldOrder){
        save(fields,titleSp,detailSp,includeVideos,columns,density,ratio,overlay,spacing,fieldOrder,thumbnailTitleLines());
    }
    void save(Set<Field> fields,int titleSp,int detailSp,boolean includeVideos,int columns,DisplayDensity density,ThumbnailRatio ratio,
              boolean overlay,ThumbnailSpacing spacing,List<Field> fieldOrder,int titleLines){
        var size=new DisplayFonts.Size(titleSp,detailSp);
        save(fields,new DisplayFonts(size,size),includeVideos,columns,density,ratio,overlay,spacing,fieldOrder,titleLines);
    }
    void save(Set<Field> fields,DisplayFonts fonts,boolean includeVideos,int columns,DisplayDensity density,ThumbnailRatio ratio,
              boolean overlay,ThumbnailSpacing spacing,List<Field> fieldOrder,int titleLines){
        var layout=new FieldLayout(fields,fieldOrder);
        save(layout,layout,fonts,includeVideos,columns,density,ratio,overlay,spacing,titleLines);
    }

    void save(FieldLayout thumbnails,FieldLayout details,DisplayFonts fonts,boolean includeVideos,int columns,
              DisplayDensity density,ThumbnailRatio ratio,boolean overlay,ThumbnailSpacing spacing,int titleLines){
        save(thumbnails,details,fonts,includeVideos,columns,density,ratio,overlay,spacing,titleLines,null);
    }

    void save(FieldLayout thumbnails,FieldLayout details,DisplayFonts fonts,boolean includeVideos,int columns,
              DisplayDensity density,ThumbnailRatio ratio,boolean overlay,ThumbnailSpacing spacing,int titleLines,
              FolderMarker folderMarker){
        save(thumbnails,details,fonts,includeVideos,columns,density,ratio,overlay,spacing,titleLines,folderMarker,thumbnailShade());
    }

    void save(FieldLayout thumbnails,FieldLayout details,DisplayFonts fonts,boolean includeVideos,int columns,
              DisplayDensity density,ThumbnailRatio ratio,boolean overlay,ThumbnailSpacing spacing,int titleLines,
              FolderMarker folderMarker,boolean shade){
        SharedPreferences.Editor editor=fonts.write(settings.edit(),TITLE_SIZE,DETAIL_SIZE).putBoolean(VIDEOS,includeVideos)
                .putInt(COLUMNS,clamp(columns,2,4)).putString(DENSITY,density.name()).putString(RATIO,ratio.label)
                .putBoolean(OVERLAY,overlay).putBoolean("thumbnailShade",shade).putString(SPACING,spacing==null?null:spacing.name())
                .putInt(THUMBNAIL_TITLE_LINES,ThumbnailTitle.clampLines(titleLines));
        if(folderMarker!=null)editor.putString(FOLDER_MARKER,folderMarker.name());
        writeFieldLayout(editor,true,thumbnails);
        writeFieldLayout(editor,false,details);
        editor.apply();
    }

    private static void writeFieldLayout(SharedPreferences.Editor editor,boolean grid,FieldLayout layout){
        String suffix=fieldSuffix(grid);
        int mask=0;
        for(Field field:layout.selected())mask|=field.bit;
        editor.putInt(FIELDS+suffix,mask).putBoolean(FILE_NAME+suffix,layout.selected().contains(Field.NAME))
                .putString(FIELD_ORDER+suffix,layout.order().equals(DEFAULT_FIELD_ORDER)?null:DisplayFieldOrder.encode(layout.order()));
    }

    private static int clamp(int value,int min,int max){return Math.max(min,Math.min(max,value));}
}
