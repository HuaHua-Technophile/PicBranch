package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.CheckBox;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import dev.picbranch.render.BackgroundChoices;
import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

final class HomeDisplayOptions {
    private HomeDisplayOptions() {}

    static AlertDialog show(Activity a,Prefs p,Runnable changed){
        LinearLayout body=new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        Drawable picture=a.getDrawable(R.drawable.pb_fill_sample).mutate();
        picture.setFilterBitmap(true);

        heading(body,"每行缩略图数量");
        choice(body,new String[]{"2 列","3 列","4 列"},p.homeColumns()-2,i->columns(a,i+2),i->{
            p.setHomeColumns(i+2);
            changed.run();
        });

        heading(body,"封面卡片比例（宽:高）");
        Prefs.HomeShape[] shapes=Prefs.HomeShape.values();
        String[] ratios=Arrays.stream(shapes).map(shape->shape.label).toArray(String[]::new);
        choice(body,ratios,p.homeShape().ordinal(),i->ratio(a,picture,shapes[i]),i->{
            p.setHomeShape(shapes[i]);
            changed.run();
        });

        heading(body,"封面图片适配方式");
        BackgroundChoices fill=new BackgroundChoices(a,"留白填充",p::homeBackdrop,p::setHomeBackdrop,
                p::homeBackdropColor,p::setHomeBackdropColor,changed);
        fill.setVisibility(p.homeCrop()?View.GONE:View.VISIBLE);
        choice(body,new String[]{"等比填满，裁剪边缘","等比完整显示，不裁剪"},p.homeCrop()?0:1,
                i->fit(a,picture,i==0),i->{
                    p.setHomeCrop(i==0);
                    fill.setVisibility(i==0?View.GONE:View.VISIBLE);
                    changed.run();
                });
        body.addView(fill,-1,-2);

        heading(body,"画册封面展示信息");
        CheckBox progress=new CheckBox(a);
        progress.setText("显示阅读进度");
        progress.setMinHeight(dp(a,48));
        progress.setChecked(p.homeShowLast());
        progress.setOnCheckedChangeListener((button,on)->{p.setHomeShowLast(on);changed.run();});
        body.addView(progress);
        TextView hint=new TextView(a);
        hint.setText("勾选要显示的信息，按住右侧手柄拖动排序");
        hint.setTextColor(Appearance.color(a,R.color.pb_secondary));
        hint.setTextSize(12);
        body.addView(hint);
        HomeFieldOptions options=new HomeFieldOptions(a,body,p,changed,dp(a,16));
        options.requestFocus();
        AlertDialog dialog=Appearance.dialog(a).setTitle("首页显示").setView(options)
                .setPositiveButton("完成",null).show();
        Appearance.styleDialog(a,dialog);
        return dialog;
    }

    private static void heading(LinearLayout body,String title){
        Activity a=(Activity)body.getContext();
        TextView label=new TextView(a);
        label.setText(title);
        label.setTextSize(15);
        label.setTextColor(Appearance.color(a,R.color.pb_text));
        label.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        label.setPadding(0,dp(a,13),0,dp(a,6));
        ViewCompat.setAccessibilityHeading(label,true);
        body.addView(label);
    }

    private static void choice(LinearLayout body,String[] labels,int selected,IntFunction<Drawable> preview,IntConsumer save){
        Activity a=(Activity)body.getContext();
        RadioGroup row=new RadioGroup(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        int[] ids=new int[labels.length];
        for(int i=0;i<labels.length;i++){
            RadioButton button=new RadioButton(a);
            ids[i]=View.generateViewId();
            button.setId(ids[i]);
            button.setButtonDrawable((Drawable)null);
            button.setText(labels[i].replace('，','\n'));
            button.setContentDescription(labels[i]);
            button.setTextColor(Appearance.color(a,R.color.pb_text));
            button.setTextSize(13);
            button.setGravity(Gravity.CENTER);
            button.setCompoundDrawablePadding(dp(a,4));
            button.setCompoundDrawables(null,preview.apply(i),null,null);
            button.setBackground(choiceBackground(a));
            button.setPadding(dp(a,4),dp(a,6),dp(a,4),dp(a,6));
            RadioGroup.LayoutParams cell=new RadioGroup.LayoutParams(0,-2,1);
            if(i>0)cell.setMarginStart(dp(a,6));
            row.addView(button,cell);
        }
        row.check(ids[selected]);
        row.setOnCheckedChangeListener((group,id)->{
            for(int i=0;i<ids.length;i++)if(ids[i]==id){save.accept(i);return;}
        });
        body.addView(row,-1,-2);
    }

    private static Drawable choiceBackground(Activity a){
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_checked},card(a,true));
        states.addState(new int[]{android.R.attr.state_focused},card(a,true));
        states.addState(new int[0],card(a,false));
        return new RippleDrawable(ColorStateList.valueOf(Appearance.color(a,R.color.pb_ripple)),states,null);
    }

    private static Drawable card(Activity a,boolean selected){
        GradientDrawable card=new GradientDrawable();
        card.setCornerRadius(dp(a,10));
        int fill=Appearance.color(a,selected?R.color.pb_accent:R.color.pb_surface);
        card.setColor(ColorUtils.setAlphaComponent(fill,selected?68:38));
        card.setStroke(dp(a,selected?2:1),Appearance.color(a,selected?R.color.pb_accent:R.color.pb_divider));
        return card;
    }

    private static Drawable columns(Activity a,int count){
        return preview(a,60,44,canvas->{
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            int accent=Appearance.color(a,R.color.pb_accent),soft=Appearance.color(a,R.color.pb_soft);
            float cell=(52-3f*(count-1))/count;
            for(int row=0;row<2;row++){
                paint.setColor(ColorUtils.blendARGB(accent,soft,row==0?.37f:.58f));
                for(int i=0;i<count;i++){
                    float x=4+i*(cell+3),y=8+15*row;
                    canvas.drawRoundRect(x,y,x+cell,y+12,2.5f,2.5f,paint);
                }
            }
        });
    }

    private static Drawable ratio(Activity a,Drawable picture,Prefs.HomeShape shape){
        float height=shape.heightFor(26);
        return preview(a,60,44,canvas->drawPhoto(a,canvas,picture,new RectF(17,(44-height)/2,43,(44+height)/2),true));
    }

    private static Drawable fit(Activity a,Drawable picture,boolean crop){
        return preview(a,68,56,canvas->drawPhoto(a,canvas,picture,new RectF(8,2,60,54),crop));
    }

    private static void drawPhoto(Activity a,Canvas canvas,Drawable picture,RectF frame,boolean crop){
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Path clip=new Path();
        clip.addRoundRect(frame,4,4,Path.Direction.CW);
        int save=canvas.save();
        canvas.clipPath(clip);
        paint.setColor(Appearance.color(a,R.color.pb_placeholder));
        canvas.drawRect(frame,paint);
        float w=picture.getIntrinsicWidth(),h=picture.getIntrinsicHeight();
        float scale=crop?Math.max(frame.width()/w,frame.height()/h):Math.min(frame.width()/w,frame.height()/h);
        canvas.translate(frame.centerX()-w*scale/2,frame.centerY()-h*scale/2);
        canvas.scale(scale,scale);
        picture.setBounds(0,0,(int)w,(int)h);
        picture.draw(canvas);
        canvas.restoreToCount(save);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1);
        paint.setColor(Appearance.color(a,R.color.pb_divider));
        canvas.drawRoundRect(frame,4,4,paint);
    }

    private static Drawable preview(Activity a,int width,int height,Consumer<Canvas> draw){
        Bitmap bitmap=Bitmap.createBitmap(dp(a,width),dp(a,height),Bitmap.Config.ARGB_8888);
        bitmap.setDensity(a.getResources().getDisplayMetrics().densityDpi);
        Canvas canvas=new Canvas(bitmap);
        canvas.scale(bitmap.getWidth()/(float)width,bitmap.getHeight()/(float)height);
        draw.accept(canvas);
        BitmapDrawable drawable=new BitmapDrawable(a.getResources(),bitmap);
        drawable.setBounds(0,0,bitmap.getWidth(),bitmap.getHeight());
        return drawable;
    }

    private static int dp(Activity a,int size){
        return Math.round(size*a.getResources().getDisplayMetrics().density);
    }
}
