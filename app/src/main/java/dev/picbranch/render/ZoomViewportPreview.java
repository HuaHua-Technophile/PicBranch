package dev.picbranch.render;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;
import dev.picbranch.Appearance;
import dev.picbranch.R;
import java.util.function.IntSupplier;

/** Draws the source and viewer sample with the reader's fit and anchor calculations. */
final class ZoomViewportPreview extends View {
    private final RenderOptions options;
    private final IntSupplier rotation;
    private final Drawable picture;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF area=new RectF(),selection=new RectF();
    private final Matrix transform=new Matrix(),inverse=new Matrix();
    private final float density;
    private final int ink,stroke,paper;

    ZoomViewportPreview(Context context,RenderOptions options,IntSupplier rotation){
        super(context);
        this.options=options;
        this.rotation=rotation;
        density=getResources().getDisplayMetrics().density;
        picture=context.getDrawable(R.drawable.pb_preview_malaspina).mutate();
        picture.setFilterBitmap(true);
        picture.setBounds(0,0,picture.getIntrinsicWidth(),picture.getIntrinsicHeight());
        ink=Appearance.color(context,R.color.pb_accent);
        stroke=Appearance.color(context,R.color.pb_divider);
        paper=Appearance.color(context,R.color.pb_placeholder);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        float gap=8*density;
        float box=Math.min((getWidth()-gap)/2,getHeight()-4*density);
        if(box<=0)return;
        float top=(getHeight()-box)/2;
        float left=(getWidth()/2-gap/2-box)/2;
        float right=getWidth()/2+gap/2+left;
        float photoWidth=picture.getIntrinsicWidth(),photoHeight=picture.getIntrinsicHeight();
        float sampleScale=Math.min(box/photoWidth,box/photoHeight);
        float fitWidth=photoWidth*sampleScale,fitHeight=photoHeight*sampleScale;
        float sampleLeft=left+(box-fitWidth)/2,sampleTop=top+(box-fitHeight)/2;
        int restore=canvas.save();
        canvas.translate(sampleLeft,sampleTop);
        canvas.scale(sampleScale,sampleScale);
        picture.draw(canvas);
        canvas.restoreToCount(restore);

        float zoom=options.fixedScale()?options.zoomPercent()/100f:1;
        int anchor=options.fixedPosition()?options.anchor():4;
        String fit=options.basic.fit();
        int degrees=rotation.getAsInt();
        boolean sideways=degrees%180!=0;
        float width=sideways?photoHeight:photoWidth,height=sideways?photoWidth:photoHeight;
        float sx=PictureFit.scale(fit,box/width,box/height,true)*zoom;
        float sy=PictureFit.scale(fit,box/width,box/height,false)*zoom;
        float w=width*sx,h=height*sy;
        float dx=PictureFit.initialOffset(w,box,anchor%3),dy=PictureFit.initialOffset(h,box,anchor/3);
        area.set(right,top,right+box,top+box);
        PictureFit.transform(transform,photoWidth,photoHeight,degrees,options.flipX()?-sx:sx,
                options.flipY()?-sy:sy,area.centerX()+dx*w,area.centerY()+dy*h);
        // The reference on the left stays untransformed. Project the visible crop back onto it.
        if(!transform.invert(inverse))return;
        inverse.mapRect(selection,area);
        paint.setColor(ink);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2*density);
        float inset=density;
        canvas.drawRect(Math.max(sampleLeft+inset,sampleLeft+selection.left*sampleScale),
                Math.max(sampleTop+inset,sampleTop+selection.top*sampleScale),
                Math.min(sampleLeft+fitWidth-inset,sampleLeft+selection.right*sampleScale),
                Math.min(sampleTop+fitHeight-inset,sampleTop+selection.bottom*sampleScale),paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(paper);
        canvas.drawRect(area,paint);
        restore=canvas.save();
        canvas.clipRect(area);
        canvas.concat(transform);
        picture.draw(canvas);
        canvas.restoreToCount(restore);
        paint.setColor(stroke);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(density);
        canvas.drawRect(area,paint);
    }
}
