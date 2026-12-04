package dev.picbranch;

/** Shared dimensions for album and file lists. */
enum ListDensity {
    COMPACT("紧凑",52,36,2), STANDARD("标准",60,50,5), ROOMY("宽松",80,64,8);

    final String label;
    final int rowDp,thumbnailDp,insetDp;

    ListDensity(String label,int rowDp,int thumbnailDp,int insetDp){
        this.label=label;
        this.rowDp=rowDp;
        this.thumbnailDp=thumbnailDp;
        this.insetDp=insetDp;
    }

    static ListDensity fromName(String name){
        for(ListDensity density:values())if(density.name().equals(name))return density;
        return STANDARD;
    }
}
