package dev.picbranch;

import android.content.Context;
import android.text.format.Formatter;
import dev.picbranch.ExplorerDisplay.Field;
import dev.picbranch.core.Entry;
import java.text.DateFormat;
import java.util.Date;

/** Labels shared by the resource browser and its thumbnail preview. */
final class ExplorerMetadata {
    record Label(String full,String compact,String dateOnly){
        static Label plain(String value){return new Label(value,"","");}
    }

    private final Context context;
    private final DateFormat dates=DisplayDates.dateTime(DateFormat.SHORT);
    private final DateFormat day=DisplayDates.date(DateFormat.SHORT);

    ExplorerMetadata(Context context){this.context=context;}

    Label label(Field field,Entry entry,String location,boolean thumbnail){
        return switch(field){
            case SIZE -> Label.plain(entry.size<0?"":Formatter.formatShortFileSize(context,entry.size));
            case MODIFIED -> date(R.string.pb_explorer_preview_modified,R.string.pb_explorer_compact_modified,entry.modified,thumbnail);
            case TAKEN -> date(R.string.pb_explorer_preview_taken,R.string.pb_explorer_compact_taken,entry.taken,thumbnail);
            case CREATED -> date(R.string.pb_explorer_preview_created,R.string.pb_explorer_compact_created,entry.created,thumbnail);
            case ACCESSED -> date(R.string.pb_explorer_preview_accessed,R.string.pb_explorer_compact_accessed,entry.accessed,thumbnail);
            case CHANGED -> date(R.string.pb_explorer_preview_attributes_changed,R.string.pb_explorer_compact_attributes_changed,entry.changed,thumbnail);
            case LOCATION -> Label.plain(location);
            case EXTENSION,NAME -> Label.plain("");
        };
    }

    private Label date(int labelRes,int shortRes,long time,boolean thumbnail){
        if(time<=0)return Label.plain("");
        Date date=new Date(time);
        String dateTime=dates.format(date);
        String full=AppLanguage.text(labelRes,dateTime);
        if(!thumbnail)return Label.plain(full);
        return new Label(full,AppLanguage.text(shortRes,dateTime),AppLanguage.text(shortRes,day.format(date)));
    }
}
