package dev.picbranch;

import android.content.res.Configuration;
import android.view.View;

/** Width and action spacing shared by the library and explorer toolbars. */
final class FloatingToolbar {
    private FloatingToolbar(){}

    static int width(View owner,int available,int gutter){
        Configuration configuration=owner.getResources().getConfiguration();
        int width=Math.max(0,available-2*gutter);
        if(configuration.orientation==Configuration.ORIENTATION_LANDSCAPE
                || configuration.smallestScreenWidthDp>=600 || available>=dp(owner,600)){
            width=Math.min(width,Math.min(dp(owner,560),Math.round(available*.8f)));
        }
        return width;
    }

    static int gap(int available,int target,int slots,int gaps,int preferred){
        return gaps==0?0:Math.min(preferred,Math.max(0,available-target*slots)/gaps);
    }

    static int span(View action){return action instanceof SegmentedChoice group?group.getChildCount():1;}

    private static int dp(View owner,int value){return Math.round(value*owner.getResources().getDisplayMetrics().density);}
}
