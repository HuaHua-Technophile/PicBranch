package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.picbranch.render.BackgroundChoices;

final class HomeDisplayOptions {
    private HomeDisplayOptions() {}

    static AlertDialog show(Activity a,Prefs p,Runnable changed){
        FrameLayout panel=new FrameLayout(a);
        panel.addView(options(a,p,changed),-1,-2);
        AlertDialog dialog=Appearance.dialog(a).setTitle("首页显示").setView(panel)
                .setNeutralButton(SettingsDefaults.LABEL,null).setPositiveButton("完成",null).show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            p.resetHomeDisplay();
            panel.removeAllViews();
            panel.addView(options(a,p,changed),-1,-2);
            changed.run();
        });
        Appearance.styleDialog(a,dialog);
        return dialog;
    }

    private static HomeFieldOptions options(Activity a,Prefs p,Runnable changed){
        LinearLayout body=new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        LinearLayout spacing=new LinearLayout(a);
        spacing.setOrientation(LinearLayout.VERTICAL);
        var spacingChoices=DisplayChoiceRow.spacing(spacing,p.homeThumbnailSpacing(),value->{
            p.setHomeThumbnailSpacing(value);
            changed.run();
        });

        DisplayChoiceRow.density(body,"画册显示密度",p.homeDensity(),density->{
            p.setHomeDensity(density);
            DisplayChoiceRow.select(spacingChoices,p.homeThumbnailSpacing().ordinal());
            changed.run();
        });

        DisplayChoiceRow.columns(body,p.homeColumns(),count->{
            p.setHomeColumns(count);
            changed.run();
        });

        DisplayChoiceRow.ratios(body,"封面卡片比例（宽:高）",p.homeShape(),ratio->{
            p.setHomeShape(ratio);
            changed.run();
        });
        body.addView(spacing);

        DisplayChoiceRow.heading(body,"封面图片适配方式");
        BackgroundChoices fill=new BackgroundChoices(a,"留白填充",p::homeBackdrop,p::setHomeBackdrop,
                p::homeBackdropColor,p::setHomeBackdropColor,changed);
        fill.setVisibility(p.homeCrop()?View.GONE:View.VISIBLE);
        DisplayChoiceRow.add(body,new String[]{"等比填满，裁剪边缘","等比完整显示，不裁剪"},p.homeCrop()?0:1,
                i->DisplayChoiceRow.photoFit(a,i==0),i->{
                    p.setHomeCrop(i==0);
                    fill.setVisibility(i==0?View.GONE:View.VISIBLE);
                    changed.run();
                });
        body.addView(fill,-1,-2);

        DisplayChoiceRow.heading(body,"画册展示字段");
        TextView hint=new TextView(a);
        hint.setText("默认显示名称和数量。按住右侧手柄拖动排序，部分字段仅用于列表。");
        hint.setTextColor(Appearance.color(a,R.color.pb_secondary));
        hint.setTextSize(12);
        body.addView(hint);
        HomeFieldOptions options=new HomeFieldOptions(a,body,p,changed,dp(a,DisplayChoiceRow.HORIZONTAL_INSET_DP));
        options.requestFocus();
        return options;
    }

    private static int dp(Activity a,int size){
        return Math.round(size*a.getResources().getDisplayMetrics().density);
    }
}
