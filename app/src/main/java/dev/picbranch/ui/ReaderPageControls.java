package dev.picbranch.ui;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RotateDrawable;
import android.text.Layout;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.picbranch.R;
import dev.picbranch.UiSpacing;

/** Reserve the counter before splitting the remaining width between page actions. */
final class ReaderPageControls extends LinearLayout {
    private final Button previous,next;
    private final TextView counter;
    private final int target;
    private boolean compact;

    ReaderPageControls(Context context,Button previous,TextView counter,Button next){
        super(context);
        this.previous=previous;
        this.next=next;
        this.counter=counter;
        target=Math.round(48*getResources().getDisplayMetrics().density);
        int inset=UiSpacing.pxFor(context,8);
        setPadding(inset,0,inset,0);
        setGravity(Gravity.CENTER_VERTICAL);
        setBaselineAligned(false);
        for(Button button:new Button[]{previous,next}){
            button.setContentDescription(button.getText());
            button.setMinimumHeight(target);
            button.setSingleLine(false);
            button.setEllipsize(null);
            button.setGravity(Gravity.CENTER);
        }
        counter.setGravity(Gravity.CENTER);
        counter.setSingleLine(false);
        counter.setEllipsize(null);
        addView(previous,new LayoutParams(0,LayoutParams.WRAP_CONTENT,1));
        addView(counter,LayoutParams.WRAP_CONTENT,LayoutParams.WRAP_CONTENT);
        addView(next,new LayoutParams(0,LayoutParams.WRAP_CONTENT,1));
    }

    @Override protected void onMeasure(int width,int height){
        if(MeasureSpec.getMode(width)==MeasureSpec.EXACTLY){
            int available=MeasureSpec.getSize(width)-getPaddingLeft()-getPaddingRight();
            int limit=Math.max(0,available-2*target);
            if(counter.getMaxWidth()!=limit)counter.setMaxWidth(limit);
            int counterWidth=(int)Math.ceil(Layout.getDesiredWidth(counter.getText(),counter.getPaint()));
            int slot=(available-Math.min(limit,counterWidth))/2;
            boolean icons=!fits(previous,slot) || !fits(next,slot);
            if(icons!=compact){
                compact=icons;
                showAction(previous,false);
                showAction(next,true);
            }
        }
        super.onMeasure(width,height);
    }

    // All supported labels have one or two words. Wrap at the space, never mid-word.
    private static boolean fits(Button button,int slot){
        CharSequence label=button.getContentDescription();
        int space=android.text.TextUtils.indexOf(label,' ');
        int room=slot-button.getPaddingLeft()-button.getPaddingRight();
        return (space<0 || button.getPaint().measureText(label,0,space)<=room)
                && button.getPaint().measureText(label,space+1,label.length())<=room;
    }

    private void showAction(Button button,boolean forward){
        Drawable arrow=null;
        if(compact){
            arrow=getContext().getDrawable(R.drawable.ic_explorer_back).mutate();
            arrow.setTintList(button.getTextColors());
            if(forward){
                RotateDrawable rotated=new RotateDrawable();
                rotated.setDrawable(arrow);
                rotated.setFromDegrees(180);
                rotated.setToDegrees(180);
                rotated.setLevel(10000);
                arrow=rotated;
            }
        }
        button.setForegroundGravity(Gravity.CENTER);
        button.setForeground(arrow);
        button.setTooltipText(compact?button.getContentDescription():null);
        button.setText(compact?null:button.getContentDescription());
    }
}
