package dev.picbranch;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;
import java.util.function.Consumer;

/** Transitions a toolbar's drawing while the real controls move directly to their final layout. */
final class ToolbarContentMotion {
    private static final PathInterpolator EASE = new PathInterpolator(.22f, .67f, .26f, 1f);
    private final View owner;
    private final Consumer<Rect> bounds;
    private final Rect region = new Rect();
    private final Rect oldRegion = new Rect();
    private final RectF outgoing = new RectF();
    private final Paint image = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final float displacement;
    private final int duration;
    private Bitmap previous;
    private ValueAnimator animator;
    private ViewTreeObserver.OnPreDrawListener pending;
    private float progress = 1f;
    private int direction;
    private boolean suppressedTouch;

    ToolbarContentMotion(View owner, int duration, Consumer<Rect> bounds) {
        this.owner = owner;
        this.duration = duration;
        this.bounds = bounds;
        displacement = 4 * owner.getResources().getDisplayMetrics().density;
    }

    static ToolbarContentMotion row(View owner) {
        return new ToolbarContentMotion(owner, 240,
                rect -> rect.set(0, 0, owner.getWidth(), owner.getHeight()));
    }

    void capture(int direction) {
        if (!owner.isAttachedToWindow() || !owner.isShown() || !ValueAnimator.areAnimatorsEnabled()) {
            finish();
            return;
        }
        // An update to the count and the actions in one UI turn shares the same outgoing frame.
        if (pending != null) {
            if (this.direction != direction) finish();
            return;
        }
        Rect capture = new Rect();
        bounds.accept(capture);
        if (capture.isEmpty()) {
            finish();
            return;
        }
        Bitmap frame = Bitmap.createBitmap(capture.width(), capture.height(), Bitmap.Config.ARGB_8888);
        Canvas target = new Canvas(frame);
        target.translate(-capture.left, -capture.top);
        // Drawing the currently composed frame also handles a reversal partway through an animation.
        owner.draw(target);
        finish();
        previous = frame;
        oldRegion.set(capture);
        this.direction = direction;
        progress = 0f;
        pending = () -> {
            removePending();
            if (owner.isShown() && ValueAnimator.areAnimatorsEnabled()) animate();
            else finish();
            return true;
        };
        owner.getViewTreeObserver().addOnPreDrawListener(pending);
        owner.invalidate();
    }

    boolean awaitingLayout() {
        return pending != null;
    }

    void draw(Canvas canvas, Consumer<Canvas> children) {
        if (previous == null) {
            children.accept(canvas);
            return;
        }
        bounds.accept(region);
        // Content outside the transition, such as the close icon, keeps its usual drawing.
        if (region.left > 0 || region.top > 0 || region.right < owner.getWidth() || region.bottom < owner.getHeight()) {
            int save = canvas.save();
            canvas.clipOutRect(region);
            children.accept(canvas);
            canvas.restoreToCount(save);
        }

        float leaving = eased(progress / .70f);
        if (leaving < 1f) {
            int save = canvas.save();
            canvas.clipRect(region);
            canvas.clipRect(oldRegion);
            image.setAlpha(Math.round(255 * (1f - leaving)));
            outgoing.set(oldRegion);
            outgoing.offset(0, -direction * displacement * leaving);
            canvas.drawBitmap(previous, null, outgoing, image);
            canvas.restoreToCount(save);
        }

        float appearing = eased((progress - .15f) / .85f);
        if (appearing > 0f && !region.isEmpty()) {
            int save = canvas.saveLayerAlpha(region.left, region.top, region.right, region.bottom,
                    Math.round(255 * appearing));
            canvas.clipRect(region);
            canvas.translate(0, direction * displacement * (1f - appearing));
            children.accept(canvas);
            canvas.restoreToCount(save);
        }
    }

    boolean intercept(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            bounds.accept(region);
            suppressedTouch = previous != null && progress < .4f
                    && region.contains((int) event.getX(), (int) event.getY());
        }
        return suppressedTouch;
    }

    boolean consume(MotionEvent event) {
        if (!suppressedTouch) return false;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) suppressedTouch = false;
        return true;
    }

    void finish() {
        removePending();
        ValueAnimator running = animator;
        animator = null;
        if (running != null) running.cancel();
        previous = null;
        progress = 1f;
        owner.invalidate();
    }

    private void animate() {
        ValueAnimator next = ValueAnimator.ofFloat(0f, 1f);
        next.setDuration(duration);
        next.setInterpolator(null);
        next.addUpdateListener(frame -> {
            progress = (float) frame.getAnimatedValue();
            owner.invalidate();
        });
        next.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator ended) {
                if (animator != ended) return;
                animator = null;
                finish();
            }
        });
        animator = next;
        next.start();
    }

    private void removePending() {
        if (pending == null) return;
        ViewTreeObserver observer = owner.getViewTreeObserver();
        if (observer.isAlive()) observer.removeOnPreDrawListener(pending);
        pending = null;
    }

    private static float eased(float value) {
        return EASE.getInterpolation(Math.max(0f, Math.min(1f, value)));
    }
}
