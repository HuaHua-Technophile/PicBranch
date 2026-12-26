package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import androidx.core.graphics.ColorUtils;

/** A passive selection indicator, drawn above the tile or list row. */
final class SelectionMark extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path check = new Path();
    private final int accent;
    private final int onAccent;

    SelectionMark(Context context) {
        super(context);
        accent = Appearance.color(context, R.color.pb_accent);
        onAccent = ColorUtils.calculateContrast(Color.WHITE, accent) >= 4.5 ? Color.WHITE : Color.BLACK;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setVisibility(GONE);
        check.moveTo(7, 12);
        check.lineTo(10.5f, 15.5f);
        check.lineTo(17, 8.5f);
    }

    private boolean checked;

    void showSelection(boolean active, boolean selected, boolean interactive) {
        boolean changed = checked != selected;
        checked = selected;
        if (!active || !interactive || changed) {
            animate().cancel();
            boolean pulse = active && interactive && selected && changed && isAttachedToWindow()
                    && android.animation.ValueAnimator.areAnimatorsEnabled();
            setScaleX(pulse ? .78f : 1f);
            setScaleY(pulse ? .78f : 1f);
            if (pulse) animate().scaleX(1f).scaleY(1f).setDuration(140).start();
        }
        setVisibility(active ? VISIBLE : GONE);
        setSelected(selected);
    }

    @Override protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float edge = Math.min(getWidth(), getHeight());
        int saved = canvas.save();
        canvas.translate((getWidth() - edge) / 2, (getHeight() - edge) / 2);
        canvas.scale(edge / 24, edge / 24);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(isSelected() ? accent : 0xCC202124);
        canvas.drawCircle(12, 12, 10.5f, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(12, 12, 10.5f, paint);
        if (isSelected()) {
            paint.setColor(onAccent);
            paint.setStrokeWidth(2);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            canvas.drawPath(check, paint);
        }
        canvas.restoreToCount(saved);
    }
}
