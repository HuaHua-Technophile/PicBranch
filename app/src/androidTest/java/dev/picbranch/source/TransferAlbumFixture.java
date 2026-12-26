package dev.picbranch.source;

import dev.picbranch.core.AlbumStats;
import java.util.List;

/** Same volume, bucket and visible label. The destination must be resolved by its full path. */
public final class TransferAlbumFixture {
    private TransferAlbumFixture() {}

    public static List<SystemAlbum> albums() {
        return List.of(album("DCIM/Camera/"), album("Pictures/Camera/"));
    }

    private static SystemAlbum album(String path) {
        String volume = "external_primary";
        return new SystemAlbum(MediaAlbumSource.key(volume, "42", path), "Camera", volume,
                path, 0, 0, null, new AlbumStats(0, -1, -1, -1, -1, -1, -1));
    }
}
