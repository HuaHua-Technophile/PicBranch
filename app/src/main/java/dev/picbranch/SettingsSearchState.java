package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.content.SharedPreferences;
import dev.picbranch.SettingsSearchCatalog.Entry;
import dev.picbranch.SettingsSearchCatalog.Panel;
import dev.picbranch.render.RenderChoices;
import dev.picbranch.render.RenderOptions;
import dev.picbranch.ui.ReaderOptions;
import dev.picbranch.ui.ReaderTapLayout;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Reads the saved state and resolves dependencies for actual search destinations. */
final class SettingsSearchState {
    record Detail(String value,boolean blocked) {}
    record Toggle(BooleanSupplier read,Consumer<Boolean> write) {}

    private static final Detail EMPTY=new Detail("",false);
    private static final int[] POSITIONS={R.string.pb_settings_top_left,R.string.pb_settings_top,R.string.pb_settings_top_right,R.string.pb_settings_left,R.string.pb_settings_center,R.string.pb_settings_right,R.string.pb_settings_bottom_left,R.string.pb_settings_bottom,R.string.pb_settings_bottom_right};
    private final Prefs prefs;
    private final ExplorerDisplay explorer;
    private final ReaderOptions reader;
    private final RenderOptions render;

    SettingsSearchState(BranchActivity host){
        prefs=new Prefs(host);
        explorer=new ExplorerDisplay(host);
        reader=new ReaderOptions(host);
        render=new RenderOptions(host);
    }

    void listen(SharedPreferences.OnSharedPreferenceChangeListener listener){
        reader.listen(listener);
        render.listen(listener);
    }

    void unlisten(SharedPreferences.OnSharedPreferenceChangeListener listener){
        reader.unlisten(listener);
        render.unlisten(listener);
    }

    boolean available(Entry entry){
        return entry.panel()!=Panel.RENDER || entry.titleId()!=R.string.pb_settings_show_ultra_hdr
                || RenderOptions.supportsUltraHdr();
    }

    Detail describe(Entry entry,boolean grid){
        Toggle toggle=toggle(entry);
        if(toggle!=null)return state(toggle.read().getAsBoolean());
        RenderChoices choice=entry.directChoice();
        if(choice!=null)return value(choice.label(render));
        return switch(entry.panel()){
            case HOME -> home(entry.titleId(),grid);
            case EXPLORER -> explorer(entry.titleId(),grid);
            case READER -> reader(entry.titleId());
            case RENDER -> render(entry.titleId());
            case ADJUSTMENTS -> adjustments(entry.titleId());
        };
    }

    String destination(Entry entry,boolean grid,Detail detail){
        if(!detail.blocked())return entry.anchor();
        if(entry.panel()==Panel.HOME){
            if(entry.titleId()==R.string.pb_settings_custom_color)return prefs.homeCrop()?text(R.string.pb_settings_cover_fit):text(R.string.pb_settings_cover_fill);
            if(entry.titleId()==R.string.pb_settings_show_reading_progress)return text(Prefs.HomeField.COUNT.labelId);
        }
        return entry.fallback();
    }

    Toggle toggle(Entry entry){
        if(!available(entry))return null;
        if(entry.titleId()==R.string.pb_settings_thumbnail_shade){
            if(entry.panel()==Panel.HOME)return new Toggle(prefs::homeShade,prefs::setHomeShade);
            return explorer.thumbnailOverlay()?new Toggle(explorer::thumbnailShade,explorer::setThumbnailShade):null;
        }
        return switch(entry.panel()){
            case READER -> readerToggle(entry.titleId());
            case RENDER -> renderToggle(entry.titleId());
            default -> null;
        };
    }

    private Toggle readerToggle(int title){
        if(title==R.string.pb_settings_keep_screen_on)return new Toggle(reader::keepScreenOn,reader::setKeepScreenOn);
        if(title==R.string.pb_settings_bottom_filmstrip)return readerToggle("film",reader::film);
        if(title==R.string.pb_settings_page_progress)return readerToggle("seek",reader::seek);
        if(title==R.string.pb_immersive_film)return readerToggle("immersiveFilm",reader::immersiveFilm);
        if(title==R.string.pb_settings_shuffle_pages)return readerToggle("random",reader::random);
        if(title==R.string.pb_settings_loop_slideshow)return readerToggle("slideLoop",false);
        if(title==R.string.pb_settings_slide_progress)return readerToggle("slideProgress",true);
        if(title==R.string.pb_settings_show_immersive_info)return readerToggle("caption",reader::caption);
        return null;
    }

    private Toggle renderToggle(int title){
        if(title==R.string.pb_settings_exif_orientation)return renderToggle("exif",render::exif);
        if(title==R.string.pb_settings_show_ultra_hdr)return renderToggle("hdr",render::hdr);
        if(title==R.string.pb_settings_preserve_wide_gamut)return renderToggle("wide",render::wide);
        return null;
    }

    private Toggle readerToggle(String key,BooleanSupplier read){
        return new Toggle(read,value->reader.put(key,value));
    }

    private Toggle readerToggle(String key,boolean defaultValue){
        return readerToggle(key,()->reader.flag(key,defaultValue));
    }

    private Toggle renderToggle(String key,BooleanSupplier read){
        return new Toggle(read,value->render.set(key,value));
    }

    private Detail home(int title,boolean grid){
        if(title==DisplayTextSize.NAME.labelId)return size(prefs.homeFonts().forMode(grid).title());
        if(title==DisplayTextSize.DETAIL.labelId)return size(prefs.homeFonts().forMode(grid).detail());
        if(title==DisplayChoiceRow.GRID_COLUMNS)return value(text(R.string.pb_settings_column_count,prefs.homeColumns()));
        if(title==DisplayChoiceRow.GRID_RATIO)return value(prefs.homeShape().label);
        if(title==DisplayChoiceRow.GRID_SPACING)return value(prefs.homeThumbnailSpacing().label());
        if(title==R.string.pb_settings_list_density)return value(prefs.homeDensity().label());
        if(title==DisplayFieldOptions.TITLE_LINES_LABEL)return value(lines(prefs.homeThumbnailTitleLines()));
        if(title==R.string.pb_settings_cover_fit)return value(prefs.homeCrop()?text(R.string.pb_settings_cover_crop):text(R.string.pb_settings_cover_fit_inside));
        if(title==R.string.pb_settings_cover_fill)return prefs.homeCrop()?blocked(text(R.string.pb_settings_requires_cover_fit)):backdrop(prefs.homeBackdrop());
        if(title==R.string.pb_settings_custom_color)return homeColor();
        if(title==R.string.pb_settings_show_reading_progress)return prefs.homeShows(Prefs.HomeField.COUNT,grid)
                ?state(prefs.homeShowLast(grid)):blocked(text(R.string.pb_settings_requires_image_count));
        if(title==R.string.pb_settings_album_fields)return value(text(R.string.pb_settings_selected_count,
                HomeFieldOptions.visibleOrder(prefs,grid).stream().filter(field->prefs.homeShows(field,grid)).count()));
        return homeField(title,grid);
    }

    private Detail homeColor(){
        if(prefs.homeCrop())return blocked(text(R.string.pb_settings_requires_cover_fit));
        if(!"custom".equals(prefs.homeBackdrop()))return blocked(text(R.string.pb_settings_requires_custom_fill));
        return color(prefs.homeBackdropColor());
    }

    private Detail homeField(int title,boolean grid){
        for(Prefs.HomeField field:Prefs.HomeField.values()){
            if(title!=field.labelId)continue;
            String visible=prefs.homeShows(field,grid)?text(R.string.pb_settings_shown):text(R.string.pb_settings_hidden);
            return value(field==Prefs.HomeField.SOURCE?text(R.string.pb_settings_only_custom_albums,visible):visible);
        }
        return EMPTY;
    }

    private Detail explorer(int title,boolean grid){
        if(title==DisplayTextSize.NAME.labelId)return size(explorer.fonts().forMode(grid).title());
        if(title==DisplayTextSize.DETAIL.labelId)return size(explorer.fonts().forMode(grid).detail());
        if(title==DisplayChoiceRow.GRID_COLUMNS)return value(text(R.string.pb_settings_column_count,explorer.thumbnailColumns()));
        if(title==DisplayChoiceRow.GRID_RATIO)return value(explorer.thumbnailRatio().label);
        if(title==DisplayChoiceRow.GRID_SPACING)return value(explorer.thumbnailSpacing().label());
        if(title==R.string.pb_explorer_folder_marker)return value(explorer.folderMarker().label());
        if(title==R.string.pb_settings_list_density)return value(explorer.density().label());
        if(title==DisplayFieldOptions.TITLE_LINES_LABEL)return value(lines(explorer.thumbnailTitleLines()));
        if(title==R.string.pb_settings_thumbnail_shade)return blocked(text(R.string.pb_settings_thumbnail_overlay));
        if(title==R.string.pb_settings_thumbnail_overlay)return state(explorer.thumbnailOverlay());
        if(title==R.string.pb_settings_include_videos)return state(explorer.includeVideos());
        if(title==R.string.pb_settings_explorer_fields)return value(text(R.string.pb_settings_selected_count,explorer.fields(grid).size()));
        return explorerField(title,grid);
    }

    private Detail explorerField(int title,boolean grid){
        for(ExplorerDisplay.Field field:ExplorerDisplay.Field.values()){
            if(title!=field.labelId())continue;
            String visible=explorer.fields(grid).contains(field)?text(R.string.pb_settings_shown):text(R.string.pb_settings_hidden);
            return value(field==ExplorerDisplay.Field.LOCATION?text(R.string.pb_settings_only_recursive,visible):visible);
        }
        return EMPTY;
    }

    private Detail reader(int title){
        if(title==R.string.pb_settings_default_zoom)return value(DefaultZoomChoice.label(prefs.fit()));
        if(title==R.string.pb_landscape_turn)return value(text(switch(reader.landscapeTurn()){
            case 1 -> R.string.pb_reader_turn_left;
            case 2 -> R.string.pb_reader_turn_right;
            default -> R.string.pb_settings_off;
        }));
        if(title==R.string.pb_settings_reading_layout)return value(switch(reader.flow()){
            case "vertical" -> text(R.string.pb_settings_flow_vertical);
            case "horizontal" -> text(R.string.pb_settings_flow_horizontal);
            default -> text(R.string.pb_settings_flow_paged);
        });
        if(title==R.string.pb_settings_boundary_action)return value(switch(reader.boundary()){
            case "ask" -> text(R.string.pb_settings_boundary_ask);
            case "wrap" -> text(R.string.pb_settings_boundary_wrap);
            case "folder" -> text(R.string.pb_settings_boundary_adjacent);
            default -> text(R.string.pb_settings_do_nothing);
        });
        if(title==R.string.pb_settings_page_transition && reader.continuous())return blocked(text(R.string.pb_settings_requires_paged));
        if(title==R.string.pb_settings_page_transition)return value(switch(reader.transition()){
            case "flip" -> text(R.string.pb_settings_transition_flip);
            case "fade" -> text(R.string.pb_settings_transition_fade);
            case "slide" -> text(R.string.pb_settings_transition_slide);
            default -> text(R.string.pb_settings_no_transition);
        });
        if(title==R.string.pb_settings_single_tap_regions)return value(ReaderTapLayout.of(reader.single()).label());
        if(title==R.string.pb_settings_double_tap)return value(ReaderTapLayout.of(reader.twice()).label());
        if(title==R.string.pb_settings_seconds_per_picture)return value(text(R.string.pb_settings_seconds_value,reader.seconds()));
        if(title==R.string.pb_settings_shuffle_slideshow)return state(reader.flag("slideRandom",true));
        if(title==R.string.pb_settings_info_template)return template();
        if(title==R.string.pb_settings_folder_separator)return separator();
        if(title==R.string.pb_settings_custom_template)return value(reader.text("custom","").trim().isEmpty()?text(R.string.pb_settings_template_unset):text(R.string.pb_settings_template_set));
        return EMPTY;
    }

    private Detail template(){
        int selected=Math.max(0,Math.min(7,reader.number("template",0)));
        return value(selected==7?text(R.string.pb_settings_custom):text(R.string.pb_settings_template_number,selected+1));
    }

    private Detail separator(){
        String separator=reader.separator();
        if(separator.isEmpty())return value(text(R.string.pb_settings_none));
        if(separator.trim().isEmpty())return value(text(R.string.pb_settings_space));
        return value(separator.length()>8?text(R.string.pb_settings_set):text(R.string.pb_settings_quoted_value,separator));
    }

    private Detail render(int title){
        if(title==R.string.pb_settings_viewer_background)return backdrop(render.background());
        if(title==R.string.pb_settings_custom_color)return render.usesCustomColor()?color(render.color()):blocked(text(SettingsSearchCatalog.RENDER_COLOR_CONDITION));
        if(title==R.string.pb_settings_transparent_areas)return value(switch(render.transparency()){
            case "white" -> text(R.string.pb_settings_white);
            case "black" -> text(R.string.pb_settings_black);
            case "custom" -> text(R.string.pb_settings_use_custom_color);
            default -> text(R.string.pb_settings_checkerboard);
        });
        if(title==R.string.pb_settings_lock_zoom_scale)return state(render.fixedScale());
        if(title==R.string.pb_settings_initial_scale)return render.fixedScale()?percent(render.zoomPercent()):blocked(text(R.string.pb_settings_requires_lock_scale));
        if(title==R.string.pb_settings_lock_zoom_position)return state(render.fixedPosition());
        if(title==R.string.pb_settings_initial_position)return render.fixedPosition()?value(text(POSITIONS[render.anchor()])):blocked(text(R.string.pb_settings_requires_lock_position));
        return EMPTY;
    }

    private Detail adjustments(int title){
        if(title==R.string.pb_settings_invert_colors)return state(prefs.negative());
        if(title==R.string.pb_settings_black_and_white)return state(prefs.monochrome());
        if(title==R.string.pb_settings_hue)return value(prefs.hue()+"°");
        if(title==R.string.pb_settings_brightness)return percent(prefs.brightness());
        if(title==R.string.pb_settings_gamma_correction)return percent(render.gamma());
        if(title==R.string.pb_settings_contrast)return gain("contrast");
        if(title==R.string.pb_settings_saturation)return gain("saturation");
        if(title==R.string.pb_settings_flip_horizontally)return state(render.flipX());
        if(title==R.string.pb_settings_flip_vertically)return state(render.flipY());
        if(title==R.string.pb_settings_sepia)return state(render.flag("sepia"));
        if(title==R.string.pb_settings_red_channel)return gain("red");
        if(title==R.string.pb_settings_green_channel)return gain("green");
        if(title==R.string.pb_settings_blue_channel)return gain("blue");
        return EMPTY;
    }

    private Detail gain(String key){return percent(render.number(key,100,0,200));}
    private static Detail percent(int number){return value(number+"%");}
    private static String lines(int count){return text(count==1?R.string.pb_settings_line_one:R.string.pb_settings_line_count,count);}
    private static Detail size(int sp){return value(text(R.string.pb_settings_base_font_size,sp));}
    private static Detail color(int rgb){return value(String.format(Locale.ROOT,"#%06X",rgb&0xffffff));}

    private static Detail backdrop(String mode){
        return value(switch(mode){
            case "auto" -> text(R.string.pb_settings_sample_colors);
            case "custom" -> text(R.string.pb_settings_custom);
            case "blur" -> text(R.string.pb_settings_blur);
            case "transparent" -> text(R.string.pb_settings_show_app_background);
            default -> text(R.string.pb_settings_use_theme);
        });
    }

    private static Detail state(boolean enabled){return value(enabled?text(R.string.pb_settings_on):text(R.string.pb_settings_off));}
    private static Detail value(String value){return new Detail(value,false);}
    private static Detail blocked(String reason){return new Detail(reason,true);}
}
