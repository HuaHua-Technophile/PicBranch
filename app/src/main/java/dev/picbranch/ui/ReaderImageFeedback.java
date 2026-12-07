package dev.picbranch.ui;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;
import dev.picbranch.Appearance;
import dev.picbranch.CompactShadow;
import dev.picbranch.GlassPane;
import dev.picbranch.R;
import dev.picbranch.UiSpacing;
import java.util.Objects;

/** One viewport-level status for the active image in either reading layout. */
final class ReaderImageFeedback extends FrameLayout {
    private static final long INDICATOR_DELAY_MS=240;
    enum State { HIDDEN, LOADING, FAILED }

    private final TextView loading;
    private final Button retry;
    private State state=State.HIDDEN;
    private int position=-1;
    private String imageId;
    private final Runnable revealLoading;

    ReaderImageFeedback(Context context,Button retry){
        super(context);
        this.retry=retry;
        setClipChildren(false);
        loading=new TextView(context);
        loading.setText(text(R.string.pb_reader_photo_loading));
        loading.setTextSize(14);
        loading.setTextColor(Appearance.color(context,R.color.pb_text));
        loading.setGravity(Gravity.CENTER);
        int horizontal=UiSpacing.pxFor(context,16),vertical=UiSpacing.pxFor(context,8);
        loading.setPadding(horizontal,vertical,horizontal,vertical);
        loading.setBackground(GlassPane.surface(context,12,GlassPane.Layer.CONTROL));
        CompactShadow.lift(loading,12);
        loading.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        revealLoading=()->{if(state==State.LOADING)show(loading);};
        retry.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        CompactShadow.lift(retry,10);
        addView(loading,new LayoutParams(-2,-2,Gravity.CENTER));
        addView(retry,new LayoutParams(-2,-2,Gravity.CENTER));
        show(null);
    }

    void display(int position,String imageId,State state){
        if(this.position==position && Objects.equals(this.imageId,imageId) && this.state==state)return;
        this.position=position;
        this.imageId=imageId;
        this.state=state;
        removeCallbacks(revealLoading);
        show(state==State.FAILED?retry:null);
        if(state==State.LOADING)postDelayed(revealLoading,INDICATOR_DELAY_MS);
    }

    private void show(View visible){
        loading.setVisibility(visible==loading?VISIBLE:GONE);
        retry.setVisibility(visible==retry?VISIBLE:GONE);
        setVisibility(visible!=null?VISIBLE:GONE);
    }

    @Override protected void onDetachedFromWindow(){
        removeCallbacks(revealLoading);
        super.onDetachedFromWindow();
    }
}
