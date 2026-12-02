package dev.picbranch;

/** Generates an Android 4×5 color matrix in unpremultiplied 0–255 RGBA space. */
final class ToneMatrix {
    private ToneMatrix() {}

    static float[] of(int hue,int brightness,boolean negative,boolean monochrome) {
        float[] rgb;
        if (monochrome) {
            rgb = new float[]{.2126f,.7152f,.0722f, .2126f,.7152f,.0722f, .2126f,.7152f,.0722f};
        } else {
            // Hue-rotation coefficients from Filter Effects Module Level 1, feColorMatrix.
            double radians=Math.toRadians(hue);
            float c=(float)Math.cos(radians), s=(float)Math.sin(radians);
            rgb = new float[]{
                    .213f + .787f*c - .213f*s, .715f - .715f*c - .715f*s, .072f - .072f*c + .928f*s,
                    .213f - .213f*c + .143f*s, .715f + .285f*c + .140f*s, .072f - .072f*c - .283f*s,
                    .213f - .213f*c - .787f*s, .715f - .715f*c + .715f*s, .072f + .928f*c + .072f*s};
        }
        float[] matrix = new float[20];
        float multiplier = negative ? -1f : 1f;
        float offset = (negative ? 255f : 0f) + 255f * brightness / 100f;
        for (int row=0; row<3; row++) {
            for (int column=0; column<3; column++) matrix[row*5+column]=multiplier*rgb[row*3+column];
            matrix[row*5+4]=offset;
        }
        matrix[18]=1f;
        return matrix;
    }
}
