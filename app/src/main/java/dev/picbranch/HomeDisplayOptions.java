package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import dev.picbranch.Prefs.HomeField;
import dev.picbranch.render.BackgroundChoices;
import java.util.Date;
import java.util.EnumMap;
import java.util.List;

final class HomeDisplayOptions {
    private static List<LibraryShelf.Album> sampleAlbums(){return List.of(
            new LibraryShelf.Album("preview",text(R.string.pb_settings_sample_orbit_coast),text(R.string.pb_settings_sample_path_orbit_coast),12,null,0),
            new LibraryShelf.Album("shore",text(R.string.pb_settings_sample_namib),text(R.string.pb_settings_sample_path_namib),8,null,0),
            new LibraryShelf.Album("tides",text(R.string.pb_settings_sample_malaspina),text(R.string.pb_settings_sample_path_malaspina),18,null,0),
            new LibraryShelf.Album("beach",text(R.string.pb_settings_sample_atlantic),text(R.string.pb_settings_sample_path_atlantic),6,null,0));}
    private static final ReadingProgress.Mark SAMPLE_PROGRESS=new ReadingProgress.Mark("preview",4,12,null,false);
    private final List<LibraryShelf.Album> demoAlbums=sampleAlbums();
    private final Activity host;
    private final Prefs prefs;
    private final Runnable changed;
    private final boolean customPreview;
    private DisplayModePanel panel;
    private DisplaySample<SampleLabels> sample;
    private boolean grid;

    private HomeDisplayOptions(Activity host,Prefs prefs,boolean customPreview,Runnable changed,Boolean initialGrid){
        this.host=host;this.prefs=prefs;this.changed=changed;
        this.customPreview=customPreview;
        grid=initialGrid==null?"albums".equals(prefs.home()):initialGrid;
    }

    static AlertDialog show(Activity host,Prefs prefs,Runnable changed){
        return show(host,prefs,true,changed);
    }

    static AlertDialog show(Activity host,Prefs prefs,boolean customPreview,Runnable changed){
        return show(host,prefs,customPreview,changed,null);
    }

    static AlertDialog show(Activity host,Prefs prefs,boolean customPreview,Runnable changed,Boolean initialGrid){
        return new HomeDisplayOptions(host,prefs,customPreview,changed,initialGrid).dialog();
    }

    private AlertDialog dialog(){
        panel=new DisplayModePanel(host,grid,next->{
            grid=next;
            prefs.setHome(grid?"albums":"directories");
            rebuild();
            changed.run();
        });
        rebuild();
        AlertDialog dialog=Appearance.dialog(host).setTitle(text(R.string.pb_settings_home_display)).setView(panel)
                .setNeutralButton(SettingsDefaults.label(),null).setPositiveButton(text(R.string.pb_action_done),null).show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->{
            prefs.resetHomeDisplay();
            grid="albums".equals(prefs.home());
            panel.selectGrid(grid);
            rebuild();
            changed.run();
        });
        Appearance.styleDisplayDialog(host,dialog);
        return dialog;
    }

    private void rebuild(){
        sample=new DisplaySample<>(host,grid,panel.compact(),true,index->new SampleLabels());
        panel.showSample(sample);
        panel.showControls(options());
        refreshSample();
    }

    private HomeFieldOptions options(){
        LinearLayout body=new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        if(grid){
            DisplayChoiceRow.columns(body,prefs.homeColumns(),count->{prefs.setHomeColumns(count);update();});
            DisplayChoiceRow.ratios(body,prefs.homeShape(),ratio->{prefs.setHomeShape(ratio);update();});
            DisplayChoiceRow.spacing(body,prefs.homeThumbnailSpacing(),value->{prefs.setHomeThumbnailSpacing(value);update();});
            DisplayChoiceRow.panelHeading(body,text(R.string.pb_settings_cover_fit),R.drawable.ic_home_photos);
            BackgroundChoices fill=new BackgroundChoices(host,text(R.string.pb_settings_cover_fill),prefs::homeBackdrop,prefs::setHomeBackdrop,
                    prefs::homeBackdropColor,prefs::setHomeBackdropColor,App.get(host).homeBackground()::show,this::update);
            fill.setVisibility(prefs.homeCrop()?View.GONE:View.VISIBLE);
            DisplayChoiceRow.addPanelPreviews(body,new String[]{text(R.string.pb_settings_cover_crop_long),text(R.string.pb_settings_cover_fit_inside_long)},prefs.homeCrop()?0:1,
                    i->DisplayChoiceRow.photoFit(host,i==0),i->{
                        prefs.setHomeCrop(i==0);
                        fill.setVisibility(i==0?View.GONE:View.VISIBLE);
                        update();
                    });
            body.addView(fill,-1,-2);
            var shade=SettingsSwitch.row(host,text(R.string.pb_settings_thumbnail_shade),R.drawable.ic_display_caption);
            shade.setChecked(prefs.homeShade());
            shade.setOnCheckedChangeListener((button,enabled)->{prefs.setHomeShade(enabled);update();});
            body.addView(shade,-1,-2);
        }else DisplayChoiceRow.density(body,text(R.string.pb_settings_list_density),prefs.homeDensity(),density->{prefs.setHomeDensity(density);update();});

        DisplayModePanel.typography(body,prefs.homeFonts().forMode(grid),size->{
            prefs.setHomeFonts(grid,new DisplayFonts.Size(size,prefs.homeFonts().forMode(grid).detail()));
            update();
        },size->{
            prefs.setHomeFonts(grid,new DisplayFonts.Size(prefs.homeFonts().forMode(grid).title(),size));
            update();
        });
        DisplayChoiceRow.panelHeading(body,text(R.string.pb_settings_album_fields),R.drawable.ic_home_list);
        TextView hint=labelView(text(R.string.pb_settings_reorder_hint),R.color.pb_secondary);
        hint.setTextSize(12);
        body.addView(hint);
        return new HomeFieldOptions(host,body,prefs,grid,this::update,UiSpacing.pxFor(host,DisplayChoiceRow.HORIZONTAL_INSET_DP));
    }

    private void update(){
        refreshSample();
        changed.run();
    }

    private void refreshSample(){
        DisplayDensity density=prefs.homeDensity();
        int columns=prefs.homeColumns();
        if(grid){
            sample.layoutThumbnail(columns,prefs.homeShape(),prefs.homeThumbnailSpacing(),true);
            sample.cover(prefs.homeCrop(),prefs.homeBackdrop(),prefs.homeBackdropColor());
        }else sample.layoutList(density);
        DisplayFonts.Size fonts=prefs.homeFonts().forMode(grid);
        int nameSize=DisplayTextSize.NAME.homeSp(fonts.title(),density,grid,columns);
        int detailSize=DisplayTextSize.DETAIL.homeSp(fonts.detail(),density,grid,columns);
        List<HomeField> order=HomeFieldOptions.visibleOrder(prefs,grid);
        sample.bind((index,labels)->labels.bind(index,order,nameSize,detailSize));
    }

    private final class SampleLabels extends ThumbnailCaption {
        private final EnumMap<HomeField,TextView> fields=new EnumMap<>(HomeField.class);

        SampleLabels(){super(HomeDisplayOptions.this.host);}

        void bind(int sampleIndex,List<HomeField> order,int nameSize,int detailSize){
            setShaded(grid && prefs.homeShade());
            int position=0;
            for(HomeField field:order){
                String value=sampleText(field,sampleIndex);
                if(value==null)continue;
                TextView label=fields.computeIfAbsent(field,this::newLabel);
                if(indexOfChild(label)!=position){
                    if(label.getParent()==this)removeView(label);
                    addView(label,position,new LinearLayout.LayoutParams(-1,-2));
                    UiFonts.styleInserted(label);
                }
                if(label instanceof ThumbnailTitle name)name.setTitleLines(prefs.homeThumbnailTitleLines());
                label.setTextSize(field==HomeField.NAME?nameSize:detailSize);
                if(!TextUtils.equals(value,label.getText()))label.setText(value);
                position++;
            }
            if(position<getChildCount())removeViews(position,getChildCount()-position);
        }

        private TextView newLabel(HomeField field){
            boolean title=field==HomeField.NAME;
            TextView label;
            if(grid){
                EffectText photo=title?new ThumbnailTitle(host):new EffectText(host);
                photo.setTextColor(android.graphics.Color.WHITE);
                photo.setEffectSurface(EffectText.Surface.PHOTO);
                label=photo;
            }else{
                EffectText detail=new EffectText(host);
                detail.setTextColor(Appearance.color(host,title?R.color.pb_text:R.color.pb_secondary));
                detail.setEffectSurface(EffectText.Surface.WALLPAPER);
                label=detail;
            }
            if(!(label instanceof ThumbnailTitle)){
                label.setMaxLines(1);
                label.setEllipsize(field==HomeField.LOCATION?TextUtils.TruncateAt.MIDDLE:TextUtils.TruncateAt.END);
            }
            if(title)label.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
            return label;
        }
    }

    private String sampleText(HomeField field,int index){
        if((field!=HomeField.COUNT && !prefs.homeShows(field,grid)) || (field==HomeField.SOURCE && !customPreview))return null;
        LibraryShelf.Album album=demoAlbums.get(index);
        return switch(field){
            case NAME -> album.title();
            case COUNT -> album.countOrProgressLabel(prefs.homeShows(HomeField.COUNT,grid),prefs.homeShowLast(grid),
                    index==0?SAMPLE_PROGRESS:null);
            case LOCATION -> album.location;
            case SOURCE -> text(R.string.pb_settings_local_folder);
            case RECENT -> text(R.string.pb_settings_sample_latest,DisplayDates.date(host).format(new Date(1796119200000L)));
            case MODIFIED -> text(R.string.pb_settings_sample_modified,DisplayDates.date(host).format(new Date(1796205600000L)));
        };
    }

    private TextView labelView(String value,int color){
        TextView label=new TextView(host);
        label.setText(value);label.setTextColor(Appearance.color(host,color));
        return label;
    }

}
