package dev.picbranch;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.PathInterpolator;
import android.widget.Checkable;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import java.util.function.IntConsumer;

/** A single choice with one accent plate shared by its touch targets. */
public final class SegmentedChoice extends ViewGroup {
    private static final PathInterpolator MOTION=new PathInterpolator(.22f,.72f,.24f,1f);
    private final int target,trackInset,trackSide,plateInset,plateSide;
    private final int[] preferredWidths;
    private final GradientDrawable track,plate;
    private final RectF plateBounds=new RectF(),destination=new RectF();
    private int columns=1,selected;
    private ValueAnimator animation;

    public SegmentedChoice(Context context,IntConsumer onChoice,View... options){
        super(context);
        if(options.length<2)throw new IllegalArgumentException("A segmented choice needs at least two options");
        preferredWidths=new int[options.length];
        target=dp(context,ChromeIconButton.TARGET_DP);
        trackInset=dp(context,4);
        trackSide=dp(context,1);
        plateInset=dp(context,6);
        plateSide=dp(context,3);
        track=GlassPane.surface(context,14,GlassPane.Layer.CONTROL);
        plate=GlassPane.surface(context,10,GlassPane.Layer.SELECTED);
        setWillNotDraw(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        for(int i=0;i<options.length;i++){
            View option=options[i];
            int index=i;
            option.setFocusable(true);
            option.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
            option.setOnClickListener(view->{
                if(!isEnabled() || !view.isEnabled() || selected==index){
                    if(view instanceof Checkable checkable)checkable.setChecked(selected==index);
                    return;
                }
                select(index,true);
                onChoice.accept(index);
            });
            option.setAccessibilityDelegate(new View.AccessibilityDelegate(){
                @Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info){
                    super.onInitializeAccessibilityNodeInfo(host,info);
                    boolean chosen=index==selected;
                    info.setClassName(RadioButton.class.getName());
                    info.setCheckable(true);
                    info.setChecked(chosen);
                    info.setEnabled(SegmentedChoice.this.isEnabled() && host.isEnabled());
                    info.setCollectionItemInfo(AccessibilityNodeInfo.CollectionItemInfo.obtain(
                            index/columns,1,index%columns,1,false,chosen));
                }
            });
            addView(option,new LayoutParams(LayoutParams.WRAP_CONTENT,LayoutParams.WRAP_CONTENT));
            updateOption(i,i==selected);
        }
    }

    public View option(int index){return getChildAt(index);}

    public int selectedIndex(){return selected;}

    /** Reflect the owning screen's state without dispatching a user action. */
    public void select(int index,boolean animate){
        if(index<0 || index>=getChildCount())throw new IndexOutOfBoundsException(String.valueOf(index));
        if(selected==index)return;
        updateOption(selected,false);
        selected=index;
        updateOption(selected,true);
        placeSelection(animate);
    }

    private void updateOption(int index,boolean chosen){
        View view=option(index);
        view.setSelected(chosen);
        if(view instanceof Checkable checkable)checkable.setChecked(chosen);
        if(view instanceof ChromeIconButton icon)icon.style(false,chosen?R.color.pb_accent:R.color.pb_text);
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int count=getChildCount();
        int preferred=0;
        for(int i=0;i<count;i++){
            View child=getChildAt(i);
            int natural=target;
            if(!(child instanceof ChromeIconButton)){
                child.measure(0,0);
                natural=Math.max(target,child.getMeasuredWidth());
            }
            preferredWidths[i]=natural;
            preferred+=natural;
        }
        int width=resolveSize(preferred,widthSpec);
        columns=Math.max(1,Math.min(count,width/target));
        int height=0;
        for(int start=0;start<count;start+=columns){
            int cells=Math.min(columns,count-start),rowHeight=target;
            int remaining=width;
            for(int cell=0;cell<cells;cell++)remaining-=preferredWidths[start+cell];
            for(int cell=0;cell<cells;cell++){
                View child=getChildAt(start+cell);
                int cellWidth=remaining>=0?preferredWidths[start+cell]+cellShare(remaining,cell,cells)
                        :cellShare(width,cell,cells);
                child.measure(exact(cellWidth),0);
                rowHeight=Math.max(rowHeight,child.getMeasuredHeight());
            }
            for(int cell=0;cell<cells;cell++){
                View child=getChildAt(start+cell);
                if(child.getMeasuredHeight()!=rowHeight)
                    child.measure(exact(child.getMeasuredWidth()),exact(rowHeight));
            }
            height+=rowHeight;
        }
        setMeasuredDimension(width,resolveSize(height,heightSpec));
    }

    @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
        int width=getWidth(),y=0;
        boolean rtl=getLayoutDirection()==LAYOUT_DIRECTION_RTL;
        for(int start=0;start<getChildCount();start+=columns){
            int cells=Math.min(columns,getChildCount()-start);
            int height=getChildAt(start).getMeasuredHeight();
            int low=0;
            for(int cell=0;cell<cells;cell++){
                View option=getChildAt(start+cell);
                int high=low+option.getMeasuredWidth();
                option.layout(rtl?width-high:low,y,rtl?width-low:high,y+height);
                low=high;
            }
            y+=height;
        }
        placeSelection(false);
    }

    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        if(getHeight()<=2*trackInset)return;
        track.setBounds(trackSide,trackInset,getWidth()-trackSide,getHeight()-trackInset);
        track.draw(canvas);
        if(!plateBounds.isEmpty()){
            plate.setBounds(Math.round(plateBounds.left),Math.round(plateBounds.top),
                    Math.round(plateBounds.right),Math.round(plateBounds.bottom));
            plate.draw(canvas);
        }
    }

    private void placeSelection(boolean animate){
        View option=option(selected);
        if(option.getWidth()==0 || option.getHeight()==0)return;
        var next=new RectF(option.getLeft()+plateSide,option.getTop()+plateInset,
                option.getRight()-plateSide,option.getBottom()-plateInset);
        if(next.equals(destination))return;
        destination.set(next);
        cancelMotion();
        if(!animate || !isAttachedToWindow() || !isShown() || !ValueAnimator.areAnimatorsEnabled() || plateBounds.isEmpty()){
            plateBounds.set(destination);
            invalidate();
            return;
        }

        var from=new RectF(plateBounds);
        ValueAnimator motion=ValueAnimator.ofFloat(0f,1f);
        animation=motion;
        motion.setDuration(220);
        motion.setInterpolator(MOTION);
        motion.addUpdateListener(frame->{
            float fraction=(float)frame.getAnimatedValue();
            plateBounds.set(mix(from.left,next.left,fraction),mix(from.top,next.top,fraction),
                    mix(from.right,next.right,fraction),mix(from.bottom,next.bottom,fraction));
            invalidate();
        });
        motion.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator ended){if(animation==ended)animation=null;}
        });
        motion.start();
    }

    private void cancelMotion(){
        ValueAnimator previous=animation;
        animation=null;
        if(previous!=null)previous.cancel();
    }

    @Override protected void onDetachedFromWindow(){
        cancelMotion();
        plateBounds.set(destination);
        super.onDetachedFromWindow();
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName(RadioGroup.class.getName());
        info.setCollectionInfo(AccessibilityNodeInfo.CollectionInfo.obtain(
                (getChildCount()+columns-1)/columns,columns,false,AccessibilityNodeInfo.CollectionInfo.SELECTION_MODE_SINGLE));
    }

    private static int cellShare(int width,int cell,int count){return width*(cell+1)/count-width*cell/count;}
    private static int dp(Context context,int value){return Math.round(value*context.getResources().getDisplayMetrics().density);}
    private static int exact(int size){return MeasureSpec.makeMeasureSpec(size,MeasureSpec.EXACTLY);}
    private static float mix(float from,float to,float fraction){return from+(to-from)*fraction;}
}
