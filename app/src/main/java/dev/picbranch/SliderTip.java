package dev.picbranch;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;
import android.widget.TextView;

/** A non-interactive value bubble in the slider's own window, including inside dialogs. */
final class SliderTip {
    private final SeekBar slider;
    private final int[] location=new int[2];
    private final Runnable dismiss=this::hide;
    private ViewGroup owner;
    private TextView bubble;

    SliderTip(SeekBar slider){this.slider=slider;}

    void show(String value,boolean dragging){
        if(!slider.isAttachedToWindow() || !(slider.getRootView() instanceof ViewGroup root))return;
        slider.removeCallbacks(dismiss);
        int margin=dp(6);
        if(bubble==null){
            var context=slider.getContext();
            bubble=new TextView(context);
            bubble.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            bubble.setGravity(Gravity.CENTER);
            bubble.setSingleLine(true);
            bubble.setTextSize(14);
            bubble.setTextColor(Appearance.color(context,R.color.pb_surface));
            bubble.setPadding(dp(12),margin,dp(12),margin);
            GradientDrawable background=new GradientDrawable();
            background.setColor(Appearance.color(context,R.color.pb_text));
            background.setCornerRadius(dp(16));
            bubble.setBackground(background);
        }
        bubble.setText(value);
        bubble.measure(View.MeasureSpec.makeMeasureSpec(Math.max(0,root.getWidth()-2*margin),View.MeasureSpec.AT_MOST),0);
        int w=bubble.getMeasuredWidth(),h=bubble.getMeasuredHeight();
        slider.getLocationInWindow(location);
        int track=slider.getWidth()-slider.getPaddingLeft()-slider.getPaddingRight();
        float fraction=(slider.getProgress()-slider.getMin())/(float)(slider.getMax()-slider.getMin());
        if(slider.getLayoutDirection()==View.LAYOUT_DIRECTION_RTL)fraction=1-fraction;
        int center=location[0]+slider.getPaddingLeft()+Math.round(track*fraction);
        int left=Math.max(margin,Math.min(center-w/2,root.getWidth()-w-margin));
        int top=location[1]-h;
        if(top<margin)top=location[1]+slider.getHeight();
        top=Math.max(margin,Math.min(top,root.getHeight()-h-margin));
        bubble.layout(left,top,left+w,top+h);
        if(owner==null){
            owner=root;
            owner.getOverlay().add(bubble);
        }
        if(!dragging)slider.postDelayed(dismiss,650);
    }

    void hide(){
        slider.removeCallbacks(dismiss);
        if(owner!=null)owner.getOverlay().remove(bubble);
        owner=null;
    }

    private int dp(int value){return Math.round(value*slider.getResources().getDisplayMetrics().density);}
}
