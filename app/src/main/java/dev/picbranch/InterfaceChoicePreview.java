package dev.picbranch;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;

/** Small decorative samples drawn in identical cells, so just one visual property changes. */
final class InterfaceChoicePreview {
    private static final int WIDTH=16, HEIGHT=22;
    private InterfaceChoicePreview(){}

    static Drawable spacing(Context context,UiSpacing option){
        return DisplayChoiceRow.preview(context,WIDTH,HEIGHT,canvas->{
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            float gap=option.scaledDp(8);
            float height=5f;
            float top=(HEIGHT-2*height-gap)/2;
            for(int i=0;i<2;i++){
                float y=top+i*(height+gap);
                paint.setColor(Appearance.color(context,R.color.pb_soft));
                canvas.drawRoundRect(1,y,WIDTH-1,y+height,1.5f,1.5f,paint);
                paint.setColor(Appearance.color(context,R.color.pb_accent));
                canvas.drawRoundRect(3,y+1,6,y+4,1f,1f,paint);
                canvas.drawRoundRect(8,y+2,WIDTH-2,y+3,0.5f,0.5f,paint);
            }
        });
    }
}
