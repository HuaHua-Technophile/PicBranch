package dev.picbranch;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** Preferences shared by file-list and thumbnail views across explorer entry points. */
public final class ExplorerDisplay {
    private static final String STORE="explorer-display";
    private static final String FIELDS="fields",TITLE_SIZE="titleSize",DETAIL_SIZE="detailSize",VIDEOS="videos";
    private static final String COLUMNS="thumbnailColumns",DENSITY="listDensity",RATIO="thumbnailRatio";
    static final int TITLE_MIN=12,TITLE_MAX=22,DETAIL_MIN=10,DETAIL_MAX=18;
    private static final int TITLE_DEFAULT=15,DETAIL_DEFAULT=12;

    public enum Field {
        TYPE(1,"文件类型"), EXTENSION(2,"扩展名"), SIZE(4,"文件大小"), MODIFIED(8,"修改时间"),
        TAKEN(16,"拍摄时间"), CREATED(32,"创建时间"), ACCESSED(64,"访问时间"),
        CHANGED(128,"属性更改时间"), LOCATION(256,"所在目录");

        private final int bit;
        private final String label;
        Field(int bit,String label){this.bit=bit;this.label=label;}
        public String label(){return label;}
    }

    enum Density {
        COMPACT("紧凑",52,36,2), STANDARD("标准",60,50,5), ROOMY("宽松",80,64,8);
        final String label;
        final int rowDp,thumbnailDp,insetDp;
        Density(String label,int rowDp,int thumbnailDp,int insetDp){
            this.label=label;this.rowDp=rowDp;this.thumbnailDp=thumbnailDp;this.insetDp=insetDp;
        }
    }

    private static final int DEFAULT_FIELDS=Field.TYPE.bit|Field.SIZE.bit|Field.MODIFIED.bit|Field.LOCATION.bit;
    private final SharedPreferences settings;

    public ExplorerDisplay(Context context){
        settings=context.getApplicationContext().getSharedPreferences(STORE,Context.MODE_PRIVATE);
    }

    public Set<Field> fields(){
        int mask=settings.getInt(FIELDS,DEFAULT_FIELDS);
        EnumSet<Field> fields=EnumSet.noneOf(Field.class);
        for(Field field:Field.values())if((mask&field.bit)!=0)fields.add(field);
        return Collections.unmodifiableSet(fields);
    }

    public int titleSp(){return clamp(settings.getInt(TITLE_SIZE,TITLE_DEFAULT),TITLE_MIN,TITLE_MAX);}
    public int detailSp(){return clamp(settings.getInt(DETAIL_SIZE,DETAIL_DEFAULT),DETAIL_MIN,DETAIL_MAX);}
    public boolean includeVideos(){return settings.getBoolean(VIDEOS,false);}
    int thumbnailColumns(){return clamp(settings.getInt(COLUMNS,3),2,4);}
    ThumbnailRatio thumbnailRatio(){return ThumbnailRatio.fromLabel(settings.getString(RATIO,null));}
    Density density(){
        String stored=settings.getString(DENSITY,Density.STANDARD.name());
        for(Density density:Density.values())if(density.name().equals(stored))return density;
        return Density.STANDARD;
    }

    void save(Set<Field> fields,int titleSp,int detailSp,boolean includeVideos){
        save(fields,titleSp,detailSp,includeVideos,thumbnailColumns(),density());
    }
    void save(Set<Field> fields,int titleSp,int detailSp,boolean includeVideos,int columns,Density density){
        save(fields,titleSp,detailSp,includeVideos,columns,density,thumbnailRatio());
    }
    void save(Set<Field> fields,int titleSp,int detailSp,boolean includeVideos,int columns,Density density,ThumbnailRatio ratio){
        int mask=0;
        for(Field field:fields)mask|=field.bit;
        settings.edit().putInt(FIELDS,mask).putInt(TITLE_SIZE,clamp(titleSp,TITLE_MIN,TITLE_MAX))
                .putInt(DETAIL_SIZE,clamp(detailSp,DETAIL_MIN,DETAIL_MAX)).putBoolean(VIDEOS,includeVideos)
                .putInt(COLUMNS,clamp(columns,2,4)).putString(DENSITY,density.name()).putString(RATIO,ratio.label).apply();
    }

    private static int clamp(int value,int min,int max){return Math.max(min,Math.min(max,value));}
}
