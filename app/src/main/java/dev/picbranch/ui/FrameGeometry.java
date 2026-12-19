package dev.picbranch.ui;

/** Coordinates remain in source pixels until the final, bounded canvas is drawn. */
final class FrameGeometry {
    static final double[] RATIOS = {0, 1, 3d/4, 4d/3, 2d/3, 3d/2, 9d/16, 16d/9, 2.39};
    final int width, height;
    final double scale;
    final float x, y, band;

    FrameGeometry(int w, int h, int ratio, int padding, int edge, boolean caption) {
        double margin = Math.min(w,h) * padding / 200d;
        double target = ratio == 0 ? (double)w/h : RATIOS[ratio];

        band = caption ? (float)(.12 * Math.min(w,h)) : 0;
        double side = edge%2==1 ? band : 0;
        double top = edge%2==0 ? band : 0;
        // Explicit ratios describe the entire export. Original keeps the source composition and adds a strip.
        double frameWidth = w+2*margin+(ratio==0 ? 0 : side);
        double frameHeight = h+2*margin+(ratio==0 ? 0 : top);
        double canvasWidth = Math.max(frameWidth, frameHeight*target);
        double canvasHeight = canvasWidth / target;
        if (ratio==0) {
            canvasWidth+=side;
            canvasHeight+=top;
        }
        x = (float)((canvasWidth-side-w)*.5) + (edge==3 ? band : 0);
        y = (float)((canvasHeight-top-h)*.5) + (edge==2 ? band : 0);
        canvasWidth = Math.ceil(canvasWidth-1e-7);
        canvasHeight = Math.ceil(canvasHeight-1e-7);
        scale = Math.min(1, Math.min(8192 / Math.max(canvasWidth,canvasHeight),
                Math.sqrt(16000000 / (canvasWidth*canvasHeight))));
        width = Math.max(1,(int)Math.floor(canvasWidth*scale+1e-7));
        height = Math.max(1,(int)Math.floor(canvasHeight*scale+1e-7));
    }
}
