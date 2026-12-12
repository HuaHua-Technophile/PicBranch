package dev.picbranch;

import static org.junit.Assert.*;

import dev.picbranch.core.Entry;
import dev.picbranch.core.HomePhotoId;
import java.util.List;
import org.junit.Test;

public class SelectionPlaybackTest {
    @Test public void retainsSelectionOrderAcrossSourcesAndRemovesOnlyExactDuplicates() {
        String first = new HomePhotoId("local.cameras", "shared").packed();
        String second = new HomePhotoId("smb.backup", "shared").packed();
        var selected = List.of(photo(first), photo(second), photo(first));
        var queued = SelectionPlayback.tracks(Catalog.CUSTOM_FEED, selected);
        assertEquals(List.of(first, second), queued.stream().map(SelectionPlayback.Track::packedId)
                .collect(java.util.stream.Collectors.toList()));
        assertEquals("shared", queued.get(0).entry().id);
        assertEquals("shared", queued.get(1).entry().id);
    }

    @Test public void acceptsOnlyMediaAndNeverReadsMalformedAggregateIdsAsFileIds() {
        var photo = photo("photo");
        var video = new Entry("video", "Clip.mp4", "video/mp4", false, 12, 0);
        var folder = new Entry("folder", "Folder", "", true, 0, 0);
        assertTrue(SelectionPlayback.canQueue(List.of(photo, video)));
        assertFalse(SelectionPlayback.canQueue(List.of(photo, folder)));
        assertTrue(SelectionPlayback.tracks(Catalog.CUSTOM_FEED, List.of(photo)).isEmpty());
        assertEquals("local.camera", SelectionPlayback.tracks("local.camera", List.of(video))
                .get(0).source());
    }

    private static Entry photo(String id) { return new Entry(id, "Photo.jpg", "image/jpeg", false, 12, 0); }
}
