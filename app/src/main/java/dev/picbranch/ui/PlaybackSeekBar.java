package dev.picbranch.ui;

import android.content.Context;
import android.view.MotionEvent;
import android.widget.SeekBar;
import java.util.function.IntConsumer;

/** Preview a drag, commit a release or a discrete adjustment, and discard cancelled input. */
final class PlaybackSeekBar extends SeekBar {
    private static final int NO_TOUCH = -1;
    private int touchAction = NO_TOUCH;
    private boolean dragging;

    PlaybackSeekBar(Context context) { super(context); }

    void bind(Runnable begin, IntConsumer preview, IntConsumer commit, Runnable restore) {
        setOnSeekBarChangeListener(new OnSeekBarChangeListener() {
            @Override public void onStartTrackingTouch(SeekBar bar) {
                dragging = true;
                begin.run();
            }

            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                if (!fromUser) return;
                if (dragging) preview.accept(value);
                else if (touchAction == NO_TOUCH) commit.accept(value); // Keyboard or accessibility.
            }

            @Override public void onStopTrackingTouch(SeekBar bar) {
                if (!dragging) return;
                dragging = false;
                if (touchAction == MotionEvent.ACTION_CANCEL) restore.run();
                else commit.accept(bar.getProgress());
            }
        });
    }

    boolean dragging() { return dragging; }
    void interruptDrag() { dragging = false; }

    @Override public boolean onTouchEvent(MotionEvent event) {
        // Android dispatches onStopTrackingTouch for both ACTION_UP and ACTION_CANCEL.
        touchAction = event.getActionMasked();
        try { return super.onTouchEvent(event); }
        finally { touchAction = NO_TOUCH; }
    }
}
