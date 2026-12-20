package dev.picbranch.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import androidx.exifinterface.media.ExifInterface;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.DisplayPrefsRule;
import java.io.*;
import java.nio.file.Files;
import java.util.Map;
import org.junit.Rule;
import org.junit.Test;
import static org.junit.Assert.*;

public final class PhotoExifDeviceTest {
    @Rule public DisplayPrefsRule isolation=new DisplayPrefsRule();

    @SuppressWarnings("deprecation")
    @Test public void privateRoundTripPreservesImageAndRejectsUnsafeTags()throws Exception{
        var app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        Bitmap image=Bitmap.createBitmap(48,32,Bitmap.Config.ARGB_8888);
        image.eraseColor(Color.BLUE);
        image.setPixel(12,17,Color.YELLOW);
        var changes=Map.of("DateTimeOriginal","2024:02:29 14:05:06","Make","Camera",
                "Model","Test 01","LensModel","Test 50mm","Artist","PicBranch",
                "Copyright","(C) 2026","ImageDescription","Reference image");
        for(var format:new Bitmap.CompressFormat[]{Bitmap.CompressFormat.JPEG,
                Bitmap.CompressFormat.PNG,Bitmap.CompressFormat.WEBP}){
            File copy=File.createTempFile("sample-", ".img",app.getCacheDir());
            try{
                try(var out=new FileOutputStream(copy)){
                    assertTrue(image.compress(format,95,out));
                }
                Bitmap before=BitmapFactory.decodeFile(copy.getPath());
                byte[] original=Files.readAllBytes(copy.toPath());
                assertTrue(PhotoExif.read(new ExifInterface(copy)).isEmpty());
                assertThrows(IOException.class,()->PhotoExif.rewrite(copy,Map.of("Orientation","6")));
                assertArrayEquals(original,Files.readAllBytes(copy.toPath()));
                PhotoExif.rewrite(copy,changes);
                var details=PhotoExif.read(new ExifInterface(copy));
                for(var edit:changes.entrySet())assertEquals(edit.getKey(),edit.getValue(),details.get(edit.getKey()));
                PhotoExif.rewrite(copy,Map.of("Artist","","Model","Revised"));
                var updated=PhotoExif.read(new ExifInterface(copy));
                assertFalse(updated.containsKey("Artist"));
                assertEquals("Revised",updated.get("Model"));
                assertEquals(changes.get("DateTimeOriginal"),updated.get("DateTimeOriginal"));
                assertTrue(format.toString(),before.sameAs(BitmapFactory.decodeFile(copy.getPath())));
            }finally{Files.deleteIfExists(copy.toPath());}
        }
    }
}
