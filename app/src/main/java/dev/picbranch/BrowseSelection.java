package dev.picbranch;

import java.util.HashSet;
import java.util.Set;

/** The current page's choices, independent of adapter positions and row recycling. */
final class BrowseSelection {
    private final Set<String> keys = new HashSet<>();
    private boolean active;

    boolean active() { return active; }
    boolean contains(String key) { return keys.contains(key); }
    int count() { return keys.size(); }

    void start() { active = true; }

    void toggle(String key) {
        start();
        if (!keys.remove(key)) keys.add(key);
    }

    boolean remove(String key) { return keys.remove(key); }

    void clear() {
        active = false;
        keys.clear();
    }
}
