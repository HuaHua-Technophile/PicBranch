package dev.picbranch;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import java.util.function.Consumer;

/** Input controls shared by the home tabs and the album explorer. */
final class TopSearch extends LinearLayout {
    private static final int QUERY_DELAY_MS=150;
    private final EditText input;
    private final ImageButton clear;
    private final Consumer<String> onQuery;
    private final Runnable dispatch=this::submit;
    private final Runnable focus=this::showKeyboard;
    private boolean opening;

    TopSearch(Context context,Consumer<String> onQuery,Runnable onClose){
        super(context);
        this.onQuery=onQuery;
        setGravity(Gravity.CENTER_VERTICAL);
        setMinimumHeight(dp(48));
        setVisibility(GONE);
        addView(button(R.drawable.ic_explorer_back,"关闭搜索",onClose),dp(48),dp(48));

        input=new EditText(context){
            @Override public boolean onKeyPreIme(int keyCode,KeyEvent event){
                if(Build.VERSION.SDK_INT>=33 || keyCode!=KeyEvent.KEYCODE_BACK
                        || TopSearch.this.getVisibility()!=VISIBLE)return super.onKeyPreIme(keyCode,event);
                if(event.getAction()==KeyEvent.ACTION_UP && !event.isCanceled())onClose.run();
                return true;
            }
        };
        input.setId(R.id.pb_search_input);
        input.setSaveEnabled(false);
        input.setTextSize(16);
        input.setTextColor(ink(R.color.pb_text));
        input.setHintTextColor(ink(R.color.pb_secondary));
        input.setBackground(null);
        input.setPaddingRelative(dp(6),0,dp(6),0);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        addView(input,new LayoutParams(0,dp(48),1));

        clear=button(R.drawable.ic_explorer_close,"清除搜索",()->input.setText(""));
        clear.setVisibility(INVISIBLE);
        addView(clear,dp(48),dp(48));

        input.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence text,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence text,int start,int before,int count){}
            @Override public void afterTextChanged(Editable text){
                clear.setVisibility(text.length()==0?INVISIBLE:VISIBLE);
                if(opening || getVisibility()!=VISIBLE)return;
                removeCallbacks(dispatch);
                if(text.length()==0)submit();else postDelayed(dispatch,QUERY_DELAY_MS);
            }
        });
        input.setOnEditorActionListener((view,action,event)->{
            boolean enter=event!=null && event.getKeyCode()==KeyEvent.KEYCODE_ENTER &&
                    event.getAction()==KeyEvent.ACTION_DOWN;
            if(action!=EditorInfo.IME_ACTION_SEARCH && !enter)return false;
            submit();
            hideKeyboard();
            return true;
        });
    }

    void open(String hint,String query,boolean focusInput){
        opening=true;
        input.setHint(hint);
        input.setText(query);
        input.setSelection(input.length());
        opening=false;
        setVisibility(VISIBLE);
        submit();
        removeCallbacks(focus);
        if(focusInput)post(focus);
    }

    void close(){
        removeCallbacks(dispatch);
        removeCallbacks(focus);
        hideKeyboard();
        input.clearFocus();
        setVisibility(GONE);
    }

    String query(){return input.getText().toString();}

    private void submit(){
        removeCallbacks(dispatch);
        if(getVisibility()==VISIBLE)onQuery.accept(query());
    }

    private void showKeyboard(){
        if(getVisibility()!=VISIBLE || !input.requestFocus())return;
        InputMethodManager manager=getContext().getSystemService(InputMethodManager.class);
        if(manager!=null)manager.showSoftInput(input,InputMethodManager.SHOW_IMPLICIT);
    }

    private void hideKeyboard(){
        if(input.getWindowToken()==null)return;
        InputMethodManager manager=getContext().getSystemService(InputMethodManager.class);
        if(manager!=null)manager.hideSoftInputFromWindow(input.getWindowToken(),0);
    }

    @Override protected void onDetachedFromWindow(){
        removeCallbacks(dispatch);
        removeCallbacks(focus);
        super.onDetachedFromWindow();
    }

    private ImageButton button(int resource,String description,Runnable action){
        ImageButton button=new ImageButton(getContext());
        button.setContentDescription(description);
        button.setTooltipText(description);
        button.setImageResource(resource);
        button.setImageTintList(ColorStateList.valueOf(ink(R.color.pb_accent)));
        button.setPadding(dp(12),dp(12),dp(12),dp(12));
        button.setScaleType(ImageButton.ScaleType.FIT_CENTER);
        GradientDrawable mask=new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(12));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(ink(R.color.pb_ripple)),null,mask));
        button.setOnClickListener(v->action.run());
        return button;
    }

    private int ink(int resource){return Appearance.color(getContext(),resource);}
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
}
