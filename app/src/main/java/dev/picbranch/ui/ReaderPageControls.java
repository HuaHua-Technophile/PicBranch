package dev.picbranch.ui;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import dev.picbranch.Appearance;
import dev.picbranch.R;
import java.util.function.Supplier;

/** Distribute extra width across all actions. Keep every action readable and reachable at larger font scales. */
final class ReaderPageControls extends LinearLayout {
    private final LinearLayout row;
    private final Button sendButton,mark,moreButton;
    private Supplier<String> selected;
    private boolean marked;

    ReaderPageControls(Context context){
        super(context);
        setBaselineAligned(false);
        setGravity(Gravity.CENTER_VERTICAL);
        HorizontalScrollView middle=new HorizontalScrollView(context);
        middle.setFillViewport(true);
        middle.setHorizontalScrollBarEnabled(false);
        row=new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBaselineAligned(false);
        middle.addView(row,LayoutParams.WRAP_CONTENT,LayoutParams.WRAP_CONTENT);
        sendButton=action(R.string.pb_reader_send,R.drawable.ic_reader_send);
        addView(middle,new LayoutParams(0,LayoutParams.WRAP_CONTENT,1));
        action(R.string.pb_reader_delete,R.drawable.ic_visual_delete);
        mark=action(R.string.pb_reader_mark,R.drawable.ic_reader_mark);
        action(R.string.pb_reader_rename,R.drawable.ic_visual_rename);
        action(R.string.pb_reader_effects,R.drawable.ic_settings_image_adjustments);
        moreButton=action(R.string.pb_reader_more,R.drawable.ic_explorer_more);
        moreButton.setContentDescription(context.getString(R.string.pb_reader_tools_title));
    }

    void bind(Supplier<String> selected,Runnable send,Runnable delete,Runnable toggle,
              Runnable rename,Runnable effects,Runnable tools){
        this.selected=selected;
        sendButton.setOnClickListener(v->send.run());
        moreButton.setOnClickListener(v->tools.run());
        Runnable[] actions={delete,toggle,rename,effects};
        for(int i=0;i<actions.length;i++){
            Runnable action=actions[i];
            row.getChildAt(i).setOnClickListener(v->action.run());
        }
    }

    void marked(boolean value){
        if(marked==value)return;
        marked=value;
        mark.setSelected(value);
        style(mark,value?R.string.pb_reader_marked:R.string.pb_reader_mark,
                value?R.drawable.ic_reader_marked:R.drawable.ic_reader_mark);
    }

    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}

    private Button action(int label,int icon){
        Button button=new Button(getContext(),null,android.R.attr.borderlessButtonStyle){
            private String downId;
            private boolean touch;
            @Override public boolean dispatchTouchEvent(MotionEvent event){
                if(event.getActionMasked()==MotionEvent.ACTION_DOWN && selected!=null){
                    touch=true;
                    downId=selected.get();
                }
                boolean handled=super.dispatchTouchEvent(event);
                if(event.getActionMasked()==MotionEvent.ACTION_CANCEL)touch=false;
                if(event.getActionMasked()==MotionEvent.ACTION_UP)post(()->touch=false);
                return handled;
            }
            @Override public boolean performClick(){
                if(touch && (downId==null || !downId.equals(selected.get())))return false;
                return super.performClick();
            }
        };
        button.setAllCaps(false);
        button.setSingleLine(true);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP,12);
        button.setMinWidth(dp(48));
        button.setMinimumWidth(dp(48));
        button.setMinHeight(dp(60));
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(5),dp(7),dp(5),dp(7));
        button.setCompoundDrawablePadding(dp(3));
        style(button,label,icon);
        if(label==R.string.pb_reader_send || label==R.string.pb_reader_more)
            addView(button,LayoutParams.WRAP_CONTENT,LayoutParams.WRAP_CONTENT);
        else row.addView(button,new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT,LayoutParams.WRAP_CONTENT,1));
        return button;
    }

    private void style(Button button,int label,int icon){
        int color=Appearance.color(getContext(),button.isSelected()?R.color.pb_accent:R.color.pb_on_viewer);
        Drawable drawable=getContext().getDrawable(icon).mutate();
        drawable.setTint(color);
        drawable.setBounds(0,0,dp(23),dp(23));
        button.setCompoundDrawables(null,drawable,null,null);
        button.setTextColor(color);
        int caption=label;
        if(label==R.string.pb_reader_mark)caption=R.string.pb_reader_short_favorite;
        if(label==R.string.pb_reader_rename)caption=R.string.pb_reader_short_rename;
        button.setText(caption);
        button.setContentDescription(getContext().getString(label));
    }
}
