package dev.picbranch.render;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.*;
import dev.picbranch.R;
import dev.picbranch.UiFonts;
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
        int gap=dp(a,18);column.setPadding(gap,dp(a,4),gap,dp(a,12));column.setBackgroundColor(a.getColor(R.color.pb_surface));
        scroll.addView(column);
        Runnable populate=new Runnable(){ public void run(){
            column.removeAllViews();
            if(!tonesOnly) {
                column.addView(new BackgroundChoices(a,"看图背景",p::background,v->p.set("background",v),
                        p::color,v->p.set("color",v),changed),-1,-2);
                choice(a,column,"透明区域",new String[]{"棋盘格","白色","黑色","同自定义颜色"},
                        new String[]{"checker","white","black","custom"},p.transparency(),v->{p.set("transparency",v);changed.run();});
                section(a,column,"解码与采样");
                toggle(a,column,"按 EXIF 方向显示",p.exif(),v->{p.set("exif",v);changed.run();});
                toggle(a,column,"显示 Ultra HDR",p.hdr(),v->{p.set("hdr",v);changed.run();});
                toggle(a,column,"保留宽色域",p.wide(),v->{p.set("wide",v);changed.run();});
                choice(a,column,"基础滤镜",new String[]{"不用滤镜","减淡","减淡 + 锐化"},new String[]{"none","light","sharp"},
                        p.filter(),v->{p.set("filter",v);changed.run();});
                choice(a,column,"缩放采样",new String[]{"双线性","双三次","Lanczos 3"},new String[]{"linear","cubic","lanczos"},
                        p.sampling(),v->{p.set("sampling",v);changed.run();});
                section(a,column,"初始缩放");
                toggle(a,column,"固定缩放比例",p.fixedScale(),v->{p.set("fixedScale",v);changed.run();});
                slider(a,column,"初始比例","%",10,800,p.zoomPercent(),v->{p.set("zoom",v);changed.run();});
                toggle(a,column,"固定缩放位置",p.fixedPosition(),v->{p.set("fixedPosition",v);changed.run();});
                choice(a,column,"初始位置",new String[]{"左上","上方","右上","左侧","居中","右侧","左下","下方","右下"},
                        new String[]{"0","1","2","3","4","5","6","7","8"},Integer.toString(p.anchor()),
                        v->{p.set("anchor",Integer.parseInt(v));changed.run();});
                section(a,column,"图像调整");
            }
            toggle(a,column,"负片",p.basic.negative(),v->{p.basic.setNegative(v);changed.run();});
            toggle(a,column,"黑白",p.basic.monochrome(),v->{p.basic.setMonochrome(v);changed.run();});
            slider(a,column,"色调","°",-180,180,p.basic.hue(),v->{p.basic.setHue(v);changed.run();});
            slider(a,column,"亮度","%",-100,100,p.basic.brightness(),v->{p.basic.setBrightness(v);changed.run();});
            slider(a,column,"伽玛补偿","%",20,300,p.gamma(),v->{p.set("gamma",v);changed.run();});
            numeric(a,column,p,"contrast","对比度",changed);numeric(a,column,p,"saturation","饱和度",changed);
            toggle(a,column,"水平翻转",p.flipX(),v->{p.set("flipX",v);changed.run();});
            toggle(a,column,"垂直翻转",p.flipY(),v->{p.set("flipY",v);changed.run();});
            toggle(a,column,"棕褐色",p.flag("sepia"),v->{p.set("sepia",v);changed.run();});
            numeric(a,column,p,"red","红色通道",changed);numeric(a,column,p,"green","绿色通道",changed);
            numeric(a,column,p,"blue","蓝色通道",changed);
        }};
        populate.run();
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(tonesOnly?"图像调整":"渲染设置").setView(scroll)
                .setPositiveButton("完成",null).setNeutralButton("恢复原色",null).create();
        dialog.setOnDismissListener(ignored->dismissed.run());dialog.show();
        dialog.getButton(-3).setOnClickListener(v->{p.resetAdjustments();populate.run();changed.run();});
        dialog.getWindow().setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);dialog.getWindow().setDimAmount(.16f);
        int width=Math.min(a.getResources().getDisplayMetrics().widthPixels,dp(a,560));
        int windowHeight=a.getWindow().getDecorView().getHeight();
        dialog.getWindow().setLayout(width,windowHeight>0?(int)(windowHeight*.68f):ViewGroup.LayoutParams.WRAP_CONTENT);
        UiFonts.watch(dialog.getWindow());return dialog;
    }
    private static void numeric(Activity a,LinearLayout l,RenderOptions p,String key,String name,Runnable changed) {
        slider(a,l,name,"%",0,200,p.number(key,100,0,200),v->{p.set(key,v);changed.run();});
    }
    private static int dp(Activity a,int size){return Math.round(a.getResources().getDisplayMetrics().density*size);}
    private static TextView text(Activity a,String s){TextView t=new TextView(a);t.setText(s);t.setTextColor(a.getColor(R.color.pb_text));t.setTextSize(15);return t;}
    private static void section(Activity a,LinearLayout l,String name){TextView t=text(a,name);t.setTypeface(null,Typeface.BOLD);
        t.setPadding(0,dp(a,12),0,dp(a,6));l.addView(t);}
    private static void toggle(Activity a,LinearLayout l,String title,boolean initial,Consumer<Boolean> change){
        Switch s=new Switch(a);s.setText(title);s.setTextColor(a.getColor(R.color.pb_text));s.setChecked(initial);s.setMinHeight(dp(a,44));l.addView(s);
        s.setOnCheckedChangeListener((v,on)->change.accept(on));
    }
    private static void choice(Activity a,LinearLayout l,String title,String[] labels,String[] values,String initial,Consumer<String> change){
        LinearLayout row=new LinearLayout(a);row.setGravity(Gravity.CENTER_VERTICAL);l.addView(row);
        row.addView(text(a,title),new LinearLayout.LayoutParams(0,-2,1));
        Spinner s=new Spinner(a);s.setContentDescription(title);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_item,labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(adapter);row.addView(s);
        int i=java.util.Arrays.asList(values).indexOf(initial);s.setSelection(Math.max(0,i),false);
        s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            String selected=initial;
            public void onItemSelected(AdapterView<?> parent,android.view.View v,int index,long id){
                if(!selected.equals(values[index])){selected=values[index];change.accept(selected);}
            }
            public void onNothingSelected(AdapterView<?> parent){}
        });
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
