package dev.picbranch.render;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.View;
import dev.picbranch.Appearance;
import dev.picbranch.Prefs;
import dev.picbranch.R;

/** Draws the source and viewer sample with the reader's fit and anchor calculations. */
final class ZoomViewportPreview extends View {
    private final RenderOptions options;
    private final Prefs prefs;
    private final Drawable picture;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF area=new RectF();
    private final float density;
    private final int ink,stroke,paper;

    ZoomViewportPreview(Context context,RenderOptions options){
        super(context);
        this.options=options;
        prefs=new Prefs(context);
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
        drawPicture(canvas,sampleLeft,sampleTop,fitWidth,fitHeight);

        float zoom=options.fixedScale()?options.zoomPercent()/100f:1;
        int anchor=options.fixedPosition()?options.anchor():4;
        String fit=prefs.fit();
        float w=photoWidth*PictureFit.scale(fit,box/photoWidth,box/photoHeight,true)*zoom;
        float h=photoHeight*PictureFit.scale(fit,box/photoWidth,box/photoHeight,false)*zoom;
        float dx=PictureFit.initialOffset(w,box,anchor%3),dy=PictureFit.initialOffset(h,box,anchor/3);
        var x=PictureFit.visibleRange(w,box,dx);
        var y=PictureFit.visibleRange(h,box,dy);
        paint.setColor(ink);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2*density);
        float inset=density;
        canvas.drawRect(Math.max(sampleLeft+inset,sampleLeft+x.start()*fitWidth),
                Math.max(sampleTop+inset,sampleTop+y.start()*fitHeight),
                Math.min(sampleLeft+fitWidth-inset,sampleLeft+x.end()*fitWidth),
                Math.min(sampleTop+fitHeight-inset,sampleTop+y.end()*fitHeight),paint);

        area.set(right,top,right+box,top+box);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(paper);
        canvas.drawRect(area,paint);
        int restore=canvas.save();
        canvas.clipRect(area);
        drawPicture(canvas,right+box/2+dx*w-w/2,top+box/2+dy*h-h/2,w,h);
        canvas.restoreToCount(restore);
        paint.setColor(stroke);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(density);
        canvas.drawRect(area,paint);
    }

    private void drawPicture(Canvas canvas,float left,float top,float width,float height){
        int restore=canvas.save();
        canvas.translate(left,top);
        canvas.scale(width/picture.getIntrinsicWidth(),height/picture.getIntrinsicHeight());
        picture.draw(canvas);
        canvas.restoreToCount(restore);
    }
}
