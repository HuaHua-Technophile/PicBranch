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
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;

/** Fades the end of the last visible line when a thumbnail title overflows. */
final class ThumbnailTitle extends ExplorerText {
    static final int DEFAULT_LINES=1,MAX_LINES=3;
    private final Paint mask=new Paint();
    private record LastLine(Layout source,int line,int width,StaticLayout unwrapped) {}
    private LastLine lastLine;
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

    @Override protected void onTextChanged(CharSequence text,int start,int before,int count){
        super.onTextChanged(text,start,before,count);
        lastLine=null;
    }

    @Override protected void onDraw(Canvas canvas){
        Layout layout=getLayout();
        int inset=getCompoundPaddingLeft();
        int width=getWidth()-inset-getCompoundPaddingRight();
        if(layout==null || layout.getLineCount()==0 || width<=0){
            super.onDraw(canvas);
            return;
        }
        int last=Math.min(layout.getLineCount(),getMaxLines())-1;
        int top=getTotalPaddingTop();
        while(last>0 && top+layout.getLineBottom(last)>getHeight()-getCompoundPaddingBottom())last--;
        if(layout.getLineEnd(last)>=layout.getText().length() && layout.getLineMax(last)<=width){
            super.onDraw(canvas);
            return;
        }
        boolean rtl=layout.getParagraphDirection(last)==Layout.DIR_RIGHT_TO_LEFT;
        StaticLayout unwrapped=unwrappedLastLine(layout,last,width,rtl);
        float left=unwrapped!=null?0:Math.max(0,layout.getLineLeft(last));
        float right=unwrapped!=null?width:Math.min(width,layout.getLineRight(last));
        float fade=Math.min((right-left)*.45f,18*getResources().getDisplayMetrics().density);
        if(fade<=0){
            super.onDraw(canvas);
            return;
        }
        float edge=inset+(rtl?left:right);
        float start=edge+(rtl?fade:-fade);
        if(mask.getShader()==null || start!=gradientStart || edge!=gradientEnd){
            mask.setShader(new LinearGradient(start,0,edge,0,Color.WHITE,Color.TRANSPARENT,Shader.TileMode.CLAMP));
            gradientStart=start;gradientEnd=edge;
        }
        int lineTop=top+layout.getLineTop(last);
        int lineBottom=Math.min(getHeight(),top+layout.getLineBottom(last));
        int layer=canvas.saveLayer(0,0,getWidth(),lineBottom,null);
        canvas.clipRect(0,0,getWidth(),lineBottom);
        if(unwrapped==null)super.onDraw(canvas);
        else{
            int prefix=canvas.save();
            canvas.clipRect(0,0,getWidth(),lineTop);
            super.onDraw(canvas);
            canvas.restoreToCount(prefix);
            int tail=canvas.save();
            canvas.clipRect(0,lineTop,getWidth(),lineBottom);
            canvas.translate(inset+(rtl?width-unwrapped.getWidth():0),
                    top+layout.getLineBaseline(last)-unwrapped.getLineBaseline(0));
            drawOutline(canvas,unwrapped);
            unwrapped.getPaint().setColor(getCurrentTextColor());
            unwrapped.draw(canvas);
            canvas.restoreToCount(tail);
        }
        canvas.drawRect(0,lineTop,getWidth(),lineBottom,mask);
        canvas.restoreToCount(layer);
    }

    private StaticLayout unwrappedLastLine(Layout layout,int line,int width,boolean rtl){
        if(lastLine!=null && lastLine.source()==layout && lastLine.line()==line && lastLine.width()==width)
            return lastLine.unwrapped();
        CharSequence text=layout.getText();
        int start=layout.getLineStart(line),wrappedEnd=layout.getLineEnd(line);
        StaticLayout unwrapped=null;
        if(wrappedEnd>start && wrappedEnd<text.length() && !isHardBreak(text.charAt(wrappedEnd-1))){
            int end=wrappedEnd;
            while(end<text.length() && !isHardBreak(text.charAt(end)))end++;
            if(end>wrappedEnd){
                // A suffix or whole word may have wrapped early. Fill only the last visible line.
                int desired=(int)Math.ceil(Layout.getDesiredWidth(text,start,end,getPaint()));
                unwrapped=StaticLayout.Builder.obtain(text,start,end,getPaint(),Math.max(width,desired))
                        .setTextDirection(rtl?TextDirectionHeuristics.RTL:TextDirectionHeuristics.LTR)
                        .setMaxLines(1)
                        .build();
            }
        }
        lastLine=new LastLine(layout,line,width,unwrapped);
        return unwrapped;
    }

    private static boolean isHardBreak(char c){return c=='\n' || c=='\r' || c=='\u2028' || c=='\u2029';}
}
