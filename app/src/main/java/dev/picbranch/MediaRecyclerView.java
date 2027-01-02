package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.MotionEvent;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/** Seek by adapter position so a long jump never binds the intervening pages. */
public final class MediaRecyclerView extends RecyclerView {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private long hideAt;
    private final Runnable fade=this::invalidate;
    private boolean dragging;
    private float grab,progress;

    public MediaRecyclerView(Context context,Runnable onGrab){
        super(context);
        dp=getResources().getDisplayMetrics().density;
        addOnItemTouchListener(new SimpleOnItemTouchListener(){
            @Override public boolean onInterceptTouchEvent(RecyclerView view,MotionEvent event){
                if(event.getActionMasked()!=MotionEvent.ACTION_DOWN || !canFastScroll()
                        || SystemClock.uptimeMillis()>=hideAt || event.getX()<getWidth()-48*dp)return false;
                progress=position();
                grab=event.getY()-getPaddingTop()-progress*travel();
                if(grab<0 || grab>48*dp)return false;
                dragging=true;
                getParent().requestDisallowInterceptTouchEvent(true);
                if(onGrab!=null)onGrab.run();
                invalidate();
                return true;
            }

            @Override public void onTouchEvent(RecyclerView view,MotionEvent event){
                int action=event.getActionMasked();
                if(action==MotionEvent.ACTION_DOWN || !dragging)return;
                if(action==MotionEvent.ACTION_MOVE && event.getPointerCount()==1 && canFastScroll()){
                    var layout=(LinearLayoutManager)getLayoutManager();
                    progress=Math.max(0,Math.min(1,(event.getY()-getPaddingTop()-grab)/travel()));
                    int visible=layout.findLastVisibleItemPosition()-layout.findFirstVisibleItemPosition()+1;
                    int target=progress==1?layout.getItemCount()-1:
                            Math.round(progress*(layout.getItemCount()-visible));
                    layout.scrollToPositionWithOffset(target,0);
                    invalidate();
                }else{
                    dragging=false;
                    reveal();
                }
            }
        });
    }

    // Fast seeking moves the layout directly, leaving RecyclerView's own state idle.
    boolean idleForRestore(){return !dragging && getScrollState()==SCROLL_STATE_IDLE;}

    private float travel(){return getHeight()-getPaddingTop()-getPaddingBottom()-48*dp;}

    private float position(){
        int range=computeVerticalScrollRange()-computeVerticalScrollExtent();
        return Math.min(1,Math.max(0,computeVerticalScrollOffset()/(float)Math.max(1,range)));
    }

    boolean canFastScroll(){
        return travel()>48*dp && getLayoutManager() instanceof LinearLayoutManager layout
                && getChildCount()>0 && layout.getItemCount()>2*getChildCount();
    }

    private void reveal(){
        hideAt=SystemClock.uptimeMillis()+1400;
        removeCallbacks(fade);
        postDelayed(fade,1220);
        invalidate();
    }

    @Override public void onScrolled(int dx,int dy){
        super.onScrolled(dx,dy);
        if(dy!=0)reveal();
    }

    @Override protected void onDetachedFromWindow(){
        dragging=false;
        hideAt=0;
        removeCallbacks(fade);
        super.onDetachedFromWindow();
    }

    @Override public void draw(Canvas canvas){
        super.draw(canvas);
        long remaining=hideAt-SystemClock.uptimeMillis();
        if((!dragging && remaining<=0) || !canFastScroll())return;
        if(!dragging){
            progress=position();
            if(remaining<=180)postInvalidateOnAnimation();
        }
        float alpha=dragging?1:Math.min(1,remaining/180f);
        float x=getWidth()-19*dp,y=getPaddingTop()+progress*travel()+24*dp;
        float radius=(dragging?15:12)*dp;
        paint.setColor(0xff202528);
        paint.setAlpha(Math.round(alpha*(dragging?245:210)));
        canvas.drawRoundRect(x-radius,y-24*dp,x+radius,y+24*dp,radius,radius,paint);
        paint.setColor(0xffffffff);
        paint.setAlpha(Math.round(alpha*255));
        paint.setStrokeWidth(2*dp);
        for(int i=-1;i<=1;i++)canvas.drawLine(x-5*dp,y+4*i*dp,x+5*dp,y+4*i*dp,paint);
    }
}
