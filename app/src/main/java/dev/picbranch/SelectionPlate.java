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
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.PathInterpolator;
import androidx.core.graphics.ColorUtils;

/** Draws a group's single selected surface behind its options. */
public final class SelectionPlate {
    static final int DURATION_MS=220;
    private static final PathInterpolator MOTION=new PathInterpolator(.22f,.72f,.24f,1f);
    private final ViewGroup host;
    private final int horizontalInset,verticalInset,radius,stroke;
    private final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final LinearGradient gradient;
    private final Matrix gradientTransform=new Matrix();
    private final float[] gradientValues={1,0,0,0,1,0,0,0,1};
    private final Path border=new Path();
    private final RectF bounds=new RectF(),destination=new RectF(),painted=new RectF(),inner=new RectF();
    private float corner;
    private ValueAnimator animation;

    public SelectionPlate(ViewGroup host,int insetDp,int radiusDp){this(host,insetDp,insetDp,radiusDp);}

    SelectionPlate(ViewGroup host,int horizontalInsetDp,int verticalInsetDp,int radiusDp){
        this.host=host;
        Context context=host.getContext();
        horizontalInset=dp(context,horizontalInsetDp);
        verticalInset=dp(context,verticalInsetDp);
        radius=dp(context,radiusDp);
        stroke=dp(context,2);
        int[] colors=GlassPane.surface(context,radiusDp,GlassPane.Layer.SELECTED).getColors();
        gradient=new LinearGradient(0,0,1,0,colors,null,Shader.TileMode.CLAMP);
        fill.setShader(gradient);
        rim.setColor(ColorUtils.setAlphaComponent(Appearance.color(context,R.color.pb_accent),216));
    }

    public void layout(View selected){select(selected,animation!=null);}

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
        float insetX=Math.min(horizontalInset,selected.getWidth()*.25f);
        float insetY=Math.min(verticalInset,selected.getHeight()*.25f);
        var next=new RectF(selected.getLeft()+insetX,selected.getTop()+insetY,
                selected.getRight()-insetX,selected.getBottom()-insetY);
        if(next.equals(destination))return;
        destination.set(next);
        cancelMotion();
        if(!animate || !host.isAttachedToWindow() || !host.isShown() || !ValueAnimator.areAnimatorsEnabled() || bounds.isEmpty()){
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

    public void draw(Canvas canvas){
        if(bounds.isEmpty())return;
        if(!bounds.equals(painted))updatePaintedShape();
        canvas.drawRoundRect(painted,corner,corner,fill);
        canvas.drawPath(border,rim);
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
        corner=Math.min(radius,Math.min(width,height)*.5f);
        // Fill to the outer contour and draw the rim inside it. A GradientDrawable stroke
        // insets its fill by half the stroke width and exposes unfilled pixels around it.
        border.rewind();
        border.setFillType(Path.FillType.EVEN_ODD);
        border.addRoundRect(bounds,corner,corner,Path.Direction.CW);
        inner.set(bounds);
        inner.inset(stroke,stroke);
        if(!inner.isEmpty()){
            float innerCorner=Math.max(0,corner-stroke);
            border.addRoundRect(inner,innerCorner,innerCorner,Path.Direction.CW);
        }
    }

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
