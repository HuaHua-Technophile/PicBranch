package dev.picbranch;

/** Shared typography and spacing for album and explorer views. */
enum DisplayDensity {
    COMPACT("紧凑",52,36,2,7,-1),
    STANDARD("标准",60,50,5,10,0),
    ROOMY("宽松",80,64,8,15,2);

    final String label;
    final int rowDp,thumbnailDp,insetDp,labelGapDp,textOffsetSp;

    DisplayDensity(String label,int rowDp,int thumbnailDp,int insetDp,int labelGapDp,int textOffsetSp){
        this.label=label;
        this.rowDp=rowDp;
        this.thumbnailDp=thumbnailDp;
        this.insetDp=insetDp;
        this.labelGapDp=labelGapDp;
        this.textOffsetSp=textOffsetSp;
    }

    int textSp(int standardSp){return standardSp+textOffsetSp;}
    ThumbnailSpacing homeSpacing(){return this==COMPACT?ThumbnailSpacing.NARROW:ThumbnailSpacing.STANDARD;}
    ThumbnailSpacing explorerSpacing(){return this==ROOMY?ThumbnailSpacing.NARROW:ThumbnailSpacing.NONE;}

    static DisplayDensity fromName(String name){
        for(DisplayDensity density:values())if(density.name().equals(name))return density;
        return STANDARD;
    }
}
