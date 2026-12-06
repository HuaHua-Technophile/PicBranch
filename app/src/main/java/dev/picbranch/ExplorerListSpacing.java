package dev.picbranch;

import android.content.Context;
import android.graphics.Rect;
import android.view.View;
import androidx.recyclerview.widget.RecyclerView;

/** Separates complete rows in the explorer's detailed view. */
final class ExplorerListSpacing extends RecyclerView.ItemDecoration {
    private int gap;

    static int pixels(Context context,UiSpacing spacing,DisplayDensity density){
        int gapDp=switch(density){
            case COMPACT -> 3;
            case STANDARD -> 6;
            case ROOMY -> 9;
        };
        return spacing.px(context,gapDp);
    }

    void configure(RecyclerView parent,UiSpacing spacing,DisplayDensity density){
        int nextGap=density==null?0:pixels(parent.getContext(),spacing,density);
        if(gap==nextGap)return;
        gap=nextGap;
        if(parent.isComputingLayout())parent.post(parent::invalidateItemDecorations);
        else parent.invalidateItemDecorations();
    }

    @Override public void getItemOffsets(Rect out,View view,RecyclerView parent,RecyclerView.State state){
        // The first row and removed or unbound holders have no preceding row.
        out.set(0,parent.getChildAdapterPosition(view)>0?gap:0,0,0);
    }
}
