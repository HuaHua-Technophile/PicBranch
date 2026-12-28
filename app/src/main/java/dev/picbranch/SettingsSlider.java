package dev.picbranch;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.animation.DecelerateInterpolator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.MotionEvent;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** Discrete settings commit on release, or immediately for keyboard and accessibility actions. */
public final class SettingsSlider {
    /** Side gutter that matches a standalone settings card. Scaled by {@link UiSpacing}. */
    private static final float CARD_SIDE_INSET_DP = 12f;
    /** The title never takes more than this share of the row; the slider keeps the rest. */
    private static final int TITLE_SHARE_PERCENT = 60;

    private SettingsSlider() {}

    public static LinearLayout row(Activity host, String title, int min, int max, int value, IntConsumer onCommit) {
        return row(host, title, min, max, value, SettingsSlider::threadLabel, null, onCommit);
    }

    static LinearLayout row(Context host, String title, int min, int max, int value,
                            IntFunction<String> describe, String legacyValue, IntConsumer onCommit) {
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
        slider.setKeyProgressIncrement(1);
        slider.setProgress(current);
        slider.setContentDescription(title);
        int accent = Appearance.color(host, R.color.pb_accent);
        int radius = dp(host, 10);
        GradientDrawable thumb = new GradientDrawable();
        thumb.setShape(GradientDrawable.OVAL);
        thumb.setSize(radius * 2, radius * 2);
        thumb.setColor(accent);
        thumb.setStroke(dp(host, 2), Appearance.color(host, R.color.pb_soft));
        slider.setThumbTintList(null);
        slider.setThumb(thumb);
        slider.setThumbOffset(radius);
        slider.setPaddingRelative(Math.max(radius, slider.getPaddingStart()), slider.getPaddingTop(),
                Math.max(radius, slider.getPaddingEnd()), slider.getPaddingBottom());
        slider.setProgressTintList(ColorStateList.valueOf(accent));
        slider.setTickMark(host.getDrawable(R.drawable.pb_seek_tick));
        slider.setTickMarkTintList(ColorStateList.valueOf(Appearance.color(host, R.color.pb_secondary)));
        String initial = legacyValue == null ? describe.apply(current) : legacyValue;
        TextView readout = label(host, initial);
        ViewCompat.setStateDescription(slider, initial);
        slider.legacy = legacyValue;
        LinearLayout.LayoutParams position = new LinearLayout.LayoutParams(0, dp(host, 48), 1f);
        position.setMarginStart(UiSpacing.pxFor(host, 12));
        row.addView(slider, position);
        row.slider(slider);
        readout.setTextSize(12);
        readout.setImportantForAccessibility(TextView.IMPORTANT_FOR_ACCESSIBILITY_NO);
        readout.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        int width = (int)Math.ceil(readout.getPaint().measureText(initial));
        for (int i = low; i <= high; i++)
            width = Math.max(width, (int)Math.ceil(readout.getPaint().measureText(describe.apply(i))));
        row.readoutWidth = width + dp(host, 2);
        row.addView(readout);

        slider.selection = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                slider.slideTo(progress);
                update(progress);
                if (fromUser) slider.tip.show(describe.apply(progress), slider.trackingTouch, slider.displayed);
                if (fromUser && !slider.trackingTouch) slider.commitProgress();
            }

            private void update(int progress) {
                String description = describe.apply(progress);
                readout.setText(description);
                ViewCompat.setStateDescription(slider, description);
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {
                slider.trackingTouch = true;
                update(bar.getProgress());
                slider.tip.show(describe.apply(bar.getProgress()), true, slider.displayed);
            }

            @Override public void onStopTrackingTouch(SeekBar bar) {
                slider.trackingTouch = false;
                if (slider.cancelledTouch) {
                    slider.tip.hide();
                    slider.setProgress(slider.committed);
                    if (slider.legacy != null) {
                        readout.setText(slider.legacy);
                        ViewCompat.setStateDescription(slider, slider.legacy);
                    }
                } else {
                    slider.tip.show(describe.apply(bar.getProgress()), false, slider.displayed);
                    slider.commitProgress();
                }
                if (!slider.motion.isStarted()) slider.settle();
            }
        };
        slider.setOnSeekBarChangeListener(slider.selection);
        return row;
    }

    /** Persist immediately, but let the thumb arrive before replacing the settings screen. */
    static void onSettled(LinearLayout row, Runnable action) {
        ((Row)row).slider.onSettled = action;
    }

    /** Reflects an externally changed value without dispatching a commit. */
    public static void sync(LinearLayout row, int value) {
        if (!(row instanceof Row sliderRow) || sliderRow.slider == null) return;
        TickedSeekBar slider = sliderRow.slider;
        int clamped = Math.max(slider.getMin(), Math.min(slider.getMax(), value));
        slider.committed = clamped;
        if (!slider.trackingTouch && slider.getProgress() != clamped) slider.setProgress(clamped);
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

    /** Tracks touch separately from discrete keyboard and accessibility adjustments. */
    private static final class TickedSeekBar extends SeekBar {
        private final IntConsumer commit;
        private final SliderTip tip = new SliderTip(this);
        private OnSeekBarChangeListener selection;
        private String legacy;
        private int committed;
        private float displayed;
        private final ValueAnimator motion = new ValueAnimator();
        private Drawable track;
        private Runnable onSettled;
        private boolean pending;
        private boolean trackingTouch, cancelledTouch;

        TickedSeekBar(Context context, int value, IntConsumer commit) {
            super(context);
            this.commit = commit;
            committed = value;
            displayed = value;
            motion.setDuration(135);
            motion.addListener(new AnimatorListenerAdapter() {
                private boolean cancelled;
                @Override public void onAnimationStart(Animator animation) { cancelled = false; }
                @Override public void onAnimationCancel(Animator animation) { cancelled = true; }
                @Override public void onAnimationEnd(Animator animation) {
                    if (!cancelled) settle();
                }
            });
            motion.setInterpolator(new DecelerateInterpolator());
            motion.addUpdateListener(frame -> {
                displayed = (float)frame.getAnimatedValue();
                tip.move(displayed);
                invalidate();
            });
        }

        // Retarget from the visible position, including across a rapid reversal.
        void slideTo(int progress) {
            motion.cancel();
            if (!isLaidOut() || !isShown() || !ValueAnimator.areAnimatorsEnabled()) {
                displayed = progress;
                invalidate();
                return;
            }
            motion.setFloatValues(displayed, progress);
            motion.start();
        }

        // SeekBar keeps the discrete value for input and accessibility. Draw a separate
        // track at the fractional position so native key animations cannot race the drag.
        @Override protected synchronized void onDraw(Canvas canvas) {
            if (track == null) {
                Drawable.ConstantState state = getProgressDrawable().getConstantState();
                if (state == null) {
                    super.onDraw(canvas);
                    return;
                }
                track = state.newDrawable(getResources()).mutate();
            }
            int width = getWidth() - getPaddingLeft() - getPaddingRight();
            int steps = getMax() - getMin();
            float fraction = (displayed - getMin()) / steps;
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            canvas.save();
            canvas.translate(getPaddingLeft(), getPaddingTop());
            if (rtl) {
                canvas.translate(width, 0);
                canvas.scale(-1, 1);
            }
            track.setBounds(getProgressDrawable().getBounds());
            track.setState(getDrawableState());
            track.setLevel(Math.round(fraction * 10000));
            track.draw(canvas);
            canvas.translate(0, (getHeight() - getPaddingTop() - getPaddingBottom()) / 2f);
            Drawable tick = getTickMark();
            int radius = tick.getIntrinsicWidth() / 2;
            tick.setBounds(-radius, -radius, radius, radius);
            for (int i = 0; i <= steps; ++i) {
                canvas.save();
                canvas.translate(i * (float)width / steps, 0);
                tick.draw(canvas);
                canvas.restore();
            }
            Drawable thumb = getThumb();
            canvas.translate(width * fraction - thumb.getBounds().exactCenterX(), -thumb.getBounds().exactCenterY());
            thumb.draw(canvas);
            canvas.restore();
        }

        void commitProgress() {
            int value = getProgress();
            if (value == committed && legacy == null) return;
            legacy = null;
            committed = value;
            commit.accept(value);
            if (onSettled != null) {
                pending = true;
                if (!motion.isStarted()) settle();
            }
        }

        private void settle() {
            if (pending && !trackingTouch) {
                pending = false;
                onSettled.run();
            }
        }

        // A legacy value may share the nearest tick without equalling the preset.
        // SeekBar normally suppresses the callback for a request at its current position.
        @Override public boolean performAccessibilityAction(int action, Bundle args) {
            if (legacy != null && isEnabled() && args != null && !trackingTouch
                    && action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId()
                    && args.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, Float.NaN) == getProgress()) {
                selection.onProgressChanged(this, getProgress(), true);
                return true;
            }
            return super.performAccessibilityAction(action, args);
        }

        @Override protected void onDetachedFromWindow() {
            if (trackingTouch) {
                long now = android.os.SystemClock.uptimeMillis();
                MotionEvent cancel = MotionEvent.obtain(now, now, MotionEvent.ACTION_CANCEL, 0, 0, 0);
                try { onTouchEvent(cancel); }
                finally { cancel.recycle(); }
                if (trackingTouch) selection.onStopTrackingTouch(this);
            }
            motion.cancel();
            displayed = getProgress();
            tip.hide();
            super.onDetachedFromWindow();
            // Search results can reparent a row before its committed adjustment has finished drawing.
            settle();
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            cancelledTouch = event.getActionMasked() == MotionEvent.ACTION_CANCEL;
            return super.onTouchEvent(event);
        }
    }

    /** Keeps the row on one line at large font scales by capping the title instead of the slider. */
    private static final class Row extends LinearLayout {
        private TextView title;
        private TickedSeekBar slider;

        private int readoutWidth;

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
                int cap = content * TITLE_SHARE_PERCENT / 100;
                if (getChildCount() == 3) {
                    TextView value = (TextView)getChildAt(2);
                    int available = content - dp(getContext(), 108);
                    int width = Math.max(0, Math.min(readoutWidth, available / 2));
                    value.getLayoutParams().width = width;
                    cap = Math.min(cap, available - width);
                }
                cap = Math.max(dp(getContext(), 48), cap);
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
