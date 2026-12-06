package dev.picbranch.render;

import static dev.picbranch.AppLanguage.text;

import dev.picbranch.Appearance;
import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import dev.picbranch.R;
import dev.picbranch.InlineChoice;
import dev.picbranch.SettingsDefaults;
import dev.picbranch.SettingsToggleRow;
import dev.picbranch.UiSpacing;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public final class RenderSettings {
    private RenderSettings() {}
    public static AlertDialog show(Activity a,RenderOptions p,Runnable changed){return panel(a,p,changed,()->{},false);}
    public static AlertDialog showAdjustments(Activity a,RenderOptions p,Runnable changed,Runnable dismissed){
        return panel(a,p,changed,dismissed,true);
    }
    private static AlertDialog panel(Activity a,RenderOptions p,Runnable changed,Runnable dismissed,boolean tonesOnly) {
        ScrollView scroll=new ScrollView(a);
        LinearLayout column=new LinearLayout(a);column.setOrientation(LinearLayout.VERTICAL);
        UiSpacing spacing=UiSpacing.get(a);
        int gap=spacing.px(a,18);column.setPadding(gap,spacing.px(a,4),gap,spacing.px(a,12));
        scroll.addView(column);
        Runnable populate=new Runnable(){ public void run(){
            column.removeAllViews();
            if(!tonesOnly) {
                BackgroundChoices background=new BackgroundChoices(a,text(R.string.pb_settings_viewer_background),p::background,v->p.set("background",v),
                        p::color,v->p.set("color",v),changed);
                column.addView(background,-1,-2);
                inlineStrip(column,text(R.string.pb_settings_transparent_areas),new String[]{text(R.string.pb_settings_checkerboard),text(R.string.pb_settings_white),text(R.string.pb_settings_black),text(R.string.pb_settings_use_custom_color)},
                        new String[]{"checker","white","black","custom"},p.transparency(),v->{
                            p.set("transparency",v);background.refreshColorVisibility();changed.run();
                        });
                background.placeColorEditorIn(column,p::usesCustomColor);
                section(a,column,text(R.string.pb_settings_decode_sampling));
                toggle(a,column,text(R.string.pb_settings_exif_orientation),p.exif(),v->{p.set("exif",v);changed.run();});
                Switch wide=newToggle(a,text(R.string.pb_settings_preserve_wide_gamut),p.wide(),v->{p.set("wide",v);changed.run();});
                if(RenderOptions.supportsUltraHdr()){
                    SettingsToggleRow.add(column,newToggle(a,text(R.string.pb_settings_show_ultra_hdr),p.hdr(),v->{p.set("hdr",v);changed.run();}),wide);
                }else column.addView(wide);
                RenderChoices.FILTER.addTo(column,p,changed);
                RenderChoices.SAMPLING.addTo(column,p,changed);
                section(a,column,text(R.string.pb_settings_initial_zoom));
                LinearLayout scale=dependentOptions(a,p.fixedScale()),position=dependentOptions(a,p.fixedPosition());
                SettingsToggleRow.add(column,
                        dependentToggle(a,text(R.string.pb_settings_lock_zoom_scale),p.fixedScale(),scale,v->{p.set("fixedScale",v);changed.run();}),
                        dependentToggle(a,text(R.string.pb_settings_lock_zoom_position),p.fixedPosition(),position,v->{p.set("fixedPosition",v);changed.run();}));
                column.addView(scale,-1,-2);
                slider(a,scale,text(R.string.pb_settings_initial_scale),"%",10,800,p.zoomPercent(),v->{p.set("zoom",v);changed.run();});
                column.addView(position,-1,-2);
                InlineChoice.add(position,text(R.string.pb_settings_initial_position),new String[]{text(R.string.pb_settings_top_left),text(R.string.pb_settings_top),text(R.string.pb_settings_top_right),text(R.string.pb_settings_left),text(R.string.pb_settings_center),text(R.string.pb_settings_right),text(R.string.pb_settings_bottom_left),text(R.string.pb_settings_bottom),text(R.string.pb_settings_bottom_right)},
                        p.anchor(),index->{p.set("anchor",index);changed.run();});
                section(a,column,text(R.string.pb_settings_image_adjustments));
            }
            SettingsToggleRow.add(column,newToggle(a,text(R.string.pb_settings_invert_colors),p.basic.negative(),v->{p.basic.setNegative(v);changed.run();}),
                    newToggle(a,text(R.string.pb_settings_black_and_white),p.basic.monochrome(),v->{p.basic.setMonochrome(v);changed.run();}));
            slider(a,column,text(R.string.pb_settings_hue),"°",-180,180,p.basic.hue(),v->{p.basic.setHue(v);changed.run();});
            slider(a,column,text(R.string.pb_settings_brightness),"%",-100,100,p.basic.brightness(),v->{p.basic.setBrightness(v);changed.run();});
            slider(a,column,text(R.string.pb_settings_gamma_correction),"%",20,300,p.gamma(),v->{p.set("gamma",v);changed.run();});
            numeric(a,column,p,"contrast",text(R.string.pb_settings_contrast),changed);numeric(a,column,p,"saturation",text(R.string.pb_settings_saturation),changed);
            SettingsToggleRow.add(column,newToggle(a,text(R.string.pb_settings_flip_horizontally),p.flipX(),v->{p.set("flipX",v);changed.run();}),
                    newToggle(a,text(R.string.pb_settings_flip_vertically),p.flipY(),v->{p.set("flipY",v);changed.run();}));
            toggle(a,column,text(R.string.pb_settings_sepia),p.flag("sepia"),v->{p.set("sepia",v);changed.run();});
            numeric(a,column,p,"red",text(R.string.pb_settings_red_channel),changed);numeric(a,column,p,"green",text(R.string.pb_settings_green_channel),changed);
            numeric(a,column,p,"blue",text(R.string.pb_settings_blue_channel),changed);
        }};
        populate.run();
        AlertDialog dialog=Appearance.dialog(a).setTitle(tonesOnly?text(R.string.pb_settings_image_adjustments):text(R.string.pb_settings_render_settings)).setView(scroll)
                .setPositiveButton(text(R.string.pb_action_done),null).setNeutralButton(SettingsDefaults.label(),null).create();
        dialog.setOnDismissListener(ignored->dismissed.run());dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            if(tonesOnly)p.resetAdjustments();else p.reset();
            populate.run();scroll.scrollTo(0,0);changed.run();
        });
        Appearance.styleDialog(a,dialog);
        dialog.getWindow().setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        int width=Math.min(a.getResources().getDisplayMetrics().widthPixels,dp(a,560));
        int windowHeight=a.getWindow().getDecorView().getHeight();
        dialog.getWindow().setLayout(width,windowHeight>0?(int)(windowHeight*.68f):ViewGroup.LayoutParams.WRAP_CONTENT);
        return dialog;
    }
    private static void numeric(Activity a,LinearLayout l,RenderOptions p,String key,String name,Runnable changed) {
        slider(a,l,name,"%",0,200,p.number(key,100,0,200),v->{p.set(key,v);changed.run();});
    }
    private static int dp(Activity a,int size){return Math.round(a.getResources().getDisplayMetrics().density*size);}
    private static TextView labelView(Activity a,String s){TextView t=new TextView(a);t.setText(s);t.setTextColor(Appearance.color(a,R.color.pb_text));t.setTextSize(15);return t;}
    private static void section(Activity a,LinearLayout l,String name){TextView t=labelView(a,name);t.setTypeface(null,Typeface.BOLD);
        UiSpacing spacing=UiSpacing.get(a);
        t.setPadding(0,spacing.px(a,12),0,spacing.px(a,6));l.addView(t);}
    private static void toggle(Activity a,LinearLayout l,String title,boolean initial,Consumer<Boolean> change){
        l.addView(newToggle(a,title,initial,change));
    }
    private static Switch newToggle(Activity a,String title,boolean initial,Consumer<Boolean> change){
        Switch s=new Switch(a);s.setText(title);s.setTextColor(Appearance.color(a,R.color.pb_text));s.setChecked(initial);s.setMinHeight(dp(a,44));
        s.setOnCheckedChangeListener((v,on)->change.accept(on));
        return s;
    }
    private static void inlineStrip(LinearLayout l,String title,String[] labels,String[] values,String initial,Consumer<String> change){
        int selected=Math.max(0,java.util.Arrays.asList(values).indexOf(initial));
        InlineChoice.addHorizontal(l,title,labels,selected,null,index->change.accept(values[index]));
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
        l.addView(s,-1,dp(a,42));s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int pos,boolean user){n.setText((pos+lo)+unit);change.accept(pos+lo);}
            public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){}
        });
    }
}
