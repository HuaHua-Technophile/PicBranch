package dev.picbranch.render;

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
                BackgroundChoices background=new BackgroundChoices(a,"看图背景",p::background,v->p.set("background",v),
                        p::color,v->p.set("color",v),changed);
                column.addView(background,-1,-2);
                inlineStrip(column,"透明区域",new String[]{"棋盘格","白色","黑色","同自定义颜色"},
                        new String[]{"checker","white","black","custom"},p.transparency(),v->{
                            p.set("transparency",v);background.refreshColorVisibility();changed.run();
                        });
                background.placeColorEditorIn(column,p::usesCustomColor);
                section(a,column,"解码与采样");
                toggle(a,column,"按 EXIF 方向显示",p.exif(),v->{p.set("exif",v);changed.run();});
                Switch wide=newToggle(a,"保留宽色域",p.wide(),v->{p.set("wide",v);changed.run();});
                if(RenderOptions.supportsUltraHdr()){
                    SettingsToggleRow.add(column,newToggle(a,"显示 Ultra HDR",p.hdr(),v->{p.set("hdr",v);changed.run();}),wide);
                }else column.addView(wide);
                RenderChoices.FILTER.addTo(column,p,changed);
                RenderChoices.SAMPLING.addTo(column,p,changed);
                section(a,column,"初始缩放");
                LinearLayout scale=dependentOptions(a,p.fixedScale()),position=dependentOptions(a,p.fixedPosition());
                SettingsToggleRow.add(column,
                        dependentToggle(a,"固定缩放比例",p.fixedScale(),scale,v->{p.set("fixedScale",v);changed.run();}),
                        dependentToggle(a,"固定缩放位置",p.fixedPosition(),position,v->{p.set("fixedPosition",v);changed.run();}));
                column.addView(scale,-1,-2);
                slider(a,scale,"初始比例","%",10,800,p.zoomPercent(),v->{p.set("zoom",v);changed.run();});
                column.addView(position,-1,-2);
                InlineChoice.add(position,"初始位置",new String[]{"左上","上方","右上","左侧","居中","右侧","左下","下方","右下"},
                        p.anchor(),index->{p.set("anchor",index);changed.run();});
                section(a,column,"图像调整");
            }
            SettingsToggleRow.add(column,newToggle(a,"负片",p.basic.negative(),v->{p.basic.setNegative(v);changed.run();}),
                    newToggle(a,"黑白",p.basic.monochrome(),v->{p.basic.setMonochrome(v);changed.run();}));
            slider(a,column,"色调","°",-180,180,p.basic.hue(),v->{p.basic.setHue(v);changed.run();});
            slider(a,column,"亮度","%",-100,100,p.basic.brightness(),v->{p.basic.setBrightness(v);changed.run();});
            slider(a,column,"伽玛补偿","%",20,300,p.gamma(),v->{p.set("gamma",v);changed.run();});
            numeric(a,column,p,"contrast","对比度",changed);numeric(a,column,p,"saturation","饱和度",changed);
            SettingsToggleRow.add(column,newToggle(a,"水平翻转",p.flipX(),v->{p.set("flipX",v);changed.run();}),
                    newToggle(a,"垂直翻转",p.flipY(),v->{p.set("flipY",v);changed.run();}));
            toggle(a,column,"棕褐色",p.flag("sepia"),v->{p.set("sepia",v);changed.run();});
            numeric(a,column,p,"red","红色通道",changed);numeric(a,column,p,"green","绿色通道",changed);
            numeric(a,column,p,"blue","蓝色通道",changed);
        }};
        populate.run();
        AlertDialog dialog=Appearance.dialog(a).setTitle(tonesOnly?"图像调整":"渲染设置").setView(scroll)
                .setPositiveButton("完成",null).setNeutralButton(SettingsDefaults.LABEL,null).create();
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
    private static TextView text(Activity a,String s){TextView t=new TextView(a);t.setText(s);t.setTextColor(Appearance.color(a,R.color.pb_text));t.setTextSize(15);return t;}
    private static void section(Activity a,LinearLayout l,String name){TextView t=text(a,name);t.setTypeface(null,Typeface.BOLD);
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
        r.addView(text(a,title),new LinearLayout.LayoutParams(0,-2,1));TextView n=text(a,value+unit);r.addView(n);l.addView(r);
        SeekBar s=new SeekBar(a);s.setContentDescription(title);s.setMax(hi-lo);s.setProgress(value-lo);
        l.addView(s,-1,dp(a,42));s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar bar,int pos,boolean user){n.setText((pos+lo)+unit);change.accept(pos+lo);}
            public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){}
        });
    }
}
