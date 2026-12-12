package dev.picbranch;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import java.util.function.IntFunction;

/** Small decorative samples drawn in identical cells, so just one visual property changes. */
final class InterfaceChoicePreview {
    private static final int WIDTH=24, HEIGHT=22;
    private InterfaceChoicePreview(){}

    static IntFunction<Drawable> fontSizes(Context context){
        float systemScale=context.getApplicationContext().getResources().getConfiguration().fontScale;
        String sample=AppLanguage.text(R.string.pb_visual_font_sample);
        InterfaceFontSize[] choices=InterfaceFontSize.values();
        float[] sizes=new float[choices.length];
        for(InterfaceFontSize size:choices){
            Configuration override=new Configuration();
            override.fontScale=size.configurationScale(systemScale);
            var metrics=context.createConfigurationContext(override).getResources().getDisplayMetrics();
            sizes[size.ordinal()]=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,15,metrics)/metrics.density;
        }
        Paint samplePaint=labelPaint(sizes[InterfaceFontSize.LARGE.ordinal()],
                Appearance.color(context,R.color.pb_text));
        float maximum=Math.min(1f,Math.min((WIDTH-2)/samplePaint.measureText(sample),
                (HEIGHT-2)/(samplePaint.descent()-samplePaint.ascent())));
        return index->DisplayChoiceRow.preview(context,WIDTH,HEIGHT,canvas->{
            Paint paint=labelPaint(sizes[index]*maximum,Appearance.color(context,R.color.pb_text));
            canvas.drawText(sample,WIDTH/2f,HEIGHT/2f-(paint.ascent()+paint.descent())/2f,paint);
        });
    }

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
                canvas.drawRoundRect(8,y+2,WIDTH-4,y+3,0.5f,0.5f,paint);
            }
        });
    }

    private static Paint labelPaint(float size,int color){
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextSize(size);
        paint.setColor(color);
        paint.setTextAlign(Paint.Align.CENTER);
        return paint;
    }
}
