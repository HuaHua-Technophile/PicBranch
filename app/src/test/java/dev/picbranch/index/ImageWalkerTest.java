package dev.picbranch.index;

import static org.junit.Assert.*;
import dev.picbranch.core.Cancel;
import dev.picbranch.core.Entry;
import dev.picbranch.core.Source;
import dev.picbranch.core.Sink;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class ImageWalkerTest {
    private interface Listing { void list(String id, Sink sink) throws IOException; }

    private static Source source(Listing listing) {
        return new Source() {
            @Override public String root() { return "0"; }
            @Override public void list(String id, Sink sink, Cancel cancel) throws IOException {
                listing.list(id, sink);
            }
            @Override public InputStream open(String id) { throw new AssertionError(); }
            @Override public void close() {}
        };
    }

    @Test public void localMimeAndExtensionOnlyRemoteMatchForNamedFiles() throws IOException {
        String[][] entries = {{"图.JPEG", "application/octet-stream"}, {"图.png", "image/png"},
                {"图.gif", "image/gif"}, {"图.svg", "image/svg+xml"}, {"图.tiff", "image/tiff"},
                {"图.txt", "image/png"}, {"图.webp", "image/webp"}, {"图.avif", "image/avif"}};
        List<String> known = Arrays.asList("图.JPEG", "图.png", "图.gif", "图.webp", "图.avif");
        for (boolean mimeAvailable : new boolean[]{true, false}) {
            List<String> result = new ArrayList<>();
            Source tree = source((id, sink) -> {
                for (String[] item : entries) {
                    sink.accept(new Entry(item[0], item[0], mimeAvailable ? item[1] : "", false, 0, 0));
                }
            });
            ImageWalker.walk(tree, () -> {}, e -> result.add(e.id));
            assertEquals(known, result);
        }
    }

    @Test public void extensionlessDocumentCanUseExactSupportedMime() throws IOException {
        Source tree = source((id,sink) -> {
            sink.accept(new Entry("ok", "照片", "IMAGE/JPEG", false, 0, 0));
            sink.accept(new Entry("no", "矢量图", "image/svg+xml", false, 0, 0));
        });
        List<String> result = new ArrayList<>();
        ImageWalker.walk(tree, () -> {}, e -> result.add(e.id));
        assertEquals(Arrays.asList("ok"), result);
    }

    @Test public void deepDirectoriesAreEnumeratedOnceAndCyclesAreIgnored() throws IOException {
        List<String> result = new ArrayList<>();
        int[] calls = {0};
        Source tree = source((id, sink) -> {
            calls[0]++;
            int level = Integer.parseInt(id);
            sink.accept(new Entry("0", "cycle", "", true, -1, -1));
            if (level == 8192) {
                sink.accept(new Entry("leaf", "相片.png", "", false, 9, 17));
            } else {
                Entry child = new Entry(Integer.toString(level + 1), "folder", "", true, -1, -1);
                sink.accept(child);
                sink.accept(child);
            }
        });
        ImageWalker.walk(tree, () -> {}, e -> result.add(e.id));
        assertEquals(8193, calls[0]);
        assertEquals(Arrays.asList("leaf"), result);
    }
}
