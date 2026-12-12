package dev.picbranch;

import android.content.res.Configuration;
import android.view.View;

/** Width and action spacing shared by the library and explorer toolbars. */
final class FloatingToolbar {
    static final int RADIUS_DP=16;
    private static final int EXPLORER_SLOTS=10;

    private FloatingToolbar(){}

    static int gutter(View owner,int available,UiSpacing spacing){
        if(available<dp(owner,260))return dp(owner,1);
        int preferred=spacing.px(owner.getContext(),UiSpacing.TOOLBAR_GUTTER_DP);
        // Keep the complete row available before spending width on outer margins.
        return Math.min(preferred,Math.max(dp(owner,2),(available-dp(owner,306))/2));
    }

    static void insetActions(View row,int available,UiSpacing spacing){
        int inset=available>=dp(row,440)?spacing.px(row.getContext(),6)
                :available>=dp(row,350)?dp(row,4):available>=dp(row,260)?dp(row,2):0;
        int start=Math.max(dp(row,1),inset),end=inset;
        if(row.getPaddingStart()!=start || row.getPaddingEnd()!=end)row.setPaddingRelative(start,0,end,0);
    }

    static int searchWidth(int available,int target){
        // Reserve an identical trailing search slot across the library and explorer.
        int share=(available+EXPLORER_SLOTS-1)/EXPLORER_SLOTS;
        return Math.min(available,Math.min(target,Math.max(target/2,share)));
    }

    static int width(View owner,int available,int gutter){
        Configuration configuration=owner.getResources().getConfiguration();
        int width=Math.max(0,available-2*gutter);
        if(configuration.orientation==Configuration.ORIENTATION_LANDSCAPE
                || configuration.smallestScreenWidthDp>=600 || available>=dp(owner,600)){
            // Split windows can be phone-narrow even on a tablet or in landscape.
            int preferred=Math.max(dp(owner,306),Math.round(available*.8f));
            width=Math.min(width,Math.min(dp(owner,560),preferred));
        }
        return width;
    }

    static int gap(int available,int actionsWidth,int gaps,int preferred){
        return gaps==0?0:Math.min(preferred,Math.max(0,available-actionsWidth)/gaps);
    }

    static int span(View action){return action instanceof SegmentedChoice group?group.getChildCount():1;}

    private static int dp(View owner,int value){return Math.round(value*owner.getResources().getDisplayMetrics().density);}
}
