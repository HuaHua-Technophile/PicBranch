package dev.picbranch.ui;

/** A deliberate upward swipe on a fully visible page, outside the system navigation edge. */
final class ReaderDetailsSwipe {
    private ReaderDetailsSwipe() {}

    static boolean fits(float zoom,float drawnWidth,float drawnHeight,int width,int height){
        return Math.abs(zoom-1f)<.001f && drawnWidth>0 && drawnHeight>0
                && drawnWidth<=width+1 && drawnHeight<=height+1;
    }

    static boolean matches(float x,float y,float endX,float endY,int height,float density){
        float rise=y-endY;
        return y<height-32*density && rise>=Math.max(56*density,height*.1f)
                && rise>Math.abs(endX-x)*1.5f;
    }
}
