package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import dev.picbranch.render.BackgroundChoices;
import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

final class HomeDisplayOptions {
    private HomeDisplayOptions() {}
    static AlertDialog show(Activity a,Prefs p,Runnable changed){
        int pad=Math.round(a.getResources().getDisplayMetrics().density*20);
        ScrollView scroll=new ScrollView(a);
        LinearLayout body=new LinearLayout(a);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(pad,0,pad,pad/2);scroll.addView(body);
        body.setFocusableInTouchMode(true);
        body.requestFocus();
        heading(body,"缩略图列数");
        choice(body,new String[]{"2 列","3 列","4 列"},p.homeColumns()-2,i->{
            p.setHomeColumns(i+2);changed.run();
        });
        heading(body,"卡片比例（宽:高）");
        Prefs.HomeShape[] shapes=Prefs.HomeShape.values();
        String[] ratios=Arrays.stream(shapes).map(shape->shape.label).toArray(String[]::new);
        choice(body,ratios,p.homeShape().ordinal(),i->{p.setHomeShape(shapes[i]);changed.run();});
        heading(body,"画册封面");
        RadioGroup fit=new RadioGroup(a);body.addView(fit);
        RadioButton crop=new RadioButton(a),inside=new RadioButton(a);
        crop.setId(android.view.View.generateViewId()); inside.setId(android.view.View.generateViewId());
        crop.setText("等比填满，裁剪边缘");inside.setText("等比完整显示，不裁剪");
        fit.addView(crop); fit.addView(inside);fit.check(p.homeCrop()?crop.getId():inside.getId());
        BackgroundChoices fill=new BackgroundChoices(a,"留白填充",p::homeBackdrop,p::setHomeBackdrop,
                p::homeBackdropColor,p::setHomeBackdropColor,changed);
        fill.setVisibility(p.homeCrop()?View.GONE:View.VISIBLE);
        body.addView(fill,-1,-2);
        fit.setOnCheckedChangeListener((group,id)->{
            boolean cropped=id==crop.getId();
            p.setHomeCrop(cropped);
            fill.setVisibility(cropped?View.GONE:View.VISIBLE);
            changed.run();
        });
        heading(body,"画册信息");
        check(body,"上次阅读",p.homeShowLast(),p::setHomeShowLast,changed);
        check(body,"名字",p.homeShowName(),p::setHomeShowName,changed);
        check(body,"位置",p.homeShowLocation(),p::setHomeShowLocation,changed);
        check(body,"张数",p.homeShowCount(),p::setHomeShowCount,changed);
        AlertDialog d=new AlertDialog.Builder(a).setTitle("首页显示").setView(scroll).setPositiveButton("完成",null).show();
        UiFonts.watch(d.getWindow());return d;
    }
    private static void heading(LinearLayout body,String title){
        TextView label=new TextView(body.getContext());label.setText(title);label.setTextSize(14);
        label.setTypeface(Typeface.DEFAULT,Typeface.BOLD);int top=Math.round(10*label.getResources().getDisplayMetrics().density);
        label.setPadding(0,top,0,0);body.addView(label);
    }
    private static void check(LinearLayout body,String title,boolean value,Consumer<Boolean> save,Runnable changed){
        CheckBox control=new CheckBox(body.getContext());control.setText(title);control.setChecked(value);
        control.setMinHeight(Math.round(44*control.getResources().getDisplayMetrics().density));
        control.setOnCheckedChangeListener((v,on)->{save.accept(on);changed.run();});body.addView(control);
    }
    private static void choice(LinearLayout body,String[] labels,int selected,IntConsumer save){
        RadioGroup row=new RadioGroup(body.getContext());row.setOrientation(LinearLayout.HORIZONTAL);
        int[] ids=new int[labels.length];
        for(int i=0;i<labels.length;i++){
            RadioButton button=new RadioButton(body.getContext());ids[i]=View.generateViewId();
            button.setId(ids[i]);button.setText(labels[i]);
            button.setMinHeight(Math.round(48*button.getResources().getDisplayMetrics().density));
            row.addView(button,new RadioGroup.LayoutParams(0,-2,1));
        }
        row.check(ids[selected]);
        row.setOnCheckedChangeListener((group,id)->{
            for(int i=0;i<ids.length;i++)if(ids[i]==id){save.accept(i);return;}
        });
        body.addView(row,-1,-2);
    }
}
