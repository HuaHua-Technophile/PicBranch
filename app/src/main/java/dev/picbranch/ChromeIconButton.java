package dev.picbranch;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.widget.ImageButton;

/** Consistent optical bounds and feedback for buttons in floating toolbars. */
public final class ChromeIconButton extends ImageButton {
    static final int TARGET_DP=48;
    private boolean pressed;
    private float glyphScale=1f;
    private ValueAnimator motion;

    public ChromeIconButton(Context context,int icon,String label,Runnable action){
        super(context);
        setScaleType(ScaleType.FIT_CENTER);
        setImageResource(icon);
        setContentDescription(label);
        setTooltipText(label);
        setFocusable(true);
        style(false,R.color.pb_text);
        setOnClickListener(v->action.run());
    }

    void style(boolean selected,int color){applyStyle(this,selected,color);}

    void styleSegment(int color){
        Context context=getContext();
        setImageTintList(ColorStateList.valueOf(Appearance.color(context,color)));
        if(getBackground()!=null)setBackground(null);
        setDefaultFocusHighlightEnabled(false);
        int inset=dp(context,12);
        setPadding(inset,inset,inset,inset);
    }

    static void applyStyle(ImageButton button,boolean selected,int color){
        Context context=button.getContext();
        button.setImageTintList(ColorStateList.valueOf(Appearance.color(context,color)));
        GradientDrawable mask=new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(context,10));
        GradientDrawable fill=selected?GlassPane.surface(context,10,GlassPane.Layer.SELECTED):null;
        var ripple=new RippleDrawable(ColorStateList.valueOf(Appearance.color(context,R.color.pb_ripple)),fill,mask);
        button.setBackground(new InsetDrawable(ripple,dp(context,7)));
        int inset=dp(context,12);
        button.setPadding(inset,inset,inset,inset);
    }

    @Override protected void drawableStateChanged(){
        super.drawableStateChanged();
        boolean down=isPressed() && isEnabled();
        if(down==pressed)return;
        pressed=down;
        if(motion!=null)motion.cancel();
        if(!isAttachedToWindow() || !isShown() || !ValueAnimator.areAnimatorsEnabled()){
            glyphScale=1;
            invalidate();
            return;
        }
        motion=ValueAnimator.ofFloat(glyphScale,down?.86f:1f);
        motion.setDuration(down?75:140);
        motion.addUpdateListener(frame->{glyphScale=(float)frame.getAnimatedValue();invalidate();});
        motion.start();
    }

    @Override protected void onDraw(Canvas canvas){
        if(glyphScale==1f){super.onDraw(canvas);return;}
        int saved=canvas.save();
        canvas.scale(glyphScale,glyphScale,getWidth()*.5f,getHeight()*.5f);
        super.onDraw(canvas);
        canvas.restoreToCount(saved);
    }

    @Override protected void onDetachedFromWindow(){
        if(motion!=null){motion.cancel();motion=null;}
        glyphScale=1f;
        pressed=false;
        super.onDetachedFromWindow();
    }

    private static int dp(Context context,int value){return Math.round(value*context.getResources().getDisplayMetrics().density);}
}
