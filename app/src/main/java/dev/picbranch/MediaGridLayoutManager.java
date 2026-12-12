package dev.picbranch;

import android.content.Context;
import androidx.recyclerview.widget.GridLayoutManager;

/** Keeps rows anchored below the toolbar while asynchronously loaded thumbnails resize. */
public final class MediaGridLayoutManager extends GridLayoutManager {
    public MediaGridLayoutManager(Context context,int columns){
        super(context,columns);
    }

    // RecyclerView 1.4.0: GridLayoutManager can pick a row ending exactly at paddingTop.
    // LinearLayoutManager's predictive pass then snaps that row into view, moving the
    // viewport back one row per layout. These grids already have item animations off.
    @Override public boolean supportsPredictiveItemAnimations(){return false;}
}
