package dev.picbranch;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import androidx.core.graphics.ColorUtils;

/** Draws a group's single selected surface behind its options. */
public final class SelectionPlate {
    static final int DURATION_MS=220;
    private static final PathInterpolator MOTION=new PathInterpolator(.22f,.72f,.24f,1f);
    private final ViewGroup host;
    private final int horizontalInset,verticalInset,radius;
    private final float stroke;
    private final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint feedback=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint focus=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outsideMask=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final LinearGradient gradient;
    private final Matrix gradientTransform=new Matrix();
    private final float[] gradientValues={1,0,0,0,1,0,0,0,1};
    private final Path border=new Path(),outside=new Path();
    private final RectF bounds=new RectF(),destination=new RectF(),painted=new RectF();
    private final RectF layerBounds=new RectF(),inner=new RectF(),optionBounds=new RectF();
    private final RectF handoffEnd=new RectF();
    private ValueAnimator animation;

    public SelectionPlate(ViewGroup host,int insetDp,int radiusDp){this(host,insetDp,insetDp,radiusDp);}

    SelectionPlate(ViewGroup host,int horizontalInsetDp,int verticalInsetDp,int radiusDp){
        this(host,dp(host.getContext(),horizontalInsetDp),dp(host.getContext(),verticalInsetDp),
                dp(host.getContext(),radiusDp),2*host.getResources().getDisplayMetrics().density);
    }

    static SelectionPlate insideTrack(ViewGroup host,int trackSide,int trackTop,int radiusDp,int gapDp){
        Context context=host.getContext();
        int gap=dp(context,gapDp);
        return new SelectionPlate(host,trackSide+gap,trackTop+gap,dp(context,radiusDp)-gap,
                context.getResources().getDisplayMetrics().density);
    }

    private SelectionPlate(ViewGroup host,int horizontalInset,int verticalInset,int radius,float stroke){
        this.host=host;
        Context context=host.getContext();
        this.horizontalInset=horizontalInset;
        this.verticalInset=verticalInset;
        this.radius=radius;
        this.stroke=stroke;
        int[] colors=GlassPane.surface(context,0,GlassPane.Layer.SELECTED).getColors();
        gradient=new LinearGradient(0,0,1,0,colors,null,Shader.TileMode.CLAMP);
        fill.setShader(gradient);
        rim.setColor(ColorUtils.setAlphaComponent(Appearance.color(context,R.color.pb_accent),216));
        feedback.setColor(Appearance.color(context,R.color.pb_ripple));
        focus.setColor(Appearance.color(context,R.color.pb_secondary));
        focus.setStyle(Paint.Style.STROKE);
        focus.setStrokeWidth(stroke);
        outsideMask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
    }

    public void layout(View selected){select(selected,animation!=null);}

    float position(View first,View last,int selected){
        if(bounds.isEmpty())return selected;
        outline(first,optionBounds);
        outline(last,handoffEnd);
        float start=optionBounds.centerX(),end=handoffEnd.centerX();
        return start==end?selected:Math.max(0,Math.min(1,(bounds.centerX()-start)/(end-start)));
    }

    void handoff(View first,View last,float position,View selected,float progress){
        cancelMotion();
        outline(first,optionBounds);
        outline(last,handoffEnd);
        optionBounds.set(mix(optionBounds.left,handoffEnd.left,position),mix(optionBounds.top,handoffEnd.top,position),
                mix(optionBounds.right,handoffEnd.right,position),mix(optionBounds.bottom,handoffEnd.bottom,position));
        outline(selected,destination);
        bounds.set(mix(optionBounds.left,destination.left,progress),mix(optionBounds.top,destination.top,progress),
                mix(optionBounds.right,destination.right,progress),mix(optionBounds.bottom,destination.bottom,progress));
        host.invalidate();
    }

    public void select(View selected,boolean animate){
        if(selected==null || selected.getParent()!=host || selected.getVisibility()!=View.VISIBLE){
            if(bounds.isEmpty() && destination.isEmpty())return;
            cancelMotion();
            destination.setEmpty();
            bounds.setEmpty();
            host.invalidate();
            return;
        }
        if(selected.getWidth()==0 || selected.getHeight()==0)return;
        var next=new RectF();
        outline(selected,next);
        boolean move=animate && host.isAttachedToWindow() && host.isShown() && ValueAnimator.areAnimatorsEnabled() && !bounds.isEmpty();
        if(next.equals(destination) && (animation==null || move))return;
        destination.set(next);
        cancelMotion();
        if(!move){
            bounds.set(destination);
            host.invalidate();
            return;
        }
        var from=new RectF(bounds);
        ValueAnimator motion=ValueAnimator.ofFloat(0f,1f);
        animation=motion;
        motion.setDuration(DURATION_MS);
        motion.setInterpolator(MOTION);
        motion.addUpdateListener(frame->{
            float fraction=(float)frame.getAnimatedValue();
            bounds.set(mix(from.left,next.left,fraction),mix(from.top,next.top,fraction),
                    mix(from.right,next.right,fraction),mix(from.bottom,next.bottom,fraction));
            host.invalidate();
        });
        motion.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator ended){
                if(animation==ended){
                    animation=null;
                    bounds.set(destination);
                    host.invalidate();
                }
            }
        });
        motion.start();
    }

    public void draw(Canvas canvas){draw(canvas,false);}

    Drawable rippleBackground(){
        return new InsetDrawable(Appearance.optionRipple(host.getContext(),radius,null),
                horizontalInset,verticalInset,horizontalInset,verticalInset);
    }

    void drawFocus(Canvas canvas,View option){
        outline(option,optionBounds);
        float corner=Math.max(0,corner(optionBounds)-stroke*.5f);
        optionBounds.inset(stroke*.5f,stroke*.5f);
        if(!optionBounds.isEmpty())canvas.drawRoundRect(optionBounds,corner,corner,focus);
    }

    void draw(Canvas canvas,boolean pressedOrFocused){
        if(bounds.isEmpty())return;
        if(!bounds.equals(painted))updatePaintedShape();
        int saved=canvas.saveLayer(layerBounds,null);
        try{
            canvas.drawRect(layerBounds,fill);
            if(pressedOrFocused)canvas.drawRect(layerBounds,feedback);
            canvas.drawPath(border,rim);
            canvas.drawPath(outside,outsideMask);
        }finally{canvas.restoreToCount(saved);}
    }

    private void updatePaintedShape(){
        painted.set(bounds);
        float width=bounds.width(),height=bounds.height();
        // Project the gradient along the same diagonal for either a moving or stationary plate.
        gradientValues[0]=width;
        gradientValues[1]=-height;
        gradientValues[2]=bounds.left;
        gradientValues[3]=height;
        gradientValues[4]=width;
        gradientValues[5]=bounds.top;
        gradientTransform.setValues(gradientValues);
        gradient.setLocalMatrix(gradientTransform);
        float corner=corner(bounds);
        // Rasterize the outer contour once, after blending the fill, feedback and rim.
        // Extending the paints past that contour avoids independent AA coverage on its edge.
        layerBounds.set(bounds);
        layerBounds.inset(-1,-1);
        border.rewind();
        border.setFillType(Path.FillType.EVEN_ODD);
        border.addRect(layerBounds,Path.Direction.CW);
        inner.set(bounds);
        inner.inset(stroke,stroke);
        if(!inner.isEmpty()){
            float innerCorner=Math.max(0,corner-stroke);
            border.addRoundRect(inner,innerCorner,innerCorner,Path.Direction.CW);
        }
        outside.rewind();
        outside.setFillType(Path.FillType.INVERSE_WINDING);
        outside.addRoundRect(bounds,corner,corner,Path.Direction.CW);
    }

    private void outline(View option,RectF out){
        float insetX=Math.min(horizontalInset,option.getWidth()*.25f);
        float insetY=Math.min(verticalInset,option.getHeight()*.25f);
        out.set(option.getLeft()+insetX,option.getTop()+insetY,
                option.getRight()-insetX,option.getBottom()-insetY);
    }

    private float corner(RectF rect){return Math.min(radius,Math.min(rect.width(),rect.height())*.5f);}

    public void detach(){
        cancelMotion();
        bounds.set(destination);
    }

    private void cancelMotion(){
        ValueAnimator previous=animation;
        animation=null;
        if(previous!=null)previous.cancel();
    }

    private static int dp(Context context,int size){return Math.round(size*context.getResources().getDisplayMetrics().density);}
    private static float mix(float from,float to,float fraction){return from+(to-from)*fraction;}
}
