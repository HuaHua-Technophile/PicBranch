package dev.picbranch;

import android.annotation.SuppressLint;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Replaces browse controls while the current page is selecting items. */
@SuppressLint("ViewConstructor")
final class SelectionBar extends LinearLayout {
    private final TextView count;

    SelectionBar(BranchActivity host, Runnable exit) {
        super(host);
        setGravity(Gravity.CENTER_VERTICAL);
        int target = Math.round(ChromeIconButton.TARGET_DP * getResources().getDisplayMetrics().density);
        setMinimumHeight(target);
        ChromeIconButton close = new ChromeIconButton(host, R.drawable.ic_explorer_close,
                AppLanguage.text(R.string.pb_action_exit_multiselect), exit);
        close.setId(R.id.pb_selection_exit);
        addView(close, target, target);

        count = new TextView(host);
        count.setId(R.id.pb_selection_count);
        count.setTextColor(host.ink(R.color.pb_text));
        count.setTextSize(16);
        count.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        count.setPaddingRelative(0, 0, Math.round(12 * getResources().getDisplayMetrics().density), 0);
        addView(count, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
    }

    void showCount(int size) {
        String text = AppLanguage.text(R.string.pb_selection_count, size);
        if (!text.contentEquals(count.getText())) count.setText(text);
    }
}
