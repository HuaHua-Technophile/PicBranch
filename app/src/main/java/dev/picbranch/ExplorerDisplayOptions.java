package dev.picbranch;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import dev.picbranch.ExplorerDisplay.Field;
import dev.picbranch.core.Entry;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.StringJoiner;
import java.util.function.Supplier;

/** Edits the explorer's mode, typography and metadata as one draft. */
final class ExplorerDisplayOptions {
    static final String TITLE="资源管理器显示";
    record Session(AlertDialog dialog,Supplier<Bundle> snapshot){
        Bundle saveIfOpen(){return dialog.isShowing()?snapshot.get():null;}
    }
    private static final List<Entry> SAMPLES=List.of(
            entry("shore","冬日海岸观景路线与沿途照片记录.webp",2400000,"海岸 / 冬季"),
            entry("sunset","沿海公路的晚霞.webp",1800000,"海岸 / 日落"),
            entry("tides","潮汐记录.webp",2160000,"海岸 / 潮间带"),
            entry("beach","海边散步.webp",940000,"海岸 / 沙滩"));

    private final BranchActivity host;
    private final Prefs prefs;
    private final ExplorerDisplay display;
    private final ExplorerMetadata metadata;
    private final boolean showLocations;
    private final EnumSet<Field> selected=EnumSet.noneOf(Field.class);
    private List<Field> fieldOrder;
    private DisplayModePanel panel;
    private DisplaySample<ExplorerCaption> sample;
    private TextView previewOrder;
    private DisplayFonts fonts;
    private int thumbnailColumns,titleLines;
    private ThumbnailRatio thumbnailRatio;
    private DisplayDensity density;
    private ThumbnailSpacing spacing;
    private boolean grid,modeChosen,includeVideos,overlay;

    private ExplorerDisplayOptions(BranchActivity host,boolean showLocations,Boolean initialGrid){
        this.host=host;
        this.showLocations=showLocations;
        prefs=new Prefs(host);
        display=new ExplorerDisplay(host);
        metadata=new ExplorerMetadata(host);
        grid=initialGrid==null?"grid".equals(prefs.explorerGrid()):initialGrid;
        selected.addAll(display.fields());
        fieldOrder=display.fieldOrder();
        fonts=display.fonts();
        thumbnailColumns=display.thumbnailColumns();
        titleLines=display.thumbnailTitleLines();
        thumbnailRatio=display.thumbnailRatio();
        density=display.density();
        spacing=display.savedSpacing();
        includeVideos=display.includeVideos();
        overlay=display.thumbnailOverlay();
    }

    static AlertDialog show(BranchActivity host,Runnable onChanged){
        return show(host,true,onChanged);
    }

    static AlertDialog show(BranchActivity host,boolean showLocations,Runnable onChanged){
        return show(host,showLocations,onChanged,null);
    }

    static AlertDialog show(BranchActivity host,boolean showLocations,Runnable onChanged,Boolean initialGrid){
        return edit(host,showLocations,onChanged,initialGrid,null).dialog();
    }

    static Session edit(BranchActivity host,boolean showLocations,Runnable onChanged,Boolean initialGrid,Bundle state){
        ExplorerDisplayOptions options=new ExplorerDisplayOptions(host,showLocations,initialGrid);
        if(state!=null)options.restore(state);
        return new Session(options.dialog(onChanged,state),options::save);
    }

    private Bundle save(){
        Bundle state=new Bundle();
        state.putBoolean("grid",grid);state.putBoolean("modeChosen",modeChosen);
        state.putStringArray("fields",selected.stream().map(Field::name).toArray(String[]::new));
        state.putString("order",DisplayFieldOrder.encode(fieldOrder));
        state.putInt("gridTitle",fonts.thumbnails().title());state.putInt("gridDetail",fonts.thumbnails().detail());
        state.putInt("listTitle",fonts.list().title());state.putInt("listDetail",fonts.list().detail());
        state.putInt("columns",thumbnailColumns);state.putInt("titleLines",titleLines);
        state.putString("ratio",thumbnailRatio.label);state.putString("density",density.name());
        if(spacing!=null)state.putString("spacing",spacing.name());
        state.putBoolean("videos",includeVideos);state.putBoolean("overlay",overlay);
        state.putParcelable("scroll",panel.saveScroll());
        return state;
    }

    private void restore(Bundle state){
        grid=state.getBoolean("grid",grid);modeChosen=state.getBoolean("modeChosen");
        String[] fields=state.getStringArray("fields");
        if(fields!=null){
            selected.clear();
            var names=Arrays.asList(fields);
            for(Field field:Field.values())if(names.contains(field.name()))selected.add(field);
        }
        fieldOrder=DisplayFieldOrder.decode(ExplorerDisplay.DEFAULT_FIELD_ORDER,state.getString("order",""));
        fonts=new DisplayFonts(new DisplayFonts.Size(state.getInt("gridTitle",fonts.thumbnails().title()),
                state.getInt("gridDetail",fonts.thumbnails().detail())),
                new DisplayFonts.Size(state.getInt("listTitle",fonts.list().title()),state.getInt("listDetail",fonts.list().detail())));
        thumbnailColumns=state.getInt("columns",thumbnailColumns);titleLines=state.getInt("titleLines",titleLines);
        thumbnailRatio=ThumbnailRatio.fromLabel(state.getString("ratio",thumbnailRatio.label));
        density=DisplayDensity.fromName(state.getString("density",density.name()));
        spacing=ThumbnailSpacing.saved(state.getString("spacing"));
        includeVideos=state.getBoolean("videos",includeVideos);overlay=state.getBoolean("overlay",overlay);
    }

    private AlertDialog dialog(Runnable onChanged,Bundle state){
        panel=new DisplayModePanel(host,grid,next->{grid=next;modeChosen=true;rebuild();});
        rebuild();
        if(state!=null)panel.restoreScroll(state.getParcelable("scroll"));
        AlertDialog dialog=Appearance.dialog(host).setTitle(TITLE).setView(panel)
                .setNeutralButton(SettingsDefaults.LABEL,null)
                .setNegativeButton("取消",null).setPositiveButton("应用",(d,button)->{
                    String mode=modeChosen?(grid?"grid":"list"):prefs.explorerGrid();
                    if(mode.equals(prefs.explorerGrid()) && selected.equals(display.fields()) && fieldOrder.equals(display.fieldOrder())
                            && fonts.equals(display.fonts()) && includeVideos==display.includeVideos()
                            && thumbnailColumns==display.thumbnailColumns() && titleLines==display.thumbnailTitleLines()
                            && density==display.density() && thumbnailRatio==display.thumbnailRatio()
                            && overlay==display.thumbnailOverlay() && spacing==display.savedSpacing())return;
                    display.save(selected,fonts,includeVideos,thumbnailColumns,density,thumbnailRatio,overlay,spacing,
                            fieldOrder,titleLines);
                    prefs.setExplorerGrid(mode);
                    if(onChanged!=null)onChanged.run();
                }).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            grid=true;modeChosen=true;panel.selectGrid(true);
            selected.clear();selected.addAll(ExplorerDisplay.DEFAULT_FIELDS);
            fieldOrder=ExplorerDisplay.DEFAULT_FIELD_ORDER;
            fonts=DisplayFonts.DEFAULT;
            thumbnailColumns=ExplorerDisplay.COLUMNS_DEFAULT;density=DisplayDensity.STANDARD;
            titleLines=ThumbnailTitle.DEFAULT_LINES;
            thumbnailRatio=ThumbnailRatio.SQUARE;
            spacing=null;
            includeVideos=ExplorerDisplay.VIDEOS_DEFAULT;overlay=ExplorerDisplay.OVERLAY_DEFAULT;
            rebuild();
            Toast.makeText(host,"已恢复显示草稿，点按应用后生效",Toast.LENGTH_SHORT).show();
        });
        Appearance.styleDialog(host,dialog);
        return dialog;
    }

    private void rebuild(){
        var size=fonts.forMode(grid);
        sample=new DisplaySample<>(host,grid,panel.compact(),false,
                index->new ExplorerCaption(host,!grid,size.title(),size.detail()));
        LinearLayout preview=new LinearLayout(host);
        preview.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams samplePosition=new LinearLayout.LayoutParams(-2,-2);
        samplePosition.gravity=android.view.Gravity.CENTER_HORIZONTAL;
        preview.addView(sample,samplePosition);
        previewOrder=text("",12,R.color.pb_secondary);
        previewOrder.setGravity(android.view.Gravity.CENTER);
        previewOrder.setSingleLine(true);
        previewOrder.setEllipsize(TextUtils.TruncateAt.END);
        previewOrder.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        preview.addView(previewOrder,-1,-2);
        panel.showSample(preview);
        panel.showControls(options());
        updatePreview();
    }

    private DisplayFieldOptions<Field> options(){
        LinearLayout content=new LinearLayout(host);
        content.setOrientation(LinearLayout.VERTICAL);
        if(grid){
            DisplayChoiceRow.columns(content,thumbnailColumns,count->{thumbnailColumns=count;updatePreview();});
            DisplayChoiceRow.ratios(content,thumbnailRatio,ratio->{thumbnailRatio=ratio;updatePreview();});
            DisplayChoiceRow.spacing(content,thumbnailSpacing(),value->{spacing=value;updatePreview();});
            switchRow(content,"文字叠在缩略图上",R.drawable.ic_display_caption,overlay,value->{overlay=value;updatePreview();});
        }else DisplayChoiceRow.density(content,"列表显示密度",density,value->{density=value;updatePreview();});
        DisplayModePanel.typography(content,fonts.forMode(grid),size->{
            fonts=fonts.withMode(grid,new DisplayFonts.Size(size,fonts.forMode(grid).detail()));
            updatePreview();
        },size->{
            fonts=fonts.withMode(grid,new DisplayFonts.Size(fonts.forMode(grid).title(),size));
            updatePreview();
        });

        switchRow(content,"画册显示视频",R.drawable.ic_display_video,includeVideos,value->includeVideos=value);
        TextView videoScope=text("开启后，遍历结果和系统相册会显示可访问的视频。",13,R.color.pb_secondary);
        content.addView(videoScope,new LinearLayout.LayoutParams(-1,-2));

        DisplayChoiceRow.heading(content,"展示字段",R.drawable.ic_home_list);
        TextView coverage=text("长按右侧手柄拖动排序。所在目录在遍历时显示，缺少数据的字段会隐藏。",13,R.color.pb_secondary);
        coverage.setPadding(0,0,0,UiSpacing.pxFor(host,5));
        content.addView(coverage,new LinearLayout.LayoutParams(-1,-2));
        return new DisplayFieldOptions<>(host,content,fieldOrder,
                field->new DisplayFieldOptions.FieldText(field.label()),
                field->field==Field.NAME?new DisplayFieldOptions.Supplement(Field.EXTENSION.label(),
                        ()->selected.contains(Field.EXTENSION),on->toggleField(Field.EXTENSION,on)):null,
                grid?Field.NAME:null,grid?new DisplayFieldOptions.TitleLines(()->titleLines,lines->{titleLines=lines;updatePreview();}):null,
                selected::contains,this::toggleField,
                order->{fieldOrder=order;updatePreview();},UiSpacing.pxFor(host,DisplayChoiceRow.HORIZONTAL_INSET_DP));
    }

    private void toggleField(Field field,boolean enabled){
        if(enabled)selected.add(field);else selected.remove(field);
        updatePreview();
    }

    private void switchRow(LinearLayout content,String title,int icon,boolean enabled,java.util.function.Consumer<Boolean> change){
        Switch option=new Switch(host);
        option.setText(title);
        option.setTextColor(host.ink(R.color.pb_text));
        option.setTextSize(15);
        option.setMinHeight(dp(48));
        SettingsIcons.action(option,icon);
        option.setChecked(enabled);
        option.setOnCheckedChangeListener((view,on)->change.accept(on));
        content.addView(option,new LinearLayout.LayoutParams(-1,-2));
    }

    private void updatePreview(){
        if(grid)sample.layoutThumbnail(thumbnailColumns,thumbnailRatio,thumbnailSpacing(),overlay);
        else sample.layoutList(density);
        var size=fonts.forMode(grid);
        int titleSize=grid?ExplorerDisplay.thumbnailTextSp(size.title()):density.textSp(size.title());
        int detailSize=grid?ExplorerDisplay.thumbnailTextSp(size.detail()):density.textSp(size.detail());
        sample.bind((index,labels)->{
            Entry entry=SAMPLES.get(index);
            String title=ExplorerRows.fileTitle(entry.name,ExplorerRows.extension(entry),
                    selected.contains(Field.NAME),selected.contains(Field.EXTENSION));
            labels.setTitleSize(titleSize);
            labels.setTitleLines(titleLines);
            labels.setDetailSize(detailSize);
            labels.setTone(grid&&overlay,grid&&overlay);
            labels.setDetailLimit(grid&&overlay?2:Integer.MAX_VALUE);
            labels.bind(fieldOrder,title,field->shownInPreview(field)?metadata.value(field,entry,entry.relativeFolder):"");
        });
        StringJoiner orderedLabels=new StringJoiner(" · ");
        for(Field field:fieldOrder){
            if(field==Field.NAME){
                if(selected.contains(Field.NAME))orderedLabels.add(selected.contains(Field.EXTENSION)?"文件名／扩展名":field.label());
                else if(selected.contains(Field.EXTENSION))orderedLabels.add(Field.EXTENSION.label());
            }else if(shownInPreview(field))orderedLabels.add(field.label());
        }
        previewOrder.setText(orderedLabels.length()==0?"未选择展示字段":orderedLabels.toString());
    }

    private boolean shownInPreview(Field field){return selected.contains(field) && (field!=Field.LOCATION || showLocations);}

    private ThumbnailSpacing thumbnailSpacing(){return spacing==null?ExplorerDisplay.SPACING_DEFAULT:spacing;}

    private static Entry entry(String id,String name,long size,String folder){
        return new Entry(id,name,"image/webp",false,size,sampleTime(12,2),null,null,
                sampleTime(11,29),sampleTime(12,3),sampleTime(12,2))
                .withTaken(sampleTime(11,28)).withRelativeFolder(folder);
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
