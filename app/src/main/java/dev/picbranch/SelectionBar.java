package dev.picbranch;

import android.annotation.SuppressLint;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.util.TypedValue;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import java.util.List;

/** Replaces browse controls while the current page is selecting items. */
@SuppressLint("ViewConstructor")
final class SelectionBar extends LinearLayout {
    record Action(@DrawableRes int icon, @StringRes int label, Runnable invoke) {}

    private final int target;
    private final ChromeIconButton close;
    private final StatusText count;
    private final int labelSize;
    private final LinearLayout actionRow;
    private final ToolbarContentMotion contents;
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
        contents = new ToolbarContentMotion(this, 180, this::contentBounds);

        count = new StatusText(host);
        count.setId(R.id.pb_selection_count);
        count.setTextColor(host.ink(R.color.pb_text));
        count.setTextSize(16);
        count.setMaxLines(2);
        count.setEllipsize(TextUtils.TruncateAt.END);
        count.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        count.setPaddingRelative(0, 0, dp(8), 0);
        addView(count, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

        labelSize = Math.round(count.getTextSize());
        actionRow = new LinearLayout(host);
        actionRow.setVisibility(GONE);
        addView(actionRow, new LayoutParams(LayoutParams.WRAP_CONTENT, target));
    }

    void showCount(int size) {
        if (count.getAutoSizeTextType() == TextView.AUTO_SIZE_TEXT_TYPE_NONE) {
            count.setMaxLines(1);
            count.setAutoSizeTextTypeUniformWithConfiguration(1, labelSize, 1, TypedValue.COMPLEX_UNIT_PX);
        }
        updateText(AppLanguage.text(R.string.pb_selection_count, size));
    }

    void showStatus(String text) {
        if (count.getAutoSizeTextType() != TextView.AUTO_SIZE_TEXT_TYPE_NONE) {
            count.setAutoSizeTextTypeWithDefaults(TextView.AUTO_SIZE_TEXT_TYPE_NONE);
            count.setTextSize(TypedValue.COMPLEX_UNIT_PX, labelSize);
            count.setMaxLines(2);
        }
        updateText(text);
    }

    private void updateText(String text) {
        if (text.contentEquals(count.getText())) return;
        if (!contents.awaitingLayout()) count.motion.capture(1);
        count.setText(text);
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
        // Common leading actions keep their focus, position and animation state.
        boolean unchanged = kept == previousSize && kept == next.size();
        if (!unchanged) {
            contents.capture(1);
            count.motion.finish();
        }
        actions = List.copyOf(next);
        if (unchanged) return;
        for (int i = previousSize - 1; i >= kept; i--) {
            actionRow.getChildAt(i).setOnClickListener(null);
            actionRow.removeViewAt(i);
        }

        actionRow.setVisibility(actions.isEmpty() ? GONE : VISIBLE);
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
        }
        if (focusedLabel != 0 && !isInTouchMode()) restoreFocus.requestFocus();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        if (count.getAutoSizeTextType() == TextView.AUTO_SIZE_TEXT_TYPE_NONE) {
            int lines = MeasureSpec.getMode(heightSpec) == MeasureSpec.EXACTLY
                    && count.getLineHeight() * 2 > MeasureSpec.getSize(heightSpec) ? 1 : 2;
            if (count.getMaxLines() != lines) count.setMaxLines(lines);
        }
        int slot = target;
        int gap = dp(8);
        if (MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED) {
            int available = Math.max(0, MeasureSpec.getSize(widthSpec) - getPaddingStart() - getPaddingEnd());
            // Keep slots stable as the selection grows. The label can shrink independently.
            int buttons = actions.size() + 1;
            int reserved = Math.min(available / 3, Math.round(labelSize * 5f) + gap);
            slot = Math.min(target, (available - reserved) / buttons);
            if (slot < target) gap = 0;
        }
        if (count.getPaddingEnd() != gap) count.setPaddingRelative(0, 0, gap, 0);
        close.getLayoutParams().width = slot;
        close.fitSlot(slot);
        actionRow.getLayoutParams().width = actions.size() * slot;
        for (int i = 0; i < actions.size(); i++) {
            ChromeIconButton button = (ChromeIconButton) actionRow.getChildAt(i);
            button.getLayoutParams().width = slot;
            button.fitSlot(slot);
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    private void contentBounds(Rect rect) {
        if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) rect.set(0, 0, close.getLeft(), getHeight());
        else rect.set(close.getRight(), 0, getWidth(), getHeight());
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        contents.draw(canvas, super::dispatchDraw);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent event) {
        return contents.intercept(event) || super.onInterceptTouchEvent(event);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        return contents.consume(event) || super.onTouchEvent(event);
    }

    @Override protected void onDetachedFromWindow() {
        contents.finish();
        super.onDetachedFromWindow();
    }

    @Override protected void onVisibilityChanged(View changed, int visibility) {
        super.onVisibilityChanged(changed, visibility);
        if (visibility != VISIBLE && contents != null && count != null) {
            contents.finish();
            count.motion.finish();
        }
    }

    private static final class StatusText extends TextView {
        final ToolbarContentMotion motion = new ToolbarContentMotion(this, 180,
                rect -> rect.set(0, 0, getWidth(), getHeight()));

        StatusText(BranchActivity host) {
            super(host);
        }

        @Override protected void onDraw(Canvas canvas) {
            motion.draw(canvas, super::onDraw);
        }

        @Override protected void onDetachedFromWindow() {
            motion.finish();
            super.onDetachedFromWindow();
        }
    }

    private int dp(int size) {
        return Math.round(size * getResources().getDisplayMetrics().density);
    }
}
