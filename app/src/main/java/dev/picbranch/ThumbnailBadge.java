package dev.picbranch;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * A small label drawn over a thumbnail cover.
 *
 * <p>Every cover label shares one style: backdrop, corner strategy, padding and type. Callers only
 * choose the corner (start for the folder marker, end for the video marker) and then set their own
 * text or glyph.
 *
 * <p>The cover clips its children to the thumbnail outline, so the badge owns no corner radius of
 * its own: it lets the parent's rounded clip produce the corner arc. A grid cell is clipped from
 * 0,0; a list row thumbnail has a 10dp arc, so the badge steps in by 3dp instead of being cut by
 * it. The backdrop keeps the white glyph at 4.5:1 against the worst case of a pure white photo
 * (60% of #10181d over #ffffff gives 4.6:1) while staying noticeably transparent.
 */
class ThumbnailBadge extends TextView {
    /** Backdrop shared by every cover label. Never declare a second value for a badge. */
    static final int BACKGROUND_COLOR = 0x9910181d;
    /** Fallback inset when the cover reports no rounded outline. */
    private static final float LIST_INSET_DP = 3f;
    /** r·(1−1/√2): the distance from a rounded corner at which its arc leaves the glyph alone. */
    private static final float ARC_CLEARANCE = 0.2929f;

    ThumbnailBadge(FrameLayout cover, boolean list, boolean end) {
        super(cover.getContext());
        Context context = getContext();
        float density = context.getResources().getDisplayMetrics().density;
        setTextSize(list ? 9 : 10);
        setTextColor(0xffffffff);
        setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        setIncludeFontPadding(false);
        setSingleLine(true);
        setEllipsize(android.text.TextUtils.TruncateAt.END);
        setGravity(Gravity.CENTER);
        // Padding only wraps the content: at most 2dp across, at most 1.5dp down.
        int side = Math.round(density * (list ? 1.5f : 2f));
        int vertical = Math.round(density * (list ? 1f : 1.5f));
        setPaddingRelative(side, vertical, side, vertical);
        GradientDrawable background = new GradientDrawable();
        background.setCornerRadius(0f);
        background.setColor(BACKGROUND_COLOR);
        setBackground(background);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        var position = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, (end ? Gravity.END : Gravity.START) | Gravity.TOP);
        int inset = list ? arcInset(cover, density) : 0;
        if (end) position.setMarginEnd(inset);
        else position.setMarginStart(inset);
        position.topMargin = inset;
        cover.addView(this, position);
    }

    /**
     * Steps the badge in just far enough to sit on the cover's own corner arc. Row thumbnails round
     * themselves (10dp in the explorer, 16dp on the home shelf), so the inset follows the outline
     * instead of assuming one radius.
     */
    private static int arcInset(FrameLayout cover, float density) {
        var background = cover.getBackground();
        if (background instanceof GradientDrawable gradient) {
            return Math.round(gradient.getCornerRadius() * ARC_CLEARANCE);
        }
        if (background != null) {
            var outline = new android.graphics.Outline();
            background.getOutline(outline);
            float radius = outline.getRadius();
            if (radius > 0) return Math.round(radius * ARC_CLEARANCE);
        }
        return Math.round(density * LIST_INSET_DP);
    }
}
