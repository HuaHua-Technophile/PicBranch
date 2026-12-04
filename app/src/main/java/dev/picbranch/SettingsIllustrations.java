package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Small examples of layout, zoom and scrolling modes. */
public final class SettingsIllustrations {
    private SettingsIllustrations(){}

    static Drawable layout(Context context,boolean grid){
        return grid?DisplayChoiceRow.columnPreview(context,3):DisplayChoiceRow.densityPreview(context,DisplayDensity.STANDARD);
    }

    public static Drawable zoom(Context context,String fit){
        Drawable picture=DisplayChoiceRow.samplePhoto(context);
        return DisplayChoiceRow.preview(context,79,44,canvas->{
            DisplayChoiceRow.drawPhoto(context,canvas,picture,new RectF(2,3,28,41),fit);
            DisplayChoiceRow.drawPhoto(context,canvas,picture,new RectF(33,11,77,33),fit);
        });
    }

    public static Drawable readerFlow(Context context,String flow){
        return DisplayChoiceRow.preview(context,79,44,canvas->{
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(Appearance.color(context,R.color.pb_soft));
            canvas.drawRoundRect(11,2,68,42,5,5,paint);
            int restore=canvas.save();
            canvas.clipRect(13,4,66,40);
            paint.setColor(Appearance.color(context,R.color.pb_accent));
            switch(flow){
                case "vertical" -> {
                    page(canvas,paint,23,6,56,25);
                    page(canvas,paint,23,29,56,48);
                }
                case "horizontal" -> {
                    page(canvas,paint,16,8,48,36);
                    page(canvas,paint,52,8,84,36);
                }
                default -> page(canvas,paint,20,7,59,37);
            }
            canvas.restoreToCount(restore);
        });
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
