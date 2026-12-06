package dev.picbranch;

import static dev.picbranch.AppLanguage.text;

import android.app.Activity;
import android.view.View;
import dev.picbranch.Prefs.HomeField;
import java.util.ArrayList;
import java.util.List;

/** Supplies the album fields and reading progress toggle to the shared checklist. */
final class HomeFieldOptions extends DisplayFieldOptions<HomeField> {
    HomeFieldOptions(Activity host,View header,Prefs prefs,boolean grid,Runnable changed,int pad){
        super(host,header,visibleOrder(prefs,grid),HomeFieldOptions::fieldText,
                field->field==HomeField.COUNT?new Supplement(text(R.string.pb_settings_show_reading_progress),()->prefs.homeShowLast(grid),on->{
                    prefs.setHomeShowLast(grid,on);changed.run();
                },text(R.string.pb_settings_requires_count_short)):null,grid?HomeField.NAME:null,grid?new TitleLines(prefs::homeThumbnailTitleLines,lines->{
                    prefs.setHomeThumbnailTitleLines(lines);changed.run();
                }):null,field->prefs.homeShows(field,grid),(field,on)->{prefs.setHomeShows(field,grid,on);changed.run();},
                order->{prefs.setHomeFieldOrder(grid,mergeOrder(prefs,grid,order));changed.run();},pad);
    }

    static List<HomeField> visibleOrder(Prefs prefs,boolean grid){
        List<HomeField> order=prefs.homeFieldOrder(grid);
        if(!grid)return order;
        List<HomeField> visible=new ArrayList<>();
        for(HomeField field:order)if(!field.listOnly)visible.add(field);
        return visible;
    }

    private static List<HomeField> mergeOrder(Prefs prefs,boolean grid,List<HomeField> visible){
        if(!grid)return visible;
        var next=visible.iterator();
        List<HomeField> order=new ArrayList<>();
        for(HomeField field:prefs.homeFieldOrder(true))order.add(field.listOnly?field:next.next());
        return order;
    }

    private static FieldText fieldText(HomeField field){
        if(field==HomeField.SOURCE)return new FieldText(field.label(),text(R.string.pb_settings_custom_album_source),text(R.string.pb_settings_source_custom_album_list));
        return new FieldText(field.label(),field.label(),field.listOnly?text(R.string.pb_settings_list_only_field,field.label()):null);
    }
}
