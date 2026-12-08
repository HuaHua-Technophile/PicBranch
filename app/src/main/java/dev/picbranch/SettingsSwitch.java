package dev.picbranch;

import android.content.Context;
import android.widget.Switch;

/**
 * The single switch row used by every settings surface.
 *
 * <p>Callers keep their own business hooks ({@code setChecked}, listeners, search bindings); this
 * class only owns the shared look: label type, colour, touch height, optional leading icon and the
 * side inset that scales with {@link UiSpacing}.
 */
public final class SettingsSwitch {
    /** Shared label size for switch rows; the same size the settings cards already use. */
    private static final int LABEL_SP = 15;

    private SettingsSwitch() {}

    public static Switch row(Context context, String title, int iconResource) {
        return row(context, title, iconResource, 0f);
    }

    /**
     * @param sideInsetDp the container's own gutter (0 when the surrounding panel already insets
     *     its content, 12 for a standalone settings card). Scaled by {@link UiSpacing}.
     */
    public static Switch row(Context context, String title, int iconResource, float sideInsetDp) {
        Switch control = new Switch(context);
        control.setText(title);
        control.setTextSize(LABEL_SP);
        control.setTextColor(Appearance.color(context, R.color.pb_text));
        int side = UiSpacing.pxFor(context, sideInsetDp);
        control.setPaddingRelative(side, 0, side, 0);
        control.setMinHeight(Math.round(context.getResources().getDisplayMetrics().density
                * ChromeIconButton.TARGET_DP));
        // Decorative: the label carries the name, the icon must not be announced again.
        if (iconResource != 0) SettingsIcons.action(control, iconResource);
        return control;
    }
}
