package dev.picbranch;

import android.content.Context;
import android.text.format.Formatter;
import dev.picbranch.ExplorerDisplay.Field;
import dev.picbranch.core.Entry;
import java.text.DateFormat;
import java.util.Date;

/** Labels shared by the resource browser and its thumbnail preview. */
final class ExplorerMetadata {
    private final Context context;
    private final DateFormat dates=DisplayDates.dateTime(DateFormat.SHORT);

    ExplorerMetadata(Context context){this.context=context;}

    String value(Field field,Entry entry,String location){
        return switch(field){
            case SIZE -> entry.size<0?"":Formatter.formatShortFileSize(context,entry.size);
            case MODIFIED -> date("修改",entry.modified);
            case TAKEN -> date("拍摄",entry.taken);
            case CREATED -> date("创建",entry.created);
            case ACCESSED -> date("访问",entry.accessed);
            case CHANGED -> date("属性更改",entry.changed);
            case LOCATION -> location;
            case EXTENSION,NAME -> "";
        };
    }

    private String date(String label,long time){return time>0?label+" "+dates.format(new Date(time)):"";}
}
