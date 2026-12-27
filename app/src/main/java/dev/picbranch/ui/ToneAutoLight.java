package dev.picbranch.ui;

/** One luminance distribution for all three channels. Transparent borders carry no weight. */
final class ToneAutoLight {
    private ToneAutoLight() {}

    static int[] curve(int[] pixels){
        long[] bins=new long[256];
        long total=0;
        for(int color:pixels){
            int a=color>>>24;
            int y=(54*(color>>16&255)+183*(color>>8&255)+19*(color&255)+128)>>8;
            bins[y]+=a;
            total+=a;
        }
        int[] map=new int[256];
        for(int i=0;i<256;i++)map[i]=i;
        if(total==0)return map;
        int low=0,high=255;
        long trim=total/100,left=trim,right=trim;
        while(bins[low]<=left)left-=bins[low++];
        while(bins[high]<=right)right-=bins[high--];
        if(high-low<4)return map; // Flat backgrounds and graphics should stay flat.
        long sum=0;
        for(int i=low;i<=high;i++)sum+=bins[i]*i;
        float center=(sum-left*low-right*high)/(float)(total-2*trim);
        float light=Math.max(-144,Math.min(144,(127.5f-center)*2.4f));
        float contrast=Math.max(0,Math.min(72,(212-(high-low))*.55f));
        // The combined slope stays positive and both endpoints are fixed. No hard clipping.
        for(int i=1;i<255;i++){
            float t=i/255f;
            map[i]=Math.round(i+t*(1-t)*(light+contrast*(2*t-1)));
        }
        return map;
    }
}
