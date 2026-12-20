package dev.picbranch.source;

import android.content.ContentResolver;
import android.provider.MediaStore;
import java.io.IOException;
import static org.junit.Assert.*;

/** Exercise normal album discovery without enumerating other albums on the device. */
public final class ExifFixture {
    private ExifFixture(){}

    public static String albumKey(ContentResolver resolver,String directory)throws IOException{
        assertTrue(directory.matches("Pictures/PicBranch-Exif-[0-9a-f-]{36}/"));
        var albums=MediaAlbumSource.albums(resolver,directory);
        assertEquals(1,albums.size());
        SystemAlbum album=albums.get(0);
        assertEquals(MediaStore.VOLUME_EXTERNAL_PRIMARY,album.volume);
        assertEquals(directory,album.directory);
        assertEquals(2,album.count);
        return album.key;
    }
}
