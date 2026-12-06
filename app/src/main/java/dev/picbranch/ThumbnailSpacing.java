package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;

enum ThumbnailSpacing {
    NONE(R.string.pb_settings_spacing_none,0,0), EXTRA_NARROW(R.string.pb_settings_spacing_extra_narrow,2,4), NARROW(R.string.pb_settings_spacing_narrow,4,6), STANDARD(R.string.pb_settings_standard,8,9);

    final int labelId;
    String label(){return text(labelId);}
    final int gapDp,cornerDp;

    ThumbnailSpacing(int labelId,int gapDp,int cornerDp){
        this.labelId=labelId;
        this.gapDp=gapDp;
        this.cornerDp=cornerDp;
    }

    int pixels(float density){return gapDp==0?1:Math.max(1,Math.round(gapDp*density));}
    int edgePixels(float density){return this==NONE?0:pixels(density);}

    int pixels(Context context,UiSpacing spacing){return this==NONE?1:Math.max(1,spacing.px(context,gapDp));}
    int edgePixels(Context context,UiSpacing spacing){return this==NONE?0:pixels(context,spacing);}

    static ThumbnailSpacing saved(String name){
        for(ThumbnailSpacing spacing:values())if(spacing.name().equals(name))return spacing;
        return null;
    }
}
