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
            case MODIFIED -> date(R.string.pb_explorer_preview_modified,entry.modified);
            case TAKEN -> date(R.string.pb_explorer_preview_taken,entry.taken);
            case CREATED -> date(R.string.pb_explorer_preview_created,entry.created);
            case ACCESSED -> date(R.string.pb_explorer_preview_accessed,entry.accessed);
            case CHANGED -> date(R.string.pb_explorer_preview_attributes_changed,entry.changed);
            case LOCATION -> location;
            case EXTENSION,NAME -> "";
        };
    }

    private String date(int labelRes,long time){return time>0?AppLanguage.text(labelRes,dates.format(new Date(time))):"";}
}
