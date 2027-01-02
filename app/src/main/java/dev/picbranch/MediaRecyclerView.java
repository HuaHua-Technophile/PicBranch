package dev.picbranch;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.animation.ValueAnimator;
import android.view.MotionEvent;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/** Seek by adapter position so a long jump never binds the intervening pages. */
public final class MediaRecyclerView extends RecyclerView {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private float handleAlpha;
    private ValueAnimator handleFade;
    private final Runnable fade=()->{
        if(!isShown() || !ValueAnimator.areAnimatorsEnabled()){
            handleAlpha=0;
            invalidate();
            return;
        }
        if(handleFade==null){
            handleFade=ValueAnimator.ofFloat(1,0).setDuration(180);
            handleFade.setInterpolator(null);
            handleFade.addUpdateListener(a->{
                handleAlpha=(float)a.getAnimatedValue();
                invalidate();
            });
        }
        handleFade.start();
    };
    private boolean dragging;
    private float grab,progress;

    public MediaRecyclerView(Context context,Runnable onGrab){
        super(context);
        dp=getResources().getDisplayMetrics().density;
        addOnItemTouchListener(new SimpleOnItemTouchListener(){
            @Override public boolean onInterceptTouchEvent(RecyclerView view,MotionEvent event){
                if(event.getActionMasked()!=MotionEvent.ACTION_DOWN || !canFastScroll()
                        || handleAlpha<=0 || event.getX()<getWidth()-48*dp)return false;
                progress=position();
                grab=event.getY()-getPaddingTop()-progress*travel();
                if(grab<0 || grab>48*dp)return false;
                dragging=true;
                reveal();
                getParent().requestDisallowInterceptTouchEvent(true);
                if(onGrab!=null)onGrab.run();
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
        removeCallbacks(fade);
        if(handleFade!=null)handleFade.cancel();
        handleAlpha=1;
        if(!dragging)postDelayed(fade,ValueAnimator.areAnimatorsEnabled()?1220:1400);
        invalidate();
    }

    @Override public void onScrolled(int dx,int dy){
        super.onScrolled(dx,dy);
        if(dy!=0 && !dragging && canFastScroll())reveal();
    }

    @Override protected void onDetachedFromWindow(){
        dragging=false;
        if(handleFade!=null)handleFade.cancel();
        handleAlpha=0;
        removeCallbacks(fade);
        super.onDetachedFromWindow();
    }

    @Override public void draw(Canvas canvas){
        super.draw(canvas);
        if(handleAlpha<=0 || !canFastScroll())return;
        if(!dragging)progress=position();
        float alpha=handleAlpha;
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
