package dev.picbranch.ui;

/** Converts a screen-relative turn to the per-photo rotation applied before mirroring. */
final class ReaderTransform {
    private ReaderTransform(){}

    static int rotate(int current,int delta,boolean flipX,boolean flipY){
        // Exactly one reflection reverses the handedness of the screen axes.
        return Math.floorMod(current+(flipX!=flipY?-delta:delta),360);
    }
}
