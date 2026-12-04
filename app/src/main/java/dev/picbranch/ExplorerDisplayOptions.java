package dev.picbranch;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import dev.picbranch.ExplorerDisplay.Field;
import java.util.EnumSet;
import java.util.List;
import java.util.StringJoiner;

/** Edits geometry and metadata display with layout and typography previews. */
final class ExplorerDisplayOptions {
    static final String TITLE="资源管理器显示";

    private final BranchActivity host;
    private final ExplorerDisplay display;
    private final EnumSet<Field> selected=EnumSet.noneOf(Field.class);
    private List<Field> fieldOrder;
    private TextView sampleName,sampleDetails;
    private FrameLayout sampleFrame;
    private LinearLayout sampleTile,sampleLabels;
    private int titleSize,detailSize,thumbnailColumns;
    private ThumbnailRatio thumbnailRatio;
    private DisplayDensity density;
    private ThumbnailSpacing spacing;
    private boolean includeVideos,overlay,showFileName;

    private ExplorerDisplayOptions(BranchActivity host){
        this.host=host;
        display=new ExplorerDisplay(host);
        selected.addAll(display.fields());
        fieldOrder=display.fieldOrder();
        titleSize=display.titleSp();
        detailSize=display.detailSp();
        thumbnailColumns=display.thumbnailColumns();
        thumbnailRatio=display.thumbnailRatio();
        density=display.density();
        spacing=display.savedSpacing();
        includeVideos=display.includeVideos();
        overlay=display.thumbnailOverlay();
        showFileName=display.showFileName();
    }

    static AlertDialog show(BranchActivity host,Runnable onChanged){
        return new ExplorerDisplayOptions(host).dialog(onChanged);
    }

    private AlertDialog dialog(Runnable onChanged){
        FrameLayout panel=new FrameLayout(host);
        panel.addView(options(),-1,-2);
        AlertDialog dialog=Appearance.dialog(host).setTitle(TITLE).setView(panel)
                .setNeutralButton(SettingsDefaults.LABEL,null)
                .setNegativeButton("取消",null).setPositiveButton("应用",(d,button)->{
                    if(selected.equals(display.fields()) && fieldOrder.equals(display.fieldOrder())
                            && titleSize==display.titleSp() && detailSize==display.detailSp()
                            && includeVideos==display.includeVideos() && thumbnailColumns==display.thumbnailColumns()
                            && density==display.density() && thumbnailRatio==display.thumbnailRatio()
                            && overlay==display.thumbnailOverlay() && spacing==display.savedSpacing()
                            && showFileName==display.showFileName())return;
                    display.save(selected,titleSize,detailSize,includeVideos,thumbnailColumns,density,thumbnailRatio,overlay,spacing,
                            fieldOrder,showFileName);
                    if(onChanged!=null)onChanged.run();
                }).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            selected.clear();selected.addAll(ExplorerDisplay.DEFAULT_FIELDS);
            fieldOrder=ExplorerDisplay.DEFAULT_FIELD_ORDER;
            titleSize=ExplorerDisplay.TITLE_DEFAULT;detailSize=ExplorerDisplay.DETAIL_DEFAULT;
            thumbnailColumns=ExplorerDisplay.COLUMNS_DEFAULT;density=DisplayDensity.STANDARD;
            thumbnailRatio=ThumbnailRatio.SQUARE;
            spacing=null;
            includeVideos=ExplorerDisplay.VIDEOS_DEFAULT;overlay=ExplorerDisplay.OVERLAY_DEFAULT;
            showFileName=true;
            panel.removeAllViews();
            panel.addView(options(),-1,-2);
        });
        Appearance.styleDialog(host,dialog);
        return dialog;
    }

    private DisplayFieldOptions<Field> options(){
        LinearLayout content=new LinearLayout(host);
        content.setOrientation(LinearLayout.VERTICAL);
        DisplayChoiceRow.columns(content,thumbnailColumns,count->thumbnailColumns=count);
        DisplayChoiceRow.ratios(content,thumbnailRatio,ratio->{thumbnailRatio=ratio;updatePreview();});
        DisplayChoiceRow.spacing(content,spacing==null?ExplorerDisplay.SPACING_DEFAULT:spacing,value->spacing=value);
        switchRow(content,"文字叠在缩略图上",overlay,value->{overlay=value;updatePreview();});
        addThumbnailPreview(content);

        DisplayChoiceRow.density(content,"列表显示密度",density,value->density=value);
        DisplayTextSize.NAME.addTo(content,titleSize,size->{titleSize=size;updatePreview();});
        DisplayTextSize.DETAIL.addTo(content,detailSize,size->{detailSize=size;updatePreview();});
        TextView sizing=text("预设为标准列表字号，缩略图的实际字号见上方预览。",13,R.color.pb_secondary);
        content.addView(sizing,new LinearLayout.LayoutParams(-1,-2));

        switchRow(content,"画册显示视频",includeVideos,value->includeVideos=value);
        TextView videoScope=text("开启后，遍历结果和系统相册会显示可访问的视频。",13,R.color.pb_secondary);
        content.addView(videoScope,new LinearLayout.LayoutParams(-1,-2));

        DisplayChoiceRow.heading(content,"展示字段");
        LinearLayout fileTitle=new LinearLayout(host);
        var titles=DisplayFieldOptions.addChecks(host,fileTitle,true);
        titles.first().setText("文件名");
        titles.first().setChecked(showFileName);
        titles.first().setOnCheckedChangeListener((view,on)->{showFileName=on;updatePreview();});
        titles.second().setText(Field.EXTENSION.label());
        titles.second().setChecked(selected.contains(Field.EXTENSION));
        titles.second().setOnCheckedChangeListener((view,on)->toggleField(Field.EXTENSION,on));
        content.addView(fileTitle,-1,-2);
        TextView coverage=text("勾选显示，按住详情字段的手柄拖动排序。来源未提供的字段会隐藏。",13,R.color.pb_secondary);
        coverage.setPadding(0,0,0,dp(5));
        content.addView(coverage,new LinearLayout.LayoutParams(-1,-2));
        DisplayFieldOptions<Field> rows=new DisplayFieldOptions<>(host,content,fieldOrder,Field::label,selected::contains,
                this::toggleField,
                order->{fieldOrder=order;updatePreview();},dp(DisplayChoiceRow.HORIZONTAL_INSET_DP));
        rows.requestFocus();
        return rows;
    }

    private void toggleField(Field field,boolean enabled){
        if(enabled)selected.add(field);else selected.remove(field);
        updatePreview();
    }

    private void addThumbnailPreview(LinearLayout content){
        sampleTile=new LinearLayout(host);
        sampleTile.setOrientation(LinearLayout.VERTICAL);
        sampleTile.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        sampleFrame=new FrameLayout(host);
        GradientDrawable backing=new GradientDrawable();
        backing.setColor(host.ink(R.color.pb_placeholder));
        backing.setCornerRadius(dp(5));
        sampleFrame.setBackground(backing);
        sampleFrame.setClipToOutline(true);
        ImageView photo=new ImageView(host);
        photo.setImageResource(R.drawable.pb_fill_sample);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        sampleFrame.addView(photo,new FrameLayout.LayoutParams(-1,-1));
        sampleTile.addView(sampleFrame,-1,dp(108));
        sampleLabels=new LinearLayout(host);
        sampleLabels.setOrientation(LinearLayout.VERTICAL);
        sampleLabels.setPaddingRelative(dp(5),dp(3),dp(5),dp(4));
        sampleName=text("",titleSize,R.color.pb_text);
        sampleName.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        sampleName.setMaxLines(1);sampleName.setEllipsize(TextUtils.TruncateAt.END);
        sampleDetails=text("",detailSize,R.color.pb_secondary);
        sampleDetails.setMaxLines(2);sampleDetails.setEllipsize(TextUtils.TruncateAt.END);
        sampleLabels.addView(sampleName,-1,-2);
        sampleLabels.addView(sampleDetails,-1,-2);
        LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(dp(108),-2);
        size.gravity=Gravity.CENTER_HORIZONTAL;
        content.addView(sampleTile,size);
        updatePreview();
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

    private void updatePreview(){
        String title=ExplorerRows.fileTitle("冬日海岸.webp",".webp",showFileName,selected.contains(Field.EXTENSION));
        sampleName.setText(title);
        sampleName.setVisibility(title.isEmpty()?View.GONE:View.VISIBLE);
        sampleName.setTextSize(TypedValue.COMPLEX_UNIT_SP,ExplorerDisplay.thumbnailTextSp(titleSize));
        sampleDetails.setTextSize(TypedValue.COMPLEX_UNIT_SP,ExplorerDisplay.thumbnailTextSp(detailSize));
        int height=thumbnailRatio.heightFor(dp(108));
        if(sampleFrame.getLayoutParams().height!=height){
            sampleFrame.getLayoutParams().height=height;
            sampleFrame.requestLayout();
        }
        android.view.ViewGroup parent=(android.view.ViewGroup)sampleLabels.getParent();
        if(parent!=(overlay?sampleFrame:sampleTile)){
            if(parent!=null)parent.removeView(sampleLabels);
            if(overlay){
                Appearance.thumbnailLabel(sampleName);Appearance.thumbnailLabel(sampleDetails);
                sampleFrame.addView(sampleLabels,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
            }else{
                sampleName.setTextColor(host.ink(R.color.pb_text));
                sampleDetails.setTextColor(host.ink(R.color.pb_secondary));
                sampleName.setShadowLayer(0,0,0,Color.TRANSPARENT);sampleDetails.setShadowLayer(0,0,0,Color.TRANSPARENT);
                sampleTile.addView(sampleLabels,-1,-2);
            }
        }
        StringJoiner details=new StringJoiner(" · ");
        for(Field field:fieldOrder)if(selected.contains(field))details.add(switch(field){
            case TYPE -> "图片";
            case EXTENSION -> throw new IllegalStateException("Extension belongs in the file title");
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
