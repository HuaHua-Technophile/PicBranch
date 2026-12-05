package dev.picbranch;

import android.app.Activity;
import android.view.View;
import dev.picbranch.Prefs.HomeField;

/** Supplies the album fields and reading progress toggle to the shared checklist. */
final class HomeFieldOptions extends DisplayFieldOptions<HomeField> {
    HomeFieldOptions(Activity host,View header,Prefs prefs,Runnable changed,int pad){
        super(host,header,prefs.homeFieldOrder(),HomeFieldOptions::fieldText,
                field->field==HomeField.COUNT?new Supplement("显示阅读进度",prefs::homeShowLast,on->{
                    prefs.setHomeShowLast(on);changed.run();
                }):null,HomeField.NAME,new TitleLines(prefs::homeThumbnailTitleLines,lines->{
                    prefs.setHomeThumbnailTitleLines(lines);changed.run();
                }),prefs::homeShows,(field,on)->{prefs.setHomeShows(field,on);changed.run();},
                order->{prefs.setHomeFieldOrder(order);changed.run();},pad);
    }

    private static FieldText fieldText(HomeField field){
        if(field==HomeField.SOURCE)return new FieldText(field.label,"来源（仅自定义）","来源，仅在自定义相册列表显示");
        return new FieldText(field.label,field.label,field.listOnly?field.label+"，仅在列表显示":null);
    }
}
