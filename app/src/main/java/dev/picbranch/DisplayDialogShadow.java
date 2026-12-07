package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Draws a soft shadow inside the window gutter, outside its translucent face. */
final class DisplayDialogShadow extends Drawable {
    static final int SIDE_DP=8,VERTICAL_DP=16;
    private static final int SHADOW_STEPS=12;
    private final Paint shade=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path face=new Path();
    private final RectF surface=new RectF();
    private final RectF band=new RectF();
    private final int side,vertical,radius,spread,offset;
    private int alpha=255;

    DisplayDialogShadow(Context context){
        side=dp(context,SIDE_DP);
        vertical=dp(context,VERTICAL_DP);
        radius=dp(context,24);
        spread=dp(context,8);
        offset=dp(context,3);
    }

    @Override protected void onBoundsChange(Rect bounds){
        surface.set(bounds.left+side,bounds.top+vertical,bounds.right-side,bounds.bottom-vertical);
        face.rewind();
        face.addRoundRect(surface,radius,radius,Path.Direction.CW);
    }

    @Override public void draw(Canvas canvas){
        if(surface.isEmpty())return;
        int saved=canvas.save();
        canvas.clipOutPath(face);
        for(int step=SHADOW_STEPS;step>0;step--){
            float fraction=(float)step/SHADOW_STEPS;
            float extension=spread*fraction;
            float intensity=1-fraction;
            shade.setAlpha(Math.round(alpha*(1+7*intensity*intensity)/255));
            band.set(surface.left,surface.top+offset,surface.right,surface.bottom+offset);
            band.inset(-extension,-extension);
            canvas.drawRoundRect(band,radius+extension,radius+extension,shade);
        }
        canvas.restoreToCount(saved);
    }

    @Override public void setAlpha(int alpha){this.alpha=alpha;invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){shade.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}

    private static int dp(Context context,int value){
        return Math.round(value*context.getResources().getDisplayMetrics().density);
    }
}
