package dev.picbranch;

import android.content.Context;
import android.text.format.DateUtils;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;

/** Localized display dates with a two-digit year. */
final class DisplayDates {
    private DisplayDates() {}

    static DateFormat date(Context context){
        return shortYear(android.text.format.DateFormat.getDateFormat(context));
    }

    static DateFormat date(int style){return shortYear(DateFormat.getDateInstance(style));}

    static DateFormat dateTime(int dateStyle){
        return shortYear(DateFormat.getDateTimeInstance(dateStyle,DateFormat.SHORT));
    }

    static CharSequence historyTime(long time,long now,DateFormat absolute){
        if(Math.abs(now-time)>=DateUtils.WEEK_IN_MILLIS)return absolute.format(new Date(time));
        return DateUtils.getRelativeTimeSpanString(time,now,DateUtils.MINUTE_IN_MILLIS);
    }

    private static DateFormat shortYear(DateFormat format){
        if(format instanceof SimpleDateFormat date)date.applyPattern(shortYearPattern(date.toPattern()));
        return format;
    }

    static String shortYearPattern(String pattern){
        StringBuilder result=new StringBuilder(pattern.length());
        boolean quoted=false;
        for(int index=0;index<pattern.length();index++){
            char symbol=pattern.charAt(index);
            if(symbol=='\'')quoted=!quoted;
            result.append(symbol);
            if(!quoted && (symbol=='y' || symbol=='Y')){
                result.append(symbol);
                while(index+1<pattern.length() && pattern.charAt(index+1)==symbol)index++;
            }
        }
        return result.toString();
    }
}
