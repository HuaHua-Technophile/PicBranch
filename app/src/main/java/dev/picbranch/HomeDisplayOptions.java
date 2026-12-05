package dev.picbranch;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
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
        TextView sampleTitle=sample(a,"山海画册",R.color.pb_text);
        sampleTitle.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        TextView sampleDetail=sample(a,"12 张图片 · 本地文件夹",R.color.pb_secondary);
        Runnable refreshSample=()->{
            boolean grid="albums".equals(p.home());
            sampleTitle.setTextSize(DisplayTextSize.NAME.homeSp(p.homeTitleSp(),p.homeDensity(),grid,p.homeColumns()));
            sampleDetail.setTextSize(DisplayTextSize.DETAIL.homeSp(p.homeDetailSp(),p.homeDensity(),grid,p.homeColumns()));
        };
        LinearLayout spacing=new LinearLayout(a);
        spacing.setOrientation(LinearLayout.VERTICAL);
        DisplayChoiceRow.spacing(spacing,p.homeThumbnailSpacing(),value->{
            p.setHomeThumbnailSpacing(value);
            changed.run();
        });

        DisplayChoiceRow.columns(body,p.homeColumns(),count->{
            p.setHomeColumns(count);
            refreshSample.run();
            changed.run();
        });

        DisplayChoiceRow.ratios(body,p.homeShape(),ratio->{
            p.setHomeShape(ratio);
            changed.run();
        });
        body.addView(spacing);
        DisplayChoiceRow.thumbnailTitleLines(body,p.homeThumbnailTitleLines(),lines->{
            p.setHomeThumbnailTitleLines(lines);
            changed.run();
        });

        DisplayChoiceRow.heading(body,"封面显示方式");
        BackgroundChoices fill=new BackgroundChoices(a,"留白填充",p::homeBackdrop,p::setHomeBackdrop,
                p::homeBackdropColor,p::setHomeBackdropColor,App.get(a).homeBackground()::show,changed);
        fill.setVisibility(p.homeCrop()?View.GONE:View.VISIBLE);
        DisplayChoiceRow.add(body,new String[]{"等比填满，裁剪边缘","等比完整显示，不裁剪"},p.homeCrop()?0:1,
                i->DisplayChoiceRow.photoFit(a,i==0),i->{
                    p.setHomeCrop(i==0);
                    fill.setVisibility(i==0?View.GONE:View.VISIBLE);
                    changed.run();
                });
        body.addView(fill,-1,-2);

        DisplayChoiceRow.density(body,"列表显示密度",p.homeDensity(),density->{
            p.setHomeDensity(density);
            refreshSample.run();
            changed.run();
        });
        DisplayTextSize.NAME.addTo(body,p.homeTitleSp(),size->{
            p.setHomeTitleSp(size);refreshSample.run();changed.run();
        });
        DisplayTextSize.DETAIL.addTo(body,p.homeDetailSp(),size->{
            p.setHomeDetailSp(size);refreshSample.run();changed.run();
        });
        LinearLayout preview=new LinearLayout(a);
        preview.setOrientation(LinearLayout.VERTICAL);
        preview.setPadding(dp(a,12),dp(a,6),dp(a,12),dp(a,6));
        preview.setBackground(GlassPane.surface(a,10,GlassPane.Layer.CONTROL));
        preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        preview.addView(sampleTitle,-1,-2);preview.addView(sampleDetail,-1,-2);
        LinearLayout.LayoutParams sampleBox=new LinearLayout.LayoutParams(-1,-2);
        sampleBox.topMargin=dp(a,8);
        body.addView(preview,sampleBox);
        refreshSample.run();
        TextView sizing=sample(a,"预设对应标准列表字号，样例按当前视图显示。",R.color.pb_secondary);
        sizing.setTextSize(13);
        body.addView(sizing);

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

    private static TextView sample(Activity context,String label,int color){
        TextView view=new TextView(context);
        view.setText(label);view.setTextColor(Appearance.color(context,color));
        return view;
    }

    private static int dp(Activity a,int size){
        return Math.round(size*a.getResources().getDisplayMetrics().density);
    }
}
