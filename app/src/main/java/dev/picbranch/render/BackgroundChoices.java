package dev.picbranch.render;

import dev.picbranch.Appearance;
import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.picbranch.R;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** Three selectable examples share the production backdrop renderer and the same foreground photograph. */
public final class BackgroundChoices extends LinearLayout {
    private static final String[] MODES={"custom","auto","blur"}, NAMES={"自定义","自动取色","模糊"};
    private final Activity activity;
    private final Supplier<String> current;
    private final Consumer<String> select;
    private final Runnable changed;
    private final LinearLayout[] cards=new LinearLayout[3];
    private final Sample[] samples=new Sample[3];

    public BackgroundChoices(Activity a,String caption,Supplier<String> current,Consumer<String> select,
                             IntSupplier color,IntConsumer setColor,Runnable changed){
        super(a);activity=a;this.current=current;this.select=select;this.changed=changed;
        setOrientation(VERTICAL);
        LinearLayout heading=new LinearLayout(a);heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=new TextView(a);title.setText(caption);title.setTextSize(16);title.setTextColor(Appearance.color(a,R.color.pb_text));
        heading.addView(title,new LayoutParams(0,-2,1));
        Button reset=new Button(a,null,android.R.attr.borderlessButtonStyle);reset.setText("跟随主题");
        reset.setTextColor(Appearance.color(a,R.color.pb_accent));reset.setOnClickListener(v->choose("theme"));heading.addView(reset);
        addView(heading);
        LinearLayout choices=new LinearLayout(a);addView(choices,-1,-2);
        for(int i=0;i<3;i++){
            String mode=MODES[i];LinearLayout card=new LinearLayout(a);cards[i]=card;card.setOrientation(VERTICAL);
            int padding=dp(4);card.setPadding(padding,padding,padding,padding);card.setFocusable(true);
            card.setContentDescription(caption+"，"+NAMES[i]);card.setOnClickListener(v->choose(mode));
            LayoutParams cell=new LayoutParams(0,-2,1);cell.setMarginEnd(i<2?dp(6):0);choices.addView(card,cell);
            samples[i]=new Sample(a,mode,color);card.addView(samples[i],-1,dp(90));
            TextView name=new TextView(a);name.setText(NAMES[i]);name.setTextSize(13);
            name.setTextColor(Appearance.color(a,R.color.pb_text));name.setGravity(Gravity.CENTER);card.addView(name,-1,dp(30));
        }
        LinearLayout colorRow=new LinearLayout(a);colorRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView colorLabel=new TextView(a);colorLabel.setText("自定义颜色");colorLabel.setTextSize(15);
        colorLabel.setTextColor(Appearance.color(a,R.color.pb_text));colorRow.addView(colorLabel);
        EditText hex=new EditText(a);hex.setSingleLine();hex.setSelectAllOnFocus(true);
        hex.setContentDescription("RGB 颜色");hex.setText(String.format(Locale.ROOT,"#%06X",color.getAsInt()&0xffffff));
        colorRow.addView(hex,new LayoutParams(0,-2,1));
        Button apply=new Button(a,null,android.R.attr.borderlessButtonStyle);apply.setText("应用");
        colorRow.addView(apply);addView(colorRow);
        apply.setOnClickListener(v->{
            String input=hex.getText().toString().trim();
            if(!input.matches("#?[0-9a-fA-F]{6}")){hex.setError("请输入六位 RGB 颜色");return;}
            setColor.accept(Color.parseColor(input.startsWith("#")?input:"#"+input));
            refresh();changed.run();
        });
        refresh();
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void choose(String mode){select.accept(mode);refresh();changed.run();}
    private void refresh(){
        for(int i=0;i<3;i++){
            boolean chosen=current.get().equals(MODES[i]);
            GradientDrawable border=new GradientDrawable();border.setCornerRadius(dp(8));
            border.setColor(Appearance.color(activity,R.color.pb_surface));
            border.setStroke(dp(chosen?3:1),Appearance.color(activity,chosen?R.color.pb_accent:R.color.pb_divider));
            cards[i].setSelected(chosen);cards[i].setBackground(border);samples[i].invalidate();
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
