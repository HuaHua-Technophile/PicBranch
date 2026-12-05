package dev.picbranch;

import android.app.Activity;
import android.view.View;
import dev.picbranch.Prefs.HomeField;
import java.util.ArrayList;
import java.util.List;

/** Supplies the album fields and reading progress toggle to the shared checklist. */
final class HomeFieldOptions extends DisplayFieldOptions<HomeField> {
    HomeFieldOptions(Activity host,View header,Prefs prefs,boolean grid,Runnable changed,int pad){
        super(host,header,visibleOrder(prefs,grid),HomeFieldOptions::fieldText,
                field->field==HomeField.COUNT?new Supplement("显示阅读进度",prefs::homeShowLast,on->{
                    prefs.setHomeShowLast(on);changed.run();
                },"需先勾选张数"):null,grid?HomeField.NAME:null,grid?new TitleLines(prefs::homeThumbnailTitleLines,lines->{
                    prefs.setHomeThumbnailTitleLines(lines);changed.run();
                }):null,prefs::homeShows,(field,on)->{prefs.setHomeShows(field,on);changed.run();},
                order->{prefs.setHomeFieldOrder(mergeOrder(prefs,grid,order));changed.run();},pad);
    }

    static List<HomeField> visibleOrder(Prefs prefs,boolean grid){
        List<HomeField> order=prefs.homeFieldOrder();
        if(!grid)return order;
        List<HomeField> visible=new ArrayList<>();
        for(HomeField field:order)if(!field.listOnly)visible.add(field);
        return visible;
    }

    private static List<HomeField> mergeOrder(Prefs prefs,boolean grid,List<HomeField> visible){
        if(!grid)return visible;
        var next=visible.iterator();
        List<HomeField> order=new ArrayList<>();
        for(HomeField field:prefs.homeFieldOrder())order.add(field.listOnly?field:next.next());
        return order;
    }

    private static FieldText fieldText(HomeField field){
        if(field==HomeField.SOURCE)return new FieldText(field.label,"来源（仅自定义）","来源，仅在自定义相册列表显示");
        return new FieldText(field.label,field.label,field.listOnly?field.label+"，仅在列表显示":null);
    }
}
