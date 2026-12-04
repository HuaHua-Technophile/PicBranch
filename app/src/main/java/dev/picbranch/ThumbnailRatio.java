package dev.picbranch;

/** Aspect ratios shared by album covers and the explorer grid. */
enum ThumbnailRatio {
    SQUARE("1:1",1,1), CLASSIC("3:4",3,4), PORTRAIT("2:3",2,3);

    final String label;
    final int width,height;

    ThumbnailRatio(String label,int width,int height){
        this.label=label;
        this.width=width;
        this.height=height;
    }

    int heightFor(int widthPx){return Math.round(widthPx*height/(float)width);}

    static ThumbnailRatio fromLabel(String label){
        for(ThumbnailRatio ratio:values())if(ratio.label.equals(label))return ratio;
        return SQUARE;
    }
}
