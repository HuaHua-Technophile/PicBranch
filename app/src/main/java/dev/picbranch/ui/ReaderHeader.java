package dev.picbranch.ui;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Layout;
import android.view.Gravity;
import android.view.MotionEvent;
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
    private final EffectText name,folder;
    private final Supplier<String> selected;
    private String photoId,pressedId;
    private boolean touching;

    ReaderHeader(Context context,Supplier<String> selected,Runnable send,Runnable tools){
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
            }
        };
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
        addView(new ChromeIconButton(context,R.drawable.ic_reader_send,text(R.string.pb_reader_send),()->{
            if(!touching || pressedId!=null && pressedId.equals(selected.get()))send.run();
        }),dp(48),dp(48));
        addView(new ChromeIconButton(context,R.drawable.ic_explorer_more,text(R.string.pb_reader_tools_title),tools),
                dp(48),dp(48));
    }

    // An automatic page turn between down and click must never send the next picture.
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

    void show(String id,String filename,String path){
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
