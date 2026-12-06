package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.Layout;
import android.text.TextPaint;
import android.widget.TextView;

/** Draws a contrast outline around the same layout used for the caption's fill. */
class ExplorerText extends TextView {
    private static final int OUTLINE_COLOR=0xe8000000;
    private float outlineEdgeDp;

    ExplorerText(Context context){super(context);}

    final void outline(float edgeDp){
        if(outlineEdgeDp==edgeDp)return;
        outlineEdgeDp=edgeDp;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas){
        Layout layout=getLayout();
        if(outlineEdgeDp>0 && layout!=null){
            int saved=canvas.save();
            canvas.translate(getCompoundPaddingLeft(),getTotalPaddingTop());
            drawOutline(canvas,layout);
            canvas.restoreToCount(saved);
        }
        super.onDraw(canvas);
    }

    final void drawOutline(Canvas canvas,Layout layout){
        if(outlineEdgeDp<=0)return;
        TextPaint paint=layout.getPaint();
        Paint.Style style=paint.getStyle();
        Paint.Join join=paint.getStrokeJoin();
        float width=paint.getStrokeWidth();
        int color=paint.getColor();
        float density=getResources().getDisplayMetrics().density;
        float scale=Math.min(1f,paint.getTextSize()/(12f*density));
        try{
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(2f*outlineEdgeDp*density*scale);
            paint.setColor(OUTLINE_COLOR);
            layout.draw(canvas);
        }finally{
            paint.setStyle(style);
            paint.setStrokeJoin(join);
            paint.setStrokeWidth(width);
            paint.setColor(color);
        }
    }
}
