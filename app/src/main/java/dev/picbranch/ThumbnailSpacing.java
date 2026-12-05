package dev.picbranch;

import android.content.Context;

enum ThumbnailSpacing {
    NONE("无（1 px）",0,0), EXTRA_NARROW("极窄",2,4), NARROW("较窄",4,6), STANDARD("标准",8,9);

    final String label;
    final int gapDp,cornerDp;

    ThumbnailSpacing(String label,int gapDp,int cornerDp){
        this.label=label;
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
