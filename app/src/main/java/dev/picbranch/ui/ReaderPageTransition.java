package dev.picbranch.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.RequestManager;

/** Animate one logical page turn without scrolling through the intervening album positions. */
final class ReaderPageTransition extends FrameLayout {
    private final ViewPager2 pager;
    private final RequestManager images;
    private final Runnable settled;
    private final FrameLayout outgoing;
    private RecyclerView.ViewHolder source;
    private ZoomImage photo;
    private ValueAnimator animator;

    ReaderPageTransition(ViewPager2 pager,int paper,RequestManager images,Runnable settled){
        super(pager.getContext());
        this.pager=pager;
        this.images=images;
        this.settled=settled;
        setBackgroundColor(paper);
        addView(pager,-1,-1);
        outgoing=new FrameLayout(getContext());
        outgoing.setBackgroundColor(paper);
        outgoing.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        outgoing.setVisibility(GONE);
        addView(outgoing,-1,-1);
        float distance=6500*getResources().getDisplayMetrics().density;
        pager.setCameraDistance(distance);
        outgoing.setCameraDistance(distance);
    }

    boolean active(){return source!=null;}

    void begin(RecyclerView.ViewHolder holder,ZoomImage image,int direction,String effect){
        // Borrow the original view, including its zoom, filters and Glide request. Pin its
        // holder until the turn finishes so recycling cannot clear or rebind that request.
        source=holder;
        source.setIsRecyclable(false);
        photo=image;
        ((ViewGroup)holder.itemView).removeView(image);
        outgoing.addView(image,-1,-1);
        outgoing.setVisibility(VISIBLE);
        boolean fade="fade".equals(effect),flip="flip".equals(effect);
        animator=ValueAnimator.ofFloat(0,1);
        animator.setDuration(260);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(a->transform((float)a.getAnimatedValue(),direction,fade,flip));
        animator.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator animation){
                finish();
                settled.run();
            }
        });
        transform(0,direction,fade,flip);
    }

    private void transform(float progress,int direction,boolean fade,boolean flip){
        if(fade){
            outgoing.setAlpha(1-progress);
        }else{
            float offset=direction*(1-progress);
            pager.setTranslationX(offset*getWidth());
            outgoing.setTranslationX((offset-direction)*getWidth());
            if(flip){
                pager.setRotationY(-85*offset);
                outgoing.setRotationY(-85*(offset-direction));
            }
        }
    }

    void play(){
        if(animator!=null && !animator.isStarted()){
            animator.start();
        }
    }

    void finish(){
        if(!active())return;
        ValueAnimator turn=animator;
        animator=null;
        turn.removeAllListeners();
        turn.cancel();
        reset(pager);
        reset(outgoing);
        outgoing.setVisibility(GONE);
        outgoing.removeView(photo);
        ((ViewGroup)source.itemView).addView(photo,-1,-1);
        source.setIsRecyclable(true);
        if(source.itemView.getParent()==null)images.clear(photo);
        source=null;
        photo=null;
    }

    private static void reset(View view){
        view.setTranslationX(0);
        view.setRotationY(0);
        view.setAlpha(1);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event){
        return active() || super.dispatchTouchEvent(event);
    }
}
