package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.function.Predicate;

/** A titled settings editor with one submit action for both the keyboard and the button. */
public final class SettingsEditorRow extends LinearLayout {
    private final TextView title;
    private final EditText editor;
    private final Button apply;
    private final LinearLayout controls;
    private final String widthSample;
    private final int gap;

    public SettingsEditorRow(EditText editor, String title, String action, String widthSample,
                             Predicate<EditText> submit) {
        super(editor.getContext());
        Context context = editor.getContext();
        this.editor = editor;
        this.widthSample = widthSample;
        gap = UiSpacing.pxFor(context, 8);

        this.title = new TextView(context);
        this.title.setText(title);
        this.title.setTextSize(15);
        this.title.setTextColor(Appearance.color(context, R.color.pb_text));
        setGravity(Gravity.CENTER_VERTICAL);
        addView(this.title, LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);

        controls = new LinearLayout(context);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        editor.setMinHeight(Math.max(editor.getMinHeight(), dp(48)));
        controls.addView(editor, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        apply = new Button(context, null, android.R.attr.borderlessButtonStyle);
        apply.setAllCaps(false);
        apply.setText(text(R.string.pb_action_apply));
        apply.setTextSize(14);
        apply.setTextColor(Appearance.color(context, R.color.pb_accent));
        apply.setContentDescription(action);
        apply.setMinWidth(dp(48));
        apply.setMinHeight(dp(48));
        controls.addView(apply, LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        addView(controls, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        placeControls(true, true);

        apply.setOnClickListener(view -> {
            if (!submit.test(editor)) return;
            editor.setError(null);
            if (!editor.hasFocus()) return;
            InputMethodManager keyboard = context.getSystemService(InputMethodManager.class);
            if (keyboard != null) keyboard.hideSoftInputFromWindow(editor.getWindowToken(), 0);
        });
        editor.setImeOptions(EditorInfo.IME_ACTION_DONE);
        editor.setOnEditorActionListener((field, id, event) -> {
            if (event != null) {
                int key = event.getKeyCode();
                if (key != KeyEvent.KEYCODE_ENTER && key != KeyEvent.KEYCODE_NUMPAD_ENTER) return false;
                if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) apply.performClick();
                return true;
            }
            if (id == EditorInfo.IME_ACTION_DONE) {
                apply.performClick();
                return true;
            }
            return false;
        });
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int natural = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        title.measure(natural, natural);
        apply.measure(natural, natural);
        int editorWidth = Math.max(dp(72), (int) Math.ceil(editor.getPaint().measureText(widthSample))
                + editor.getCompoundPaddingLeft() + editor.getCompoundPaddingRight());
        int controlsWidth = editorWidth + gap + apply.getMeasuredWidth();
        int available = MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED
                ? Integer.MAX_VALUE : MeasureSpec.getSize(widthSpec);
        boolean titleInline = available >= title.getMeasuredWidth() + gap + controlsWidth;
        boolean actionInline = available >= controlsWidth;
        if (titleInline != (getOrientation() == HORIZONTAL)
                || actionInline != (controls.getOrientation() == HORIZONTAL)) {
            placeControls(titleInline, actionInline);
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    private void placeControls(boolean titleInline, boolean actionInline) {
        setOrientation(titleInline ? HORIZONTAL : VERTICAL);
        stretch(controls, titleInline, titleInline ? gap : 0);
        controls.setOrientation(actionInline ? HORIZONTAL : VERTICAL);
        stretch(editor, actionInline, 0);
        LayoutParams buttonPosition = (LayoutParams) apply.getLayoutParams();
        buttonPosition.setMarginStart(actionInline ? gap : 0);
        buttonPosition.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        buttonPosition.resolveLayoutDirection(getLayoutDirection());
    }

    private void stretch(View view, boolean inline, int margin) {
        LayoutParams position = (LayoutParams) view.getLayoutParams();
        position.width = inline ? 0 : LayoutParams.MATCH_PARENT;
        position.weight = inline ? 1f : 0f;
        position.setMarginStart(margin);
        position.resolveLayoutDirection(getLayoutDirection());
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
