package dev.picbranch;

import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import dev.picbranch.ExplorerDisplay.Field;
import dev.picbranch.core.Entry;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.StringJoiner;

/** Edits geometry and metadata display with layout and typography previews. */
final class ExplorerDisplayOptions {
    static final String TITLE="资源管理器显示";
    private static final Entry SAMPLE=new Entry("preview","冬日海岸观景路线与沿途照片记录.webp","image/webp",
            false,2400000,sampleTime(12,2),null,null,sampleTime(11,29),sampleTime(12,3),sampleTime(12,2))
            .withTaken(sampleTime(11,28)).withRelativeFolder("海岸 / 冬季");

    private final BranchActivity host;
    private final ExplorerDisplay display;
    private final ExplorerMetadata metadata;
    private final EnumSet<Field> selected=EnumSet.noneOf(Field.class);
    private List<Field> fieldOrder;
    private ExplorerCaption sampleLabels;
    private FrameLayout sampleFrame;
    private LinearLayout sampleTile;
    private TextView previewOrder;
    private Switch previewOverlay;
    private int previewWidth;
    private int titleSize,detailSize,thumbnailColumns,titleLines;
    private ThumbnailRatio thumbnailRatio;
    private DisplayDensity density;
    private ThumbnailSpacing spacing;
    private boolean includeVideos,overlay;

    private ExplorerDisplayOptions(BranchActivity host){
        this.host=host;
        display=new ExplorerDisplay(host);
        metadata=new ExplorerMetadata(host);
        selected.addAll(display.fields());
        fieldOrder=display.fieldOrder();
        titleSize=display.titleSp();
        detailSize=display.detailSp();
        thumbnailColumns=display.thumbnailColumns();
        titleLines=display.thumbnailTitleLines();
        thumbnailRatio=display.thumbnailRatio();
        density=display.density();
        spacing=display.savedSpacing();
        includeVideos=display.includeVideos();
        overlay=display.thumbnailOverlay();
    }

    static AlertDialog show(BranchActivity host,Runnable onChanged){
        return new ExplorerDisplayOptions(host).dialog(onChanged);
    }

    private AlertDialog dialog(Runnable onChanged){
        boolean compactHeight=host.getResources().getConfiguration().screenHeightDp<490;
        LinearLayout panel=new LinearLayout(host);
        panel.setOrientation(compactHeight?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        FrameLayout controls=new FrameLayout(host);
        controls.addView(options(),-1,-1);
        panel.addView(controls,new LinearLayout.LayoutParams(compactHeight?0:-1,compactHeight?-1:0,1));
        LinearLayout preview=preview(compactHeight);
        if(compactHeight){
            ScrollView side=new ScrollView(host);
            side.addView(preview,-1,-2);
            panel.addView(side,dp(155),-1);
        }else panel.addView(preview,-1,-2);
        AlertDialog dialog=Appearance.dialog(host).setTitle(TITLE).setView(panel)
                .setNeutralButton(SettingsDefaults.LABEL,null)
                .setNegativeButton("取消",null).setPositiveButton("应用",(d,button)->{
                    if(selected.equals(display.fields()) && fieldOrder.equals(display.fieldOrder())
                            && titleSize==display.titleSp() && detailSize==display.detailSp()
                            && includeVideos==display.includeVideos() && thumbnailColumns==display.thumbnailColumns()
                            && titleLines==display.thumbnailTitleLines()
                            && density==display.density() && thumbnailRatio==display.thumbnailRatio()
                            && overlay==display.thumbnailOverlay() && spacing==display.savedSpacing())return;
                    display.save(selected,titleSize,detailSize,includeVideos,thumbnailColumns,density,thumbnailRatio,overlay,spacing,
                            fieldOrder,titleLines);
                    if(onChanged!=null)onChanged.run();
                }).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            selected.clear();selected.addAll(ExplorerDisplay.DEFAULT_FIELDS);
            fieldOrder=ExplorerDisplay.DEFAULT_FIELD_ORDER;
            titleSize=ExplorerDisplay.TITLE_DEFAULT;detailSize=ExplorerDisplay.DETAIL_DEFAULT;
            thumbnailColumns=ExplorerDisplay.COLUMNS_DEFAULT;density=DisplayDensity.STANDARD;
            titleLines=ThumbnailTitle.DEFAULT_LINES;
            thumbnailRatio=ThumbnailRatio.SQUARE;
            spacing=null;
            includeVideos=ExplorerDisplay.VIDEOS_DEFAULT;overlay=ExplorerDisplay.OVERLAY_DEFAULT;
            previewOverlay.setChecked(overlay);
            updatePreview();
            controls.removeAllViews();
            controls.addView(options(),-1,-1);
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

        DisplayChoiceRow.density(content,"列表显示密度",density,value->density=value);
        DisplayTextSize.NAME.addTo(content,titleSize,size->{titleSize=size;updatePreview();});
        DisplayTextSize.DETAIL.addTo(content,detailSize,size->{detailSize=size;updatePreview();});
        TextView sizing=text("预设为标准列表字号，缩略图字号可在示意中查看。",13,R.color.pb_secondary);
        content.addView(sizing,new LinearLayout.LayoutParams(-1,-2));

        switchRow(content,"画册显示视频",includeVideos,value->includeVideos=value);
        TextView videoScope=text("开启后，遍历结果和系统相册会显示可访问的视频。",13,R.color.pb_secondary);
        content.addView(videoScope,new LinearLayout.LayoutParams(-1,-2));

        DisplayChoiceRow.heading(content,"展示字段");
        TextView coverage=text("勾选显示，按住右侧手柄拖动排序。来源未提供的字段会隐藏。",13,R.color.pb_secondary);
        coverage.setPadding(0,0,0,dp(5));
        content.addView(coverage,new LinearLayout.LayoutParams(-1,-2));
        DisplayFieldOptions<Field> rows=new DisplayFieldOptions<>(host,content,fieldOrder,
                field->new DisplayFieldOptions.FieldText(field.label()),
                field->field==Field.NAME?new DisplayFieldOptions.Supplement(Field.EXTENSION.label(),
                        ()->selected.contains(Field.EXTENSION),on->toggleField(Field.EXTENSION,on)):null,
                Field.NAME,new DisplayFieldOptions.TitleLines(()->titleLines,lines->{titleLines=lines;updatePreview();}),selected::contains,
                this::toggleField,
                order->{fieldOrder=order;updatePreview();},dp(DisplayChoiceRow.HORIZONTAL_INSET_DP));
        rows.requestFocus();
        return rows;
    }

    private void toggleField(Field field,boolean enabled){
        if(enabled)selected.add(field);else selected.remove(field);
        updatePreview();
    }

    private LinearLayout preview(boolean compactHeight){
        LinearLayout dock=new LinearLayout(host);
        dock.setOrientation(compactHeight?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setPadding(dp(16),dp(5),dp(16),dp(5));
        dock.setBackground(GlassPane.surface(host,14,GlassPane.Layer.CONTROL));
        LinearLayout description=new LinearLayout(host);
        description.setOrientation(LinearLayout.VERTICAL);
        dock.addView(description,new LinearLayout.LayoutParams(compactHeight?-1:0,-2,compactHeight?0:1));
        description.addView(text("缩略图示意",15,R.color.pb_text),-1,-2);
        previewOverlay=switchRow(description,"文字叠在缩略图上",overlay,value->{overlay=value;updatePreview();});
        previewOverlay.setTextSize(13);
        previewOrder=text("",12,R.color.pb_secondary);
        previewOrder.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        description.addView(previewOrder,-1,-2);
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
        previewWidth=dp(compactHeight?84:106);
        sampleTile.addView(sampleFrame,-1,previewWidth);
        sampleLabels=new ExplorerCaption(host,false,titleSize,detailSize);
        sampleLabels.setPaddingRelative(dp(5),dp(3),dp(5),dp(4));
        LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(previewWidth,-2);
        size.gravity=Gravity.CENTER_HORIZONTAL;
        if(!compactHeight)size.setMarginStart(dp(10));
        dock.addView(sampleTile,size);
        updatePreview();
        return dock;
    }

    private Switch switchRow(LinearLayout content,String title,boolean enabled,java.util.function.Consumer<Boolean> change){
        Switch option=new Switch(host);
        option.setText(title);
        option.setTextColor(host.ink(R.color.pb_text));
        option.setTextSize(15);
        option.setMinHeight(dp(48));
        option.setChecked(enabled);
        option.setOnCheckedChangeListener((view,on)->change.accept(on));
        content.addView(option,new LinearLayout.LayoutParams(-1,-2));
        return option;
    }

    private void updatePreview(){
        String title=ExplorerRows.fileTitle(SAMPLE.name,ExplorerRows.extension(SAMPLE),
                selected.contains(Field.NAME),selected.contains(Field.EXTENSION));
        sampleLabels.setTitleSize(ExplorerDisplay.thumbnailTextSp(titleSize));
        sampleLabels.setTitleLines(titleLines);
        sampleLabels.setDetailSize(ExplorerDisplay.thumbnailTextSp(detailSize));
        int height=thumbnailRatio.heightFor(previewWidth);
        if(sampleFrame.getLayoutParams().height!=height){
            sampleFrame.getLayoutParams().height=height;
            sampleFrame.requestLayout();
        }
        android.view.ViewGroup parent=(android.view.ViewGroup)sampleLabels.getParent();
        if(parent!=(overlay?sampleFrame:sampleTile)){
            if(parent!=null)parent.removeView(sampleLabels);
            sampleLabels.setTone(overlay,overlay);
            sampleLabels.setDetailLimit(2);
            if(overlay)sampleFrame.addView(sampleLabels,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
            else sampleTile.addView(sampleLabels,-1,-2);
        }
        sampleLabels.bind(fieldOrder,title,field->selected.contains(field)?metadata.value(field,SAMPLE,SAMPLE.relativeFolder):"");
        StringJoiner orderedLabels=new StringJoiner(" · ");
        for(Field field:fieldOrder){
            if(field==Field.NAME){
                if(selected.contains(Field.NAME))orderedLabels.add(selected.contains(Field.EXTENSION)?"文件名／扩展名":field.label());
                else if(selected.contains(Field.EXTENSION))orderedLabels.add(Field.EXTENSION.label());
            }else if(selected.contains(field))orderedLabels.add(field.label());
        }
        previewOrder.setText(orderedLabels.length()==0?"未选择展示字段":orderedLabels.toString());
    }

    private static long sampleTime(int month,int day){
        return LocalDateTime.of(2026,month,day,10,30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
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
