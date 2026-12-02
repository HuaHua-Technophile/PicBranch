package dev.picbranch;

import android.app.Activity;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowInsetsController;

/** Activities draw their themed surface behind both system bars. */
public final class Appearance {
    private Appearance() {}

    public static void systemBars(Activity activity, boolean viewer) {
        Window window = activity.getWindow();
        UiFonts.watch(window);
        boolean light = activity.getResources().getBoolean(R.bool.pb_light_bars);
        int color = activity.getColor(viewer ? R.color.pb_viewer : R.color.pb_background);
        window.setNavigationBarColor(color);
        window.setStatusBarColor(color);
        if (Build.VERSION.SDK_INT >= 29) {
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }
        View decor = window.getDecorView();
        int icons = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        int flags = decor.getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (Build.VERSION.SDK_INT >= 30) {
            decor.setSystemUiVisibility(flags & ~icons);
            WindowInsetsController controller = window.getInsetsController();
            int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                    | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            controller.setSystemBarsAppearance(light ? mask : 0, mask);
        } else {
            decor.setSystemUiVisibility(light ? flags | icons : flags & ~icons);
        }
    }
}
