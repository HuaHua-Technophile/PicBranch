package dev.picbranch.render;

import static dev.picbranch.AppLanguage.text;

import dev.picbranch.Appearance;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.TextView;
import dev.picbranch.R;
import dev.picbranch.GlassPane;
import dev.picbranch.SelectionPlate;
import dev.picbranch.SettingsEditorRow;
import dev.picbranch.UiSpacing;
import java.util.Locale;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Selectable examples share the backdrop renderer and the same foreground photograph. */
public final class BackgroundChoices extends LinearLayout {
    private enum Choice {
        CUSTOM("custom",R.string.pb_settings_custom), AUTO("auto",R.string.pb_settings_sample_colors), BLUR("blur",R.string.pb_settings_blur), TRANSPARENT("transparent",R.string.pb_settings_show_app_background);
        final String mode;
        final int labelId;
        Choice(String mode,int labelId){this.mode=mode;this.labelId=labelId;}
    }
    private final Activity activity;
    private final Supplier<String> current;
    private final Consumer<String> select;
    private final Runnable changed;
    private final List<Choice> choices;
    private final LinearLayout[] cards;
    private final PreviewRow row;
    private final Sample[] samples;
    private final SettingsEditorRow colorRow;
    private final EditText hex;
    private BooleanSupplier colorVisible;

    public BackgroundChoices(Activity a,String caption,Supplier<String> current,Consumer<String> select,
                             IntSupplier color,IntConsumer setColor,Runnable changed){
        this(a,caption,current,select,color,setColor,null,changed);
    }

    public BackgroundChoices(Activity a,String caption,Supplier<String> current,Consumer<String> select,
                             IntSupplier color,IntConsumer setColor,Consumer<ImageView> showWallpaper,Runnable changed){
        super(a);activity=a;this.current=current;this.select=select;this.changed=changed;
        colorVisible=()->Choice.CUSTOM.mode.equals(current.get());
        choices=showWallpaper==null?List.of(Choice.CUSTOM,Choice.AUTO,Choice.BLUR):List.of(Choice.values());
        cards=new LinearLayout[choices.size()];samples=new Sample[choices.size()];
        setOrientation(VERTICAL);
        LinearLayout heading=new LinearLayout(a);heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=new TextView(a);title.setText(caption);title.setTextSize(16);title.setTextColor(Appearance.color(a,R.color.pb_text));
        heading.addView(title,new LayoutParams(0,-2,1));
        Button reset=new Button(a,null,android.R.attr.borderlessButtonStyle);reset.setText(text(R.string.pb_settings_use_theme));
        reset.setTextColor(Appearance.color(a,R.color.pb_accent));reset.setOnClickListener(v->choose("theme"));heading.addView(reset);
        addView(heading);
        row=new PreviewRow(a);addView(row,-1,-2);
        UiSpacing spacing=UiSpacing.get(a);
        for(int i=0;i<this.choices.size();i++){
            Choice choice=this.choices.get(i);
            LinearLayout card=new LinearLayout(a);cards[i]=card;card.setOrientation(VERTICAL);
            int padding=spacing.px(a,4);card.setPadding(padding,padding,padding,padding);card.setFocusable(true);
            card.setContentDescription(text(R.string.pb_settings_control_desc,caption,text(choice.labelId)));card.setOnClickListener(v->choose(choice.mode));
            GradientDrawable rippleMask=new GradientDrawable();
            rippleMask.setColor(Color.WHITE);
            rippleMask.setCornerRadius(dp(8));
            card.setBackground(new RippleDrawable(ColorStateList.valueOf(Appearance.color(a,R.color.pb_ripple)),null,rippleMask));
            card.setAccessibilityDelegate(new View.AccessibilityDelegate(){
                @Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info){
                    super.onInitializeAccessibilityNodeInfo(host,info);
                    info.setClassName(RadioButton.class.getName());
                    info.setCheckable(true);
                    info.setChecked(host.isSelected());
                }
            });
            LayoutParams cell=new LayoutParams(0,-2,1);cell.setMarginEnd(i+1<this.choices.size()?spacing.px(a,6):0);row.addView(card,cell);
            Sample sample=new Sample(a,choice.mode,color);
            samples[i]=sample;
            if(choice==Choice.TRANSPARENT){
                FrameLayout layers=new FrameLayout(a);
                layers.setBackground(Appearance.wash(a));
                ImageView wallpaper=new ImageView(a);
                wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
                wallpaper.setAlpha(Appearance.light(a)?.70f:.48f);
                layers.addView(wallpaper,-1,-1);layers.addView(sample,-1,-1);
                showWallpaper.accept(wallpaper);
                card.addView(layers,-1,dp(90));
            }else card.addView(sample,-1,dp(90));
            TextView name=new TextView(a);name.setText(text(choice.labelId));name.setTextSize(13);
            name.setMinHeight(dp(30));name.setMaxLines(2);
            name.setTextColor(Appearance.color(a,R.color.pb_text));name.setGravity(Gravity.CENTER);card.addView(name,-1,-2);
        }
        hex=new EditText(a);hex.setSingleLine();hex.setSelectAllOnFocus(true);
        hex.setContentDescription(text(R.string.pb_settings_rgb_color));hex.setText(String.format(Locale.ROOT,"#%06X",color.getAsInt()&0xffffff));
        colorRow=new SettingsEditorRow(hex,text(R.string.pb_settings_custom_color),text(R.string.pb_settings_apply_custom_color),"#FFFFFF",field->{
            String input=field.getText().toString().trim();
            if(!input.matches("#?[0-9a-fA-F]{6}")){
                field.setError(text(R.string.pb_settings_invalid_rgb_color));
                return false;
            }
            setColor.accept(Color.parseColor(input.startsWith("#")?input:"#"+input));
            refresh();changed.run();
            return true;
        });
        addView(colorRow,-1,-2);
        refresh(false);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void choose(String mode){select.accept(mode);refresh(true);changed.run();}
    void placeColorEditorIn(LinearLayout parent,BooleanSupplier visible){
        colorVisible=visible;
        removeView(colorRow);
        parent.addView(colorRow,-1,-2);
        refreshColorVisibility();
    }
    void refreshColorVisibility(){
        boolean custom=colorVisible.getAsBoolean();
        if(!custom && hex.hasFocus()){
            InputMethodManager keyboard=activity.getSystemService(InputMethodManager.class);
            if(keyboard!=null)keyboard.hideSoftInputFromWindow(hex.getWindowToken(),0);
            hex.clearFocus();
        }
        colorRow.setVisibility(custom?VISIBLE:GONE);
    }
    private void refresh(){refresh(false);}

    private void refresh(boolean animate){
        refreshColorVisibility();
        String mode=current.get();
        View selected=null;
        for(int i=0;i<choices.size();i++){
            boolean chosen=mode.equals(choices.get(i).mode);
            cards[i].setSelected(chosen);
            if(chosen)selected=cards[i];
            samples[i].invalidate();
        }
        row.select(selected,animate);
    }

    private static final class PreviewRow extends LinearLayout {
        private final Drawable neutral;
        private final SelectionPlate plate;
        private View selected;

        PreviewRow(Activity activity){
            super(activity);
            neutral=GlassPane.surface(activity,8,GlassPane.Layer.CONTROL);
            plate=new SelectionPlate(this,0,8);
            setWillNotDraw(false);
        }

        void select(View target,boolean animate){
            selected=target;
            plate.select(target,animate);
        }

        @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
            super.onLayout(changed,left,top,right,bottom);
            plate.layout(selected);
        }

        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);
            for(int i=0;i<getChildCount();i++){
                View card=getChildAt(i);
                neutral.setBounds(card.getLeft(),card.getTop(),card.getRight(),card.getBottom());
                neutral.draw(canvas);
            }
            plate.draw(canvas);
        }

        @Override protected void onDetachedFromWindow(){
            plate.detach();
            super.onDetachedFromWindow();
        }
    }
    private static final class Sample extends View {
        private final Drawable photo;
        private final ImageBackdrop backdrop=new ImageBackdrop();
        private final String mode;
        private final IntSupplier color;
        private final Matrix matrix=new Matrix();
        Sample(Activity a,String mode,IntSupplier color){
            super(a);this.mode=mode;this.color=color;photo=a.getDrawable(R.drawable.pb_fill_sample).mutate();
            photo.setBounds(0,0,photo.getIntrinsicWidth(),photo.getIntrinsicHeight());
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(Canvas c){
            float w=photo.getIntrinsicWidth(),h=photo.getIntrinsicHeight();
            float scale=Math.min(getWidth()*.9f/w,getHeight()*.66f/h);
            matrix.setScale(scale,scale);matrix.postTranslate((getWidth()-scale*w)/2,(getHeight()-scale*h)/2);
            backdrop.draw(c,photo,getWidth(),getHeight(),mode,color.getAsInt());
            int saved=c.save();c.concat(matrix);photo.draw(c);c.restoreToCount(saved);
        }
        @Override protected void onDetachedFromWindow(){backdrop.clear();super.onDetachedFromWindow();}
    }
}
