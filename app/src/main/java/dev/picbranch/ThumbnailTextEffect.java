package dev.picbranch;

/** The effect used on photo captions and the separately remembered strength of each mode. */
record ThumbnailTextEffect(Mode mode,Level shadow,Level outline) {
    enum Mode { SHADOW, OUTLINE }

    enum Level {
        FINE(.75f,0xa8,.35f),
        STANDARD(1.25f,0xd0,.55f),
        PRONOUNCED(1.65f,0xe0,.75f),
        STRONG(2.1f,0xf0,.95f);

        final float shadowRadiusDp,outlineEdgeDp;
        final int shadowAlpha;

        Level(float shadowRadiusDp,int shadowAlpha,float outlineEdgeDp){
            this.shadowRadiusDp=shadowRadiusDp;
            this.shadowAlpha=shadowAlpha;
            this.outlineEdgeDp=outlineEdgeDp;
        }
    }

    static final ThumbnailTextEffect DEFAULT=new ThumbnailTextEffect(Mode.SHADOW,Level.STANDARD,Level.STANDARD);

    static ThumbnailTextEffect parse(String mode,String shadow,String outline){
        return new ThumbnailTextEffect(read(mode,DEFAULT.mode),read(shadow,DEFAULT.shadow),read(outline,DEFAULT.outline));
    }

    private static <T extends Enum<T>> T read(String name,T fallback){
        if(name==null || name.equals(fallback.name()))return fallback;
        try{return Enum.valueOf(fallback.getDeclaringClass(),name);}
        catch(IllegalArgumentException invalid){return fallback;}
    }

    Level level(){return mode==Mode.SHADOW?shadow:outline;}

    ThumbnailTextEffect withMode(Mode value){return new ThumbnailTextEffect(value,shadow,outline);}

    ThumbnailTextEffect withLevel(Level value){
        return mode==Mode.SHADOW?new ThumbnailTextEffect(mode,value,outline):new ThumbnailTextEffect(mode,shadow,value);
    }
}
