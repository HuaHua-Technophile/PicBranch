package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Preferences shared by file-list and thumbnail views across explorer entry points. */
public final class ExplorerDisplay {
    private static final String STORE="explorer-display";
    private static final String FIELDS="fields",TITLE_SIZE="titleSize",DETAIL_SIZE="detailSize",VIDEOS="videos";
    private static final String COLUMNS="thumbnailColumns",DENSITY="listDensity",RATIO="thumbnailRatio",OVERLAY="thumbnailTextOverlay";
    private static final String SPACING="thumbnailSpacing";
    private static final String FIELD_ORDER="fieldOrder",FILE_NAME="showFileName";
    static final int TITLE_DEFAULT=DisplayTextSize.NAME.defaultSp,DETAIL_DEFAULT=DisplayTextSize.DETAIL.defaultSp,COLUMNS_DEFAULT=3;
    static final boolean VIDEOS_DEFAULT=false,OVERLAY_DEFAULT=true;
    static final ThumbnailSpacing SPACING_DEFAULT=ThumbnailSpacing.NONE;

    public enum Field {
        TYPE(1,"文件类型"), EXTENSION(2,"扩展名"), SIZE(4,"文件大小"), MODIFIED(8,"修改时间"),
        TAKEN(16,"拍摄时间"), CREATED(32,"创建时间"), ACCESSED(64,"访问时间"),
        CHANGED(128,"属性更改时间"), LOCATION(256,"所在目录");

        private final int bit;
        private final String label;
        Field(int bit,String label){this.bit=bit;this.label=label;}
        public String label(){return label;}
    }

    static final Set<Field> DEFAULT_FIELDS=Collections.unmodifiableSet(EnumSet.of(Field.TYPE,Field.SIZE,Field.MODIFIED,Field.LOCATION));
    static final List<Field> DEFAULT_FIELD_ORDER=List.of(Field.TYPE,Field.SIZE,Field.MODIFIED,Field.TAKEN,
            Field.CREATED,Field.ACCESSED,Field.CHANGED,Field.LOCATION);
    private final SharedPreferences settings;

    public ExplorerDisplay(Context context){
        settings=context.getApplicationContext().getSharedPreferences(STORE,Context.MODE_PRIVATE);
    }

    public Set<Field> fields(){
        if(!settings.contains(FIELDS))return DEFAULT_FIELDS;
        int mask=settings.getInt(FIELDS,0);
        EnumSet<Field> fields=EnumSet.noneOf(Field.class);
        for(Field field:Field.values())if((mask&field.bit)!=0)fields.add(field);
        return Collections.unmodifiableSet(fields);
    }

    List<Field> fieldOrder(){return DisplayFieldOrder.decode(DEFAULT_FIELD_ORDER,settings.getString(FIELD_ORDER,""));}

    List<Field> visibleFieldOrder(Set<Field> selected){
        List<Field> order=fieldOrder();
        order.retainAll(selected);
        return order;
    }

    public int titleSp(){return DisplayTextSize.NAME.clamp(settings.getInt(TITLE_SIZE,TITLE_DEFAULT));}
    public int detailSp(){return DisplayTextSize.DETAIL.clamp(settings.getInt(DETAIL_SIZE,DETAIL_DEFAULT));}
    boolean showFileName(){return settings.getBoolean(FILE_NAME,true);}
    public boolean includeVideos(){return settings.getBoolean(VIDEOS,VIDEOS_DEFAULT);}
    boolean thumbnailOverlay(){return settings.getBoolean(OVERLAY,OVERLAY_DEFAULT);}
    int thumbnailColumns(){return clamp(settings.getInt(COLUMNS,COLUMNS_DEFAULT),2,4);}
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
        save(fields,titleSp,detailSp,includeVideos,columns,density,ratio,overlay,spacing,fieldOrder());
    }
    void save(Set<Field> fields,int titleSp,int detailSp,boolean includeVideos,int columns,DisplayDensity density,ThumbnailRatio ratio,
              boolean overlay,ThumbnailSpacing spacing,List<Field> fieldOrder){
        save(fields,titleSp,detailSp,includeVideos,columns,density,ratio,overlay,spacing,fieldOrder,showFileName());
    }
    void save(Set<Field> fields,int titleSp,int detailSp,boolean includeVideos,int columns,DisplayDensity density,ThumbnailRatio ratio,
              boolean overlay,ThumbnailSpacing spacing,List<Field> fieldOrder,boolean showFileName){
        int mask=0;
        for(Field field:fields)mask|=field.bit;
        settings.edit().putInt(FIELDS,mask).putInt(TITLE_SIZE,DisplayTextSize.NAME.clamp(titleSp))
                .putInt(DETAIL_SIZE,DisplayTextSize.DETAIL.clamp(detailSp)).putBoolean(VIDEOS,includeVideos)
                .putInt(COLUMNS,clamp(columns,2,4)).putString(DENSITY,density.name()).putString(RATIO,ratio.label)
                .putBoolean(OVERLAY,overlay).putString(SPACING,spacing==null?null:spacing.name()).putBoolean(FILE_NAME,showFileName)
                .putString(FIELD_ORDER,fieldOrder.equals(DEFAULT_FIELD_ORDER)?null:DisplayFieldOrder.encode(fieldOrder)).apply();
    }

    private static int clamp(int value,int min,int max){return Math.max(min,Math.min(max,value));}
}
