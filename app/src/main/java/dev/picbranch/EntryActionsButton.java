package dev.picbranch;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.widget.ImageButton;

/** Makes the existing per-item actions available in both grid and detail views. */
@SuppressLint("ViewConstructor")
final class EntryActionsButton extends ImageButton {
    private final int targetSize;

    EntryActionsButton(Context context,boolean grid,Runnable open){
        super(context);
        targetSize=dp(grid?36:48);
        setId(R.id.pb_entry_actions);
        setFocusable(true);
        setScaleType(ScaleType.FIT_CENTER);
        setImageResource(R.drawable.ic_explorer_more);
        setImageTintList(ColorStateList.valueOf(grid?Color.WHITE:Appearance.color(context,R.color.pb_secondary)));
        setTooltipText(AppLanguage.text(R.string.pb_action_more));
        GradientDrawable mask=fill(Color.WHITE);
        GradientDrawable background=grid?fill(ThumbnailBadge.BACKGROUND_COLOR):null;
        RippleDrawable ripple=new RippleDrawable(ColorStateList.valueOf(Appearance.color(context,R.color.pb_ripple)),
                background,mask);
        setBackground(grid?new InsetDrawable(ripple,dp(4)):ripple);
        int padding=dp(grid?8:13);
        setPadding(padding,padding,padding,padding);
        setOnClickListener(view->open.run());
    }

    int targetSize(){return targetSize;}

    void label(String name){setContentDescription(AppLanguage.text(R.string.pb_explorer_more_actions,name));}

    private GradientDrawable fill(int color){
        GradientDrawable shape=new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(14));
        return shape;
    }

    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
}
