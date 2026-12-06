package dev.picbranch;

import android.content.Context;
import android.icu.text.RelativeDateTimeFormatter;
import android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit;
import android.icu.text.RelativeDateTimeFormatter.Direction;
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit;
import android.text.format.DateUtils;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/** Localized display dates with a two-digit year. */
final class DisplayDates {
    private DisplayDates() {}

    static DateFormat date(Context context){
        return shortYear(android.text.format.DateFormat.getDateFormat(context));
    }

    static DateFormat date(int style){return shortYear(DateFormat.getDateInstance(style,AppLanguage.locale()));}

    static DateFormat dateTime(int dateStyle){
        return shortYear(DateFormat.getDateTimeInstance(dateStyle,DateFormat.SHORT,AppLanguage.locale()));
    }

    static String historyTime(long time,long now,DateFormat absolute,RelativeDateTimeFormatter relative){
        long elapsed=Math.abs(now-time);
        if(elapsed>=DateUtils.WEEK_IN_MILLIS)return absolute.format(new Date(time));
        if(elapsed<DateUtils.MINUTE_IN_MILLIS)return relative.format(Direction.PLAIN,AbsoluteUnit.NOW);
        Direction direction=time<now?Direction.LAST:Direction.NEXT;
        if(elapsed<DateUtils.HOUR_IN_MILLIS)
            return relative.format(elapsed/DateUtils.MINUTE_IN_MILLIS,direction,RelativeUnit.MINUTES);
        if(elapsed<DateUtils.DAY_IN_MILLIS)
            return relative.format(elapsed/DateUtils.HOUR_IN_MILLIS,direction,RelativeUnit.HOURS);
        ZoneId zone=ZoneId.systemDefault();
        long days=Math.abs(ChronoUnit.DAYS.between(Instant.ofEpochMilli(time).atZone(zone).toLocalDate(),
                Instant.ofEpochMilli(now).atZone(zone).toLocalDate()));
        if(days==1)return relative.format(direction,AbsoluteUnit.DAY);
        return relative.format(days,direction,RelativeUnit.DAYS);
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
