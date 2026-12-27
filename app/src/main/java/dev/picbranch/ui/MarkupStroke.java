package dev.picbranch.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

/** Coordinates use the two image axes independently. Brush width follows the short side. */
final class MarkupStroke {
    enum Shape { PEN, HIGHLIGHT, LINE, ARROW, RECT, OVAL, FILL, DISC }
    enum Texture { NONE, PIXEL, HEX, NEEDLES, POLYGON, BLUR, DOTS, HEART, KIWI, MELON, FLOWER, STAR, BLACK, ERASE }

    private final Shape shape;
    final Texture texture;
    final float width;
    private final int color;
    private final float[] xy;
    private final int boardWidth,boardHeight;

    MarkupStroke(Shape shape, Texture texture, float width, int color, float[] points) {
        this(shape,texture,width,color,points,0,0);
    }

    MarkupStroke(Shape shape, Texture texture, float width, int color, float[] points,int boardWidth,int boardHeight) {
        this.boardWidth=boardWidth;
        this.boardHeight=boardHeight;
        this.shape = shape;
        this.texture = texture;
        this.width = width;
        this.color = color;
        xy = points.clone();
    }

    boolean solidMask(){return shape==Shape.FILL && texture==Texture.BLACK;}

    // Project the whole covered preview pixel to the export. Rounding only at export
    // could reveal a strip of an edge that appeared completely black in the preview.
    private static int edge(float point,int preview,int output,boolean upper){
        int basis=preview>0?preview:output;
        long pixel=upper?(long)Math.ceil(point*basis):(long)Math.floor(point*basis);
        return (int)((pixel*output+(upper?basis-1:0))/basis);
    }

    // Snapshot only a small grid before modifying input. Never construct a self-referencing shader.
    static Bitmap shader(Bitmap image, Texture texture, float width) {
        if (image == null || texture == Texture.NONE || texture == Texture.BLACK || texture == Texture.ERASE) return null;
        int w = image.getWidth(), h = image.getHeight();
        float block = Math.max(2f, Math.min(w, h) * Math.max(.014f, width * .23f));
        int cols = Math.min(256, Math.max(1, Math.round(w / block)));
        int rows = Math.min(256, Math.max(1, Math.round(h / block)));
        Bitmap grid = Bitmap.createScaledBitmap(image, cols, rows, true);
        if (texture == Texture.PIXEL) return grid;
        if (texture == Texture.BLUR) return blur(grid);
        if (texture == Texture.HEX || texture == Texture.POLYGON || texture == Texture.NEEDLES) {
            Bitmap pattern = Bitmap.createBitmap(cols*6, rows*6, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(pattern);
            Paint p = new Paint();
            c.drawBitmap(grid, null, new android.graphics.Rect(0,0,cols*6,rows*6), p);
            for (int i=0; i<rows; i++) for (int j=0; j<cols; j++) {
                float x = j*6+3, y = i*6+3;
                p.setColor(grid.getPixel(j,i));
                if (texture == Texture.NEEDLES) {
                    p.setStrokeWidth(2);
                    p.setColor(0xff000000 | (p.getColor() ^ (i*9179+j*27179)));
                    c.drawLine(x-4,y+5,x+4,y-5,p);
                } else {
                    int sides = texture == Texture.HEX ? 6 : 3;
                    if (sides == 6) x += (i%2)*3;
                    else p.setColor(grid.getPixel((j+1)%cols,i));
                    Path cell = new Path();
                    for (int k=0; k<sides; k++) {
                        double angle = Math.PI*(2d*k/sides+.5);
                        float a = x+3.7f*(float)Math.cos(angle), b = y+4*(float)Math.sin(angle);
                        if (k==0) cell.moveTo(a,b); else cell.lineTo(a,b);
                    }
                    cell.close();
                    c.drawPath(cell,p);
                }
            }
            return pattern;
        }
        Bitmap tile = Bitmap.createBitmap(80,80,Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(tile);
        c.drawColor(0xfff5d7bd);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextAlign(Paint.Align.CENTER);
        p.setColor(0xffdd4654);
        p.setTextSize(58);
        String glyph = switch (texture) {
            case HEART -> "♥";
            case KIWI -> "🥝";
            case MELON -> "🍉";
            case FLOWER -> "🌸";
            case STAR -> "★";
            default -> "●";
        };
        c.drawText(glyph,40,40-(p.ascent()+p.descent())/2,p);
        return tile;
    }

    private static Bitmap blur(Bitmap grid) {
        int w=grid.getWidth(), h=grid.getHeight();
        Bitmap result=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        int[] weights = {1,2,1};
        for(int y=0;y<h;y++) for(int x=0;x<w;x++) {
            int red=0,green=0,blue=0,alpha=0;
            for(int i=0;i<3;i++) for(int j=0;j<3;j++) {
                int color=grid.getPixel(Math.min(w-1,Math.max(0,x+i-1)),Math.min(h-1,Math.max(0,y+j-1)));
                int weight=weights[i]*weights[j];
                alpha+=(color>>>24)*weight;
                red+=((color>>16)&255)*weight;
                green+=((color>>8)&255)*weight;
                blue+=(color&255)*weight;
            }
            result.setPixel(x,y,android.graphics.Color.argb(alpha/16,red/16,green/16,blue/16));
        }
        return result;
    }

    void draw(Canvas canvas, Bitmap grid) {
        int w = canvas.getWidth(), h = canvas.getHeight();
        if(solidMask()){
            if(xy.length<4 || xy[0]==xy[2] || xy[1]==xy[3])return;
            // Fully cover every intersected pixel, including fractional boundaries.
            // No antialiasing, brush alpha, or sampled source pixels on the mask edge.
            Paint solid=new Paint();
            solid.setColor(android.graphics.Color.BLACK);
            solid.setAntiAlias(false);
            canvas.drawRect(edge(Math.min(xy[0],xy[2]),boardWidth,w,false),
                    edge(Math.min(xy[1],xy[3]),boardHeight,h,false),
                    edge(Math.max(xy[0],xy[2]),boardWidth,w,true),
                    edge(Math.max(xy[1],xy[3]),boardHeight,h,true),solid);
            return;
        }
        float size = Math.max(1f, Math.min(w, h) * width);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(texture == Texture.BLACK ? 0xff000000 : color);
        if (texture == Texture.ERASE) p.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
        if (grid != null) {
            BitmapShader shader = new BitmapShader(grid, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            Matrix m = new Matrix();
            if (texture.ordinal() >= Texture.DOTS.ordinal()) m.setScale(size/144f,size/144f);
            else m.setScale(w / (float)grid.getWidth(), h / (float)grid.getHeight());
            shader.setLocalMatrix(m);
            p.setFilterBitmap(texture == Texture.BLUR);
            p.setShader(shader);
        }
        p.setStrokeWidth(size);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.STROKE);
        if (shape == Shape.HIGHLIGHT) p.setAlpha(112);
        if (shape == Shape.FILL || shape == Shape.DISC) p.setStyle(Paint.Style.FILL);
        float ax = xy[0]*w, ay = xy[1]*h, bx = xy[xy.length-2]*w, by = xy[xy.length-1]*h;
        if (xy.length == 2 || (xy.length == 4 && ax == bx && ay == by)) {
            p.setStyle(Paint.Style.FILL);
            canvas.drawCircle(ax, ay, size/2, p);
            return;
        }
        float left = Math.min(ax, bx), top = Math.min(ay, by);
        float right = Math.max(ax, bx), bottom = Math.max(ay, by);
        switch (shape) {
            case RECT, FILL -> canvas.drawRect(left, top, right, bottom, p);
            case OVAL, DISC -> canvas.drawOval(left, top, right, bottom, p);
            case LINE -> canvas.drawLine(ax, ay, bx, by, p);
            case ARROW -> {
                double angle = Math.atan2(by-ay, bx-ax);
                float len = (float)Math.min(Math.hypot(bx-ax, by-ay) * .55, size*4);
                Path arrow = new Path();
                arrow.moveTo(ax, ay);
                arrow.lineTo(bx, by);
                for (double offset : new double[]{-.48,.48}) {
                    arrow.moveTo(bx, by);
                    arrow.lineTo(bx-len*(float)Math.cos(angle+offset), by-len*(float)Math.sin(angle+offset));
                }
                canvas.drawPath(arrow, p);
            }
            default -> {
                Path path = new Path();
                path.moveTo(ax, ay);
                for (int i=2; i<xy.length-2; i+=2) {
                    path.quadTo(xy[i]*w, xy[i+1]*h, (xy[i]+xy[i+2])*w/2, (xy[i+1]+xy[i+3])*h/2);
                }
                path.lineTo(bx, by);
                canvas.drawPath(path, p);
            }
        }
    }
}
