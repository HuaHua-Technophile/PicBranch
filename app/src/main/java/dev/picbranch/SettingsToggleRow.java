package dev.picbranch;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.Switch;

/** Keeps related switches together while giving both labels room at larger font scales. */
public final class SettingsToggleRow extends LinearLayout {
    private final int gap;

    public static void add(LinearLayout parent, Switch first, Switch second) {
        parent.addView(new SettingsToggleRow(parent.getContext(), first, second),
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
    }

    private SettingsToggleRow(Context context, Switch first, Switch second) {
        super(context);
        gap = UiSpacing.pxFor(context, 12);
        setOrientation(HORIZONTAL);
        int target = Math.round(48 * context.getResources().getDisplayMetrics().density);
        first.setMinHeight(Math.max(target, first.getMinHeight()));
        second.setMinHeight(Math.max(target, second.getMinHeight()));
        addView(first, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        LayoutParams secondPosition = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        secondPosition.setMarginStart(gap);
        addView(second, secondPosition);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int unbounded = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        int widest = 0;
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(unbounded, unbounded);
            widest = Math.max(widest, getChildAt(i).getMeasuredWidth());
        }
        boolean sideBySide = MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED
                || MeasureSpec.getSize(widthSpec) >= widest * 2 + gap;
        int orientation = sideBySide ? HORIZONTAL : VERTICAL;
        if (orientation != getOrientation()) {
            setOrientation(orientation);
            for (int i = 0; i < getChildCount(); i++) {
                LayoutParams position = (LayoutParams) getChildAt(i).getLayoutParams();
                position.width = sideBySide ? 0 : LayoutParams.MATCH_PARENT;
                position.weight = sideBySide ? 1f : 0f;
                position.setMarginStart(sideBySide && i > 0 ? gap : 0);
                position.resolveLayoutDirection(getLayoutDirection());
            }
        }
        super.onMeasure(widthSpec, heightSpec);
    }
}
