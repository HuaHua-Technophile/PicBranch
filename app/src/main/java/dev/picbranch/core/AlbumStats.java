package dev.picbranch.core;

/** Size of known images and the most recent timestamp for each field in an album. */
public record AlbumStats(long bytes,long modified,long created,long accessed,long changed,long added,long taken) {
    public long value(BrowseOrder order){
        return switch(order){
            case SIZE -> bytes;
            case MODIFIED -> modified;
            case CREATED -> created;
            case ACCESSED -> accessed;
            case CHANGED -> changed;
            case ADDED -> added;
            case TAKEN -> taken;
            default -> -1;
        };
    }
}
