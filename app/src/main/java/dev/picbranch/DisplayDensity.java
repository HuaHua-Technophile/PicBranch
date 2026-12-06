package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

/** Shared typography and spacing for album and explorer views. */
enum DisplayDensity {
    COMPACT(R.string.pb_settings_compact,54,2,7,-1),
    STANDARD(R.string.pb_settings_standard,64,5,10,0),
    ROOMY(R.string.pb_settings_roomy,80,8,15,2);

    final int labelId;
    String label(){return text(labelId);}
    final int squareDp,insetDp,labelGapDp,textOffsetSp;

    DisplayDensity(int labelId,int squareDp,int insetDp,int labelGapDp,int textOffsetSp){
        this.labelId=labelId;
        this.squareDp=squareDp;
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
