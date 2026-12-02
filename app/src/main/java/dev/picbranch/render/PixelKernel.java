package dev.picbranch.render;

/** Pixel-centred separable reconstruction. Premultiplication avoids dark fringes at transparent edges. */
public final class PixelKernel {
    private static final int PHASES=256;
    private static final float[][] CUBIC=weights(2), LANCZOS=weights(3), LINEAR=weights(1);
    private PixelKernel(){}
    private static float[][] weights(int radius) {
        float[][] table=new float[PHASES][radius*2];
        for(int p=0;p<PHASES;p++) {
            double sum=0;
            for(int tap=0;tap<radius*2;tap++) {
                double x=Math.abs(tap-radius+1-p/(double)PHASES);
                double w;
                if(radius==1) w=Math.max(0,1-x);
                else if(radius==2) w=x<1 ? (1.5*x-2.5)*x*x+1 : x<2 ? ((-.5*x+2.5)*x-4)*x+2 : 0;
                else w=x==0 ? 1 : x>=3 ? 0 : Math.sin(Math.PI*x)*Math.sin(Math.PI*x/3)*3/(Math.PI*Math.PI*x*x);
                table[p][tap]=(float)w;sum+=w;
            }
            for(int t=0;t<radius*2;t++) table[p][t]/=(float)sum;
        }
        return table;
    }
    /** x=0 and y=0 denote the centre of the first pixel. */
    public static int sample(int[] pixels,int width,int height,float x,float y,int radius){
        int left=(int)Math.floor(x),top=(int)Math.floor(y);
        float[][] table=radius==3?LANCZOS:radius==2?CUBIC:LINEAR;
        float[] wx=table[Math.min(255,(int)((x-left)*PHASES))], wy=table[Math.min(255,(int)((y-top)*PHASES))];
        float a=0,r=0,g=0,b=0;
        for(int iy=0;iy<wy.length;iy++){
            int row=Math.max(0,Math.min(height-1,top-radius+1+iy))*width;
            for(int ix=0;ix<wx.length;ix++) {
                int color=pixels[row+Math.max(0,Math.min(width-1,left-radius+1+ix))];
                float alpha=(color>>>24), weighted=wx[ix]*wy[iy]*alpha;
                a+=weighted;r+=weighted*((color>>16)&255);g+=weighted*((color>>8)&255);b+=weighted*(color&255);
            }
        }
        if(a<.5f)return 0;
        return clamp(a)<<24|clamp(r/a)<<16|clamp(g/a)<<8|clamp(b/a);
    }
    static int clamp(float f){return Math.max(0,Math.min(255,Math.round(f)));}
    static int[] toneTable(int gamma,boolean lighten){
        int[] table=new int[256];double exponent=100d/gamma;
        for(int i=0;i<256;i++){
            double f=i/255d;
            if(lighten) f=.55*f+.45*Math.sqrt(f);
            table[i]=clamp((float)(255*Math.pow(f,exponent)));
        }
        return table;
    }
    static int tone(int c,int[] lut){
        return (c&0xff000000)|lut[c>>16&255]<<16|lut[c>>8&255]<<8|lut[c&255];
    }
    static int sharpen(int c,int left,int right,int top,int down){
        int out=c&0xff000000;
        for(int k=0;k<=16;k+=8){
            int a=c>>k&255;
            int neighbors=channel(left,k,a)+channel(right,k,a)+channel(top,k,a)+channel(down,k,a);
            out|=clamp(a+.40f*(4*a-neighbors))<<k;
        }
        return out;
    }
    private static int channel(int color,int shift,int fallback){return (color>>>24)==0?fallback:color>>shift&255;}
}
