package dev.picbranch.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import dev.picbranch.Appearance;
import dev.picbranch.R;

/** One preview turn between two schematic pages, without touching the reader. */
final class ReaderTransitionPreview extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int background,outline,first,second;
    private ValueAnimator animation;
    private String effect="none";
    private float progress=1;
    private boolean next=true;

    ReaderTransitionPreview(Context context){
        super(context);
        background=Appearance.color(context,R.color.pb_placeholder);
        outline=Appearance.color(context,R.color.pb_divider);
        first=Appearance.color(context,R.color.pb_text);
        second=Appearance.color(context,R.color.pb_accent);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void update(String selected,boolean paged,boolean play){
        stop();
        setVisibility(paged?VISIBLE:GONE);
        effect=selected;
        if(!paged || !play)return;
        next=!next;
        if("none".equals(effect) || !ValueAnimator.areAnimatorsEnabled()){
            invalidate();
            return;
        }
        progress=0;
        animation=ValueAnimator.ofFloat(0,1);
        animation.setInterpolator(new DecelerateInterpolator());
        animation.setDuration(260);
        animation.addUpdateListener(value->{
            progress=(float)value.getAnimatedValue();
            invalidate();
        });
        animation.start();
    }

    private void stop(){
        if(animation!=null){
            animation.cancel();
            animation=null;
        }
        progress=1;
        invalidate();
    }

    @Override protected void onDetachedFromWindow(){
        stop();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        float density=getResources().getDisplayMetrics().density;
        float width=Math.min(getWidth(),104*density),left=(getWidth()-width)/2;
        float height=getHeight()-4*density,top=2*density;
        if(width<=0 || height<=0)return;
        paint.setColor(background);
        canvas.drawRoundRect(left,top,left+width,top+height,4*density,4*density,paint);
        int saved=canvas.save();
        canvas.clipRect(left,top,left+width,top+height);
        if(progress>=1)drawPage(canvas,left,top,width,height,1,next,255);
        else if("fade".equals(effect)){
            drawPage(canvas,left,top,width,height,1,next,255);
            drawPage(canvas,left,top,width,height,1,!next,Math.round(255*(1-progress)));
        }else{
            float outgoing="flip".equals(effect)?(float)Math.cos(progress*Math.toRadians(85)):1;
            float incoming="flip".equals(effect)?(float)Math.cos((1-progress)*Math.toRadians(85)):1;
            drawPage(canvas,left-progress*width,top,width,height,outgoing,!next,255);
            drawPage(canvas,left+(1-progress)*width,top,width,height,incoming,next,255);
        }
        canvas.restoreToCount(saved);
        paint.setColor(outline);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(density);
        canvas.drawRoundRect(left,top,left+width,top+height,4*density,4*density,paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private void drawPage(Canvas canvas,float left,float top,float w,float h,float scale,boolean secondPage,int alpha){
        int saved=canvas.save();
        canvas.scale(scale,1,left+w/2,top+h/2);
        paint.setColor(secondPage?second:first);
        paint.setAlpha(alpha);
        if(secondPage){
            canvas.drawCircle(left+.58f*w,top+h/2,h/4,paint);
            paint.setAlpha(alpha/2);
            canvas.drawRect(left+.18f*w,top+h*.76f,left+.38f*w,top+h*.83f,paint);
        }else{
            canvas.drawRect(left+w*.24f,top+h*.25f,left+w*.55f,top+h*.68f,paint);
            paint.setAlpha(alpha/2);
            canvas.drawCircle(left+w*.72f,top+h*.33f,h*.12f,paint);
        }
        canvas.restoreToCount(saved);
    }
}
