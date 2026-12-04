package dev.picbranch;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import androidx.core.view.ViewCompat;
import dev.picbranch.ExplorerDisplay.Field;
import java.util.EnumSet;
import java.util.StringJoiner;

/** Edits geometry and metadata display with layout and typography previews. */
final class ExplorerDisplayOptions {
    static final String TITLE="资源管理器显示";

    private final BranchActivity host;
    private final ExplorerDisplay display;
    private final EnumSet<Field> selected=EnumSet.noneOf(Field.class);
    private TextView sampleName,sampleDetails;
    private int titleSize,detailSize,thumbnailColumns;
    private ThumbnailRatio thumbnailRatio;
    private DisplayDensity density;
    private boolean includeVideos,overlay;

    private ExplorerDisplayOptions(BranchActivity host){
        this.host=host;
        display=new ExplorerDisplay(host);
        selected.addAll(display.fields());
        titleSize=display.titleSp();
        detailSize=display.detailSp();
        thumbnailColumns=display.thumbnailColumns();
        thumbnailRatio=display.thumbnailRatio();
        density=display.density();
        includeVideos=display.includeVideos();
        overlay=display.thumbnailOverlay();
    }

    static AlertDialog show(BranchActivity host,Runnable onChanged){
        return new ExplorerDisplayOptions(host).dialog(onChanged);
    }

    private AlertDialog dialog(Runnable onChanged){
        LinearLayout content=new LinearLayout(host);
        content.setOrientation(LinearLayout.VERTICAL);
        int inset=dp(DisplayChoiceRow.HORIZONTAL_INSET_DP);
        content.setPaddingRelative(inset,dp(12),inset,dp(8));
        ScrollView viewport=new ScrollView(host);
        viewport.setFillViewport(true);
        viewport.addView(content);
        populate(content);

        AlertDialog dialog=Appearance.dialog(host).setTitle(TITLE).setView(viewport)
                .setNeutralButton(SettingsDefaults.LABEL,null)
                .setNegativeButton("取消",null).setPositiveButton("应用",(d,button)->{
                    if(selected.equals(display.fields()) && titleSize==display.titleSp() && detailSize==display.detailSp()
                            && includeVideos==display.includeVideos() && thumbnailColumns==display.thumbnailColumns()
                            && density==display.density() && thumbnailRatio==display.thumbnailRatio()
                            && overlay==display.thumbnailOverlay())return;
                    display.save(selected,titleSize,detailSize,includeVideos,thumbnailColumns,density,thumbnailRatio,overlay);
                    if(onChanged!=null)onChanged.run();
                }).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            selected.clear();selected.addAll(ExplorerDisplay.DEFAULT_FIELDS);
            titleSize=ExplorerDisplay.TITLE_DEFAULT;detailSize=ExplorerDisplay.DETAIL_DEFAULT;
            thumbnailColumns=ExplorerDisplay.COLUMNS_DEFAULT;density=DisplayDensity.STANDARD;
            thumbnailRatio=ThumbnailRatio.SQUARE;
            includeVideos=ExplorerDisplay.VIDEOS_DEFAULT;overlay=ExplorerDisplay.OVERLAY_DEFAULT;
            populate(content);
            viewport.scrollTo(0,0);
        });
        Appearance.styleDialog(host,dialog);
        return dialog;
    }

    private void populate(LinearLayout content){
        content.removeAllViews();

        DisplayChoiceRow.columns(content,thumbnailColumns,count->thumbnailColumns=count);
        DisplayChoiceRow.ratios(content,"缩略图比例（宽:高）",thumbnailRatio,ratio->thumbnailRatio=ratio);
        switchRow(content,"文字叠在缩略图上",overlay,value->overlay=value);
        DisplayChoiceRow.density(content,"显示密度",density,value->{density=value;updatePreview();});

        LinearLayout preview=new LinearLayout(host);
        preview.setOrientation(LinearLayout.VERTICAL);
        preview.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        preview.setPaddingRelative(dp(12),dp(10),dp(12),dp(10));
        preview.setBackground(GlassPane.surface(host,12,GlassPane.Layer.CONTROL));
        sampleName=text("海岸 · 冬日.webp",titleSize,R.color.pb_text);
        sampleName.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        sampleDetails=text("",detailSize,R.color.pb_secondary);
        preview.addView(sampleName,new LinearLayout.LayoutParams(-1,-2));
        preview.addView(sampleDetails,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout.LayoutParams sampleSpace=new LinearLayout.LayoutParams(-1,-2);
        sampleSpace.topMargin=dp(12);
        content.addView(preview,sampleSpace);
        updatePreview();

        addSizeControl(content,"名称字号",true,ExplorerDisplay.TITLE_MIN,ExplorerDisplay.TITLE_MAX);
        addSizeControl(content,"详情字号",false,ExplorerDisplay.DETAIL_MIN,ExplorerDisplay.DETAIL_MAX);
        TextView sizing=text("字号以标准档为基准。切换密度会同步调整字号和间距。",13,R.color.pb_secondary);
        content.addView(sizing,new LinearLayout.LayoutParams(-1,-2));

        DisplayChoiceRow.heading(content,"文件详情");
        TextView coverage=text("用于缩略图和文件列表。来源未提供的字段会隐藏。",13,R.color.pb_secondary);
        coverage.setPadding(0,0,0,dp(5));
        content.addView(coverage,new LinearLayout.LayoutParams(-1,-2));

        Field[] fields=Field.values();
        var configuration=host.getResources().getConfiguration();
        int columns=configuration.screenWidthDp>=360 && configuration.fontScale<=1.2f?2:1;
        for(int first=0;first<fields.length;first+=columns){
            LinearLayout row=new LinearLayout(host);
            content.addView(row,new LinearLayout.LayoutParams(-1,-2));
            for(int i=first;i<Math.min(first+columns,fields.length);i++){
                Field field=fields[i];
                CheckBox check=new CheckBox(host);
                check.setText(field.label());
                check.setTextColor(host.ink(R.color.pb_text));
                check.setTextSize(14);
                check.setMinHeight(dp(48));
                check.setChecked(selected.contains(field));
                check.setOnCheckedChangeListener((view,checked)->{
                    if(checked)selected.add(field);else selected.remove(field);
                    updatePreview();
                });
                row.addView(check,new LinearLayout.LayoutParams(0,-2,1));
            }
            if(columns==2 && first+1==fields.length)row.addView(new View(host),new LinearLayout.LayoutParams(0,0,1));
        }

        switchRow(content,"画册显示视频",includeVideos,value->includeVideos=value);
        TextView videoScope=text("开启后，遍历结果和系统相册会显示可访问的视频。",13,R.color.pb_secondary);
        content.addView(videoScope,new LinearLayout.LayoutParams(-1,-2));
    }

    private void switchRow(LinearLayout content,String title,boolean enabled,java.util.function.Consumer<Boolean> change){
        Switch option=new Switch(host);
        option.setText(title);
        option.setTextColor(host.ink(R.color.pb_text));
        option.setTextSize(15);
        option.setMinHeight(dp(48));
        option.setChecked(enabled);
        option.setOnCheckedChangeListener((view,on)->change.accept(on));
        content.addView(option,new LinearLayout.LayoutParams(-1,-2));
    }

    private void addSizeControl(LinearLayout content,String name,boolean title,int min,int max){
        var configuration=host.getResources().getConfiguration();
        boolean stack=configuration.fontScale>1.4f || configuration.screenWidthDp<330;
        LinearLayout control=new LinearLayout(host);
        control.setOrientation(stack?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        control.setGravity(Gravity.CENTER_VERTICAL);
        TextView label=text(name,14,R.color.pb_text);
        label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        control.addView(label,new LinearLayout.LayoutParams(-2,-2));

        LinearLayout row=new LinearLayout(host);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));
        control.addView(row,new LinearLayout.LayoutParams(stack?-1:0,-2,stack?0:1));
        SeekBar range=new SeekBar(host);
        range.setMin(min);
        range.setMax(max);
        range.setProgress(title?titleSize:detailSize);
        range.setKeyProgressIncrement(1);
        range.setContentDescription(name);
        ViewCompat.setStateDescription(range,range.getProgress()+" sp");
        range.setMinimumHeight(dp(48));
        row.addView(range,new LinearLayout.LayoutParams(0,-2,1));
        TextView value=text(range.getProgress()+" sp",13,R.color.pb_secondary);
        value.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        value.setMinimumWidth(dp(39));
        value.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(value,new LinearLayout.LayoutParams(-2,-2));
        range.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            @Override public void onProgressChanged(SeekBar bar,int progress,boolean fromUser){
                if(title)titleSize=progress;else detailSize=progress;
                value.setText(progress+" sp");
                ViewCompat.setStateDescription(bar,progress+" sp");
                updatePreview();
            }
            @Override public void onStartTrackingTouch(SeekBar bar){}
            @Override public void onStopTrackingTouch(SeekBar bar){}
        });
        content.addView(control,new LinearLayout.LayoutParams(-1,-2));
    }

    private void updatePreview(){
        sampleName.setTextSize(TypedValue.COMPLEX_UNIT_SP,density.textSp(titleSize));
        sampleDetails.setTextSize(TypedValue.COMPLEX_UNIT_SP,density.textSp(detailSize));
        StringJoiner details=new StringJoiner(" · ");
        for(Field field:selected)details.add(switch(field){
            case TYPE -> "图片";
            case EXTENSION -> "WEBP";
            case SIZE -> "2.4 MB";
            case MODIFIED -> "修改 2026/12/02";
            case TAKEN -> "拍摄 2026/11/28";
            case CREATED -> "创建 2026/11/29";
            case ACCESSED -> "访问 2026/12/03";
            case CHANGED -> "属性更改 2026/12/02";
            case LOCATION -> "海岸 / 冬季";
        });
        sampleDetails.setText(details.toString());
        sampleDetails.setVisibility(details.length()==0?View.GONE:View.VISIBLE);
    }

    private TextView text(String value,int sp,int color){
        TextView text=new TextView(host);
        text.setText(value);
        text.setTextSize(sp);
        text.setTextColor(host.ink(color));
        return text;
    }

    private int dp(int size){return Math.round(size*host.getResources().getDisplayMetrics().density);}
}
