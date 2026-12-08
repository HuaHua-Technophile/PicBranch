package dev.picbranch;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import java.util.function.IntConsumer;

/**
 * A one-line numeric setting: the title and a slider whose ticks are the only scale.
 *
 * <p>The slider works in real values ({@code setMin}/{@code setMax}), so the accessibility
 * ACTION_SET_PROGRESS range and the committed value are the same numbers the user sees. The row
 * shows no separate readout — the thumb sitting on one of four dots is the value; TalkBack still
 * hears it through the state description. Dragging only updates that description; the value is
 * committed once the gesture ends, so a scan that is already reading the setting does not see it
 * change on every pixel of travel.
 */
public final class SettingsSlider {
    /** Side gutter that matches a standalone settings card. Scaled by {@link UiSpacing}. */
    private static final float CARD_SIDE_INSET_DP = 12f;
    /** The title never takes more than this share of the row; the slider keeps the rest. */
    private static final int TITLE_SHARE_PERCENT = 60;

    private SettingsSlider() {}

    public static LinearLayout row(Activity host, String title, int min, int max, int value, IntConsumer onCommit) {
        int low = Math.min(min, max);
        int high = Math.max(min, max);
        if (high == low) high = low + 1;
        int current = Math.max(low, Math.min(high, value));
        Row row = new Row(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int side = UiSpacing.pxFor(host, CARD_SIDE_INSET_DP);
        row.setPaddingRelative(side, 0, side, 0);
        row.setMinimumHeight(dp(host, ChromeIconButton.TARGET_DP));

        TextView titleView = label(host, title);
        row.addView(titleView, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        row.title(titleView);

        TickedSeekBar slider = new TickedSeekBar(host, current, onCommit);
        slider.setMin(low);
        slider.setMax(high);
        slider.setProgress(current);
        slider.setContentDescription(title);
        slider.setTickMark(host.getDrawable(R.drawable.pb_seek_tick));
        slider.setTickMarkTintList(ColorStateList.valueOf(Appearance.color(host, R.color.pb_secondary)));
        ViewCompat.setStateDescription(slider, threadLabel(current));
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, dp(host, 48), 1f);
        position.setMarginStart(UiSpacing.pxFor(host, 12));
        row.addView(slider, position);
        row.slider(slider);

        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                ViewCompat.setStateDescription(slider, threadLabel(progress));
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {}

            @Override public void onStopTrackingTouch(SeekBar bar) {
                slider.committed(bar.getProgress());
                onCommit.accept(bar.getProgress());
            }
        });
        return row;
    }

    /** Reflects an externally changed value without dispatching a commit. */
    public static void sync(LinearLayout row, int value) {
        if (!(row instanceof Row sliderRow) || sliderRow.slider == null) return;
        TickedSeekBar slider = sliderRow.slider;
        int clamped = Math.max(slider.getMin(), Math.min(slider.getMax(), value));
        if (slider.getProgress() != clamped) {
            slider.setProgress(clamped);
            slider.committed(clamped);
        }
        ViewCompat.setStateDescription(slider, threadLabel(clamped));
    }

    /** Locale-aware "N threads" wording; the slider only ever spans one to four. */
    private static String threadLabel(int threads) {
        int id = switch (threads) {
            case 1 -> R.string.pb_settings_threads_one;
            case 2 -> R.string.pb_settings_threads_two;
            case 3 -> R.string.pb_settings_threads_three;
            default -> R.string.pb_settings_threads_four;
        };
        return AppLanguage.text(id);
    }

    private static TextView label(Context host, String value) {
        TextView label = new TextView(host);
        label.setText(value);
        label.setTextSize(15);
        label.setTextColor(Appearance.color(host, R.color.pb_text));
        label.setSingleLine(true);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return label;
    }

    private static int dp(Context host, int value) {
        return Math.round(value * host.getResources().getDisplayMetrics().density);
    }

    /**
     * A slider that also commits a cancelled drag.
     *
     * <p>A parent that steals the gesture (a vertical scroll, for example) sends ACTION_CANCEL and
     * the thumb would then show one value while the preference kept another. The value on screen
     * wins instead of the thumb jumping back. The platform already reports a cancel mid-drag
     * through {@code onStopTrackingTouch}, so nothing is committed twice.
     */
    private static final class TickedSeekBar extends SeekBar {
        private final IntConsumer commit;
        private int committed;

        TickedSeekBar(Context context, int value, IntConsumer commit) {
            super(context);
            this.commit = commit;
            committed = value;
        }

        void committed(int value) {
            committed = value;
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            boolean handled = super.onTouchEvent(event);
            if (event.getActionMasked() == MotionEvent.ACTION_CANCEL && getProgress() != committed) {
                committed = getProgress();
                commit.accept(committed);
            }
            return handled;
        }
    }

    /** Keeps the row on one line at large font scales by capping the title instead of the slider. */
    private static final class Row extends LinearLayout {
        private TextView title;
        private TickedSeekBar slider;

        Row(Context context) {
            super(context);
        }

        void title(TextView text) {
            title = text;
        }

        void slider(TickedSeekBar bar) {
            slider = bar;
        }

        @Override protected void onMeasure(int widthSpec, int heightSpec) {
            if (title != null && MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED) {
                int content = Math.max(0, MeasureSpec.getSize(widthSpec) - getPaddingStart() - getPaddingEnd());
                int cap = Math.max(dp(getContext(), 48), content * TITLE_SHARE_PERCENT / 100);
                title.measure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                LayoutParams position = (LayoutParams) title.getLayoutParams();
                int width = Math.min(title.getMeasuredWidth(), cap);
                if (position.width != width) {
                    position.width = width;
                    position.resolveLayoutDirection(getLayoutDirection());
                }
            }
            super.onMeasure(widthSpec, heightSpec);
        }

        private static int dp(Context context, int value) {
            return Math.round(value * context.getResources().getDisplayMetrics().density);
        }
    }
}
