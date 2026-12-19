package dev.picbranch.render;

import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import dev.picbranch.Appearance;
import dev.picbranch.R;
import java.util.function.IntConsumer;

/** Keep the readout width stable during live adjustments, including the minus sign. */
public final class AdjustmentSlider extends LinearLayout {
    private final TextView label;
    private final LinearLayout controls;
    private final int readoutWidth;

    AdjustmentSlider(Context context,String title,String unit,int low,int high,int value,IntConsumer update){
        super(context);
        setGravity(Gravity.CENTER_VERTICAL);
        setBaselineAligned(false);
        label=text(title);
        label.setMinWidth((int)Math.ceil(4*label.getTextSize()));
        addView(label,-2,-2);
        controls=new LinearLayout(context);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.setBaselineAligned(false);
        addView(controls,new LayoutParams(0,-2,1));
        TextView readout=text(value+unit);
        readout.setGravity(Gravity.END);
        // Reserve the same column for the widest percentage, even on the hue and zoom rows.
        float rangeWidth=Math.max(readout.getPaint().measureText(low+unit),readout.getPaint().measureText(high+unit));
        readoutWidth=(int)Math.ceil(Math.max(rangeWidth,readout.getPaint().measureText("-100%")))+dp(3);
        SeekBar bar=new SeekBar(context){
            private int start;
            @Override public boolean onTouchEvent(MotionEvent event){
                if(event.getActionMasked()==MotionEvent.ACTION_DOWN)start=getProgress();
                boolean handled=super.onTouchEvent(event);
                if(event.getActionMasked()==MotionEvent.ACTION_CANCEL)setProgress(start);
                return handled;
            }
        };
        bar.setContentDescription(title);
        bar.setMax(high);
        bar.setMin(low);
        bar.setProgress(value);
        bar.setKeyProgressIncrement(1);
        ViewCompat.setStateDescription(bar,readout.getText());
        controls.addView(bar,new LayoutParams(0,dp(48),1));
        controls.addView(readout,readoutWidth,-2);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar slider,int progress,boolean user){
                readout.setText(progress+unit);
                ViewCompat.setStateDescription(slider,readout.getText());
                update.accept(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar slider){}
            @Override public void onStopTrackingTouch(SeekBar slider){}
        });
    }

    private TextView text(String value){
        TextView text=new TextView(getContext());
        text.setTextSize(15);
        text.setText(value);
        text.setTextColor(Appearance.color(getContext(),R.color.pb_text));
        text.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return text;
    }

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        int free=MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED);
        label.measure(free,free);
        boolean inline=MeasureSpec.getMode(widthSpec)==MeasureSpec.UNSPECIFIED
                || MeasureSpec.getSize(widthSpec)>=label.getMeasuredWidth()+readoutWidth+dp(112);
        int orientation=inline?HORIZONTAL:VERTICAL;
        if(getOrientation()!=orientation){
            setOrientation(orientation);
            LayoutParams params=(LayoutParams)controls.getLayoutParams();
            params.width=inline?0:LayoutParams.MATCH_PARENT;
            params.weight=inline?1:0;
        }
        super.onMeasure(widthSpec,heightSpec);
    }

    private int dp(int value){
        return Math.round(value*getResources().getDisplayMetrics().density);
    }
}
