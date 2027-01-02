package dev.picbranch;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import dev.picbranch.core.BrowseOrder;
import dev.picbranch.core.Entry;
import dev.picbranch.core.PhotoTimeline;
import java.text.DateFormat;
import java.util.Date;

/** Non-interactive date chip. The recycler overlay never takes a touch or a grid position. */
final class ScrollDate extends RecyclerView.OnScrollListener implements View.OnAttachStateChangeListener {
    interface Rows { Entry peek(int adapterPosition); }

    private final Rows rows;
    private RecyclerView list;
    private TextView chip;
    private BrowseOrder order;
    private DateFormat format;
    private long shown=Long.MIN_VALUE;
    private int lastWidth;
    private boolean fading;
    private boolean active,visible;
    private final Runnable refresh=this::update;
    private final Runnable fade=()->{
        active=false;
        if(visible){
            if(!android.animation.ValueAnimator.areAnimatorsEnabled()){remove();return;}
            fading=true;
            chip.animate().alpha(0).setDuration(160).withEndAction(this::remove).start();
        }
    };

    ScrollDate(Rows rows){this.rows=rows;}

    void attach(RecyclerView view){
        list=view;
        view.addOnScrollListener(this);
        view.addOnAttachStateChangeListener(this);
    }

    void detach(){
        reset();
        list.removeOnScrollListener(this);
        list.removeOnAttachStateChangeListener(this);
        list=null;
        chip=null;
    }

    void order(BrowseOrder next){
        if(order==next)return;
        reset();
        order=next;
    }

    void reset(){
        active=false;
        if(list!=null){
            list.removeCallbacks(refresh);
            list.removeCallbacks(fade);
            remove();
        }
    }

    @Override public void onViewDetachedFromWindow(View view){reset();}
    @Override public void onViewAttachedToWindow(View view){}

    @Override public void onScrolled(RecyclerView view,int dx,int dy){
        if((dy==0 && !active) || order!=BrowseOrder.TAKEN && order!=BrowseOrder.MODIFIED)return;
        active=true;
        view.removeCallbacks(fade);
        update();
        if(view.getScrollState()==RecyclerView.SCROLL_STATE_IDLE)view.postDelayed(fade,650);
    }

    @Override public void onScrollStateChanged(RecyclerView view,int state){
        if(!active)return;
        view.removeCallbacks(fade);
        if(state==RecyclerView.SCROLL_STATE_IDLE)view.postDelayed(fade,650);
    }

    // A fling can outrun an asynchronous page. Retry after the page has been rebound.
    void pageChanged(){
        if(!active || list==null)return;
        list.removeCallbacks(refresh);
        list.postOnAnimation(refresh);
    }

    private void update(){
        if(!active || !list.isShown() || !(list.getLayoutManager() instanceof LinearLayoutManager layout))return;
        int first=layout.findFirstVisibleItemPosition();
        Entry entry=first<0?null:rows.peek(first);
        if(entry==null){remove();return;}
        long time=PhotoTimeline.timestamp(order,entry.taken,entry.modified);
        if(chip==null){
            chip=new TextView(list.getContext());
            chip.setGravity(Gravity.CENTER);
            chip.setSingleLine();
            chip.setEllipsize(TextUtils.TruncateAt.END);
            chip.setTextSize(12);
            chip.setTextColor(Color.WHITE);
            chip.setPadding(dp(9),dp(3),dp(9),dp(3));
            chip.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            GradientDrawable background=new GradientDrawable();
            background.setColor(0xdf202528);
            background.setCornerRadius(dp(16));
            chip.setBackground(background);
            format=DisplayDates.date(DateFormat.MEDIUM);
        }
        long day=time<=0?Long.MIN_VALUE:Math.floorDiv(time+format.getTimeZone().getOffset(time),86400000L);
        int end=list instanceof MediaRecyclerView media && media.canFastScroll()?dp(48):dp(8);
        int width=list.getWidth()-list.getPaddingLeft()-list.getPaddingRight()-dp(8)-end;
        if(width<=0){remove();return;}
        if(!visible || shown!=day || width!=lastWidth){
            shown=day;
            lastWidth=width;
            chip.setText(time>0?format.format(new Date(time)):AppLanguage.text(R.string.pb_timeline_unknown));
            chip.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        }
        int left=list.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL?list.getPaddingLeft()+dp(8)
                :list.getWidth()-list.getPaddingRight()-chip.getMeasuredWidth()-end;
        int top=list.getPaddingTop()+dp(6);
        if(top+chip.getMeasuredHeight()>list.getHeight()-list.getPaddingBottom()){remove();return;}
        if(!visible){
            chip.setAlpha(1);
            list.getOverlay().add(chip);
            visible=true;
        }
        if(fading){
            fading=false;
            chip.animate().cancel();
            chip.setAlpha(1);
        }
        if(chip.isLayoutRequested() || chip.getLeft()!=left || chip.getTop()!=top
                || chip.getWidth()!=chip.getMeasuredWidth() || chip.getHeight()!=chip.getMeasuredHeight())
            chip.layout(left,top,left+chip.getMeasuredWidth(),top+chip.getMeasuredHeight());
    }

    private int dp(int value){return Math.round(list.getResources().getDisplayMetrics().density*value);}

    private void remove(){
        if(!visible)return;
        visible=fading=false;
        chip.animate().cancel();
        list.getOverlay().remove(chip);
    }
}
