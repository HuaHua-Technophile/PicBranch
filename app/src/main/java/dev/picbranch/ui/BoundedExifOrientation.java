package dev.picbranch.ui;

import androidx.annotation.NonNull;
import androidx.exifinterface.media.ExifInterface;
import com.bumptech.glide.Registry;
import com.bumptech.glide.load.ImageHeaderParser;
import com.bumptech.glide.load.engine.bitmap_recycle.ArrayPool;
import com.bumptech.glide.load.resource.bitmap.ExifInterfaceImageHeaderParser;
import com.bumptech.glide.util.ByteBufferUtil;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32;

/** Keeps PNG and WebP orientation reads within Glide's stream rewind window. */
final class BoundedExifOrientation implements ImageHeaderParser {
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10};
    private static final byte[] EXIF_PREFIX = {'E', 'x', 'i', 'f', 0, 0};
    private static final byte[] PNG_EXIF_NAME = {'e', 'X', 'I', 'f'};
    private static final int PNG_EXIF_CHUNK = 0x65584966;
    private static final int PNG_END_CHUNK = 0x49454e44;
    private static final int PNG_CHUNK_OVERHEAD = 12;
    private static final int RIFF_SIGNATURE = 0x52494646;
    private static final int WEBP_SIGNATURE = 0x57454250;
    private static final int WEBP_EXTENDED_CHUNK = 0x56503858;
    private static final int WEBP_EXIF_CHUNK = 0x45584946;
    private static final int WEBP_EXTENDED_LENGTH = 10;
    private static final int WEBP_EXIF_FLAG = 0x08;
    private static final int WEBP_HEADER_LENGTH = 12;
    private static final int WEBP_CHUNK_OVERHEAD = 8;
    // Leave room in Glide's 5 MiB rewind buffer, including when EXIF follows a small image payload.
    private static final int HEADER_LIMIT = 1024 * 1024;

    private final ImageHeaderParser fallback;

    private BoundedExifOrientation(ImageHeaderParser fallback) {
        this.fallback = fallback;
    }

    static void install(Registry registry) {
        // Replace only the fallback that scans image payloads for EXIF.
        List<ImageHeaderParser> parsers = registry.getImageHeaderParsers();
        for (int index = 0; index < parsers.size(); index++) {
            ImageHeaderParser parser = parsers.get(index);
            if (parser instanceof ExifInterfaceImageHeaderParser) {
                parsers.set(index, new BoundedExifOrientation(parser));
            }
        }
    }

    @Override @NonNull public ImageType getType(@NonNull InputStream input) throws IOException {
        return fallback.getType(input);
    }

    @Override @NonNull public ImageType getType(@NonNull ByteBuffer data) throws IOException {
        return fallback.getType(data);
    }

    @Override public boolean hasJpegMpf(@NonNull InputStream input, @NonNull ArrayPool pool) throws IOException {
        return fallback.hasJpegMpf(input, pool);
    }

    @Override public boolean hasJpegMpf(@NonNull ByteBuffer data, @NonNull ArrayPool pool) throws IOException {
        return fallback.hasJpegMpf(data.asReadOnlyBuffer(), pool);
    }

    @Override public int getOrientation(@NonNull ByteBuffer data, @NonNull ArrayPool pool) throws IOException {
        return getOrientation(ByteBufferUtil.toStream(data.asReadOnlyBuffer()), pool);
    }

    @Override public int getOrientation(@NonNull InputStream source, @NonNull ArrayPool pool) throws IOException {
        PushbackInputStream input = new PushbackInputStream(source, WEBP_HEADER_LENGTH);
        byte[] signature = new byte[WEBP_HEADER_LENGTH];
        int read = 0;
        while (read < signature.length) {
            int value = input.read();
            if (value < 0) break;
            signature[read++] = (byte) value;
        }
        try {
            if (read >= PNG_SIGNATURE.length && startsWith(signature, 0, PNG_SIGNATURE)) {
                input.unread(signature, PNG_SIGNATURE.length, read - PNG_SIGNATURE.length);
                return readPngOrientation(new DataInputStream(input));
            }
            if (read == WEBP_HEADER_LENGTH) {
                ByteBuffer header = ByteBuffer.wrap(signature);
                if (header.getInt(0) == RIFF_SIGNATURE && header.getInt(8) == WEBP_SIGNATURE) {
                    return readWebpOrientation(new DataInputStream(input), unsignedLittleEndian(header.getInt(4)));
                }
            }
        } catch (EOFException truncatedHeader) {
            // Orientation is optional. Let the image decoder decide whether the pixels can be read.
            return UNKNOWN_ORIENTATION;
        }
        input.unread(signature, 0, read);
        return fallback.getOrientation(input, pool);
    }

    private static int readPngOrientation(DataInputStream input) throws IOException {
        int remaining = HEADER_LIMIT - PNG_SIGNATURE.length;
        while (remaining >= PNG_CHUNK_OVERHEAD) {
            int length = input.readInt();
            int type = input.readInt();
            if (type == PNG_END_CHUNK || length < 0 || length > remaining - PNG_CHUNK_OVERHEAD) break;
            if (type == PNG_EXIF_CHUNK) {
                byte[] bytes = readExifBytes(input, length);
                CRC32 crc = new CRC32();
                crc.update(PNG_EXIF_NAME);
                crc.update(bytes, EXIF_PREFIX.length, length);
                return (int) crc.getValue() == input.readInt() ? readExifOrientation(bytes, 0) : UNKNOWN_ORIENTATION;
            }
            skipFully(input, length + Integer.BYTES);
            remaining -= length + PNG_CHUNK_OVERHEAD;
        }
        return UNKNOWN_ORIENTATION;
    }

    private static int readWebpOrientation(DataInputStream input, long riffSize) throws IOException {
        // The RIFF size includes the four bytes for the WEBP identifier and excludes trailing data.
        if (riffSize < Integer.BYTES || (riffSize & 1) != 0) return UNKNOWN_ORIENTATION;
        int remaining = (int) Math.min(HEADER_LIMIT - WEBP_HEADER_LENGTH, riffSize - Integer.BYTES);
        while (remaining >= WEBP_CHUNK_OVERHEAD) {
            int type = input.readInt();
            long length = unsignedLittleEndian(input.readInt());
            long paddedLength = length + (length & 1);
            if (paddedLength > remaining - WEBP_CHUNK_OVERHEAD) break;
            int skip = (int) paddedLength;
            if (type == WEBP_EXTENDED_CHUNK && length == WEBP_EXTENDED_LENGTH) {
                // A standard VP8X header can tell us there is no EXIF before we reach large frames.
                if ((input.readUnsignedByte() & WEBP_EXIF_FLAG) == 0) return UNKNOWN_ORIENTATION;
                skip--;
            }
            if (type == WEBP_EXIF_CHUNK) {
                byte[] bytes = readExifBytes(input, (int) length);
                if (length != paddedLength) input.readByte();
                int offset = length >= EXIF_PREFIX.length && startsWith(bytes, EXIF_PREFIX.length, EXIF_PREFIX)
                        ? EXIF_PREFIX.length : 0;
                return readExifOrientation(bytes, offset);
            }
            skipFully(input, skip);
            remaining -= WEBP_CHUNK_OVERHEAD + (int) paddedLength;
        }
        return UNKNOWN_ORIENTATION;
    }

    private static long unsignedLittleEndian(int value) {
        return Integer.toUnsignedLong(Integer.reverseBytes(value));
    }

    private static boolean startsWith(byte[] bytes, int offset, byte[] prefix) {
        for (int index = 0; index < prefix.length; index++) {
            if (bytes[offset + index] != prefix[index]) return false;
        }
        return true;
    }

    private static void skipFully(DataInputStream input, int remaining) throws IOException {
        while (remaining > 0) {
            int skipped = input.skipBytes(remaining);
            if (skipped == 0) {
                input.readByte();
                skipped = 1;
            }
            remaining -= skipped;
        }
    }

    private static byte[] readExifBytes(DataInputStream input, int length) throws IOException {
        // AndroidX's EXIF-only mode expects an APP1 prefix before TIFF data.
        byte[] bytes = Arrays.copyOf(EXIF_PREFIX, EXIF_PREFIX.length + length);
        input.readFully(bytes, EXIF_PREFIX.length, length);
        return bytes;
    }

    private static int readExifOrientation(byte[] bytes, int offset) {
        try {
            ByteArrayInputStream input = new ByteArrayInputStream(bytes, offset, bytes.length - offset);
            ExifInterface exif = new ExifInterface(input, ExifInterface.STREAM_TYPE_EXIF_DATA_ONLY);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, UNKNOWN_ORIENTATION);
            return orientation >= ExifInterface.ORIENTATION_NORMAL && orientation <= ExifInterface.ORIENTATION_ROTATE_270
                    ? orientation : UNKNOWN_ORIENTATION;
        } catch (IOException | RuntimeException invalidExif) {
            return UNKNOWN_ORIENTATION;
        }
    }
}
