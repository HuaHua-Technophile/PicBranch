package dev.picbranch.render;

/** Shared scale rules for the picture viewer and its zoom illustrations. */
public final class PictureFit {
    private PictureFit(){}

    public static float scale(String fit,float sx,float sy,boolean horizontal){
        return switch(fit){
            case "cover" -> Math.max(sx,sy);
            case "stretch" -> horizontal?sx:sy;
            case "width" -> sx;
            case "height" -> sy;
            default -> Math.min(sx,sy);
        };
    }
}
