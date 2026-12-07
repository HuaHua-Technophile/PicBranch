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
    private int slotWidth;
    private float glyphScale=1f;
    private float glyphWidthScale=1f;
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

    void fitSlot(int width){
        if(slotWidth==width)return;
        slotWidth=width;
        iconPadding();
    }

    void compensateSlotScale(float scale){
        int width=getWidth();
        float next=1;
        if(scale>0 && scale!=1 && width>0){
            int opticalWidth=dp(getContext(),24);
            next=Math.min(opticalWidth,width*scale)/(Math.min(opticalWidth,width)*scale);
        }
        if(glyphWidthScale==next)return;
        glyphWidthScale=next;
        invalidate();
    }

    private void iconPadding(){
        int inset=dp(getContext(),12);
        int side=slotWidth>0?Math.min(inset,Math.max(0,(slotWidth-dp(getContext(),24))/2)):inset;
        if(getPaddingLeft()!=side || getPaddingTop()!=inset || getPaddingRight()!=side || getPaddingBottom()!=inset)
            setPadding(side,inset,side,inset);
    }

    void styleSegment(int color){
        segmentTint(Appearance.color(getContext(),color));
        if(getBackground()!=null)setBackground(null);
        setDefaultFocusHighlightEnabled(false);
        iconPadding();
    }

    void segmentTint(int color){
        ColorStateList tint=getImageTintList();
        if(tint==null || tint.getDefaultColor()!=color)setImageTintList(ColorStateList.valueOf(color));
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
        if(button instanceof ChromeIconButton chrome)chrome.iconPadding();
        else{
            int inset=dp(context,12);
            button.setPadding(inset,inset,inset,inset);
        }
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
        if(glyphScale==1f && glyphWidthScale==1f){super.onDraw(canvas);return;}
        int saved=canvas.save();
        canvas.scale(glyphScale*glyphWidthScale,glyphScale,getWidth()*.5f,getHeight()*.5f);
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
