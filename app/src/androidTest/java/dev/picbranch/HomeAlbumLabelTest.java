package dev.picbranch;

import org.junit.Test;
import static org.junit.Assert.*;

public final class HomeAlbumLabelTest {
    private static final LibraryShelf.Album ALBUM=new LibraryShelf.Album("media.test","照片","Pictures",12,null,1);

    @Test public void readingProgressRequiresTheCountField(){
        ReadingProgress.Mark mark=new ReadingProgress.Mark("fixture",4,12,null,false);
        assertNull(ALBUM.countOrProgressLabel(false,false,mark));
        assertEquals(AppLanguage.quantity(R.plurals.pb_home_photo_count,12,12),ALBUM.countOrProgressLabel(true,false,mark));
        assertNull(ALBUM.countOrProgressLabel(false,true,mark));
        assertEquals(AppLanguage.text(R.string.pb_reading_progress,5,12),ALBUM.countOrProgressLabel(true,true,mark));
    }

    @Test public void noReadingMarkLeavesOnlyTheOptionalCount(){
        assertNull(ALBUM.countOrProgressLabel(false,true,null));
        assertEquals(AppLanguage.quantity(R.plurals.pb_home_photo_count,12,12),ALBUM.countOrProgressLabel(true,true,null));
    }

    @Test public void combinedLabelUsesTheScopeOfTheStoredMark(){
        ReadingProgress.Mark mark=new ReadingProgress.Mark("fixture",0,3,"folder",true);
        assertEquals(AppLanguage.text(R.string.pb_reading_progress,1,3),ALBUM.countOrProgressLabel(true,true,mark));
    }

    @Test public void storedTotalStillWorksBeforeTheAlbumCountIsAvailable(){
        var album=new LibraryShelf.Album("local.test","照片","Pictures",0,null,1);
        ReadingProgress.Mark mark=new ReadingProgress.Mark("fixture",4,12,null,false);
        assertEquals(AppLanguage.text(R.string.pb_reading_progress,5,12),album.countOrProgressLabel(true,true,mark));
    }
}
