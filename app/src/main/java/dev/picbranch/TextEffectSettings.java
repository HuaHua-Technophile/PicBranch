package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.view.OneShotPreDrawListener;
import androidx.core.view.ViewCompat;
import dev.picbranch.TextEffect.Level;
import dev.picbranch.TextEffect.Mode;
import java.util.Arrays;

/** The shared editor for the app's text shadow and outline. */
final class TextEffectSettings {
    private final Context host;
    private final Mode[] modes=Mode.values();
    private final Level[] levels=Level.values();
    private final EffectText darkSample,lightSample;
    private final SegmentedChoice modeOptions,levelOptions;
    private TextEffect shown;

    TextEffectSettings(LinearLayout body){
        host=body.getContext();
        String title=text(R.string.pb_settings_global_text_effect);
        LinearLayout header=new LinearLayout(host);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading=label(title,16);
        ViewCompat.setAccessibilityHeading(heading,true);
        SettingsIcons.action(heading,R.drawable.ic_display_caption);
        header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        ChromeIconButton reset=new ChromeIconButton(host,R.drawable.ic_explorer_refresh,
                text(R.string.pb_settings_control_desc,title,SettingsDefaults.label()),()->{
            apply(TextEffect.DEFAULT);
            revealLevel();
        });
        reset.setTooltipText(SettingsDefaults.label());
        int target=dp(ChromeIconButton.TARGET_DP);
        header.addView(reset,target,target);
        body.addView(header,-1,-2);

        TextEffect current=TextEffect.current(host);
        modeOptions=InlineChoice.addSegmentedStrip(body,text(R.string.pb_settings_global_text_effect_mode),modeLabels(),
                current.mode().ordinal(),index->selectMode(modes[index]));
        SettingsIcons.compactAction((TextView)modeOptions.option(Mode.SHADOW.ordinal()),R.drawable.ic_text_shadow);
        SettingsIcons.compactAction((TextView)modeOptions.option(Mode.OUTLINE.ordinal()),R.drawable.ic_text_outline);
        levelOptions=InlineChoice.addSegmentedStrip(body,text(R.string.pb_settings_thumbnail_text_strength),levelLabels(),
                current.level().ordinal(),index->selectLevel(levels[index]));
        LinearLayout preview=new LinearLayout(host);
        preview.setPadding(0,space(6),0,space(6));
        body.addView(preview,-1,-2);
        darkSample=addSample(preview,R.drawable.pb_fill_sample,R.string.pb_settings_text_effect_dark_sample,0x50000000);
        lightSample=addSample(preview,R.drawable.pb_preview_namib,R.string.pb_settings_text_effect_light_sample,Color.TRANSPARENT);
        TextView help=label(text(R.string.pb_settings_global_text_effect_help),13);
        help.setTextColor(Appearance.color(host,R.color.pb_secondary));
        help.setPadding(0,0,0,space(4));
        body.addView(help,-1,-2);
        render(current);
    }

    static String[] modeLabels(){return Arrays.stream(Mode.values()).map(TextEffectSettings::modeLabel).toArray(String[]::new);}
    static String[] levelLabels(){return Arrays.stream(Level.values()).map(TextEffectSettings::levelLabel).toArray(String[]::new);}

    static String modeLabel(Mode mode){
        return text(mode==Mode.SHADOW?R.string.pb_settings_thumbnail_text_shadow:R.string.pb_settings_thumbnail_text_outline);
    }

    static String levelLabel(Level level){
        return text(switch(level){
            case FINE -> R.string.pb_settings_thumbnail_text_fine;
            case STANDARD -> R.string.pb_settings_thumbnail_text_standard;
            case PRONOUNCED -> R.string.pb_settings_thumbnail_text_pronounced;
            case STRONG -> R.string.pb_settings_thumbnail_text_strong;
        });
    }

    void refresh(){render(TextEffect.current(host));}

    private void selectMode(Mode mode){
        TextEffect current=TextEffect.current(host);
        if(mode==current.mode())return;
        apply(current.withMode(mode));
        revealLevel();
    }

    private void selectLevel(Level level){
        TextEffect current=TextEffect.current(host);
        if(level!=current.level())apply(current.withLevel(level));
    }

    private void apply(TextEffect effect){
        if(!effect.equals(shown))TextEffect.save(host,effect);
        render(effect);
    }

    private void render(TextEffect effect){
        if(effect.equals(shown))return;
        shown=effect;
        modeOptions.select(effect.mode().ordinal(),true);
        levelOptions.select(effect.level().ordinal(),true);
        darkSample.setPreviewEffect(EffectText.Surface.PHOTO,effect);
        lightSample.setPreviewEffect(EffectText.Surface.PHOTO,effect);
    }

    private void revealLevel(){
        OneShotPreDrawListener.add(levelOptions,()->{
            View selected=levelOptions.option(levelOptions.selectedIndex());
            if(selected==null || !levelOptions.isShown() || !(levelOptions.getParent() instanceof LinearLayout strip)
                    || !(strip.getParent() instanceof HorizontalScrollView scroll))return;
            int groupLeft=strip.getLeft()+levelOptions.getLeft();
            int left=groupLeft+selected.getLeft(),right=groupLeft+selected.getRight();
            View heading=strip.getChildAt(0);
            if(heading instanceof TextView){
                int withHeadingLeft=Math.min(left,strip.getLeft()+heading.getLeft());
                int withHeadingRight=Math.max(right,strip.getLeft()+heading.getRight());
                int available=scroll.getWidth()-scroll.getPaddingLeft()-scroll.getPaddingRight();
                if(withHeadingRight-withHeadingLeft<=available){
                    left=withHeadingLeft;
                    right=withHeadingRight;
                }
            }
            int offset=Math.min(left-scroll.getPaddingLeft(),
                    Math.max(scroll.getScrollX(),right-scroll.getWidth()+scroll.getPaddingRight()));
            scroll.scrollTo(offset,scroll.getScrollY());
        });
        levelOptions.postInvalidateOnAnimation();
    }

    private EffectText addSample(LinearLayout preview,int imageId,int labelId,int tint){
        LinearLayout tile=new LinearLayout(host);
        tile.setOrientation(LinearLayout.VERTICAL);
        TextView caption=label(text(labelId),13);
        caption.setGravity(Gravity.CENTER);
        tile.addView(caption,-1,-2);

        FrameLayout photo=new FrameLayout(host);
        GradientDrawable background=new GradientDrawable();
        background.setCornerRadius(dp(10));
        background.setColor(Appearance.color(host,R.color.pb_placeholder));
        photo.setBackground(background);
        photo.setClipToOutline(true);
        photo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        ImageView image=new ImageView(host);
        image.setImageResource(imageId);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if(tint!=Color.TRANSPARENT)image.setColorFilter(tint,PorterDuff.Mode.SRC_ATOP);
        photo.addView(image,-1,-1);
        EffectText example=new EffectText(host);
        example.setText(text(R.string.pb_settings_text_effect_sample));
        example.setTextColor(Color.WHITE);
        example.setTextSize(15);
        example.setGravity(Gravity.CENTER);
        int inset=space(6);
        example.setPaddingRelative(inset,inset,inset,inset);
        photo.addView(example,-1,-1);
        LinearLayout.LayoutParams sampleSize=new LinearLayout.LayoutParams(-1,dp(78));
        sampleSize.topMargin=space(3);
        tile.addView(photo,sampleSize);

        LinearLayout.LayoutParams tileSize=new LinearLayout.LayoutParams(0,-2,1);
        if(preview.getChildCount()>0)tileSize.setMarginStart(space(8));
        preview.addView(tile,tileSize);
        return example;
    }

    private TextView label(String value,int size){
        TextView label=new TextView(host);
        label.setText(value);
        label.setTextSize(size);
        label.setTextColor(Appearance.color(host,R.color.pb_text));
        return label;
    }

    private int dp(int value){return Math.round(host.getResources().getDisplayMetrics().density*value);}
    private int space(int value){return UiSpacing.pxFor(host,value);}
}
