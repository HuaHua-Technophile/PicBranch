package dev.picbranch.ui;

import static dev.picbranch.AppLanguage.text;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Typeface;
import android.text.Layout;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.animation.PathInterpolator;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import dev.picbranch.Appearance;
import dev.picbranch.ChromeIconButton;
import dev.picbranch.EffectText;
import dev.picbranch.R;
import java.util.Objects;
import java.util.function.Supplier;

/** The reader's part of the top bar, after Back. Keep actions fixed even for a very deep path. */
final class ReaderHeader extends LinearLayout {
    private final ScrollView details;
    private final ChromeIconButton info;
    private final EffectText name,folder;
    private final Supplier<String> selected;
    private String photoId,pressedId;
    private boolean touching;
    private final ValueAnimator resize=new ValueAnimator();
    private int targetHeight,animatedHeight,lastWidth,lastLimit;

    // Measure the text at full width first. Only the scroll viewport changes height.
    // This keeps wrapping stable and lets the surrounding glass and both icons follow it.
    private int viewportHeight(int width,int natural,int limit){
        int target=Math.min(limit,Math.max(dp(48),natural));
        if(lastWidth!=width || lastLimit!=limit || targetHeight==0 || !isLaidOut()
                || !isShown() || !ValueAnimator.areAnimatorsEnabled()){
            resize.cancel();
            targetHeight=animatedHeight=target;
        }else if(target!=targetHeight){
            int from=getHeight();
            resize.cancel();
            targetHeight=target;
            animatedHeight=from;
            if(from!=target && from>0){
                resize.setIntValues(from,target);
                resize.setDuration(target>from?310:265);
                resize.start();
            }else animatedHeight=target;
        }
        lastWidth=width;
        lastLimit=limit;
        return animatedHeight;
    }

    @Override protected void onVisibilityChanged(android.view.View changed,int visibility){
        super.onVisibilityChanged(changed,visibility);
        if(visibility!=VISIBLE && resize!=null)resetHeight();
    }

    @Override protected void onDetachedFromWindow(){
        resetHeight();
        super.onDetachedFromWindow();
    }

    private void resetHeight(){
        resize.cancel();
        targetHeight=0;
    }

    ReaderHeader(Context context,Supplier<String> selected,Runnable showInfo){
        super(context);
        this.selected=selected;
        setGravity(Gravity.CENTER_VERTICAL);
        setBaselineAligned(false);
        details=new ScrollView(context){
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                int limit=dp(152);
                if(MeasureSpec.getMode(heightSpec)!=MeasureSpec.UNSPECIFIED)
                    limit=Math.min(limit,Math.max(dp(48),MeasureSpec.getSize(heightSpec)/4));
                super.onMeasure(widthSpec,MeasureSpec.makeMeasureSpec(limit,MeasureSpec.AT_MOST));
                // Weighted LinearLayouts probe text with an unspecified width before
                // distributing the remaining space. That pass is not a size change.
                if(MeasureSpec.getMode(widthSpec)!=MeasureSpec.EXACTLY)return;
                int height=viewportHeight(getMeasuredWidth(),getMeasuredHeight(),limit);
                setMeasuredDimension(getMeasuredWidthAndState(),height);
            }

            @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
                super.onLayout(changed,left,top,right,bottom);
                // Short labels stay centered in the icon row even on the last collapse frame.
                var labels=getChildAt(0);
                int inset=Math.max(0,(getHeight()-labels.getHeight())/2);
                labels.offsetTopAndBottom(inset-labels.getTop());
            }
        };
        resize.setInterpolator(new PathInterpolator(.25f,.08f,.22f,1f));
        resize.addUpdateListener(animation->{
            int next=(int)animation.getAnimatedValue();
            if(next!=animatedHeight){
                animatedHeight=next;
                details.requestLayout();
            }
        });
        LinearLayout labels=new LinearLayout(context);
        labels.setOrientation(VERTICAL);
        labels.setPaddingRelative(0,0,dp(4),0);
        name=label(16);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        folder=label(12);
        labels.addView(name,-1,-2);
        labels.addView(folder,-1,-2);
        details.addView(labels,-1,-2);
        addView(details,new LayoutParams(0,LayoutParams.WRAP_CONTENT,1));
        info=new ChromeIconButton(context,R.drawable.ic_selection_info,text(R.string.pb_reader_exif_info),()->{
            if(!touching || pressedId!=null && pressedId.equals(selected.get()))showInfo.run();
        });
        addView(info,dp(48),dp(48));
    }

    // An automatic page turn between down and click must never open details for the next picture.
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        int action=event.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){
            touching=true;
            pressedId=selected.get();
        }
        boolean handled=super.dispatchTouchEvent(event);
        if(action==MotionEvent.ACTION_CANCEL || !handled)touching=false;
        if(action==MotionEvent.ACTION_UP)post(()->touching=false);
        return handled;
    }

    void show(String id,String filename,String path,boolean image){
        info.setVisibility(image?VISIBLE:GONE);
        if(!Objects.equals(photoId,id)){
            photoId=id;
            details.scrollTo(0,0);
        }
        if(!Objects.equals(name.getText(),filename))name.setText(filename);
        if(!Objects.equals(folder.getText(),path))folder.setText(path);
    }

    private EffectText label(int sp){
        EffectText label=new EffectText(getContext());
        label.setEffectSurface(EffectText.Surface.GLASS);
        label.setTextSize(sp);
        label.setLetterSpacing(0);
        label.setTextColor(Appearance.color(getContext(),R.color.pb_text));
        label.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_HIGH_QUALITY);
        label.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        return label;
    }

    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
}
