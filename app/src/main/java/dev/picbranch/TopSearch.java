package dev.picbranch;

import android.app.Activity;
import android.content.Context;
import android.animation.ValueAnimator;
import android.os.Build;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.util.function.Consumer;

/** Input controls shared by the home tabs and the album explorer. */
final class TopSearch extends LinearLayout {
    private static final int QUERY_DELAY_MS=150;
    private final EditText input;
    private final ChromeIconButton back,clear,date;
    private PhotoDateDialog dates;
    private final Consumer<String> onQuery;
    private final Runnable dispatch=this::submit;
    private final Runnable focus=this::showKeyboard;
    private boolean opening;

    TopSearch(Context context,Consumer<String> onQuery,Runnable onClose){
        super(context);
        this.onQuery=onQuery;
        setGravity(Gravity.CENTER_VERTICAL);
        int target=dp(ChromeIconButton.TARGET_DP);
        setMinimumHeight(target);
        setVisibility(GONE);
        back=button(R.drawable.ic_explorer_back,AppLanguage.text(R.string.pb_search_close),onClose);
        addView(back,target,target);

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
        input.setHintTextColor(ink(R.color.pb_text));
        input.setBackground(null);
        int textInset=UiSpacing.pxFor(context,6);
        input.setPaddingRelative(textInset,0,textInset,0);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        addView(input,new LayoutParams(0,target,1));

        date=button(R.drawable.ic_search_date,AppLanguage.text(R.string.pb_search_date),this::chooseDate);
        date.setId(R.id.pb_search_date);
        date.setVisibility(GONE);
        addView(date,target,target);
        clear=button(R.drawable.ic_explorer_close,AppLanguage.text(R.string.pb_search_clear),()->input.setText(""));
        clear.setVisibility(INVISIBLE);
        addView(clear,target,target);

        input.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence text,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence text,int start,int before,int count){}
            @Override public void afterTextChanged(Editable text){
                clear.setVisibility(text.length()==0?INVISIBLE:VISIBLE);
                if(date.getVisibility()==VISIBLE){
                    var filter=dev.picbranch.core.PhotoSearch.parse(text.toString());
                    boolean active=filter!=null && filter.dated();
                    date.setSelected(active);
                    date.style(active,active?R.color.pb_accent:R.color.pb_text);
                }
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

    void enableDates(boolean enable){date.setVisibility(enable?VISIBLE:GONE);}

    private void chooseDate(){
        if(!(getContext() instanceof Activity host) || host.isFinishing() || host.isDestroyed())return;
        removeCallbacks(focus);
        hideKeyboard();
        if(dates!=null)dates.dismiss();
        dates=new PhotoDateDialog(host,query(),value->{
            if(!isShown())return;
            input.setText(value);
            input.setSelection(value.length());
            submit();
        });
        dates.show();
    }

    void open(String hint,String query,boolean focusInput){
        opening=true;
        input.setHint(hint);
        input.setText(query);
        input.setSelection(input.length());
        opening=false;
        setVisibility(VISIBLE);
        resetMotion();
        if(focusInput && isAttachedToWindow() && ValueAnimator.areAnimatorsEnabled()){
            setAlpha(.50f);
            setTranslationX((getLayoutDirection()==LAYOUT_DIRECTION_RTL?-1:1)*dp(8));
            animate().translationX(0).alpha(1).setDuration(160).start();
        }
        submit();
        removeCallbacks(focus);
        if(focusInput)post(focus);
    }

    void close(){
        if(dates!=null){dates.dismiss();dates=null;}
        resetMotion();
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
        if(dates!=null){dates.dismiss();dates=null;}
        resetMotion();
        removeCallbacks(dispatch);
        removeCallbacks(focus);
        super.onDetachedFromWindow();
    }

    int requiredSlots(){return date.getVisibility()==VISIBLE?4:3;}

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        if(MeasureSpec.getMode(widthSpec)!=MeasureSpec.UNSPECIFIED){
            int available=Math.max(0,MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight());
            int slot=Math.min(dp(ChromeIconButton.TARGET_DP),available/requiredSlots());
            back.getLayoutParams().width=slot;
            date.getLayoutParams().width=slot;
            date.fitSlot(slot);
            clear.getLayoutParams().width=slot;
            back.fitSlot(slot);
            clear.fitSlot(slot);
        }
        super.onMeasure(widthSpec,heightSpec);
    }

    private ChromeIconButton button(int resource,String description,Runnable action){
        return new ChromeIconButton(getContext(),resource,description,action);
    }

    private void resetMotion(){animate().cancel();setTranslationX(0);setAlpha(1);}

    private int ink(int resource){return Appearance.color(getContext(),resource);}
    private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
}
