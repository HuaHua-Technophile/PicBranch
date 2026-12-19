package dev.picbranch.ui;

import android.graphics.*;

final class FrameRender implements EditorOp {
    static final int[] COLORS = {0xffffffff,0xff111111,0xffebe6d9,0xff536069,0xff193b55,
            0xffb8d2e1,0xff907758,0xff2d5038,0xffd0d8c1,0xff975960,
            0xff156786,0xffa6d2f5,0xffcf472b,0xffffd355,0xffdddddd,0xff222222};
    final int mode, ratio, padding, edge, background, opacity, size, alignment;
    final String title, detail;
    private final Bitmap graphic;

    FrameRender(int mode, int ratio, int padding, int edge, int background,
                int opacity, int size, int alignment, String title, String detail, Bitmap graphic) {
        this.mode=mode;
        this.ratio=ratio;
        this.padding=padding;
        this.edge=edge;
        this.background=background;
        this.opacity=opacity;
        this.size=size;
        this.alignment=alignment;
        this.title=title;
        this.detail=detail;
        this.graphic=graphic;
    }

    @Override public android.util.Size outputSize(android.util.Size input){
        FrameGeometry g=geometry(input.getWidth(),input.getHeight());
        return new android.util.Size(g.width,g.height);
    }
    FrameGeometry geometry(Bitmap input) {return geometry(input.getWidth(),input.getHeight());}
    private FrameGeometry geometry(int w,int h) {
        return new FrameGeometry(w,h, mode==1 ? 0 : ratio,
                mode==1 ? 0 : padding, edge, mode>=2);
    }

    @Override public Bitmap apply(Bitmap input) {
        FrameGeometry g = geometry(input);
        Bitmap out=mode==1 && g.scale==1 ? input : Bitmap.createBitmap(g.width,g.height,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(out);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        int bg=COLORS[background];
        if (mode!=1) {
            c.drawColor(bg);
            if (background>=14) {
                // A very small filtered copy yields a soft backdrop without a second full-size buffer.
                Bitmap tiny=Bitmap.createScaledBitmap(input,12,12,true);
                c.drawBitmap(tiny,null,new Rect(0,0,g.width,g.height),p);
                if (tiny!=input) tiny.recycle();
                c.drawColor(background==14 ? 0xbaffffff : 0xba000000);
            } else if (background>=10) {
                p.setShader(new LinearGradient(0,0,g.width,g.height,bg,
                        Color.rgb(Color.red(bg)*3/4,Color.green(bg)*3/4,Color.blue(bg)*3/4),
                        Shader.TileMode.CLAMP));
                c.drawRect(0,0,g.width,g.height,p);
                p.setShader(null);
            }
        }
        float w=input.getWidth(),h=input.getHeight();
        c.scale((float)g.scale,(float)g.scale);
        if(out!=input) c.drawBitmap(input,null,new RectF(g.x,g.y,g.x+w,g.y+h),p);
        if (mode==0) return out;
        float cw=(float)(g.width/g.scale), ch=(float)(g.height/g.scale);
        float length=edge%2==0 ? cw : ch;
        float band=mode==1 ? Math.min(w,h)*.14f : g.band;
        switch (edge) {
            case 0 -> c.translate(0,ch-band);
            case 1 -> { c.translate(cw,0); c.rotate(90); }
            case 3 -> { c.translate(0,ch); c.rotate(-90); }
        }
        p.setColor(Color.luminance(bg)>.42 ? Color.BLACK : Color.WHITE);
        if (mode==1) {
            p.setColor(bg);
            p.setShadowLayer(band*.04f,0,0,Color.luminance(bg)>.42 ? Color.BLACK : Color.WHITE);
        }
        if (mode==3) {
            // Contact sheet perforations.
            float step=band*.32f;
            for(float x=0; x<length; x+=step)
                c.drawRoundRect(x,band*.04f,x+step*.6f,band*.17f,step*.08f,step*.08f,p);
            c.translate(0,band*.17f);
            band*=.83f;
        }
        float inset=band*.25f;
        p.setTextAlign(Paint.Align.values()[alignment]);
        p.setAlpha(opacity*255/100);
        if(graphic!=null){
            float s=Math.min(band*size/110/graphic.getHeight(),length*.35f/graphic.getWidth());
            float imageWidth=s*graphic.getWidth(), imageHeight=s*graphic.getHeight();
            float x=alignment==2 ? length-inset-imageWidth : inset;
            if(title.isEmpty() && detail.isEmpty() && alignment==1)x=(length-imageWidth)/2;
            c.drawBitmap(graphic,null,new RectF(x,(band-imageHeight)/2,x+imageWidth,(band+imageHeight)/2),p);
            if(alignment!=2)c.translate(imageWidth+inset,0);
            length-=imageWidth+inset;
        }
        float anchor=switch(alignment) {case 0 -> inset; case 1 -> length/2; default -> length-inset;};
        float font=band*size/200;
        line(c,p,title,anchor,band*(detail.isEmpty() ? .5f : .33f),length-inset*2,font,true);
        line(c,p,detail,anchor,band*(title.isEmpty() ? .5f : .74f),length-inset*2,font*.65f,false);
        return out;
    }

    private static void line(Canvas c, Paint p, String text, float x,float y,float width,float font,boolean bold) {
        if (text.isEmpty()) return;
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        p.setTextSize(font);
        if (p.measureText(text)>width) p.setTextSize(font*width/p.measureText(text));
        c.drawText(text,x,y-(p.ascent()+p.descent())*.5f,p);
    }
}
