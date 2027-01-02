package dev.picbranch;

import dev.picbranch.core.Entry;
import org.junit.Test;

import static org.junit.Assert.*;

public final class BrowseVisualTest {
    private Catalog.State scan(int resource,boolean running,boolean complete,boolean readingTimes){
        return new Catalog.State(12,resource,running,complete,readingTimes,1,1);
    }

    @Test public void completedListingHidesStatusAndCancelledListingRemainsMarked(){
        assertEquals(0,BrowseVisual.scanLabel(null));
        assertEquals(0,BrowseVisual.scanLabel(scan(R.string.pb_scan_complete,false,true,false)));
        assertEquals(R.string.pb_scan_cancelled,BrowseVisual.scanLabel(scan(R.string.pb_scan_cancelled,false,false,false)));
        assertEquals(R.string.pb_scan_running,BrowseVisual.scanLabel(scan(R.string.pb_scan_running,true,false,false)));
    }

    @Test public void incompleteListingCanStillBeReadingCaptureTimes(){
        Catalog.State reading=scan(R.string.pb_scan_reading_capture,false,false,true);
        assertEquals(R.string.pb_visual_scan_incomplete_capture,BrowseVisual.scanLabel(reading));
        assertEquals(R.drawable.ic_visual_alert,BrowseVisual.scanIcon(reading));
    }

    @Test public void onlyPendingDimensionsDelayAnOtherwiseCompleteEmptySearch(){
        Catalog.State reading=scan(R.string.pb_scan_reading_capture,false,true,true);
        Catalog.State done=scan(R.string.pb_scan_complete,false,true,false);
        String exact=dev.picbranch.core.PhotoSearch.withPixels("",new dev.picbranch.core.PhotoSearch.Pixels(1080,1080,0,0));
        assertEquals(R.string.pb_explorer_searching,BrowseVisual.emptySearch(reading,exact,true));
        assertEquals(R.string.pb_explorer_no_results,BrowseVisual.emptySearch(done,exact,true));
        assertEquals(R.string.pb_explorer_no_results,BrowseVisual.emptySearch(reading,"IMG",true));
        assertEquals(R.string.pb_explorer_searching,BrowseVisual.emptySearch(done,"IMG",false));
    }

    @Test public void metadataStatesDoNotSuggestTheFolderInventoryIsIncomplete(){
        Catalog.State reading=scan(R.string.pb_scan_reading_capture,false,true,true);
        assertEquals(R.string.pb_scan_reading_capture,BrowseVisual.scanLabel(reading));
        assertEquals(R.drawable.ic_explorer_refresh,BrowseVisual.scanIcon(reading));
        assertEquals(R.string.pb_scan_capture_partial,
                BrowseVisual.scanLabel(scan(R.string.pb_scan_capture_partial,false,true,false)));
    }

    @Test public void matchingOnlyTheCombinedTitleAndPathShowsTheLocationReason(){
        SearchQuery query=new SearchQuery("Lakes wetLANDS");
        assertTrue(query.needsLocation("01 Lakes","Atlas/Wetlands"));
        assertFalse(query.needsLocation("Wetlands Lakes","Atlas/Wetlands"));
        assertFalse(query.needsLocation("01 Lakes","Atlas/Channels"));
        assertFalse(new SearchQuery("").needsLocation("01 Lakes","Atlas/Wetlands"));
    }

    @Test public void parentInstructionsUseTheSourceNameAndRespectTheShareRoot(){
        LibraryShelf.Album local=new LibraryShelf.Album("local.lakes","Lakes","Download/Lakes",
                4,null,1,1,"Holiday photos",null);
        assertEquals("Holiday photos",local.title());
        assertEquals("Lakes",local.sourceName());
        assertFalse(local.shareRoot());
        LibraryShelf.Album share=new LibraryShelf.Album("smb.archive","nas/Photos","nas/Photos",4,null,1);
        assertEquals("Photos",share.sourceName());
        assertTrue(share.shareRoot());
        LibraryShelf.Album subfolder=new LibraryShelf.Album("smb.trips","nas/Photos/Trips","nas/Photos/Trips",4,null,1);
        assertEquals("Trips",subfolder.sourceName());
        assertFalse(subfolder.shareRoot());
    }

    @Test public void ordinaryFileGlyphUsesMimeAndNotTheVisibleName(){
        assertEquals(R.drawable.ic_visual_pdf,ExplorerRows.kindIcon(new Entry("1","Note","application/pdf",false,0,0)));
        assertEquals(R.drawable.ic_visual_text,ExplorerRows.kindIcon(new Entry("2","Note","text/plain",false,0,0)));
        assertEquals(R.drawable.ic_visual_audio,ExplorerRows.kindIcon(new Entry("3","Note","audio/ogg",false,0,0)));
        assertEquals(R.drawable.ic_visual_archive,ExplorerRows.kindIcon(new Entry("4","Note","application/zip",false,0,0)));
        assertEquals(R.drawable.ic_explorer_file,ExplorerRows.kindIcon(new Entry("5","Note.pdf",null,false,0,0)));
    }
}
