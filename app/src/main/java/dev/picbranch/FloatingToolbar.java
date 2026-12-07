package dev.picbranch;

import android.content.res.Configuration;
import android.view.View;

/** Width and action spacing shared by the library and explorer toolbars. */
final class FloatingToolbar {
    static final int RADIUS_DP=16;
    private static final int EXPLORER_SLOTS=9;

    private FloatingToolbar(){}

    static int gutter(View owner,int available,UiSpacing spacing){
        return spacing.px(owner.getContext(),available>=dp(owner,380)?15:8);
    }

    static void insetActions(View row,int available,UiSpacing spacing){
        boolean wide=available>=dp(row,380);
        int start=spacing.px(row.getContext(),wide?9:7);
        int end=spacing.px(row.getContext(),wide?6:4);
        if(row.getPaddingStart()!=start || row.getPaddingEnd()!=end)row.setPaddingRelative(start,0,end,0);
    }

    static int searchWidth(int available,int target){
        return Math.min(target,(available+EXPLORER_SLOTS-1)/EXPLORER_SLOTS);
    }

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
