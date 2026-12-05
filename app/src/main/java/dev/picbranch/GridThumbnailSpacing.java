package dev.picbranch;

import android.graphics.Rect;
import android.view.View;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/** Keeps thumbnail seams and the viewport edges consistent across the two grids. */
final class GridThumbnailSpacing extends RecyclerView.ItemDecoration {
    private ThumbnailSpacing spacing;
    private UiSpacing uiSpacing=UiSpacing.STANDARD;
    private int spanCount,layoutDirection;
    private float configuredDensity;

    void configure(RecyclerView parent,ThumbnailSpacing value){
        int nextSpans=value!=null && parent.getLayoutManager() instanceof GridLayoutManager grid?grid.getSpanCount():0;
        int nextDirection=parent.getLayoutDirection();
        float nextDensity=parent.getResources().getDisplayMetrics().density;
        UiSpacing nextSpacing=UiSpacing.get(parent.getContext());
        if(spacing==value && spanCount==nextSpans && layoutDirection==nextDirection && configuredDensity==nextDensity
                && uiSpacing==nextSpacing)return;
        spacing=value;
        uiSpacing=nextSpacing;
        spanCount=nextSpans;
        layoutDirection=nextDirection;
        configuredDensity=nextDensity;
        if(parent.isComputingLayout())parent.post(parent::invalidateItemDecorations);
        else parent.invalidateItemDecorations();
    }

    @Override public void getItemOffsets(Rect out,View view,RecyclerView parent,RecyclerView.State state){
        out.setEmpty();
        if(spacing==null || !(parent.getLayoutManager() instanceof GridLayoutManager grid) ||
                !(view.getLayoutParams() instanceof GridLayoutManager.LayoutParams cell) || cell.getSpanSize()!=1)return;
        int spans=grid.getSpanCount(),column=cell.getSpanIndex();
        if(spans<2 || column<0 || column>=spans)return;
        int seam=spacing.pixels(parent.getContext(),uiSpacing),edge=spacing.edgePixels(parent.getContext(),uiSpacing);
        // Complementary boundaries keep an odd seam exact with equal GridLayoutManager spans.
        int start=startForColumn(seam,edge,spans,column);
        int end=seam-startForColumn(seam,edge,spans,column+1);
        if(parent.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL)out.set(end,0,start,0);
        else out.set(start,0,end,0);
    }

    static int startForColumn(int seam,int edge,int count,int boundary){
        return edge+(seam-2*edge)*boundary/count;
    }
}
