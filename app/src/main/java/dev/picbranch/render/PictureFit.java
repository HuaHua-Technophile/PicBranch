package dev.picbranch.render;

import android.graphics.Matrix;

/** Shared scale rules for the picture viewer and its zoom illustrations. */
public final class PictureFit {
    private PictureFit(){}

    /** Rotate the decoded image first, then scale and mirror on the displayed axes. */
    public static void transform(Matrix matrix,float sourceWidth,float sourceHeight,int degrees,
                                 float sx,float sy,float cx,float cy){
        matrix.setTranslate(-sourceWidth*.5f,-sourceHeight*.5f);
        matrix.postRotate(degrees);
        matrix.postScale(sx,sy);
        matrix.postTranslate(cx,cy);
    }

    public static float scale(String fit,float sx,float sy,boolean horizontal){
        return switch(fit){
            case "cover" -> Math.max(sx,sy);
            case "stretch" -> horizontal?sx:sy;
            case "width" -> sx;
            case "height" -> sy;
            default -> Math.min(sx,sy);
        };
    }

    /** Image center displacement as a fraction of the scaled image size. */
    public static float initialOffset(float drawn,float viewport,int alignment){
        return (drawn-viewport)/(2*drawn)*(1-alignment);
    }

    public static float constrainOffset(float offset,float drawn,float viewport,boolean anchored){
        float edge=(drawn-viewport)/(2*drawn);
        float bound=anchored?Math.abs(edge):Math.max(0,edge);
        return Math.max(-bound,Math.min(bound,offset));
    }

    /** The interval visible in the viewport, using the image's displayed orientation. */
    public static Range visibleRange(float drawn,float viewport,float offset){
        float half=viewport/(2*drawn),center=.5f-offset;
        return new Range(Math.max(0,center-half),Math.min(1,center+half));
    }

    public record Range(float start,float end){}
}
