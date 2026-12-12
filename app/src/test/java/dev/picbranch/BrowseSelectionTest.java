package dev.picbranch;

import org.junit.Test;
import static dev.picbranch.source.Sources.LibraryAccess.*;
import static org.junit.Assert.*;

public final class BrowseSelectionTest {
    @Test public void revokedFolderDropsOnlyItsAlbumAndItsOwnPhotos() {
        BrowseSelection selection=new BrowseSelection();
        String kept=new dev.picbranch.core.HomePhotoId("local.other","same-id").packed();
        selection.toggle("local.gone");
        selection.toggle(new dev.picbranch.core.HomePhotoId("local.gone","same-id").packed());
        selection.toggle(kept);
        assertTrue(selection.removeImports(java.util.Set.of("local.gone")));
        assertEquals(1,selection.count());
        assertTrue(selection.contains(kept));
        assertFalse(selection.removeImports(java.util.Set.of("local.gone")));
    }

    @Test public void replacingPartialPhotoGrantInvalidatesSelectionEvenAtSameTier() {
        BrowseSelection selection = new BrowseSelection();
        assertFalse(selection.refreshMediaAccess(PARTIAL, NONE, false));
        selection.toggle("photo-a");
        assertTrue(selection.refreshMediaAccess(PARTIAL, NONE, false));
        selection.clear();
        assertFalse(selection.active());
        assertFalse(selection.contains("photo-a"));
        assertEquals(0, selection.count());
    }

    @Test public void fullPhotoAccessSurvivesResumeUntilRevoked() {
        BrowseSelection selection = new BrowseSelection();
        selection.refreshMediaAccess(FULL, FULL, true);
        selection.toggle("album-a");
        assertFalse(selection.refreshMediaAccess(FULL, FULL, true));
        assertTrue(selection.contains("album-a"));
        assertTrue(selection.refreshMediaAccess(NONE, FULL, true));
    }

    @Test public void videoGrantChangesAffectAlbumsButNotPhotoOnlyFeeds() {
        BrowseSelection selection = new BrowseSelection();
        selection.refreshMediaAccess(FULL, FULL, false);
        selection.toggle("photo-a");
        assertFalse(selection.refreshMediaAccess(FULL, PARTIAL, false));
        assertFalse(selection.refreshMediaAccess(FULL, PARTIAL, false));
        selection.clear();
        selection.toggle("album-a");
        assertTrue(selection.refreshMediaAccess(FULL, PARTIAL, true));
        assertTrue(selection.refreshMediaAccess(FULL, NONE, true));
        assertFalse(selection.refreshMediaAccess(FULL, NONE, true));
    }
}
