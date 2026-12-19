package dev.picbranch;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Switch;

/** A pair of switches, optionally followed by a third that wraps before the pair splits. */
public final class SettingsToggleRow extends LinearLayout {
    private final int gap;

    public static void add(LinearLayout parent, Switch first, Switch second) {
        parent.addView(new SettingsToggleRow(parent.getContext(), first, second),
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
    }

    public static void add(LinearLayout parent, Switch first, Switch second, Switch third) {
        Context context = parent.getContext();
        SettingsToggleRow pair = new SettingsToggleRow(context, first, second);
        third.setMinHeight(Math.max(first.getMinHeight(), third.getMinHeight()));
        parent.addView(new SettingsToggleRow(context, pair, third, 2),
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
    }

    private final int firstWeight;

    private SettingsToggleRow(Context context, Switch first, Switch second) {
        this(context, first, second, 1);
        int target = Math.round(48 * context.getResources().getDisplayMetrics().density);
        first.setMinHeight(Math.max(target, first.getMinHeight()));
        second.setMinHeight(Math.max(target, second.getMinHeight()));
    }

    private SettingsToggleRow(Context context, View first, Switch second, int firstWeight) {
        super(context);
        gap = UiSpacing.pxFor(context, 12);
        this.firstWeight = firstWeight;
        setOrientation(HORIZONTAL);
        setBaselineAligned(false);
        addView(first, new LayoutParams(0, LayoutParams.WRAP_CONTENT, firstWeight));
        LayoutParams secondPosition = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        secondPosition.setMarginStart(gap);
        addView(second, secondPosition);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int unbounded = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        int widest = 0;
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(unbounded, unbounded);
            int weight = i == 0 ? firstWeight : 1;
            widest = Math.max(widest, (getChildAt(i).getMeasuredWidth() + weight - 1) / weight);
        }
        boolean sideBySide = MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED
                || MeasureSpec.getSize(widthSpec) >= widest * (firstWeight + 1) + gap;
        int orientation = sideBySide ? HORIZONTAL : VERTICAL;
        if (orientation != getOrientation()) {
            setOrientation(orientation);
            for (int i = 0; i < getChildCount(); i++) {
                LayoutParams position = (LayoutParams) getChildAt(i).getLayoutParams();
                position.width = sideBySide ? 0 : LayoutParams.MATCH_PARENT;
                position.weight = sideBySide ? (i == 0 ? firstWeight : 1) : 0;
                position.setMarginStart(sideBySide && i > 0 ? gap : 0);
                position.resolveLayoutDirection(getLayoutDirection());
            }
        }
        super.onMeasure(widthSpec, heightSpec);
    }
}
