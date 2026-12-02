package dev.picbranch.source;

import java.io.IOException;
import org.junit.Test;
import static org.junit.Assert.*;

public class SmbEndpointTest {
    @Test public void roundTripDistinguishesPathsAndPreservesUnicode() throws IOException {
        try (SmbEndpoint first = new SmbEndpoint("EXAMPLE", 1445, "图库", "/相册\\旅行/", "", "审阅",
                "密\u0000码🥝".toCharArray()); SmbEndpoint copy = SmbEndpoint.decode(first.encode())) {
            assertArrayEquals(first.password, copy.password);
            assertEquals("example", copy.host);
            assertEquals("相册\\旅行\\a\\同名.jpg", copy.remote("a/同名.jpg"));
            assertNotEquals(copy.remote("a/同名.jpg"), copy.remote("b/同名.jpg"));
            assertThrows(IOException.class, () -> copy.remote("a/../b/同名.jpg"));
            assertThrows(IOException.class, () -> copy.remote("/b"));
        }
    }
}
