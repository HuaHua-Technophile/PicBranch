package dev.picbranch;

import dev.picbranch.core.HomePhotoId;
import dev.picbranch.source.Sources.LibraryAccess;
import java.util.HashSet;
import java.util.Set;

/** The current page's choices, independent of adapter positions and row recycling. */
final class BrowseSelection {
    private final Set<String> keys = new HashSet<>();
    private boolean active;
    private LibraryAccess photoAccess, videoAccess;

    boolean active() { return active; }
    boolean contains(String key) { return keys.contains(key); }
    int count() { return keys.size(); }
    Set<String> snapshot() { return Set.copyOf(keys); }

    void start() { active = true; }

    void toggle(String key) {
        start();
        if (!keys.remove(key)) keys.add(key);
    }

    boolean remove(String key) { return keys.remove(key); }

    boolean removeImports(Set<String> removed) {
        return keys.removeIf(key -> {
            HomePhotoId photo=HomePhotoId.unpack(key);
            return removed.contains(photo==null ? key : photo.source());
        });
    }

    /** A partial grant can select different files without changing its permission tier. */
    boolean refreshMediaAccess(LibraryAccess photos, LibraryAccess videos, boolean includeVideos) {
        boolean invalidated = photos != photoAccess || photos == LibraryAccess.PARTIAL
                || (includeVideos && (videos != videoAccess || videos == LibraryAccess.PARTIAL));
        photoAccess = photos;
        videoAccess = videos;
        return active && invalidated;
    }

    void clear() {
        active = false;
        keys.clear();
    }
}
