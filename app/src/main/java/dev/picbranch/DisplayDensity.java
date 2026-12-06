package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

/** Shared typography and spacing for album and explorer views. */
enum DisplayDensity {
    COMPACT(R.string.pb_settings_compact,52,36,2,7,-1),
    STANDARD(R.string.pb_settings_standard,60,50,5,10,0),
    ROOMY(R.string.pb_settings_roomy,80,64,8,15,2);

    final int labelId;
    String label(){return text(labelId);}
    final int rowDp,thumbnailDp,insetDp,labelGapDp,textOffsetSp;

    DisplayDensity(int labelId,int rowDp,int thumbnailDp,int insetDp,int labelGapDp,int textOffsetSp){
        this.labelId=labelId;
        this.rowDp=rowDp;
        this.thumbnailDp=thumbnailDp;
        this.insetDp=insetDp;
        this.labelGapDp=labelGapDp;
        this.textOffsetSp=textOffsetSp;
    }

    int textSp(int standardSp){return standardSp+textOffsetSp;}

    static DisplayDensity fromName(String name){
        for(DisplayDensity density:values())if(density.name().equals(name))return density;
        return STANDARD;
    }
}
