package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.text.Layout;
import android.widget.TextView;

/** Fades the end of the last visible line when a thumbnail title overflows. */
final class ThumbnailTitle extends TextView {
    static final int DEFAULT_LINES=1,MAX_LINES=3;
    private final Paint mask=new Paint();
    private float gradientStart,gradientEnd;

    ThumbnailTitle(Context context){
        super(context);
        setEllipsize(null);
        setMaxLines(DEFAULT_LINES);
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
    }

    static int clampLines(int lines){return Math.max(DEFAULT_LINES,Math.min(MAX_LINES,lines));}

    void setTitleLines(int lines){
        int limit=clampLines(lines);
        if(getMaxLines()!=limit)setMaxLines(limit);
    }

    @Override protected void onDraw(Canvas canvas){
        Layout layout=getLayout();
        if(layout==null || layout.getLineCount()==0 || layout.getWidth()==0){
            super.onDraw(canvas);
            return;
        }
        int last=Math.min(layout.getLineCount(),getMaxLines())-1;
        int top=getTotalPaddingTop();
        while(last>0 && top+layout.getLineBottom(last)>getHeight()-getCompoundPaddingBottom())last--;
        if(layout.getLineEnd(last)>=layout.getText().length() && layout.getLineWidth(last)<=layout.getWidth()){
            super.onDraw(canvas);
            return;
        }
        float left=Math.max(0,layout.getLineLeft(last));
        float right=Math.min(layout.getWidth(),layout.getLineRight(last));
        float fade=Math.min((right-left)*.45f,18*getResources().getDisplayMetrics().density);
        if(fade<=0){
            super.onDraw(canvas);
            return;
        }
        boolean rtl=layout.getParagraphDirection(last)==Layout.DIR_RIGHT_TO_LEFT;
        float edge=getCompoundPaddingLeft()+(rtl?left:right);
        float start=edge+(rtl?fade:-fade);
        if(mask.getShader()==null || start!=gradientStart || edge!=gradientEnd){
            mask.setShader(new LinearGradient(start,0,edge,0,Color.WHITE,Color.TRANSPARENT,Shader.TileMode.CLAMP));
            gradientStart=start;gradientEnd=edge;
        }
        int layer=canvas.saveLayer(0,0,getWidth(),getHeight(),null);
        canvas.clipRect(0,0,getWidth(),Math.min(getHeight(),top+layout.getLineBottom(last)));
        super.onDraw(canvas);
        canvas.drawRect(0,top+layout.getLineTop(last),getWidth(),getHeight(),mask);
        canvas.restoreToCount(layer);
    }
}
