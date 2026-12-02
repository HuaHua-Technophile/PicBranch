package dev.picbranch;

import static org.junit.Assert.*;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import java.util.UUID;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class PrefsDeviceTest {
    @Test public void settingsPersistenceRotationIdentityAndActualPaintColor() {
        Context app=ApplicationProvider.getApplicationContext();
        String prefix="prefs-test-"+UUID.randomUUID();
        Context sandbox=new ContextWrapper(app) {
            @Override public Context getApplicationContext() { return this; }
            @Override public SharedPreferences getSharedPreferences(String name,int mode) {
                return app.getSharedPreferences(prefix+name,mode);
            }
        };
        try {
            Prefs p=new Prefs(sandbox);
            assertEquals("albums",p.home()); assertEquals("grid",p.grid()); assertEquals("immersive",p.viewer());
            assertEquals("contain",p.fit()); assertEquals("auto",p.orientation());
            assertTrue(p.rememberRotation()); assertTrue(p.tapTurn()); assertNull(p.colorFilter());
            p.setHome("directories"); p.setGrid("list"); p.setViewer("filmstrip");
            p.setFit("stretch"); p.setOrientation("landscape"); p.setTapTurn(false);
            p.setNegative(true);
            assertSame(p.colorFilter(),p.colorFilter());
            Bitmap raw=Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888);
            raw.setPixel(0,0,Color.rgb(40,85,140));
            Bitmap rendered=Bitmap.createBitmap(1,1,Bitmap.Config.ARGB_8888);
            Paint paint=new Paint(); paint.setColorFilter(p.colorFilter());
            new Canvas(rendered).drawBitmap(raw,0,0,paint);
            assertEquals(Color.rgb(215,170,115),rendered.getPixel(0,0));
            assertEquals(Color.rgb(40,85,140),raw.getPixel(0,0));
            rendered.recycle(); raw.recycle();
            p.setRotation("ab","c/图.png",-90);
            p.setRotation("a","bc/图.png",90);
            p.setRotation("ab","d/图.png",180);
            Prefs reopened=new Prefs(sandbox);
            assertFalse(reopened.tapTurn()); assertTrue(reopened.negative());
            assertEquals("directories",reopened.home()); assertEquals("list",reopened.grid());
            assertEquals("filmstrip",reopened.viewer()); assertEquals("stretch",reopened.fit());
            assertEquals("landscape",reopened.orientation());
            assertEquals(270,reopened.rotation("ab","c/图.png"));
            assertEquals(90,reopened.rotation("a","bc/图.png"));
            assertEquals(180,reopened.rotation("ab","d/图.png"));
            p.setRememberRotation(false); p.setRotation("ab","c/图.png",90);
            assertEquals(0,reopened.rotation("ab","c/图.png"));
            p.setRememberRotation(true);
            assertEquals(270,reopened.rotation("ab","c/图.png"));
            p.setRotation("ab","c/图.png",360);
            assertEquals(0,reopened.rotation("ab","c/图.png"));
            p.setHue(258); p.setBrightness(-130); p.setMonochrome(true);
            assertEquals(180,reopened.hue()); assertEquals(-100,reopened.brightness());
            assertTrue(reopened.monochrome()); p.resetColors(); assertNull(reopened.colorFilter());
        } finally {
            app.deleteSharedPreferences(prefix+"display-preferences");
            app.deleteSharedPreferences(prefix+"image-rotations");
        }
    }
}
