package dev.picbranch.ui;

/** Converts a screen-relative turn to the per-photo rotation applied before mirroring. */
final class ReaderTransform {
    private ReaderTransform(){}

    static int automaticTurn(int mode,int viewportWidth,int viewportHeight,int imageWidth,int imageHeight){
        if(viewportWidth<=0 || viewportHeight<=viewportWidth || imageHeight<=0 || imageWidth<=imageHeight)return 0;
        return mode==1?-90:mode==2?90:0;
    }

    static int rotate(int current,int delta,boolean flipX,boolean flipY){
        // Exactly one reflection reverses the handedness of the screen axes.
        return Math.floorMod(current+(flipX!=flipY?-delta:delta),360);
    }
}
