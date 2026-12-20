package dev.picbranch.ui;

import dev.picbranch.core.Entry;
import java.security.MessageDigest;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class PhotoRequestsTest {
    private static PhotoRequests.Photo photo(String key, String path, long modified, long generation) {
        return new PhotoRequests.Photo(key, new Entry(path, "同名.jpg", "", false, 330, modified), generation);
    }
    private static byte[] digest(PhotoRequests.Photo photo) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        photo.updateDiskCacheKey(md);
        return md.digest();
    }
    @Test public void cacheKeysSeparateSourcesSameNamesAndUnknownTimestamps() throws Exception {
        PhotoRequests.Photo a = photo("share1", "a/同名.jpg", 500, 1);
        assertEquals(a, photo("share1", "a/同名.jpg", 500, 20));
        for (PhotoRequests.Photo other : new PhotoRequests.Photo[]{
            photo("share2", "a/同名.jpg", 500, 1), photo("share1", "b/同名.jpg", 500, 1),
            photo("share1", "a/同名.jpg", 501, 1), photo("share", "1a/同名.jpg", 500, 1)}) {
            assertFalse(Arrays.equals(digest(a), digest(other)));
        }
        assertNotEquals(photo("share", "a.jpg", -1, 1), photo("share", "a.jpg", -1, 2));
        assertFalse(a.toString().contains("同名"));
    }
    @Test public void changedStampVersionsContentButAccessTimeDoesNot()throws Exception{
        Entry first=new Entry("a","a.jpg","",false,330,500,null,null,100,200,300);
        Entry viewed=new Entry("a","a.jpg","",false,330,500,null,null,100,201,300);
        Entry edited=new Entry("a","a.jpg","",false,330,500,null,null,100,201,301);
        var original=new PhotoRequests.Photo("share",first,1);
        var afterView=new PhotoRequests.Photo("share",viewed,2);
        var afterEdit=new PhotoRequests.Photo("share",edited,2);
        assertEquals(original,afterView);
        assertArrayEquals(digest(original),digest(afterView));
        assertNotEquals(original,afterEdit);
        assertFalse(Arrays.equals(digest(original),digest(afterEdit)));
        assertNotEquals(original.identity,afterEdit.identity);
    }

    @Test public void boundsFullDecodeOnTabletAndPanoramicViewport() {
        long heap = 128L << 20;
        for (int[] dims : new int[][]{{0,0}, {1080,2400}, {3840,2160}, {12000,210}, {210,12000}}) {
            int[] out = PhotoRequests.displaySize(dims[0], dims[1], heap);
            assertTrue(out[0] >= 1 && out[1] >= 1 && Math.max(out[0],out[1]) <= 3072);
            assertTrue((long)out[0] * out[1] <= heap / 64);
        }
    }
}
