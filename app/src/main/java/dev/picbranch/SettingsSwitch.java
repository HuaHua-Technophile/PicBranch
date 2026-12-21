package dev.picbranch;

import android.content.Context;
import android.view.Gravity;
import android.widget.LinearLayout;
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

    /** Let long labels wrap inside their own target. Keep the first switch fixed when the second hides. */
    static void addPair(LinearLayout parent, Switch first, android.widget.CheckBox second) {
        int minWidth = Math.round(224 * parent.getResources().getDisplayMetrics().density);
        LinearLayout line = new LinearLayout(parent.getContext()) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                int width = Math.max(minWidth, MeasureSpec.getSize(widthSpec));
                super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), heightSpec);
            }
        };
        line.setBaselineAligned(false);
        line.setGravity(Gravity.CENTER_VERTICAL);
        first.setTextSize(14);
        first.setSingleLine(false);
        second.setSingleLine(false);
        int gap = UiSpacing.pxFor(parent.getContext(), 8);
        // Allocate space for the native switch track, icon and checkbox before wrapping labels.
        int free = android.view.View.MeasureSpec.UNSPECIFIED;
        first.measure(free, free);
        second.measure(free, free);
        float share = (float) first.getMeasuredWidth() / (first.getMeasuredWidth() + second.getMeasuredWidth());
        share = Math.max(.4f, Math.min(.65f, share));
        line.setWeightSum(1f);
        LinearLayout.LayoutParams lead = new LinearLayout.LayoutParams(0, -2, share);
        lead.setMarginEnd(gap);
        line.addView(first, lead);
        line.addView(second, new LinearLayout.LayoutParams(0, -2, 1f - share));
        // In very narrow split windows keep the labels reachable beside native switch tracks.
        android.widget.HorizontalScrollView viewport = new android.widget.HorizontalScrollView(parent.getContext());
        viewport.setFillViewport(true);
        viewport.addView(line, -2, -2);
        parent.addView(viewport, -1, -2);
    }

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
