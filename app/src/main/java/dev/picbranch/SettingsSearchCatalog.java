package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import dev.picbranch.render.RenderChoices;
import dev.picbranch.ui.ReaderTapLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** Destinations in settings panels, using the same ranking rules as their top-level controls. */
final class SettingsSearchCatalog {
    enum Panel {
        HOME(R.string.pb_settings_home_display,R.string.pb_settings_browsing,R.string.pb_settings_alias_home),
        EXPLORER(R.string.pb_explorer_display_title,R.string.pb_settings_browsing,R.string.pb_settings_alias_explorer),
        READER(R.string.pb_settings_reader_title,R.string.pb_settings_viewer,R.string.pb_settings_alias_reader),
        RENDER(R.string.pb_settings_quality_and_background,R.string.pb_settings_viewer,R.string.pb_settings_alias_render_quality),
        ADJUSTMENTS(R.string.pb_settings_image_adjustments,R.string.pb_settings_viewer,R.string.pb_settings_alias_adjustments);

        private final int titleId,sectionId,aliasesId;

        Panel(int titleId,int sectionId,int aliasesId){
            this.titleId=titleId;this.sectionId=sectionId;this.aliasesId=aliasesId;
        }

        String title(){return text(titleId);}
        String section(){return text(sectionId);}
        String aliases(){return text(aliasesId);}
    }

    enum Mode { CURRENT, GRID, LIST }

    record Entry(Panel panel,int titleId,int anchorId,int fallbackId,Mode mode,String keywords,String condition,int groupId) {
        Entry(Panel panel,int titleId,int anchorId,int fallbackId,Mode mode,String keywords,String condition){
            this(panel,titleId,anchorId,fallbackId,mode,keywords,condition,0);
        }

        String key(){return panel.name()+"/"+titleId;}
        String title(){return text(titleId);}
        String anchor(){return anchorId==0?null:text(anchorId);}
        String fallback(){return fallbackId==0?null:text(fallbackId);}
        String group(){return groupId==0?null:text(groupId);}
        boolean panelLink(){return anchorId==0;}
        RenderChoices directChoice(){return panel==Panel.RENDER?RenderChoices.byTitleId(titleId):null;}
    }

    private record Hit(Entry entry,int score) {}
    private static final int GRID_TERMS=R.string.pb_settings_grid_terms;
    private static final int LIST_TERMS=R.string.pb_settings_list_terms;
    private static final int LIST_DENSITY=R.string.pb_settings_list_density;
    private static final int COVER_FIT=R.string.pb_settings_cover_fit;
    private static final int COVER_FILL=R.string.pb_settings_cover_fill;
    private static final int HOME_FIELDS=R.string.pb_settings_album_fields;
    private static final int EXPLORER_FIELDS=R.string.pb_settings_explorer_fields;
    private static final int CUSTOM_COLOR=R.string.pb_settings_custom_color;
    static final int RENDER_COLOR_CONDITION=R.string.pb_settings_requires_render_custom_color;
    private static final int RESET=R.string.pb_action_reset;
    private final List<Entry> entries=entries();

    SettingsSearchCatalog(){}

    List<Entry> all(){return entries;}

    List<Entry> results(SearchQuery search){
        SearchQuery query=search.forSettings();
        if(query.isEmpty())return List.of();
        List<Hit> matches=new ArrayList<>();
        for(Entry entry:entries){
            int rank=score(query,entry);
            if(rank>=0)matches.add(new Hit(entry,rank));
        }
        matches.sort(Comparator.comparingInt(Hit::score).reversed());
        return matches.stream().map(Hit::entry).collect(Collectors.toList());
    }

    static int score(SearchQuery search,String title,String keywords,String path){
        SearchQuery query=search.forSettings();
        if(query.isEmpty() || !query.matches(title,keywords,path))return -1;
        int rank=query.titleRank(title);
        if(rank>0)return rank;
        return query.matches(title,keywords)?200:100;
    }

    static int score(SearchQuery search,Entry entry){
        SearchQuery query=search.forSettings();
        Panel panel=entry.panel();
        boolean display=displayPanel(panel);
        Mode wanted=requestedMode(query);
        if(display && wanted!=Mode.CURRENT && entry.mode()!=Mode.CURRENT && entry.mode()!=wanted)return -1;
        String modes=display?terms(entry.mode()):"";
        String context=panel.section()+" "+panel.title()+" "+panel.aliases()+" "+modes;
        if(entry.panelLink()){
            String panelTerms=display?panel.aliases()+" "+compactModes(panel):panel.aliases();
            return score(query,entry.title(),panelTerms,context);
        }

        // A query for a panel, mode or group can land on its entrance.
        if(query.matches(context) || display && query.matches(compactModes(panel)))return -1;
        String path=entry.group()==null?context:context+" "+entry.group();
        if(entry.group()!=null && query.matches(path))return -1;
        // The same adjustment controls also appear at the end of the rendering dialog.
        if(panel==Panel.ADJUSTMENTS && entry.titleId()!=RESET){
            String renderContext=Panel.RENDER.title()+" "+Panel.RENDER.aliases();
            if(query.matches(renderContext))return -1;
            path+=" "+renderContext;
        }
        // Reader shortcuts share controls with the full settings pages. Compound searches may
        // include the reader's shortcut name alongside the control's label.
        if(panel==Panel.READER && entry.groupId()!=0){
            int id=entry.titleId();
            if(id==R.string.pb_settings_default_zoom)path+=" "+text(R.string.pb_reader_effects);
            else if(entry.groupId()==R.string.pb_settings_immersive_caption || id==R.string.pb_settings_keep_screen_on
                    || id==R.string.pb_settings_bottom_filmstrip || id==R.string.pb_settings_page_progress
                    || id==R.string.pb_immersive_film || id==R.string.pb_landscape_turn)
                path+=" "+text(R.string.pb_reader_screen);
            else if(entry.groupId()==R.string.pb_settings_touch || entry.groupId()==R.string.pb_settings_page_and_display)
                path+=" "+text(R.string.pb_reader_navigation);
        }
        if(panel==Panel.RENDER && entry.groupId()==R.string.pb_settings_initial_zoom)
            path+=" "+text(R.string.pb_reader_effects);
        if(entry.groupId()!=0 && query.matches(path))return -1;
        return score(query,entry.title(),entry.keywords(),path);
    }

    Entry byKey(String key){
        for(Entry entry:entries)if(entry.key().equals(key))return entry;
        return null;
    }

    static Mode modeFor(Entry entry,SearchQuery query){
        return displayPanel(entry.panel()) && entry.mode()==Mode.CURRENT?requestedMode(query):entry.mode();
    }

    private static Mode requestedMode(SearchQuery query){
        boolean grid=containsMode(query,GRID_TERMS);
        boolean list=containsMode(query,LIST_TERMS);
        return grid==list?Mode.CURRENT:grid?Mode.GRID:Mode.LIST;
    }

    private static boolean containsMode(SearchQuery query,int termsId){
        return Arrays.stream(text(termsId).split(" +")).anyMatch(query::contains);
    }

    private static boolean displayPanel(Panel panel){return panel==Panel.HOME || panel==Panel.EXPLORER;}

    private static String compactModes(Panel panel){
        String prefix=panel==Panel.HOME?text(R.string.pb_settings_home):text(R.string.pb_settings_file_browser);
        // Chinese also accepts a concatenated panel and mode label.
        if(!"zh".equals(AppLanguage.locale().getLanguage()))return prefix+" "+terms(Mode.CURRENT);
        List<String> prefixes=new ArrayList<>(List.of(prefix,panel.title()));
        prefixes.addAll(Arrays.asList(panel.aliases().split(" +")));
        List<String> modes=List.of(text(R.string.pb_settings_grid),text(R.string.pb_settings_thumbnails),
                text(R.string.pb_settings_list),text(R.string.pb_settings_details));
        return prefixes.stream().flatMap(name->modes.stream().map(mode->name+mode)).collect(Collectors.joining(" "));
    }

    private static String terms(Mode mode){
        return switch(mode){
            case GRID -> text(GRID_TERMS);
            case LIST -> text(LIST_TERMS);
            case CURRENT -> text(GRID_TERMS)+" "+text(LIST_TERMS);
        };
    }

    private static List<Entry> entries(){
        List<Entry> rows=new ArrayList<>();
        addHome(new Directory(rows,Panel.HOME));
        addExplorer(new Directory(rows,Panel.EXPLORER));
        addReader(new Directory(rows,Panel.READER));
        addRendering(new Directory(rows,Panel.RENDER));
        addAdjustments(new Directory(rows,Panel.ADJUSTMENTS));
        return List.copyOf(rows);
    }

    private static void addDisplayOptions(Directory d){
        d.setting(DisplayChoiceRow.GRID_COLUMNS,Mode.GRID,text(R.string.pb_settings_alias_grid_columns));
        String ratios=Arrays.stream(ThumbnailRatio.values()).map(r->r.label).collect(Collectors.joining(" "));
        d.setting(DisplayChoiceRow.GRID_RATIO,Mode.GRID,text(R.string.pb_settings_alias_thumbnail_ratio)+" "+ratios);
        String spacing=Arrays.stream(ThumbnailSpacing.values()).map(ThumbnailSpacing::label).collect(Collectors.joining(" "));
        d.setting(DisplayChoiceRow.GRID_SPACING,Mode.GRID,text(R.string.pb_settings_alias_thumbnail_spacing)+" "+spacing);
        String densities=Arrays.stream(DisplayDensity.values()).map(DisplayDensity::label).collect(Collectors.joining(" "));
        d.setting(LIST_DENSITY,Mode.LIST,text(R.string.pb_settings_alias_list_density)+" "+densities);
        boolean home=d.panel==Panel.HOME;
        String fonts=text(R.string.pb_settings_alias_font_general)+" "+
                (home?text(R.string.pb_settings_alias_home_font_size):
                        text(R.string.pb_settings_alias_explorer_font_size));
        String names=home?text(R.string.pb_settings_alias_album_title_size):text(R.string.pb_settings_alias_file_title_size);
        d.setting(DisplayTextSize.NAME.labelId,text(R.string.pb_settings_alias_title_font_size)+" "+names+" "+fonts+" 12 sp 14 sp 15 sp 18 sp 22 sp");
        d.setting(DisplayTextSize.DETAIL.labelId,text(R.string.pb_settings_alias_detail_text)+" "+fonts+" 10 sp 11 sp 12 sp 15 sp 18 sp");
    }

    private static void addHome(Directory d){
        addDisplayOptions(d);
        d.setting(R.string.pb_settings_thumbnail_shade,Mode.GRID,text(R.string.pb_settings_alias_thumbnail_overlay));
        d.setting(COVER_FIT,Mode.GRID,text(R.string.pb_settings_alias_cover_fit));
        d.item(COVER_FILL,COVER_FILL,COVER_FIT,Mode.GRID,text(R.string.pb_settings_alias_cover_fill),
                text(R.string.pb_settings_cover_fill_available));
        d.item(CUSTOM_COLOR,CUSTOM_COLOR,COVER_FIT,Mode.GRID,text(R.string.pb_settings_alias_rgb_code),
                text(R.string.pb_settings_requires_cover_custom));
        d.section(HOME_FIELDS,text(R.string.pb_settings_alias_fields));
        d.item(DisplayFieldOptions.TITLE_LINES_LABEL,DisplayFieldOptions.TITLE_LINES_LABEL,HOME_FIELDS,Mode.GRID,
                text(R.string.pb_settings_alias_album_title_lines),null);
        for(Prefs.HomeField field:Prefs.HomeField.values()){
            int anchor=field==Prefs.HomeField.SOURCE?R.string.pb_settings_custom_album_source:field.labelId;
            String aliases=switch(field){
                case COUNT -> text(R.string.pb_settings_alias_image_count);
                case NAME -> text(R.string.pb_settings_alias_album_name);
                case LOCATION -> text(R.string.pb_settings_alias_location);
                default -> "";
            };
            d.item(field.labelId,anchor,HOME_FIELDS,field.listOnly?Mode.LIST:Mode.CURRENT,aliases,null);
        }
        d.item(R.string.pb_settings_show_reading_progress,R.string.pb_settings_show_reading_progress,HOME_FIELDS,Mode.CURRENT,
                text(R.string.pb_settings_alias_reading_progress),text(R.string.pb_settings_requires_image_count));
        d.reset();
    }

    private static void addExplorer(Directory d){
        addDisplayOptions(d);
        String markers=Arrays.stream(ExplorerDisplay.FolderMarker.values()).map(ExplorerDisplay.FolderMarker::label)
                .collect(Collectors.joining(" "));
        d.setting(R.string.pb_explorer_folder_marker,text(R.string.pb_file_kind_folder)+" "+markers);
        d.setting(R.string.pb_settings_thumbnail_overlay,Mode.GRID,text(R.string.pb_settings_alias_thumbnail_overlay));
        d.item(R.string.pb_settings_thumbnail_shade,R.string.pb_settings_thumbnail_shade,R.string.pb_settings_thumbnail_overlay,
                Mode.GRID,text(R.string.pb_settings_alias_thumbnail_overlay),null);
        d.setting(R.string.pb_settings_include_videos,text(R.string.pb_settings_alias_include_videos));
        d.section(EXPLORER_FIELDS,text(R.string.pb_settings_alias_fields));
        d.item(DisplayFieldOptions.TITLE_LINES_LABEL,DisplayFieldOptions.TITLE_LINES_LABEL,EXPLORER_FIELDS,Mode.GRID,
                text(R.string.pb_settings_alias_file_title_lines),null);
        for(ExplorerDisplay.Field field:ExplorerDisplay.Field.values()){
            d.item(field.labelId(),field.labelId(),EXPLORER_FIELDS,Mode.CURRENT,
                    field==ExplorerDisplay.Field.EXTENSION?text(R.string.pb_settings_alias_extension):"",null);
        }
        d.reset();
    }

    private static void addReader(Directory d){
        d.section(R.string.pb_settings_page_and_display,text(R.string.pb_settings_alias_paging)+" "+text(R.string.pb_reader_navigation));
        d.setting(R.string.pb_settings_default_zoom,String.join(" ",DefaultZoomChoice.labels()));
        d.setting(R.string.pb_settings_keep_screen_on,text(R.string.pb_settings_alias_keep_screen_on));
        d.setting(R.string.pb_settings_bottom_filmstrip,text(R.string.pb_settings_alias_filmstrip));
        d.setting(R.string.pb_settings_page_progress,text(R.string.pb_settings_alias_page_progress));
        d.setting(R.string.pb_immersive_film,text(R.string.pb_settings_alias_filmstrip));
        d.setting(R.string.pb_landscape_turn,text(R.string.pb_reader_turn_left)+" "+text(R.string.pb_reader_turn_right));
        d.setting(R.string.pb_settings_reading_layout,text(R.string.pb_settings_alias_reading_layout));
        d.setting(R.string.pb_settings_boundary_action,text(R.string.pb_settings_alias_boundary));
        d.item(R.string.pb_settings_page_transition,R.string.pb_settings_page_transition,R.string.pb_settings_reading_layout,
                Mode.CURRENT,text(R.string.pb_settings_alias_transition),text(R.string.pb_settings_requires_paged));
        // Searches for the retired back-navigation options still reach the shuffle switch.
        d.setting(R.string.pb_settings_shuffle_pages,String.join(" ",text(R.string.pb_settings_alias_shuffle),
                text(R.string.pb_settings_alias_shuffle_back),text(R.string.pb_settings_shuffle_back),
                text(R.string.pb_settings_shuffle_draw_again),text(R.string.pb_settings_shuffle_history)));
        d.section(R.string.pb_settings_touch,text(R.string.pb_settings_alias_touch));
        String gestures=String.join(" ",text(R.string.pb_settings_alias_gestures),String.join(" ",ReaderTapLayout.labels()),
                text(R.string.tap_previous_random),text(R.string.tap_next_random));
        d.setting(R.string.pb_settings_single_tap_regions,text(R.string.pb_settings_alias_single_tap)+" "+
                text(R.string.pb_settings_tap_sides_shortcut)+" "+gestures);
        d.setting(R.string.pb_settings_double_tap,text(R.string.pb_settings_alias_double_tap)+" "+gestures);
        d.section(R.string.pb_settings_slideshow,text(R.string.pb_settings_alias_autoplay));
        d.setting(R.string.pb_settings_seconds_per_picture,text(R.string.pb_settings_alias_slideshow_delay));
        d.setting(R.string.pb_settings_loop_slideshow,text(R.string.pb_settings_alias_slideshow_loop));
        d.setting(R.string.pb_settings_slide_progress,text(R.string.pb_settings_alias_slideshow_progress));
        d.setting(R.string.pb_settings_shuffle_slideshow,text(R.string.pb_settings_alias_slideshow_shuffle));
        d.section(R.string.pb_settings_immersive_caption,text(R.string.pb_settings_alias_caption_overlay)+" "+text(R.string.pb_reader_screen));
        d.setting(R.string.pb_settings_show_immersive_info,text(R.string.pb_settings_alias_picture_details));
        d.setting(R.string.pb_settings_info_template,text(R.string.pb_settings_alias_template_format));
        d.setting(R.string.pb_settings_folder_separator,text(R.string.pb_settings_alias_separator));
        d.setting(R.string.pb_settings_custom_template,text(R.string.pb_settings_alias_custom_template));
        d.reset();
    }

    private static void addRendering(Directory d){
        d.setting(R.string.pb_settings_viewer_background,text(R.string.pb_settings_alias_viewer_background));
        d.item(CUSTOM_COLOR,CUSTOM_COLOR,R.string.pb_settings_viewer_background,Mode.CURRENT,text(R.string.pb_settings_alias_render_color_code),
                text(RENDER_COLOR_CONDITION));
        d.setting(R.string.pb_settings_transparent_areas,text(R.string.pb_settings_alias_transparency));
        d.section(R.string.pb_settings_decode_sampling,text(R.string.pb_settings_alias_decoding));
        d.setting(R.string.pb_settings_exif_orientation,text(R.string.pb_settings_alias_exif));
        d.setting(R.string.pb_settings_show_ultra_hdr,text(R.string.pb_settings_alias_hdr));
        d.setting(R.string.pb_settings_preserve_wide_gamut,text(R.string.pb_settings_alias_wide_gamut));
        for(RenderChoices choice:RenderChoices.values())d.setting(choice.titleId(),choice.searchTerms());
        d.section(R.string.pb_settings_initial_zoom,text(R.string.pb_settings_alias_initial_zoom));
        d.setting(R.string.pb_settings_lock_zoom_scale,text(R.string.pb_settings_alias_lock_scale));
        d.item(R.string.pb_settings_initial_scale,R.string.pb_settings_initial_scale,R.string.pb_settings_lock_zoom_scale,Mode.CURRENT,text(R.string.pb_settings_alias_initial_scale),text(R.string.pb_settings_requires_lock_scale));
        d.setting(R.string.pb_settings_lock_zoom_position,text(R.string.pb_settings_alias_lock_position));
        d.item(R.string.pb_settings_initial_position,R.string.pb_settings_initial_position,R.string.pb_settings_lock_zoom_position,Mode.CURRENT,
                text(R.string.pb_settings_alias_initial_position),text(R.string.pb_settings_requires_lock_position));
        d.reset();
    }

    private static void addAdjustments(Directory d){
        d.setting(R.string.pb_settings_invert_colors,text(R.string.pb_settings_alias_invert));
        d.setting(R.string.pb_settings_black_and_white,text(R.string.pb_settings_alias_grayscale));
        d.setting(R.string.pb_settings_hue,text(R.string.pb_settings_alias_hue));
        d.setting(R.string.pb_settings_brightness,"");
        d.setting(R.string.pb_settings_gamma_correction,text(R.string.pb_settings_alias_gamma));
        d.setting(R.string.pb_settings_contrast,"");
        d.setting(R.string.pb_settings_saturation,"");
        d.setting(R.string.pb_settings_flip_horizontally,text(R.string.pb_settings_alias_flip)+" "+text(R.string.pb_reader_transform));
        d.setting(R.string.pb_settings_flip_vertically,text(R.string.pb_settings_alias_flip)+" "+text(R.string.pb_reader_transform));
        d.setting(R.string.pb_settings_sepia,text(R.string.pb_settings_alias_sepia));
        for(int channel:new int[]{R.string.pb_settings_red_channel,R.string.pb_settings_green_channel,R.string.pb_settings_blue_channel})
            d.setting(channel,text(R.string.pb_settings_alias_rgb_channel));
        d.reset();
    }

    private static final class Directory {
        private final List<Entry> rows;
        private final Panel panel;
        private int group;

        Directory(List<Entry> rows,Panel panel){
            this.rows=rows;
            this.panel=panel;
            rows.add(new Entry(panel,panel.titleId,0,0,Mode.CURRENT,panel.aliases(),null));
        }

        void section(int title,String keywords){
            rows.add(new Entry(panel,title,title,0,Mode.CURRENT,keywords,null));
            group=title;
        }

        void setting(int title,String keywords){setting(title,Mode.CURRENT,keywords);}

        void setting(int title,Mode mode,String keywords){item(title,title,0,mode,keywords,null);}

        void item(int title,int anchor,int fallback,Mode mode,String keywords,String condition){
            rows.add(new Entry(panel,title,anchor,fallback,mode,keywords,condition,group));
        }

        void reset(){rows.add(new Entry(panel,RESET,RESET,0,Mode.CURRENT,text(R.string.pb_settings_alias_reset),null));}
    }
}
