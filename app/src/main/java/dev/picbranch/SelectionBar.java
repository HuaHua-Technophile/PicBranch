package dev.picbranch;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import java.util.List;

/** Replaces browse controls while the current page is selecting items. */
@SuppressLint("ViewConstructor")
final class SelectionBar extends LinearLayout {
    record Action(@DrawableRes int icon, @StringRes int label, Runnable invoke) {}

    private static final PathInterpolator REVEAL = new PathInterpolator(.2f, .65f, .25f, 1f);
    private final int target;
    private final ChromeIconButton close;
    private final TextView count;
    private final HorizontalScrollView actionScroll;
    private final LinearLayout actionRow;
    private List<Action> actions = List.of();

    SelectionBar(BranchActivity host, Runnable exit) {
        super(host);
        setGravity(Gravity.CENTER_VERTICAL);
        target = dp(ChromeIconButton.TARGET_DP);
        setMinimumHeight(target);
        close = new ChromeIconButton(host, R.drawable.ic_explorer_close,
                AppLanguage.text(R.string.pb_action_exit_multiselect), exit);
        close.setId(R.id.pb_selection_exit);
        addView(close, target, target);

        count = new TextView(host);
        count.setId(R.id.pb_selection_count);
        count.setTextColor(host.ink(R.color.pb_text));
        count.setTextSize(16);
        count.setMaxLines(2);
        count.setEllipsize(TextUtils.TruncateAt.END);
        count.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        count.setPaddingRelative(0, 0, dp(8), 0);
        addView(count, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

        actionScroll = new HorizontalScrollView(host);
        actionScroll.setHorizontalFadingEdgeEnabled(true);
        actionScroll.setFadingEdgeLength(dp(12));
        actionScroll.setHorizontalScrollBarEnabled(false);
        actionScroll.setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        actionScroll.setVisibility(GONE);
        actionRow = new LinearLayout(host);
        actionScroll.addView(actionRow, new HorizontalScrollView.LayoutParams(LayoutParams.WRAP_CONTENT, target));
        addView(actionScroll, new LayoutParams(LayoutParams.WRAP_CONTENT, target));
    }

    void showCount(int size) {
        showStatus(AppLanguage.text(R.string.pb_selection_count, size));
    }

    void showStatus(String text) {
        if (!text.contentEquals(count.getText())) count.setText(text);
    }

    void showActions(List<Action> next) {
        int kept = 0;
        while (kept < actions.size() && kept < next.size()) {
            Action before = actions.get(kept), after = next.get(kept);
            if (before.icon() != after.icon() || before.label() != after.label()) break;
            kept++;
        }
        int previousSize = actions.size();
        int focused = actionRow.indexOfChild(actionRow.findFocus());
        int focusedLabel = focused < kept ? 0 : actions.get(focused).label();
        actions = List.copyOf(next);
        // Common leading actions keep their focus, position and animation state.
        if (kept == previousSize && kept == actions.size()) return;
        for (int i = previousSize - 1; i >= kept; i--) {
            actionRow.getChildAt(i).setOnClickListener(null);
            actionRow.removeViewAt(i);
        }

        actionScroll.setVisibility(actions.isEmpty() ? GONE : VISIBLE);
        View restoreFocus = close;
        for (int i = kept; i < actions.size(); i++) {
            int index = i;
            Action action = actions.get(i);
            ChromeIconButton button = new ChromeIconButton(getContext(), action.icon(), AppLanguage.text(action.label()),
                    () -> {
                        if (isShown()) actions.get(index).invoke().run();
                    });
            actionRow.addView(button, target, target);
            if (action.label() == focusedLabel) restoreFocus = button;
            if (kept > 0 && button.isShown()) animateAppearance(button);
        }
        if (kept == 0) {
            actionScroll.scrollTo(0, 0);
            if (actionScroll.isShown()) animateAppearance(actionScroll);
        }
        if (focusedLabel != 0 && !isInTouchMode()) restoreFocus.requestFocus();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int lines = MeasureSpec.getMode(heightSpec) == MeasureSpec.EXACTLY
                && count.getLineHeight() * 2 > MeasureSpec.getSize(heightSpec) ? 1 : 2;
        if (count.getMaxLines() != lines) count.setMaxLines(lines);
        int width = LayoutParams.WRAP_CONTENT;
        if (MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED) {
            int remaining = Math.max(0, MeasureSpec.getSize(widthSpec) - target - getPaddingStart() - getPaddingEnd());
            int countWidth = (int) Math.ceil(count.getPaint().measureText(AppLanguage.text(R.string.pb_selection_count, 999)))
                    + count.getPaddingEnd();
            int spaceForActions = Math.min(remaining, Math.max(target, remaining - countWidth));
            width = Math.min(actions.size() * target, spaceForActions);
        }
        actionScroll.getLayoutParams().width = width;
        super.onMeasure(widthSpec, heightSpec);
    }

    static void animateAppearance(View view) {
        view.animate().cancel();
        view.setAlpha(1f);
        if (!view.isAttachedToWindow() || !view.isShown() || !ValueAnimator.areAnimatorsEnabled()) return;
        view.setAlpha(.4f);
        view.animate().alpha(1f).setInterpolator(REVEAL).setDuration(160).start();
    }

    private int dp(int size) {
        return Math.round(size * getResources().getDisplayMetrics().density);
    }
}
