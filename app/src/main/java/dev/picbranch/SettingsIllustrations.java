package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import dev.picbranch.ui.ReaderTapLayout;

/** Small examples of layout, zoom and scrolling modes. */
public final class SettingsIllustrations {
    private SettingsIllustrations(){}

    public static Drawable zoom(Context context,String fit){
        Drawable picture=DisplayChoiceRow.samplePhoto(context);
        return DisplayChoiceRow.preview(context,79,44,canvas->{
            DisplayChoiceRow.drawPhoto(context,canvas,picture,new RectF(2,3,28,41),fit);
            DisplayChoiceRow.drawPhoto(context,canvas,picture,new RectF(33,11,77,33),fit);
        });
    }

    public static Drawable readerFlow(Context context,String flow){
        return readerFlow(context,flow,false,false);
    }

    public static Drawable readerFlow(Context context,String flow,boolean film,boolean seek){
        return DisplayChoiceRow.preview(context,79,44,canvas->{
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(Appearance.color(context,R.color.pb_soft));
            canvas.drawRoundRect(11,2,68,42,5,5,paint);
            int restore=canvas.save();
            float bodyBottom=40-(film?7:0)-(seek?4:0);
            canvas.clipRect(13,4,66,bodyBottom);
            paint.setColor(Appearance.color(context,R.color.pb_accent));
            float center=(4+bodyBottom)/2;
            switch(flow){
                case "vertical" -> {
                    // Keep the start of the next page visible even with both bottom controls.
                    float split=6+(bodyBottom-9)*.65f;
                    page(canvas,paint,19,6,51,split);
                    page(canvas,paint,19,split+3,51,bodyBottom+10);
                    tapGlyph(canvas,paint,ReaderTapLayout.Action.NEXT,59,center,true);
                }
                case "horizontal" -> {
                    page(canvas,paint,16,7,40,bodyBottom-3);
                    page(canvas,paint,53,7,77,bodyBottom-3);
                    tapGlyph(canvas,paint,ReaderTapLayout.Action.NEXT,46.5f,center,false);
                }
                default -> page(canvas,paint,20,7,59,Math.min(37,bodyBottom-2));
            }
            canvas.restoreToCount(restore);
            if(film){
                paint.setColor(Appearance.color(context,R.color.pb_text));
                for(int i=0;i<5;i++)
                    canvas.drawRoundRect(19+8*i,bodyBottom+1,25+8*i,bodyBottom+6,1,1,paint);
            }
            if(seek){
                paint.setColor(Appearance.color(context,R.color.pb_text));
                paint.setStrokeWidth(1);
                canvas.drawLine(19,38,59,38,paint);
                canvas.drawCircle(42,38,1.6f,paint);
            }
        });
    }

    public static Drawable readerBoundary(Context context,String policy){
        return DisplayChoiceRow.preview(context,86,29,canvas->{
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            int ink=Appearance.color(context,R.color.pb_text);
            int accent=Appearance.color(context,R.color.pb_accent);
            int soft=Appearance.color(context,R.color.pb_soft);
            boolean adjacent="folder".equals(policy);
            paint.setColor(soft);
            canvas.drawRoundRect(1,1,85,28,4,4,paint);
            paint.setColor(accent);
            diagramLabel(canvas,paint,"A",9,14,10);
            diagramLabel(canvas,paint,adjacent?"B":"A",59,14,10);
            paint.setColor(ink);
            diagramLabel(canvas,paint,"…",21,14,14);
            diagramLabel(canvas,paint,switch(policy){
                case "ask" -> "?";
                case "wrap" -> "↩";
                case "folder" -> "→";
                default -> "■";
            },42,14,15);
            diagramLabel(canvas,paint,("none".equals(policy)?"…":"1"),74,14,12);
        });
    }

    public static Drawable readerShuffleBack(Context context){
        return DisplayChoiceRow.preview(context,76,21,canvas->{
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(Appearance.color(context,R.color.pb_soft));
            canvas.drawRoundRect(0,1,76,20,4,4,paint);
            paint.setColor(Appearance.color(context,R.color.pb_text));
            diagramLabel(canvas,paint,"8 ← 5",38,10,13);
        });
    }

    private static void diagramLabel(Canvas canvas,Paint paint,String characters,float x,float y,float size){
        paint.setTextSize(size);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(characters,x,y-(paint.ascent()+paint.descent())/2,paint);
    }

    public static Drawable readerTap(Context context,ReaderTapLayout layout,String current){
        Drawable[] icons=layout==ReaderTapLayout.CUSTOM?new Drawable[9]:null;
        if(icons!=null)for(int i=0;i<9;i++){
            int icon=ReaderTapLayout.resolve(current,(i%3+.5f)/3,(i/3+.5f)/3).icon;
            if(icon!=0){
                icons[i]=context.getDrawable(icon).mutate();
                icons[i].setTint(Appearance.color(context,R.color.pb_text));
                icons[i].setBounds(-6,-6,6,6);
            }
        }
        return DisplayChoiceRow.preview(context,64,39,canvas->{
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            int accent=Appearance.color(context,R.color.pb_accent);
            int ink=Appearance.color(context,R.color.pb_text);
            float left=2,top=2,right=62,bottom=37;
            paint.setColor(Appearance.color(context,R.color.pb_soft));
            canvas.drawRoundRect(left,top,right,bottom,4,4,paint);
            paint.setColor(accent);
            paint.setStrokeWidth(1);
            paint.setStyle(Paint.Style.STROKE);
            canvas.drawRoundRect(left,top,right,bottom,4,4,paint);
            paint.setStyle(Paint.Style.FILL);
            if(layout==ReaderTapLayout.CUSTOM){
                for(int i=1;i<3;i++){
                    canvas.drawLine(left+20*i,top,left+20*i,bottom,paint);
                    canvas.drawLine(left,top+35*i/3f,right,top+35*i/3f,paint);
                }
                paint.setColor(ink);
                for(int i=0;i<9;i++){
                    int level=canvas.save();
                    canvas.translate(12+20*(i%3),top+35*(i/3+.5f)/3);
                    canvas.scale(.8f,.8f);
                    if(icons[i]!=null)icons[i].draw(canvas);
                    else tapGlyph(canvas,paint,ReaderTapLayout.resolve(current,(i%3+.5f)/3,(i/3+.5f)/3),0,0,false);
                    canvas.restoreToCount(level);
                }
                return;
            }
            boolean vertical=layout.vertical();
            float extent=vertical?bottom-top:right-left;
            float origin=vertical?top:left;
            float start=origin;
            for(int i=0;i<layout.zones();i++){
                float end=origin+layout.end(i)*extent;
                if(i+1<layout.zones()){
                    paint.setColor(accent);
                    paint.setStrokeWidth(1);
                    if(vertical)canvas.drawLine(left,end,right,end,paint);
                    else canvas.drawLine(end,top,end,bottom,paint);
                }
                float center=(start+end)/2;
                paint.setColor(ink);
                tapGlyph(canvas,paint,layout.action(i),vertical?32:center,vertical?center:19.5f,vertical);
                start=end;
            }
        });
    }

    public static Drawable zoomAnchor(Context context,int anchor){
        return DisplayChoiceRow.preview(context,34,25,canvas->{
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(Appearance.color(context,R.color.pb_soft));
            canvas.drawRoundRect(2,2,32,23,3,3,paint);
            paint.setColor(Appearance.color(context,R.color.pb_secondary));
            for(int i=0;i<9;i++)canvas.drawCircle(8+9*(i%3),6.5f+6*(i/3),1,paint);
            paint.setColor(Appearance.color(context,R.color.pb_accent));
            canvas.drawCircle(8+9*(anchor%3),6.5f+6*(anchor/3),2.75f,paint);
        });
    }

    private static void tapGlyph(Canvas canvas,Paint paint,ReaderTapLayout.Action action,float x,float y,boolean vertical){
        paint.setStrokeWidth(1.5f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        switch(action){
            case PREVIOUS,NEXT -> {
                int restore=canvas.save();
                canvas.translate(x,y);
                canvas.rotate((vertical?90:0)+(action==ReaderTapLayout.Action.PREVIOUS?180:0));
                canvas.drawLine(-4,0,4,0,paint);
                canvas.drawLine(1,-3,4,0,paint);
                canvas.drawLine(1,3,4,0,paint);
                canvas.restoreToCount(restore);
            }
            case RANDOM_PREVIOUS,RANDOM_NEXT -> {
                int save=canvas.save();
                if(action==ReaderTapLayout.Action.RANDOM_PREVIOUS)canvas.scale(-1,1,x,y);
                for(int side=-1;side<=1;side+=2){
                    canvas.drawLine(x-5,y+side*3,x-2,y+side*3,paint);
                    canvas.drawLine(x-2,y+side*3,x+2,y-side*3,paint);
                    canvas.drawLine(x+2,y-side*3,x+5,y-side*3,paint);
                    canvas.drawLine(x+5,y-side*3,x+4,y-side,paint);
                }
                canvas.restoreToCount(save);
            }
            case TOOLS -> {
                canvas.drawCircle(x-3.5f,y,1,paint);
                canvas.drawCircle(x,y,1,paint);
                canvas.drawCircle(x+3.5f,y,1,paint);
            }
            case ZOOM -> {
                paint.setStyle(Paint.Style.STROKE);
                canvas.drawCircle(x-1,y-1,3.5f,paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawLine(x+1.5f,y+1.5f,x+4,y+4,paint);
            }
            case NONE -> canvas.drawLine(x-3,y,x+3,y,paint);
            case INFO,FAVORITE -> {
                paint.setTextSize(10);
                canvas.drawText(action==ReaderTapLayout.Action.INFO?"ⓘ":"★",x-5,y+4,paint);
            }
        }
        paint.setStrokeCap(Paint.Cap.BUTT);
    }

    private static void page(Canvas canvas,Paint paint,float left,float top,float right,float bottom){
        canvas.drawRoundRect(left,top,right,bottom,2,2,paint);
        int color=paint.getColor();
        paint.setColor(0x8fffffff);
        canvas.drawCircle(left+6,top+6,2,paint);
        canvas.drawRoundRect(left+5,bottom-6,right-5,bottom-4,1,1,paint);
        paint.setColor(color);
    }
}
