package dev.picbranch.render;

/** Three 5x5 box passes. Each axis slides over a clamped edge, with one rounding per 2D pass. */
final class BackdropBlur {
    private BackdropBlur(){}
    private static long lanes(int color){
        return ((long)(color>>>16&255)<<32)|((long)(color>>>8&255)<<16)|(color&255);
    }
    private static int pixel(long sum){
        // Each 16-bit lane can hold 25 * 255, so summing RGB together cannot carry across channels.
        return 0xff000000 | (int)((sum>>>32)/25)<<16 | (int)(((sum>>>16)&65535)/25)<<8 | (int)((sum&65535)/25);
    }
    static int[] apply(int[] input,int w,int h){
        int[] output=input.clone();
        long[] horizontal=new long[w*h];
        for(int pass=0;pass<3;pass++) {
            for(int y=0;y<h;y++){
                int row=y*w;long sum=0;
                for(int i=-2;i<=2;i++)sum+=lanes(output[row+Math.max(0,Math.min(w-1,i))]);
                for(int x=0;x<w;x++){
                    horizontal[row+x]=sum;
                    sum+=lanes(output[row+Math.min(w-1,x+3)])-lanes(output[row+Math.max(0,x-2)]);
                }
            }
            for(int x=0;x<w;x++){
                long sum=0;
                for(int i=-2;i<=2;i++)sum+=horizontal[Math.max(0,Math.min(h-1,i))*w+x];
                for(int y=0;y<h;y++){
                    output[y*w+x]=pixel(sum);
                    sum+=horizontal[Math.min(h-1,y+3)*w+x]-horizontal[Math.max(0,y-2)*w+x];
                }
            }
        }
        return output;
    }
}
