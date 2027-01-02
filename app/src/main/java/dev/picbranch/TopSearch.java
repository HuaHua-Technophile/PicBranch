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
import dev.picbranch.core.PhotoSearch;
import java.util.List;
import java.util.function.Consumer;

/** Input controls shared by the home tabs and the album explorer. */
final class TopSearch extends LinearLayout {
    private static final int QUERY_DELAY_MS=150;
    private final EditText input;
    private final ChromeIconButton back,clear,date,resolution;
    private PhotoSearch.Pixels pixels;
    private Runnable dismissPicker;
    private boolean compact;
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

        date=button(R.drawable.ic_search_date,AppLanguage.text(R.string.pb_search_date),()->chooseFilter(false));
        date.setId(R.id.pb_search_date);
        date.setVisibility(GONE);
        addView(date,target,target);
        resolution=button(R.drawable.ic_search_pixels,AppLanguage.text(R.string.pb_search_pixels),()->chooseFilter(true));
        resolution.setId(R.id.pb_search_pixels);
        resolution.setVisibility(GONE);
        addView(resolution,target,target);
        clear=button(R.drawable.ic_explorer_close,AppLanguage.text(R.string.pb_search_clear),()->{
            setPixels(null);
            input.setText("");
        });
        clear.setVisibility(INVISIBLE);
        addView(clear,target,target);

        input.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence text,int start,int count,int after){}
            @Override public void onTextChanged(CharSequence text,int start,int before,int count){}
            @Override public void afterTextChanged(Editable text){
                updateFilters();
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

    void enableDates(boolean enable){
        date.setVisibility(enable?VISIBLE:GONE);
        resolution.setVisibility(enable && !compact?VISIBLE:GONE);
    }

    private void updateFilters(){
        clear.setVisibility(input.length()==0 && pixels==null?INVISIBLE:VISIBLE);
        if(date.getVisibility()!=VISIBLE)return;
        var filter=PhotoSearch.parse(input.getText().toString());
        highlight(date,filter!=null && filter.dated() || compact && pixels!=null);
        highlight(resolution,pixels!=null);
    }

    private static void highlight(ChromeIconButton button,boolean active){
        if(button.isSelected()==active)return;
        button.setSelected(active);
        button.style(active,active?R.color.pb_accent:R.color.pb_text);
    }

    private void setPixels(PhotoSearch.Pixels value){
        pixels=value;
        String label=AppLanguage.text(R.string.pb_search_pixels);
        if(value!=null)label+=" · "+summary(value);
        resolution.setContentDescription(label);
        resolution.setTooltipText(label);
        if(compact)updateDateLabel();
    }

    private void updateDateLabel(){
        String label=AppLanguage.text(compact?R.string.pb_search_filters:R.string.pb_search_date);
        if(compact && pixels!=null)label+=" · "+resolution.getContentDescription();
        date.setContentDescription(label);
        date.setTooltipText(label);
    }

    static String summary(PhotoSearch.Pixels value){
        return bounds(value.minWidth(),value.maxWidth())+" × "+bounds(value.minHeight(),value.maxHeight());
    }

    private static String bounds(int min,int max){
        if(min==0)return max==0?AppLanguage.text(R.string.pb_pixel_any):"≤"+max;
        if(max==0)return "≥"+min;
        return min==max?Integer.toString(min):min+"–"+max;
    }

    private void dismissFilter(){
        if(dismissPicker!=null)dismissPicker.run();
        dismissPicker=null;
    }

    private void chooseFilter(boolean size){
        if(!isShown() || !(getContext() instanceof Activity host) || host.isFinishing() || host.isDestroyed())return;
        removeCallbacks(focus);
        hideKeyboard();
        dismissFilter();
        if(size){
            dismissPicker=PhotoPixelDialog.show(host,pixels,value->{
                if(!isShown())return;
                setPixels(value);
                updateFilters();
                submit();
            })::dismiss;
        }else if(compact){
            dismissPicker=AlbumPresentation.actions(host,AppLanguage.text(R.string.pb_search_filters),List.of(
                    new AlbumPresentation.VisualAction(R.drawable.ic_search_date,AppLanguage.text(R.string.pb_search_date),()->chooseDate(host)),
                    new AlbumPresentation.VisualAction(R.drawable.ic_search_pixels,resolution.getContentDescription().toString(),()->chooseFilter(true))))::dismiss;
        }else chooseDate(host);
    }

    private void chooseDate(Activity host){
        if(!isShown())return;
        var dates=new PhotoDateDialog(host,input.getText().toString(),value->{
            if(!isShown())return;
            input.setText(value);
            input.setSelection(value.length());
            if(!value.isEmpty())submit();
        });
        dismissPicker=dates::dismiss;
        dates.show();
    }

    void open(String hint,String query,boolean focusInput){
        opening=true;
        input.setHint(hint);
        var filter=date.getVisibility()==VISIBLE?PhotoSearch.parse(query):null;
        setPixels(filter!=null && filter.sized()?filter.pixels():null);
        input.setText(pixels==null?query:PhotoSearch.withPixels(query,null));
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
        dismissFilter();
        resetMotion();
        removeCallbacks(dispatch);
        removeCallbacks(focus);
        hideKeyboard();
        input.clearFocus();
        setVisibility(GONE);
    }

    String query(){
        String text=input.getText().toString();
        return pixels==null?text:PhotoSearch.withPixels(text,pixels);
    }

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
        dismissFilter();
        resetMotion();
        removeCallbacks(dispatch);
        removeCallbacks(focus);
        super.onDetachedFromWindow();
    }

    int requiredSlots(){return date.getVisibility()==VISIBLE?5:3;}

    @Override protected void onMeasure(int widthSpec,int heightSpec){
        if(MeasureSpec.getMode(widthSpec)!=MeasureSpec.UNSPECIFIED){
            int available=Math.max(0,MeasureSpec.getSize(widthSpec)-getPaddingLeft()-getPaddingRight());
            int target=dp(ChromeIconButton.TARGET_DP);
            boolean collapse=date.getVisibility()==VISIBLE && available<5*target;
            if(compact!=collapse){
                compact=collapse;
                resolution.setVisibility(!compact && date.getVisibility()==VISIBLE?VISIBLE:GONE);
                date.setImageResource(compact?R.drawable.ic_ed_adjust:R.drawable.ic_search_date);
                updateDateLabel();
                updateFilters();
            }
            int slot=Math.min(target,available/(compact?4:requiredSlots()));
            back.getLayoutParams().width=slot;
            date.getLayoutParams().width=slot;
            date.fitSlot(slot);
            resolution.getLayoutParams().width=slot;
            resolution.fitSlot(slot);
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
