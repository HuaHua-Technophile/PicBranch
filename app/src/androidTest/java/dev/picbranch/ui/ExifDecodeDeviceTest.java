package dev.picbranch.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.FutureTarget;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import dev.picbranch.DisplayPrefsRule;
import dev.picbranch.core.Entry;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.CRC32;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion = 27)
public final class ExifDecodeDeviceTest {
    // TIFF header and one IFD entry with orientation 6 (90° clockwise).
    private static final byte[] ROTATED_EXIF = {'I','I',42,0,8,0,0,0,1,0,0x12,1,3,0,1,0,0,0,6,0,0,0,0,0,0,0};
    @Rule public final DisplayPrefsRule displayPrefs = new DisplayPrefsRule();
    private final Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

    @Test public void largePngLoadsFromNonRewindableSource() throws Exception {
        File file = File.createTempFile("large-png", ".png", context.getCacheDir());
        try {
            writeNoisePng(file);
            assertTrue("PNG must exceed Glide's EXIF rewind limit", file.length() > 5L * 1024 * 1024);

            String key = install(file);
            assertThumbnail(key, file, true, 256, 256);
            int[] full = fullSize(photo(key, file, "full"), false);
            assertEquals(4f / 3f, full[0] / (float) full[1], 0.01f);
            try (FileInputStream stream = new FileInputStream(file)) {
                assertFalse(stream.markSupported());
                assertArrayEquals(new int[]{1600,1200}, OriginalSize.measure(context, stream, true));
            }
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test public void pngExifBeforeIdatStillRotates() throws Exception {
        File file = File.createTempFile("oriented-png", ".png", context.getCacheDir());
        try {
            writeRotatedPng(file, false);
            String key = install(file);
            assertThumbnail(key, file, false, 40, 80);
            assertArrayEquals(new int[]{40,80}, fullSize(photo(key, file, "full"), false));
            try (FileInputStream stream = new FileInputStream(file)) {
                assertArrayEquals(new int[]{40,80}, OriginalSize.measure(context, stream, true));
            }
            try (FileInputStream stream = new FileInputStream(file)) {
                assertArrayEquals(new int[]{80,40}, OriginalSize.measure(context, stream, false));
            }
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test public void legacyPngExifAfterIdatStillRotates() throws Exception {
        File file = File.createTempFile("legacy-oriented-png", ".png", context.getCacheDir());
        try {
            writeRotatedPng(file, true);
            assertThumbnail(install(file), file, false, 40, 80);
            try (FileInputStream stream = new FileInputStream(file)) {
                assertArrayEquals(new int[]{40,80}, OriginalSize.measure(context, stream, true));
            }
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test @SdkSuppress(minSdkVersion = 30)
    public void largeAnimatedWebpLoadsAndRetainsAnimation() throws Exception {
        File file = File.createTempFile("large-animated-webp", ".webp", context.getCacheDir());
        try {
            writeAnimatedWebp(file);
            assertTrue("WebP must exceed Glide's EXIF rewind limit", file.length() > 5L * 1024 * 1024);
            String key = install(file);
            FutureTarget<Drawable> thumbnail = PhotoRequests.thumbnail(Glide.with(context), photo(key, file, "thumbnail"))
                    .submit(PhotoRequests.THUMB_SIZE, PhotoRequests.THUMB_SIZE);
            try {
                assertTrue("Animated WebP thumbnail should retain animation", thumbnail.get(15, TimeUnit.SECONDS) instanceof Animatable);
            } finally {
                Glide.with(context).clear(thumbnail);
            }
            int[] full = fullSize(photo(key, file, "full"), true);
            assertEquals(3f / 2f, full[0] / (float) full[1], 0.01f);
            try (FileInputStream stream = new FileInputStream(file)) {
                assertArrayEquals(new int[]{1800,1200}, OriginalSize.measure(context, stream, true));
            }
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test @SdkSuppress(minSdkVersion = 30)
    public void webpExifAfterOddSizedChunkStillRotates() throws Exception {
        File file = File.createTempFile("oriented-webp", ".webp", context.getCacheDir());
        try {
            writeRotatedWebp(file);
            String key = install(file);
            assertThumbnail(key, file, false, 40, 80);
            try (FileInputStream stream = new FileInputStream(file)) {
                assertArrayEquals(new int[]{40,80}, OriginalSize.measure(context, stream, true));
            }
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    private String install(File file) {
        String key = "exif-decode-test." + UUID.randomUUID();
        UiImageFixture.install(context, key, file);
        return key;
    }

    private static PhotoRequests.Photo photo(String key, File file, String request) {
        String mime = file.getName().endsWith(".webp") ? "image/webp" : "image/png";
        Entry entry = new Entry(request, file.getName(), mime, false, file.length(), file.lastModified());
        return new PhotoRequests.Photo(key, entry, 1);
    }

    private void assertThumbnail(String key, File file, boolean crop, int width, int height) throws Exception {
        FutureTarget<Drawable> request = PhotoRequests.thumbnail(Glide.with(context), photo(key, file, "thumbnail"), crop)
                .submit(PhotoRequests.THUMB_SIZE, PhotoRequests.THUMB_SIZE);
        try {
            assertArrayEquals(new int[]{width,height}, dimensions(request.get(15, TimeUnit.SECONDS)));
        } finally {
            Glide.with(context).clear(request);
        }
    }

    private int[] fullSize(PhotoRequests.Photo photo, boolean expectAnimation) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<int[]> size = new AtomicReference<>();
        AtomicReference<GlideException> error = new AtomicReference<>();
        AtomicReference<ImageView> target = new AtomicReference<>();
        AtomicBoolean animation = new AtomicBoolean();
        try {
            onMain(() -> {
                ImageView image = new ImageView(context);
                target.set(image);
                PhotoRequests.full(Glide.with(context), photo, image, 360, 480, new RequestListener<Drawable>() {
                    @Override public boolean onLoadFailed(GlideException e, Object model, Target<Drawable> view, boolean first) {
                        error.set(e);
                        done.countDown();
                        return false;
                    }

                    @Override public boolean onResourceReady(Drawable image, Object model, Target<Drawable> view,
                            DataSource source, boolean first) {
                        animation.set(image instanceof Animatable);
                        size.set(dimensions(image));
                        done.countDown();
                        return false;
                    }
                });
            });
            assertTrue("Full image request timed out", done.await(15, TimeUnit.SECONDS));
            if (error.get() != null) throw error.get();
            assertNotNull(size.get());
            assertEquals("Full image animation", expectAnimation, animation.get());
            return size.get();
        } finally {
            onMain(() -> { if (target.get() != null) Glide.with(context).clear(target.get()); });
        }
    }

    private static int[] dimensions(Drawable drawable) {
        return new int[]{drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight()};
    }

    private static void onMain(Runnable action) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(action);
    }

    private static void writeNoisePng(File file) throws Exception {
        int width = 1600, height = 1200;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        try (FileOutputStream out = new FileOutputStream(file)) {
            bitmap.setHasAlpha(false);
            paintNoise(bitmap);
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out));
        } finally {
            bitmap.recycle();
        }
    }

    private static void paintNoise(Bitmap bitmap) {
        int width = bitmap.getWidth();
        Random random = new Random(123);
        int[] row = new int[width];
        for (int y = 0; y < bitmap.getHeight(); y++) {
            for (int x = 0; x < width; x++) row[x] = 0xff000000 | random.nextInt(1 << 24);
            bitmap.setPixels(row, 0, width, 0, y, width, 1);
        }
    }

    private static void writeRotatedPng(File file, boolean afterImageData) throws Exception {
        byte[] png = UiImageFixture.png(Color.BLUE, 80, 40);
        byte[] type = {'e','X','I','f'};
        CRC32 crc = new CRC32();
        crc.update(type);
        crc.update(ROTATED_EXIF);
        int position = afterImageData ? png.length - 12 : 8 + 12 + 13;
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(file))) {
            out.write(png, 0, position);
            out.writeInt(ROTATED_EXIF.length);
            out.write(type);
            out.write(ROTATED_EXIF);
            out.writeInt((int) crc.getValue());
            out.write(png, position, png.length - position);
        }
    }

    @androidx.annotation.RequiresApi(30)
    private static void writeAnimatedWebp(File file) throws Exception {
        int width = 1800, height = 1200;
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        try {
            paintNoise(bitmap);
            bitmap.setPixel(0, 0, Color.TRANSPARENT);
            byte[] first = webpBitstream(bitmap);
            bitmap.eraseColor(Color.BLUE);
            byte[] second = webpBitstream(bitmap);
            byte[] header = webpFlags(0x12, width, height);
            int animatedChunkBytes = 14;
            int frameHeaders = 2 * (8 + 16);
            try (DataOutputStream out = new DataOutputStream(new FileOutputStream(file))) {
                writeWebpHeader(out, header, animatedChunkBytes + frameHeaders + first.length + second.length);
                webpChunk(out, "ANIM", new byte[6]);
                writeWebpFrame(out, first, width, height);
                writeWebpFrame(out, second, width, height);
            }
        } finally {
            bitmap.recycle();
        }
    }

    @androidx.annotation.RequiresApi(30)
    private static void writeRotatedWebp(File file) throws Exception {
        Bitmap bitmap = Bitmap.createBitmap(80, 40, Bitmap.Config.ARGB_8888);
        try {
            bitmap.eraseColor(Color.BLUE);
            byte[] bitstream = webpBitstream(bitmap);
            byte[] header = webpFlags(0x08, 80, 40);
            int metadataBytes = 10 + 8 + ROTATED_EXIF.length;
            try (DataOutputStream out = new DataOutputStream(new FileOutputStream(file))) {
                writeWebpHeader(out, header, bitstream.length + metadataBytes);
                out.write(bitstream);
                webpChunk(out, "JUNK", new byte[]{1});
                webpChunk(out, "EXIF", ROTATED_EXIF);
            }
        } finally {
            bitmap.recycle();
        }
    }

    @androidx.annotation.RequiresApi(30)
    private static byte[] webpBitstream(Bitmap bitmap) {
        ByteArrayOutputStream encoded = new ByteArrayOutputStream();
        assertTrue(bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSLESS, 0, encoded));
        byte[] bytes = encoded.toByteArray();
        ByteBuffer chunks = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        chunks.position(12);
        while (chunks.remaining() >= 8) {
            int start = chunks.position();
            int type = chunks.getInt();
            int length = chunks.getInt();
            int end = chunks.position() + length + (length & 1);
            if (type == 0x4c385056) return Arrays.copyOfRange(bytes, start, end); // VP8L
            chunks.position(end);
        }
        throw new AssertionError("Lossless WebP encoder did not produce a VP8L chunk");
    }

    private static byte[] webpFlags(int flags, int width, int height) {
        return new byte[]{(byte) flags,0,0,0, (byte)(width-1),(byte)((width-1) >> 8),0,
                (byte)(height-1),(byte)((height-1) >> 8),0};
    }

    private static void writeWebpHeader(DataOutputStream out, byte[] extended, int followingBytes) throws Exception {
        out.writeBytes("RIFF");
        out.writeInt(Integer.reverseBytes(4 + 8 + extended.length + followingBytes));
        out.writeBytes("WEBP");
        webpChunk(out, "VP8X", extended);
    }

    private static void writeWebpFrame(DataOutputStream out, byte[] bitstream, int width, int height) throws Exception {
        out.writeBytes("ANMF");
        out.writeInt(Integer.reverseBytes(16 + bitstream.length));
        out.write(new byte[]{0,0,0, 0,0,0, (byte)(width-1),(byte)((width-1) >> 8),0,
                (byte)(height-1),(byte)((height-1) >> 8),0, 100,0,0, 2});
        out.write(bitstream);
    }

    private static void webpChunk(DataOutputStream out, String type, byte[] payload) throws Exception {
        out.writeBytes(type);
        out.writeInt(Integer.reverseBytes(payload.length));
        out.write(payload);
        if ((payload.length & 1) != 0) out.writeByte(0);
    }
}
