package dev.picbranch.render;

import static dev.picbranch.AppLanguage.text;

import dev.picbranch.Appearance;
import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import dev.picbranch.R;
import dev.picbranch.InlineChoice;
import dev.picbranch.SettingsDefaults;
import dev.picbranch.SettingsIllustrations;
import dev.picbranch.SettingsIcons;
import dev.picbranch.SettingsSwitch;
import dev.picbranch.SettingsToggleRow;
import dev.picbranch.UiSpacing;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public final class RenderSettings {
    private enum Panel { RENDER, TONES, READER }
    private RenderSettings() {}
    public static AlertDialog showReaderAdjustments(Activity a,RenderOptions p,Runnable changed,Runnable dismissed){
        return panel(a,p,changed,dismissed,Panel.READER);
    }
    public static AlertDialog show(Activity a,RenderOptions p,Runnable changed){return panel(a,p,changed,()->{},Panel.RENDER);}
    public static AlertDialog showAdjustments(Activity a,RenderOptions p,Runnable changed,Runnable dismissed){
        return panel(a,p,changed,dismissed,Panel.TONES);
    }
    private static AlertDialog panel(Activity a,RenderOptions p,Runnable changed,Runnable dismissed,Panel panel) {
        ScrollView scroll=new ScrollView(a);
        LinearLayout column=new LinearLayout(a);column.setOrientation(LinearLayout.VERTICAL);
        UiSpacing spacing=UiSpacing.get(a);
        int gap=spacing.px(a,16);column.setPaddingRelative(gap,spacing.px(a,4),gap,spacing.px(a,6));
        scroll.addView(column);
        RenderAdjustmentSample sample=new RenderAdjustmentSample(a,p);
        Runnable refresh=()->{sample.refresh();changed.run();};
        var configuration=a.getResources().getConfiguration();
        boolean pinSample=panel!=Panel.RENDER && configuration.screenHeightDp>=490 && configuration.fontScale<=1.3f;
        View content=scroll;
        if(pinSample){
            LinearLayout anchored=new LinearLayout(a);
            anchored.setOrientation(LinearLayout.VERTICAL);
            sample.setPaddingRelative(gap,sample.getPaddingTop(),gap,sample.getPaddingBottom());
            anchored.addView(sample,-1,-2);
            anchored.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
            content=anchored;
        }
        Runnable populate=new Runnable(){ public void run(){
            column.removeAllViews();
            if(panel==Panel.RENDER){
                addRendering(a,column,p,changed,refresh);
                section(a,column,text(R.string.pb_settings_image_adjustments),R.drawable.ic_settings_image_adjustments);
            }
            if(!pinSample)column.addView(sample,-1,-2);
            SettingsToggleRow.add(column,newToggle(a,text(R.string.pb_settings_invert_colors),p.basic.negative(),v->{p.basic.setNegative(v);refresh.run();}),
                    newToggle(a,text(R.string.pb_settings_black_and_white),p.basic.monochrome(),v->{p.basic.setMonochrome(v);refresh.run();}));
            slider(a,column,text(R.string.pb_settings_hue),"°",-180,180,p.basic.hue(),v->{p.basic.setHue(v);refresh.run();});
            slider(a,column,text(R.string.pb_settings_brightness),"%",-100,100,p.basic.brightness(),v->{p.basic.setBrightness(v);refresh.run();});
            slider(a,column,text(R.string.pb_settings_gamma_correction),"%",20,300,p.gamma(),v->{p.set("gamma",v);refresh.run();});
            numeric(a,column,p,"contrast",text(R.string.pb_settings_contrast),refresh);numeric(a,column,p,"saturation",text(R.string.pb_settings_saturation),refresh);
            SettingsToggleRow.add(column,newToggle(a,text(R.string.pb_settings_flip_horizontally),p.flipX(),v->{p.set("flipX",v);refresh.run();}),
                    newToggle(a,text(R.string.pb_settings_flip_vertically),p.flipY(),v->{p.set("flipY",v);refresh.run();}));
            toggle(a,column,text(R.string.pb_settings_sepia),p.flag("sepia"),v->{p.set("sepia",v);refresh.run();});
            numeric(a,column,p,"red",text(R.string.pb_settings_red_channel),refresh);numeric(a,column,p,"green",text(R.string.pb_settings_green_channel),refresh);
            numeric(a,column,p,"blue",text(R.string.pb_settings_blue_channel),refresh);
            if(panel==Panel.READER){
                section(a,column,text(R.string.pb_settings_render_settings),R.drawable.ic_settings_quality);
                addRendering(a,column,p,changed,refresh);
            }
            sample.refresh();
        }};
        populate.run();
        int title=switch(panel){
            case READER -> R.string.pb_reader_effects;
            case RENDER -> R.string.pb_settings_render_settings;
            case TONES -> R.string.pb_settings_image_adjustments;
        };
        AlertDialog dialog=Appearance.dialog(a).setTitle(text(title)).setView(content)
                .setPositiveButton(text(R.string.pb_action_done),null).setNeutralButton(SettingsDefaults.label(),null).create();
        dialog.setOnDismissListener(ignored->dismissed.run());dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            if(panel==Panel.TONES)p.resetAdjustments();else p.reset();
            populate.run();scroll.scrollTo(0,0);changed.run();
        });
        Appearance.styleSettingsDialog(a,dialog);
        dialog.getWindow().setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        int width=Math.min(a.getResources().getDisplayMetrics().widthPixels,dp(a,560));
        int windowHeight=a.getWindow().getDecorView().getHeight();
        dialog.getWindow().setLayout(width,windowHeight>0?(int)(windowHeight*.68f):ViewGroup.LayoutParams.WRAP_CONTENT);
        return dialog;
    }
    private static void addRendering(Activity a,LinearLayout column,RenderOptions p,Runnable changed,Runnable refresh){
        GradientDrawable customSwatch=solidSwatch(a,p.color());
        BackgroundChoices background=new BackgroundChoices(a,text(R.string.pb_settings_viewer_background),p::background,v->p.set("background",v),
                p::color,v->p.set("color",v),()->{customSwatch.setColor(p.color());refresh.run();});
        column.addView(background,-1,-2);
        transparencyChoices(a,column,p,customSwatch,()->{background.refreshColorVisibility();changed.run();});
        background.placeColorEditorIn(column,p::usesCustomColor);
        section(a,column,text(R.string.pb_settings_decode_sampling),R.drawable.ic_settings_quality);
        toggle(a,column,text(R.string.pb_settings_exif_orientation),p.exif(),v->{p.set("exif",v);changed.run();});
        Switch wide=newToggle(a,text(R.string.pb_settings_preserve_wide_gamut),p.wide(),v->{p.set("wide",v);changed.run();});
        if(RenderOptions.supportsUltraHdr()){
            SettingsToggleRow.add(column,newToggle(a,text(R.string.pb_settings_show_ultra_hdr),p.hdr(),v->{p.set("hdr",v);changed.run();}),wide);
        }else column.addView(wide);
        RenderChoices.FILTER.addTo(column,p,refresh);
        RenderChoices.SAMPLING.addTo(column,p,refresh);
        section(a,column,text(R.string.pb_settings_initial_zoom),R.drawable.ic_settings_zoom);
        LinearLayout scale=dependentOptions(a,p.fixedScale()),position=dependentOptions(a,p.fixedPosition());
        LinearLayout example=dependentOptions(a,p.fixedScale()||p.fixedPosition());
        example.setOrientation(LinearLayout.VERTICAL);
        ZoomViewportPreview viewport=new ZoomViewportPreview(a,p);
        viewport.setId(R.id.pb_visual_zoom_viewport);
        Runnable zoomChanged=()->{
            example.setVisibility(p.fixedScale()||p.fixedPosition()?View.VISIBLE:View.GONE);
            viewport.invalidate();
            changed.run();
        };
        SettingsToggleRow.add(column,
                dependentToggle(a,text(R.string.pb_settings_lock_zoom_scale),p.fixedScale(),scale,v->{p.set("fixedScale",v);zoomChanged.run();}),
                dependentToggle(a,text(R.string.pb_settings_lock_zoom_position),p.fixedPosition(),position,v->{p.set("fixedPosition",v);zoomChanged.run();}));
        example.addView(viewport,-1,dp(a,92));
        LinearLayout zoomCaptions=new LinearLayout(a);
        for(int name:new int[]{R.string.pb_visual_zoom_original,R.string.pb_visual_zoom_viewport}){
            TextView caption=labelView(a,text(name));
            caption.setTextSize(12);
            caption.setGravity(Gravity.CENTER_HORIZONTAL);
            zoomCaptions.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
        }
        example.addView(zoomCaptions,-1,-2);
        column.addView(example,-1,-2);
        column.addView(scale,-1,-2);
        slider(a,scale,text(R.string.pb_settings_initial_scale),"%",10,800,p.zoomPercent(),v->{p.set("zoom",v);zoomChanged.run();});
        column.addView(position,-1,-2);
        InlineChoice.add(position,text(R.string.pb_settings_initial_position),new String[]{text(R.string.pb_settings_top_left),text(R.string.pb_settings_top),text(R.string.pb_settings_top_right),text(R.string.pb_settings_left),text(R.string.pb_settings_center),text(R.string.pb_settings_right),text(R.string.pb_settings_bottom_left),text(R.string.pb_settings_bottom),text(R.string.pb_settings_bottom_right)},
                p.anchor(),index->SettingsIllustrations.zoomAnchor(a,index),index->{p.set("anchor",index);zoomChanged.run();});
    }
    private static void numeric(Activity a,LinearLayout l,RenderOptions p,String key,String name,Runnable changed) {
        slider(a,l,name,"%",0,200,p.number(key,100,0,200),v->{p.set(key,v);changed.run();});
    }
    private static int dp(Activity a,int size){return Math.round(a.getResources().getDisplayMetrics().density*size);}
    private static TextView labelView(Activity a,String s){TextView t=new TextView(a);t.setText(s);t.setTextColor(Appearance.color(a,R.color.pb_text));t.setTextSize(15);return t;}
    private static void section(Activity a,LinearLayout layout,String name,int icon){
        TextView title=labelView(a,name);
        title.setTypeface(null,Typeface.BOLD);
        UiSpacing spacing=UiSpacing.get(a);
        title.setPadding(0,spacing.px(a,12),0,spacing.px(a,3));
        SettingsIcons.heading(title,icon);
        layout.addView(title);
    }
    private static void toggle(Activity a,LinearLayout l,String title,boolean initial,Consumer<Boolean> change){
        l.addView(newToggle(a,title,initial,change));
    }
    private static Switch newToggle(Activity a,String title,boolean initial,Consumer<Boolean> change){
        Switch s=SettingsSwitch.row(a,title,0);
        s.setChecked(initial);
        s.setOnCheckedChangeListener((v,on)->change.accept(on));
        return s;
    }
    private static void transparencyChoices(Activity a,LinearLayout column,RenderOptions options,GradientDrawable customSwatch,Runnable changed){
        String[] labels={text(R.string.pb_settings_checkerboard),text(R.string.pb_settings_white),
                text(R.string.pb_settings_black),text(R.string.pb_settings_use_custom_color)};
        String[] values={"checker","white","black","custom"};
        var checker=PictureSurface.checker(dp(a,9));
        checker.setDensity(a.getResources().getDisplayMetrics().densityDpi);
        Drawable[] swatches={new BitmapDrawable(a.getResources(),checker),solidSwatch(a,Color.WHITE),
                solidSwatch(a,Color.BLACK),customSwatch};
        int selected=Math.max(0,java.util.Arrays.asList(values).indexOf(options.transparency()));
        InlineChoice.addHorizontal(column,text(R.string.pb_settings_transparent_areas),labels,selected,
                index->swatches[index],index->{options.set("transparency",values[index]);changed.run();});
    }
    private static GradientDrawable solidSwatch(Activity a,int color){
        GradientDrawable swatch=new GradientDrawable();
        swatch.setSize(dp(a,18),dp(a,18));
        swatch.setCornerRadius(dp(a,3));
        swatch.setStroke(dp(a,1),Appearance.color(a,R.color.pb_divider));
        swatch.setColor(color);
        return swatch;
    }
    private static LinearLayout dependentOptions(Activity a,boolean initial){
        LinearLayout options=new LinearLayout(a);
        options.setOrientation(LinearLayout.VERTICAL);
        options.setVisibility(initial?View.VISIBLE:View.GONE);
        return options;
    }
    private static Switch dependentToggle(Activity a,String title,boolean initial,LinearLayout options,Consumer<Boolean> change){
        return newToggle(a,title,initial,on->{options.setVisibility(on?View.VISIBLE:View.GONE);change.accept(on);});
    }
    private static void slider(Activity a,LinearLayout l,String title,String unit,int lo,int hi,int value,IntConsumer change){
        LinearLayout r=new LinearLayout(a);r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(labelView(a,title),new LinearLayout.LayoutParams(0,-2,1));TextView n=labelView(a,value+unit);r.addView(n);l.addView(r);
        SeekBar s=new SeekBar(a);s.setContentDescription(title);s.setMax(hi-lo);s.setProgress(value-lo);
        l.addView(s,-1,dp(a,48));s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int pos,boolean user){n.setText((pos+lo)+unit);change.accept(pos+lo);}
            public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){}
        });
    }
}
