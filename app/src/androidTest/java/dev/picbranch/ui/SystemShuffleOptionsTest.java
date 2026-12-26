package dev.picbranch.ui;

import static org.junit.Assert.*;

import android.os.Bundle;
import androidx.test.platform.app.InstrumentationRegistry;
import dev.picbranch.Catalog;
import dev.picbranch.DisplayPrefsRule;
import org.junit.Rule;
import org.junit.Test;

public final class SystemShuffleOptionsTest {
    @Rule public final DisplayPrefsRule prefs=new DisplayPrefsRule();

    @Test public void restorationAndPanelResetsDoNotChangeCustomShuffle(){
        var app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        var custom=ReaderOptions.forGallery(app,Catalog.CUSTOM_FEED,null);
        custom.put("random",true);
        custom.put("slideRandom",true);
        for(String source:new String[]{Catalog.SYSTEM_FEED,"media.test"}){
            var reader=ReaderOptions.forGallery(app,source,null);
            assertFalse(reader.random());
            assertFalse(reader.flag("slideRandom",true));
            reader.put("random",true);
            reader.put("slideRandom",true);
            Bundle state=new Bundle();
            reader.saveShuffle(state);
            reader.clearSessionShuffle();
            assertFalse(reader.random());
            assertFalse(reader.flag("slideRandom",true));

            var restored=ReaderOptions.forGallery(app,source,state);
            assertTrue(restored.random());
            assertTrue(restored.flag("slideRandom",false));
            restored.resetNavigation();
            assertFalse(restored.random());
            assertTrue(restored.flag("slideRandom",false));
            restored.resetSlideshow();
            assertFalse(restored.flag("slideRandom",true));
            restored.put("random",true);
            restored.reset();
            assertFalse(restored.random());
            assertTrue(custom.random());
            assertTrue(custom.flag("slideRandom",false));
        }
        custom.put("random",false);
        custom.put("slideRandom",false);
        var temporary=ReaderOptions.forGallery(app,Catalog.SYSTEM_FEED,null);
        temporary.put("random",true);
        temporary.put("slideRandom",true);
        assertFalse(custom.random());
        assertFalse(custom.flag("slideRandom",true));
    }
}
