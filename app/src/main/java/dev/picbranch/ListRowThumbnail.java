package dev.picbranch;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/** Fills the row height after the square baseline and text have been measured. */
public final class ListRowThumbnail extends FrameLayout {
    public ListRowThumbnail(Context context,int rowCornerDp){
        super(context);
        GradientDrawable surface=new GradientDrawable();
        surface.setColor(Appearance.color(context,R.color.pb_placeholder));
        surface.setCornerRadius(rowCornerDp*getResources().getDisplayMetrics().density);
        setBackground(surface);
        setClipToOutline(true);
    }

    public void fitRow(LinearLayout row,int squareDp){
        int side=Math.round(squareDp*getResources().getDisplayMetrics().density);
        row.setMinimumHeight(side);
        if(getParent()!=row){
            row.addView(this,side,LinearLayout.LayoutParams.MATCH_PARENT);
            return;
        }
        ViewGroup.LayoutParams size=getLayoutParams();
        if(size.width!=side || size.height!=ViewGroup.LayoutParams.MATCH_PARENT){
            size.width=side;
            size.height=ViewGroup.LayoutParams.MATCH_PARENT;
            setLayoutParams(size);
        }
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        // Text or the row minimum establishes the height before LinearLayout's uniform-height pass.
        int height=MeasureSpec.getMode(heightSpec)==MeasureSpec.EXACTLY?heightSpec:
                MeasureSpec.makeMeasureSpec(0,MeasureSpec.EXACTLY);
        super.onMeasure(widthSpec,height);
    }
}
