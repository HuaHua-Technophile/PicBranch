package dev.picbranch;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import dev.picbranch.ExplorerDisplay.Field;
import dev.picbranch.ExplorerDisplay.FieldLayout;
import dev.picbranch.ExplorerDisplay.FolderMarker;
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
    static String title(){return AppLanguage.text(R.string.pb_explorer_display_title);}
    record Session(AlertDialog dialog,Supplier<Bundle> snapshot){
        Bundle saveIfOpen(){return dialog.isShowing()?snapshot.get():null;}
    }
    private static List<Entry> samples(){return List.of(
            entry("shore",AppLanguage.text(R.string.pb_settings_sample_orbit_coast)+".webp",2400000,AppLanguage.text(R.string.pb_settings_sample_path_orbit_coast)),
            entry("sunset",AppLanguage.text(R.string.pb_settings_sample_namib)+".webp",1800000,AppLanguage.text(R.string.pb_settings_sample_path_namib)),
            entry("tides",AppLanguage.text(R.string.pb_settings_sample_malaspina)+".webp",2160000,AppLanguage.text(R.string.pb_settings_sample_path_malaspina)),
            entry("beach",AppLanguage.text(R.string.pb_settings_sample_atlantic)+".webp",940000,AppLanguage.text(R.string.pb_settings_sample_path_atlantic)));}

    private final List<Entry> samples=samples();
    private final BranchActivity host;
    private final Prefs prefs;
    private final ExplorerDisplay display;
    private final ExplorerMetadata metadata;
    private final boolean showLocations,previewVideoScope,showFolderExample;
    private final Boolean homeSystem;
    private FieldLayout thumbnailFields,detailFields;
    private DisplayModePanel panel;
    private DisplaySample<ExplorerCaption> sample;
    private TextView previewOrder,videoExample;
    private DisplayFonts fonts;
    private int thumbnailColumns,titleLines;
    private ThumbnailRatio thumbnailRatio;
    private DisplayDensity density;
    private ThumbnailSpacing spacing;
    private FolderMarker folderMarker;
    private boolean grid,modeChosen,includeVideos,overlay,shade;

    private ExplorerDisplayOptions(BranchActivity host,boolean showLocations,boolean previewVideoScope,
                                   boolean showFolderExample,Boolean initialGrid,Boolean homeSystem){
        this.host=host;
        this.showLocations=showLocations;
        this.previewVideoScope=previewVideoScope;
        this.showFolderExample=showFolderExample;
        this.homeSystem=homeSystem;
        prefs=new Prefs(host);
        display=new ExplorerDisplay(host);
        metadata=new ExplorerMetadata(host);
        grid=initialGrid==null?"grid".equals(prefs.explorerGrid()):initialGrid;
        thumbnailFields=display.fieldLayout(true);
        detailFields=display.fieldLayout(false);
        fonts=display.fonts();
        thumbnailColumns=display.thumbnailColumns();
        titleLines=display.thumbnailTitleLines();
        thumbnailRatio=display.thumbnailRatio();
        density=display.density();
        spacing=display.savedSpacing();
        folderMarker=display.folderMarker();
        includeVideos=display.includeVideos();
        overlay=display.thumbnailOverlay();shade=display.thumbnailShade();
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

    static Session editHomeFeed(BranchActivity host,boolean system,Runnable onChanged,Bundle state){
        ExplorerDisplayOptions options=new ExplorerDisplayOptions(host,true,false,false,new Prefs(host).homeFeedGrid(system),system);
        if(state!=null)options.restore(state);
        return new Session(options.dialog(onChanged,state),options::save);
    }

    static Session edit(BranchActivity host,boolean showLocations,Runnable onChanged,Boolean initialGrid,Bundle state){
        // The settings page illustrates both folder and traversed media rows.
        return open(new ExplorerDisplayOptions(host,showLocations,showLocations,true,initialGrid,null),onChanged,state);
    }

    static Session edit(BranchActivity host,boolean showLocations,boolean previewVideoScope,Runnable onChanged,Boolean initialGrid,Bundle state){
        return open(new ExplorerDisplayOptions(host,showLocations,previewVideoScope,!previewVideoScope,initialGrid,null),onChanged,state);
    }

    private static Session open(ExplorerDisplayOptions options,Runnable onChanged,Bundle state){
        if(state!=null)options.restore(state);
        return new Session(options.dialog(onChanged,state),options::save);
    }

    private Bundle save(){
        Bundle state=new Bundle();
        state.putBoolean("grid",grid);state.putBoolean("modeChosen",modeChosen);
        saveFields(state,"grid",thumbnailFields);
        saveFields(state,"list",detailFields);
        state.putInt("gridTitle",fonts.thumbnails().title());state.putInt("gridDetail",fonts.thumbnails().detail());
        state.putInt("listTitle",fonts.list().title());state.putInt("listDetail",fonts.list().detail());
        state.putInt("columns",thumbnailColumns);state.putInt("titleLines",titleLines);
        state.putString("ratio",thumbnailRatio.label);state.putString("density",density.name());
        if(spacing!=null)state.putString("spacing",spacing.name());
        if(homeSystem==null)state.putString("folderMarker",folderMarker.name());
        state.putBoolean("videos",includeVideos);state.putBoolean("overlay",overlay);state.putBoolean("shade",shade);
        state.putParcelable("scroll",panel.saveScroll());
        return state;
    }

    private void restore(Bundle state){
        grid=state.getBoolean("grid",grid);modeChosen=state.getBoolean("modeChosen");
        thumbnailFields=restoreFields(state,"gridFields","gridOrder",
                restoreFields(state,"fields","order",thumbnailFields));
        detailFields=restoreFields(state,"listFields","listOrder",
                restoreFields(state,"fields","order",detailFields));
        fonts=new DisplayFonts(new DisplayFonts.Size(state.getInt("gridTitle",fonts.thumbnails().title()),
                state.getInt("gridDetail",fonts.thumbnails().detail())),
                new DisplayFonts.Size(state.getInt("listTitle",fonts.list().title()),state.getInt("listDetail",fonts.list().detail())));
        thumbnailColumns=state.getInt("columns",thumbnailColumns);titleLines=state.getInt("titleLines",titleLines);
        thumbnailRatio=ThumbnailRatio.fromLabel(state.getString("ratio",thumbnailRatio.label));
        density=DisplayDensity.fromName(state.getString("density",density.name()));
        spacing=ThumbnailSpacing.saved(state.getString("spacing"));
        if(homeSystem==null)folderMarker=FolderMarker.fromName(state.getString("folderMarker",folderMarker.name()));
        includeVideos=state.getBoolean("videos",includeVideos);overlay=state.getBoolean("overlay",overlay);shade=state.getBoolean("shade",shade);
    }

    private static void saveFields(Bundle state,String mode,FieldLayout layout){
        state.putStringArray(mode+"Fields",layout.selected().stream().map(Field::name).toArray(String[]::new));
        state.putString(mode+"Order",DisplayFieldOrder.encode(layout.order()));
    }

    private static FieldLayout restoreFields(Bundle state,String fieldsKey,String orderKey,FieldLayout fallback){
        String[] fields=state.getStringArray(fieldsKey);
        String order=state.getString(orderKey);
        if(fields==null && order==null)return fallback;
        var selected=EnumSet.noneOf(Field.class);
        if(fields==null)selected.addAll(fallback.selected());
        else{
            var names=Arrays.asList(fields);
            for(Field field:Field.values())if(names.contains(field.name()))selected.add(field);
        }
        return new FieldLayout(selected,order==null?fallback.order():DisplayFieldOrder.decode(ExplorerDisplay.DEFAULT_FIELD_ORDER,order));
    }

    private AlertDialog dialog(Runnable onChanged,Bundle state){
        panel=new DisplayModePanel(host,grid,next->{grid=next;modeChosen=true;rebuild();});
        rebuild();
        if(state!=null)panel.restoreScroll(state.getParcelable("scroll"));
        AlertDialog dialog=Appearance.dialog(host).setTitle(homeSystem==null?title():AppLanguage.text(R.string.pb_home_all_photos)).setView(panel)
                .setNeutralButton(SettingsDefaults.label(),null)
                .setNegativeButton(AppLanguage.text(R.string.pb_action_cancel),null).setPositiveButton(AppLanguage.text(R.string.pb_action_apply),(d,button)->{
                    boolean previousGrid=homeSystem==null?"grid".equals(prefs.explorerGrid()):prefs.homeFeedGrid(homeSystem);
                    boolean nextGrid=modeChosen?grid:previousGrid;
                    if(nextGrid==previousGrid && thumbnailFields.equals(display.fieldLayout(true))
                            && detailFields.equals(display.fieldLayout(false))
                            && fonts.equals(display.fonts()) && includeVideos==display.includeVideos()
                            && thumbnailColumns==display.thumbnailColumns() && titleLines==display.thumbnailTitleLines()
                            && density==display.density() && thumbnailRatio==display.thumbnailRatio()
                            && overlay==display.thumbnailOverlay() && shade==display.thumbnailShade() && spacing==display.savedSpacing()
                            && (homeSystem!=null || folderMarker==display.folderMarker()))return;
                    display.save(thumbnailFields,detailFields,fonts,includeVideos,thumbnailColumns,density,
                            thumbnailRatio,overlay,spacing,titleLines,homeSystem==null?folderMarker:null,shade);
                    if(homeSystem==null)prefs.setExplorerGrid(nextGrid?"grid":"list");
                    else prefs.setHomeFeedGrid(homeSystem,nextGrid);
                    if(onChanged!=null)onChanged.run();
                }).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            grid=true;modeChosen=true;panel.selectGrid(true);
            thumbnailFields=detailFields=ExplorerDisplay.DEFAULT_FIELD_LAYOUT;
            fonts=DisplayFonts.DEFAULT;
            thumbnailColumns=ExplorerDisplay.COLUMNS_DEFAULT;density=DisplayDensity.STANDARD;
            titleLines=ThumbnailTitle.DEFAULT_LINES;
            thumbnailRatio=ThumbnailRatio.SQUARE;
            spacing=null;
            if(homeSystem==null){
                includeVideos=ExplorerDisplay.VIDEOS_DEFAULT;
                folderMarker=FolderMarker.ICON;
            }
            overlay=ExplorerDisplay.OVERLAY_DEFAULT;shade=Prefs.THUMBNAIL_SHADE_DEFAULT;
            rebuild();
            Toast.makeText(host,AppLanguage.text(R.string.pb_explorer_reset_draft),Toast.LENGTH_SHORT).show();
        });
        Appearance.styleDisplayDialog(host,dialog);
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
        videoExample=text(AppLanguage.text(R.string.pb_visual_video_example),12,R.color.pb_secondary);
        videoExample.setId(R.id.pb_visual_video_example);
        videoExample.setGravity(Gravity.CENTER);
        videoExample.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        preview.addView(videoExample,-1,-2);
        panel.showSample(preview);
        panel.showControls(options());
        updatePreview();
    }

    private DisplayFieldOptions<Field> options(){
        LinearLayout content=new LinearLayout(host);
        content.setOrientation(LinearLayout.VERTICAL);
        if(homeSystem==null && showFolderExample){
            FolderMarker[] markers=FolderMarker.values();
            String[] labels=Arrays.stream(markers).map(FolderMarker::label).toArray(String[]::new);
            InlineChoice.addSegmentedStrip(content,AppLanguage.text(R.string.pb_explorer_folder_marker),labels,folderMarker.ordinal(),
                    markerIcons(),selected->{folderMarker=markers[selected];updatePreview();});
        }
        if(grid){
            DisplayChoiceRow.columns(content,thumbnailColumns,count->{thumbnailColumns=count;updatePreview();});
            DisplayChoiceRow.ratios(content,thumbnailRatio,ratio->{thumbnailRatio=ratio;updatePreview();});
            DisplayChoiceRow.spacing(content,thumbnailSpacing(),value->{spacing=value;updatePreview();});
            thumbnailTextOptions(content);
        }else DisplayChoiceRow.density(content,AppLanguage.text(R.string.pb_settings_list_density),density,value->{density=value;updatePreview();});
        DisplayModePanel.typography(content,fonts.forMode(grid),size->{
            fonts=fonts.withMode(grid,new DisplayFonts.Size(size,fonts.forMode(grid).detail()));
            updatePreview();
        },size->{
            fonts=fonts.withMode(grid,new DisplayFonts.Size(fonts.forMode(grid).title(),size));
            updatePreview();
        });

        if(homeSystem==null){
            switchRow(content,AppLanguage.text(R.string.pb_settings_include_videos),R.drawable.ic_display_video,includeVideos,value->{
                includeVideos=value;
                updatePreview();
            });
            TextView videoScope=text(AppLanguage.text(R.string.pb_explorer_include_videos_help),13,R.color.pb_secondary);
            content.addView(videoScope,new LinearLayout.LayoutParams(-1,-2));
        }

        DisplayChoiceRow.panelHeading(content,AppLanguage.text(R.string.pb_settings_explorer_fields),R.drawable.ic_home_list);
        TextView coverage=text(AppLanguage.text(R.string.pb_explorer_fields_help),13,R.color.pb_secondary);
        coverage.setPadding(0,0,0,UiSpacing.pxFor(host,3));
        content.addView(coverage,new LinearLayout.LayoutParams(-1,-2));
        return new DisplayFieldOptions<>(host,content,fields().order(),
                field->new DisplayFieldOptions.FieldText(field.label()),
                field->field==Field.NAME?new DisplayFieldOptions.Supplement(Field.EXTENSION.label(),
                        ()->fields().selected().contains(Field.EXTENSION),on->toggleField(Field.EXTENSION,on)):null,
                grid?Field.NAME:null,grid?new DisplayFieldOptions.TitleLines(()->titleLines,lines->{titleLines=lines;updatePreview();}):null,
                field->fields().selected().contains(field),this::toggleField,
                order->{editFields(new FieldLayout(fields().selected(),order));updatePreview();},
                UiSpacing.pxFor(host,DisplayChoiceRow.HORIZONTAL_INSET_DP));
    }

    private void thumbnailTextOptions(LinearLayout content){
        Switch placement=SettingsSwitch.row(host,AppLanguage.text(R.string.pb_settings_thumbnail_overlay),R.drawable.ic_display_caption);
        placement.setChecked(overlay);
        var backing=DisplayFieldOptions.shadeCheck(host,shade);
        backing.setOnCheckedChangeListener((button,value)->{shade=value;updatePreview();});
        backing.setVisibility(overlay?View.VISIBLE:View.GONE);
        placement.setOnCheckedChangeListener((button,value)->{
            overlay=value;
            backing.setVisibility(value?View.VISIBLE:View.GONE);
            updatePreview();
        });
        SettingsSwitch.addPair(content,placement,backing);
        Button global=new Button(host,null,android.R.attr.borderlessButtonStyle);
        global.setText(AppLanguage.text(R.string.pb_settings_open_global_text_effect));
        global.setTextColor(host.ink(R.color.pb_accent));
        global.setTextSize(15);
        global.setAllCaps(false);
        global.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        global.setMinHeight(dp(48));
        SettingsIcons.action(global,R.drawable.ic_display_caption);
        global.setOnClickListener(v->SettingsActivity.openTextEffect(host));
        content.addView(global,-1,-2);
    }

    private void toggleField(Field field,boolean enabled){
        var selected=EnumSet.noneOf(Field.class);
        selected.addAll(fields().selected());
        if(enabled)selected.add(field);else selected.remove(field);
        editFields(new FieldLayout(selected,fields().order()));
        updatePreview();
    }

    private FieldLayout fields(){return grid?thumbnailFields:detailFields;}

    private void editFields(FieldLayout layout){
        if(grid)thumbnailFields=layout;
        else detailFields=layout;
    }

    private void switchRow(LinearLayout content,String title,int icon,boolean enabled,java.util.function.Consumer<Boolean> change){
        Switch option=SettingsSwitch.row(host,title,icon);
        option.setChecked(enabled);
        option.setOnCheckedChangeListener((view,on)->change.accept(on));
        content.addView(option,new LinearLayout.LayoutParams(-1,-2));
    }

    private void updatePreview(){
        if(grid)sample.layoutThumbnail(thumbnailColumns,thumbnailRatio,thumbnailSpacing(),overlay);
        else sample.layoutList(density);
        boolean videoVisible=previewVideoScope && includeVideos;
        int folderIndex=grid || previewVideoScope?1:0;
        Entry folder=showFolderExample?folderSample(samples.get(folderIndex)):null;
        Entry video=videoVisible?videoSample(samples.get(0)):null;
        videoExample.setVisibility(videoVisible?View.VISIBLE:View.GONE);
        var size=fonts.forMode(grid);
        FieldLayout layout=fields();
        var selected=layout.selected();
        int titleSize=grid?ExplorerDisplay.thumbnailTextSp(size.title()):density.textSp(size.title());
        int detailSize=grid?ExplorerDisplay.thumbnailTextSp(size.detail()):density.textSp(size.detail());
        sample.bind((index,labels)->{
            boolean videoTile=video!=null && index==0;
            boolean folderTile=folder!=null && index==folderIndex;
            sample.markFolder(index,folderTile?folderMarker:null);
            sample.markVideo(index,videoTile);
            Entry entry=videoTile?video:folderTile?folder:samples.get(index);
            String title=ExplorerRows.fileTitle(entry.name,ExplorerRows.extension(entry),
                    selected.contains(Field.NAME),selected.contains(Field.EXTENSION));
            labels.setTitleSize(titleSize);
            labels.setTitleLines(titleLines);
            labels.setDetailSize(detailSize);
            labels.setTone(grid&&overlay,grid&&overlay);
            labels.setShaded(grid && overlay && shade);
            labels.setDetailLimit(grid&&overlay?2:Integer.MAX_VALUE);
            labels.bind(layout.order(),title,field->shownInPreview(field)
                    ?metadata.label(field,entry,entry.relativeFolder,grid):ExplorerMetadata.Label.plain(""));
        });
        StringJoiner orderedLabels=new StringJoiner(" · ");
        for(Field field:layout.order()){
            if(field==Field.NAME){
                if(selected.contains(Field.NAME))orderedLabels.add(selected.contains(Field.EXTENSION)?AppLanguage.text(R.string.pb_explorer_name_and_extension):field.label());
                else if(selected.contains(Field.EXTENSION))orderedLabels.add(Field.EXTENSION.label());
            }else if(shownInPreview(field))orderedLabels.add(field.label());
        }
        previewOrder.setText(orderedLabels.length()==0?AppLanguage.text(R.string.pb_explorer_no_fields):orderedLabels.toString());
    }

    private boolean shownInPreview(Field field){return fields().selected().contains(field) && (field!=Field.LOCATION || showLocations);}

    private ThumbnailSpacing thumbnailSpacing(){return spacing==null?ExplorerDisplay.SPACING_DEFAULT:spacing;}

    private static Entry folderSample(Entry sample){
        String name=ExplorerRows.fileTitle(sample.name,ExplorerRows.extension(sample),true,false);
        return new Entry(sample.id,name,"",true,sample.size,sample.modified).withRelativeFolder(sample.relativeFolder);
    }

    private static Entry videoSample(Entry sample){
        String stem=ExplorerRows.fileTitle(sample.name,ExplorerRows.extension(sample),true,false);
        return new Entry(sample.id,stem+".mp4","video/mp4",false,sample.size,sample.modified)
                .withRelativeFolder(sample.relativeFolder);
    }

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

    /** One vector per marker, in {@link FolderMarker} order: the folder glyph and the letter A. */
    private static int[] markerIcons(){
        int[] icons=new int[FolderMarker.values().length];
        icons[FolderMarker.ICON.ordinal()]=R.drawable.ic_explorer_folder;
        icons[FolderMarker.TEXT.ordinal()]=R.drawable.ic_text_outline;
        return icons;
    }

    private int dp(int size){return Math.round(size*host.getResources().getDisplayMetrics().density);}
}
