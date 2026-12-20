package dev.picbranch.source;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.hierynomus.mssmb2.SMB2Dialect;
import dev.picbranch.core.Source;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Opt-in adb reverse fixture. Put the temporary test account token in target cache/smb-fixture-token. */
@RunWith(AndroidJUnit4.class)
public class Smb3DeviceTest {
    @Test public void smb311ReadsAndDecodesKnownManifest() throws Exception {
        readFixture(SMB2Dialect.SMB_3_1_1);
    }

    @Test public void smb302ReadsAndDecodesKnownManifest() throws Exception {
        readFixture(SMB2Dialect.SMB_3_0_2);
    }

    private static void readFixture(SMB2Dialect dialect) throws Exception {
        Assume.assumeTrue("需显式指定 smb3=true",
                "true".equals(InstrumentationRegistry.getArguments().getString("smb3")));
        Context context = ApplicationProvider.getApplicationContext();
        byte[] stored = Files.readAllBytes(new File(context.getCacheDir(), "smb-fixture-token").toPath());
        char[] password = new String(stored, StandardCharsets.US_ASCII).trim().toCharArray();
        Arrays.fill(stored, (byte) 0);
        SmbEndpoint endpoint;
        try {
            endpoint = new SmbEndpoint("127.0.0.1", 18446, "fixture", "small", "", "viewer", password);
        } finally {
            Arrays.fill(password, '\0');
        }
        long start=android.os.SystemClock.elapsedRealtime();
        int directories=0;
        long[] reads={0};
        try (Source source = new SmbSource(endpoint, SmbSource.config().withDialects(dialect).build())) {
            Set<String> expected = new HashSet<>(Arrays.asList("a/同名.jpg", "b/同名.jpg", "b/深/图.png"));
            Set<String> found = new HashSet<>();
            ArrayDeque<String> dirs = new ArrayDeque<>();
            dirs.add(source.root());
            while (!dirs.isEmpty()) {
                directories++;
                source.list(dirs.remove(), entry -> {
                    if (entry.directory) {
                        dirs.add(entry.id);
                    } else if (entry.name.endsWith(".jpg") || entry.name.endsWith(".png")) {
                        assertTrue(expected.contains(entry.id));
                        assertTrue(found.add(entry.id));
                        long begin=android.os.SystemClock.elapsedRealtime();
                        try (InputStream in = source.open(entry.id)) {
                            decode(in, entry.size);
                        }
                        reads[0]+=android.os.SystemClock.elapsedRealtime()-begin;
                    }
                }, () -> {});
            }
            assertEquals(expected, found);
            assertEquals(4,directories);
            var metrics=new android.os.Bundle();
            metrics.putString("smb_statistics",dialect+" lists="+directories+" opens="+found.size()
                    +" openReadDecodeMs="+reads[0]+" totalMs="+(android.os.SystemClock.elapsedRealtime()-start));
            InstrumentationRegistry.getInstrumentation().sendStatus(2,metrics);
        }
    }

    private static void decode(InputStream image, long expectedSize) throws IOException {
        byte[] buffer = new byte[8192];
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int count;
        while ((count = image.read(buffer)) != -1) {
            bytes.write(buffer, 0, count);
            assertTrue("测试图片超出夹具大小上限", bytes.size() <= 8 * 1024 * 1024);
        }
        assertEquals(expectedSize, bytes.size());
        byte[] content = bytes.toByteArray();
        Bitmap bitmap = BitmapFactory.decodeByteArray(content, 0, content.length);
        assertNotNull("完整解码失败", bitmap);
        try {
            assertTrue(bitmap.getWidth() > 0 && bitmap.getHeight() > 0);
            bitmap.getPixel(bitmap.getWidth() / 2, bitmap.getHeight() / 2);
        } finally {
            bitmap.recycle();
        }
    }
}
