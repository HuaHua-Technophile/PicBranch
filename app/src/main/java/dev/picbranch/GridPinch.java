package dev.picbranch;

import android.graphics.drawable.GradientDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.TextView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** Preview density during the gesture; persist once, after both fingers lift. */
final class GridPinch extends RecyclerView.SimpleOnItemTouchListener implements View.OnAttachStateChangeListener {
    private final GridLayoutManager layout;
    private final IntFunction<String> keyAt;
    private final IntConsumer apply;
    private int position,offset,columns,target;
    private float start;
    private String key;
    private boolean lifted;
    private TextView chip;

    GridPinch(RecyclerView list,GridLayoutManager layout,IntFunction<String> keyAt,IntConsumer apply){
        this.layout=layout;
        this.keyAt=keyAt;
        this.apply=apply;
        list.addOnItemTouchListener(this);
        list.addOnAttachStateChangeListener(this);
    }

    static int columns(int initial,float scale){
        int delta=scale>=1.65f?-2:scale>=1.22f?-1:scale<=1/1.65f?2:scale<=1/1.22f?1:0;
        return Math.min(4,Math.max(2,initial+delta));
    }
    private static float distance(MotionEvent event){
        return (float)Math.hypot(event.getX(1)-event.getX(),event.getY(1)-event.getY());
    }
    private static boolean inside(View view,float x,float y){
        return x>=view.getPaddingLeft() && x<view.getWidth()-view.getPaddingRight()
                && y>=view.getPaddingTop() && y<view.getHeight()-view.getPaddingBottom();
    }

    @Override public boolean onInterceptTouchEvent(RecyclerView view,MotionEvent event){
        if(event.getActionMasked()==MotionEvent.ACTION_DOWN)cancel(view);
        if(event.getActionMasked()!=MotionEvent.ACTION_POINTER_DOWN || event.getPointerCount()!=2
                || layout.getSpanCount()<2)return false;
        if(view.getAdapter() instanceof ExplorerRows rows)rows.cancelTouches();
        // This also suppresses a pending tap/long press, even if the focus is over a heading.
        view.getParent().requestDisallowInterceptTouchEvent(true);
        if(view.hasPendingAdapterUpdates() || view.getScrollState()!=RecyclerView.SCROLL_STATE_IDLE)return true;
        float x=(event.getX()+event.getX(1))/2,y=(event.getY()+event.getY(1))/2;
        if(!inside(view,event.getX(),event.getY()) || !inside(view,event.getX(1),event.getY(1)))return true;
        View focus=view.findChildViewUnder(x,y);
        // A seam often runs exactly between the fingers.
        if(focus==null)focus=view.findChildViewUnder(event.getX(),event.getY());
        if(focus==null || (position=view.getChildAdapterPosition(focus))<0)return true;
        start=distance(event);
        if(start<ViewConfiguration.get(view.getContext()).getScaledTouchSlop()*2)return true;
        offset=layout.getDecoratedTop(focus)-view.getPaddingTop();
        columns=target=layout.getSpanCount();
        lifted=false;
        key=keyAt.apply(position);
        return true;
    }
    @Override public void onTouchEvent(RecyclerView view,MotionEvent event){
        if(key==null)return;
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_POINTER_DOWN && event.getPointerCount()==2 && !lifted)return;
        if((action==MotionEvent.ACTION_MOVE || action==MotionEvent.ACTION_POINTER_UP)
                && event.getPointerCount()==2 && !lifted){
            float distance=distance(event);
            int next=Math.abs(distance-start)<dp(view,16)?columns:columns(columns,distance/start);
            if(next!=target){target=next;display(view);}
            lifted=action==MotionEvent.ACTION_POINTER_UP;
        }else if(action!=MotionEvent.ACTION_MOVE || event.getPointerCount()!=1 || !lifted){
            boolean commit=action==MotionEvent.ACTION_UP && lifted && target!=columns && view.hasWindowFocus()
                    && view.isShown() && layout.getSpanCount()==columns && !view.hasPendingAdapterUpdates()
                    && position<view.getAdapter().getItemCount() && key.equals(keyAt.apply(position));
            cancel(view);
            if(commit){
                apply.accept(target);
                layout.scrollToPositionWithOffset(position,offset);
            }
        }
    }

    private static int dp(View v,int value){return Math.round(value*v.getResources().getDisplayMetrics().density);}
    private void display(RecyclerView view){
        if(chip==null){
            chip=new TextView(view.getContext());
            chip.setTextColor(0xffffffff);
            chip.setTextSize(15);
            chip.setPadding(dp(view,14),dp(view,6),dp(view,14),dp(view,6));
            GradientDrawable bg=new GradientDrawable();
            bg.setColor(0xdd161a1f);bg.setCornerRadius(dp(view,20));
            chip.setBackground(bg);
            view.getOverlay().add(chip);
        }
        chip.setText(target==2?R.string.pb_settings_columns_two:target==3?R.string.pb_settings_columns_three:R.string.pb_settings_columns_four);
        chip.measure(View.MeasureSpec.makeMeasureSpec(view.getWidth(),View.MeasureSpec.AT_MOST),0);
        int x=(view.getWidth()-chip.getMeasuredWidth())/2,y=view.getPaddingTop()+dp(view,6);
        chip.layout(x,y,x+chip.getMeasuredWidth(),y+chip.getMeasuredHeight());
    }
    private void cancel(View view){
        key=null;
        if(chip!=null){((RecyclerView)view).getOverlay().remove(chip);chip=null;}
    }
    @Override public void onViewAttachedToWindow(View view){}
    @Override public void onViewDetachedFromWindow(View view){cancel(view);}
}
