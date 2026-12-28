package dev.picbranch.ui;

import static dev.picbranch.AppLanguage.text;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.RequestManager;
import dev.picbranch.Appearance;
import dev.picbranch.GlassPane;
import dev.picbranch.R;
import dev.picbranch.UiSpacing;
import dev.picbranch.core.Entry;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntConsumer;

/** Owns selection, viewport and thumbnail requests for the optional reader strip. */
final class ReaderFilmstrip extends RecyclerView {
    private static final Object SELECTION = new Object();
    private final PageWindow rows;
    private final RequestManager images;
    private final Function<Entry, PhotoRequests.Photo> photo;
    private final IntConsumer open;
    private final LinearLayoutManager layout;
    private final Frames frames = new Frames();
    private final Runnable sync = this::syncViewport;
    private final int cellWidth, cellPadding, placeholder;
    private boolean active, centerPending;
    private int requested = NO_POSITION, selected = NO_POSITION;

    ReaderFilmstrip(Context context, PageWindow rows, RequestManager images,
                    Function<Entry, PhotoRequests.Photo> photo, IntConsumer open) {
        super(context);
        this.rows = rows;
        this.images = images;
        this.photo = photo;
        this.open = open;
        float density = getResources().getDisplayMetrics().density;
        cellWidth = Math.round(76 * density);
        cellPadding = UiSpacing.pxFor(context,3);
        placeholder = Appearance.color(context, R.color.pb_placeholder);
        layout = new LinearLayoutManager(context, HORIZONTAL, false);
        setLayoutManager(layout);
        setItemAnimator(null);
        setContentDescription(text(R.string.pb_reader_filmstrip_a11y));
        setVisibility(GONE);
    }

    void display(boolean visible, int index) {
        int target = visible ? index : NO_POSITION;
        if (active == visible && requested == target) return;
        active = visible;
        requested = target;
        setVisibility(visible ? VISIBLE : GONE);
        if (isComputingLayout()) scheduleSync();
        else syncViewport();
    }

    void refresh() {
        if (getAdapter() != null) frames.notifyDataSetChanged();
    }

    void rowsInserted(int first, int count) {
        if (getAdapter() != null) frames.notifyItemRangeInserted(first, count);
    }

    void rowsLoaded(int first, int count) {
        if (getAdapter() != null) frames.notifyItemRangeChanged(first, count);
    }

    @Override protected void onSizeChanged(int w, int h, int oldWidth, int oldHeight) {
        super.onSizeChanged(w, h, oldWidth, oldHeight);
        if (active && w != oldWidth) {
            centerPending = true;
            scheduleSync();
        }
    }

    private void scheduleSync() {
        removeCallbacks(sync);
        post(sync);
    }

    private void syncViewport() {
        if (isComputingLayout()) {
            scheduleSync();
            return;
        }
        if (!active) {
            stopScroll();
            if (getAdapter() != null) {
                setAdapter(null);
                getRecycledViewPool().clear();
            }
            selected = NO_POSITION;
            centerPending = false;
            return;
        }
        if (getAdapter() == null) setAdapter(frames);
        boolean animate = false;
        if (selected != requested) {
            int old = selected;
            selected = requested;
            animate = !centerPending && !hasPendingAdapterUpdates() && valid(old) && Math.abs(selected - old) == 1;
            if (valid(old)) frames.notifyItemChanged(old, SELECTION);
            if (valid(selected)) frames.notifyItemChanged(selected, SELECTION);
            centerPending = true;
        }
        if (centerPending && getWidth() > 0 && valid(selected)) {
            stopScroll();
            View target = layout.findViewByPosition(selected);
            if (animate && target != null && isShown() && ValueAnimator.areAnimatorsEnabled()) {
                int distance = (layout.getDecoratedLeft(target) + layout.getDecoratedRight(target) - getWidth()) / 2;
                smoothScrollBy(distance, 0, new DecelerateInterpolator(), 180);
            } else {
                layout.scrollToPositionWithOffset(selected, Math.max(0, (getWidth() - cellWidth) / 2));
            }
            centerPending = false;
        }
    }

    private boolean valid(int position) { return position >= 0 && position < rows.size(); }

    private final class Frame extends ViewHolder {
        final ImageView image;

        Frame(FrameLayout cell) {
            super(cell);
            cell.setLayoutParams(new LayoutParams(cellWidth, LayoutParams.MATCH_PARENT));
            cell.setPadding(cellPadding, cellPadding, cellPadding, cellPadding);
            image = new ImageView(cell.getContext());
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackgroundColor(placeholder);
            cell.addView(image, LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
            cell.setFocusable(true);
            cell.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != NO_POSITION) open.accept(position);
            });
        }

        void mark(int index) {
            boolean current = index == selected;
            if (itemView.isSelected() == current) return;
            itemView.setSelected(current);
            itemView.setBackground(current ? GlassPane.surface(getContext(), 6, GlassPane.Layer.SELECTED) : null);
        }
    }

    private final class Frames extends Adapter<Frame> {
        @Override public int getItemCount() { return rows.size(); }

        @Override public Frame onCreateViewHolder(ViewGroup parent, int type) {
            return new Frame(new FrameLayout(parent.getContext()));
        }

        @Override public void onBindViewHolder(Frame holder, int index) {
            Entry entry = rows.get(index);
            holder.mark(index);
            holder.itemView.setContentDescription(entry == null ? text(R.string.pb_reader_filmstrip_loading,index+1)
                    : text(R.string.pb_reader_filmstrip_item,index+1,entry.name));
            if (entry == null) clear(holder);
            else PhotoRequests.thumbnail(images, photo.apply(entry)).into(holder.image);
        }

        @Override public void onBindViewHolder(Frame holder, int index, List<Object> payloads) {
            if (payloads.isEmpty()) onBindViewHolder(holder, index);
            else holder.mark(index);
        }

        @Override public void onViewRecycled(Frame holder) { clear(holder); }

        private void clear(Frame holder) {
            images.clear(holder.image);
            holder.image.setImageDrawable(null);
        }
    }
}
