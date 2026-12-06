package dev.picbranch;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.FrameLayout;

/** A fixed-width, match-parent-height thumbnail in a horizontal list row. */
public final class ListRowThumbnail extends FrameLayout {
    public ListRowThumbnail(Context context,int rowCornerDp){
        super(context);
        GradientDrawable surface=new GradientDrawable();
        surface.setColor(Appearance.color(context,R.color.pb_placeholder));
        surface.setCornerRadius(rowCornerDp*getResources().getDisplayMetrics().density);
        setBackground(surface);
        setClipToOutline(true);
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        // Text or the row minimum establishes the height before LinearLayout's uniform-height pass.
        int height=MeasureSpec.getMode(heightSpec)==MeasureSpec.EXACTLY?heightSpec:
                MeasureSpec.makeMeasureSpec(0,MeasureSpec.EXACTLY);
        super.onMeasure(widthSpec,height);
    }
}
