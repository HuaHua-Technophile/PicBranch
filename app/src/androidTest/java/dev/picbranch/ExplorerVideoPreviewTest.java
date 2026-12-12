package dev.picbranch;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import androidx.test.core.app.ActivityScenario;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@SdkSuppress(minSdkVersion=29)
public final class ExplorerVideoPreviewTest {
    @Rule public final DisplayPrefsRule savedPrefs = new DisplayPrefsRule(true);

    @Test public void videoSampleFollowsDraftWithinMediaScopeOnly() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        DeviceUi.foreground();
        Intent launch = new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(launch)) {
            AlertDialog traversal = open(scenario, true, false);
            scenario.onActivity(host -> {
                ExplorerDisplay saved = new ExplorerDisplay(host);
                assertFalse(saved.includeVideos());
                View caption = traversal.findViewById(R.id.pb_visual_video_example);
                Switch toggle = findVideoToggle(traversal.getWindow().getDecorView());
                assertNotNull(toggle);
                assertNotNull(caption);
                assertFalse(caption.isShown());
                toggle.setChecked(true);
                assertTrue(caption.isShown());
                toggle.setChecked(false);
                assertFalse(caption.isShown());
                toggle.setChecked(true);
                traversal.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
                assertFalse(saved.includeVideos());
            });
            AlertDialog direct = open(scenario, false, true);
            scenario.onActivity(host -> {
                Switch toggle = findVideoToggle(direct.getWindow().getDecorView());
                assertFalse("Cancel discarded the draft", toggle.isChecked());
                toggle.setChecked(true);
                assertFalse(direct.findViewById(R.id.pb_visual_video_example).isShown());
                direct.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            AlertDialog systemAlbum = open(scenario, true, true);
            scenario.onActivity(host -> {
                assertTrue("Apply saved the draft", new ExplorerDisplay(host).includeVideos());
                assertTrue(systemAlbum.findViewById(R.id.pb_visual_video_example).isShown());
                systemAlbum.dismiss();
            });
        }
    }

    private static AlertDialog open(ActivityScenario<MainActivity> scenario, boolean scope, boolean grid) {
        AlertDialog[] popup = new AlertDialog[1];
        scenario.onActivity(host -> popup[0] = ExplorerDisplayOptions.edit(host, false, scope, null, grid, null).dialog());
        long deadline = SystemClock.uptimeMillis() + 4000;
        boolean[] ready = {false};
        while (SystemClock.uptimeMillis() < deadline && !ready[0]) {
            scenario.onActivity(host -> ready[0] = findVideoToggle(popup[0].getWindow().getDecorView()) != null);
            if (!ready[0]) SystemClock.sleep(40);
        }
        assertTrue("Explorer settings header is attached", ready[0]);
        return popup[0];
    }

    private static Switch findVideoToggle(View view) {
        if (view instanceof Switch option
                && AppLanguage.text(R.string.pb_settings_include_videos).contentEquals(option.getText())) {
            return option;
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                Switch option = findVideoToggle(group.getChildAt(i));
                if (option != null) return option;
            }
        }
        return null;
    }
}
