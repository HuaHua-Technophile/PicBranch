package dev.picbranch.ui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

/** Snapshot a label before queuing a background render. */
final class MarkupLabel implements EditorOp {
    enum Style { PLAIN, BOX, ROUND, OVAL, BUBBLE, SIGN, REPEAT }
    private final String text;
    private final float x,y,scale,angle;
    private final int color,alpha;
    private final Style style;
    private final boolean bold;
    private final Bitmap sticker;

    MarkupLabel(String text,float x,float y,float scale,float angle,int color,int alpha,Style style,boolean bold) {
        this(text,x,y,scale,angle,color,alpha,style,bold,null);
    }

    MarkupLabel(String text,float x,float y,float scale,float angle,int color,int alpha,Style style,boolean bold,Bitmap sticker) {
        this.sticker=sticker;
        this.text=text;
        this.x=x;
        this.y=y;
        this.scale=scale;
        this.angle=angle;
        this.color=color;
        this.alpha=alpha;
        this.style=style;
        this.bold=bold;
    }

    @Override public Bitmap apply(Bitmap bitmap) {
        draw(new Canvas(bitmap));
        return bitmap;
    }

    void draw(Canvas canvas) {
        if (sticker!=null) {
            float side=Math.min(canvas.getWidth(),canvas.getHeight())*scale;
            float factor=side/Math.max(sticker.getWidth(),sticker.getHeight());
            float a=sticker.getWidth()*factor/2,b=sticker.getHeight()*factor/2;
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            p.setColor(color);
            p.setAlpha(alpha);
            canvas.save();
            canvas.translate(canvas.getWidth()*x,canvas.getHeight()*y);
            canvas.rotate(angle);
            canvas.drawBitmap(sticker,null,new android.graphics.RectF(-a,-b,a,b),p);
            canvas.restore();
            return;
        }
        if (text.trim().isEmpty()) return;
        int w=canvas.getWidth(), h=canvas.getHeight();
        float size=Math.min(w,h)*scale;
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.create(style==Style.SIGN?"cursive":"sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        p.setTextAlign(Paint.Align.CENTER);
        p.setTextSize(size);
        String[] lines=text.split("\\n",-1);
        float halfWidth=0;
        for (String line:lines) halfWidth=Math.max(halfWidth,p.measureText(line)/2);
        float step=p.getFontSpacing(), halfHeight=lines.length*step/2;
        canvas.save();
        canvas.translate(x*w,y*h);
        canvas.rotate(angle);
        if (style==Style.REPEAT) {
            float radius=(float)Math.hypot(w,h);
            float dx=Math.max(halfWidth*2+size*2,radius/24);
            float dy=Math.max(halfHeight*2+size*1.5f,radius/24);
            p.setColor(color);
            p.setAlpha(alpha);
            int nx=(int)Math.ceil(radius/dx), ny=(int)Math.ceil(radius/dy);
            for(int i=-ny;i<=ny;i++) for(int j=-nx;j<=nx;j++) {
                write(canvas,p,lines,(j+(i%2)*.5f)*dx,i*dy,step);
            }
        } else {
            float a=halfWidth+size*.45f, b=halfHeight+size*.15f;
            p.setColor(Color.luminance(color)>.4f?Color.BLACK:Color.WHITE);
            p.setAlpha(alpha*4/5);
            switch(style) {
                case BOX -> canvas.drawRect(-a,-b,a,b,p);
                case ROUND, BUBBLE -> {
                    canvas.drawRoundRect(-a,-b,a,b,size*.4f,size*.4f,p);
                    if(style==Style.BUBBLE){
                        Path tail=new Path();
                        tail.moveTo(-a*.55f,b);
                        tail.lineTo(-a*.7f,b+size*.5f);
                        tail.lineTo(-a*.1f,b);
                        tail.close();
                        canvas.drawPath(tail,p);
                    }
                }
                case OVAL -> canvas.drawOval(-a*1.3f,-b*1.3f,a*1.3f,b*1.3f,p);
                default -> p.setShadowLayer(size*.07f,0,size*.02f,p.getColor());
            }
            p.setColor(color);
            p.setAlpha(alpha);
            write(canvas,p,lines,0,0,step);
        }
        canvas.restore();
    }

    private static void write(Canvas c, Paint p, String[] lines,float x,float y,float step) {
        float first=y-(p.ascent()+p.descent()+step*(lines.length-1))/2;
        for(int i=0;i<lines.length;i++) c.drawText(lines[i],x,first+i*step,p);
    }
}
