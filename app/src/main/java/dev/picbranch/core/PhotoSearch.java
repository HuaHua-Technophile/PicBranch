package dev.picbranch.core;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.regex.Pattern;

/** A date token is optional. Bare years, malformed dates and ordinary filenames stay literal. */
public record PhotoSearch(String name,String like,LocalDate first,LocalDate last,long from,long until) {
    private static final Pattern TOKEN=Pattern.compile(
            "^@([0-9]{4}(?:-[0-9]{2}(?:-[0-9]{2})?)?)(?:\\.\\.([0-9]{4}-[0-9]{2}-[0-9]{2}))?(?:\\s+|$)");

    public boolean dated(){return first!=null;}

    public static PhotoSearch parse(String query){
        if(query==null || query.isEmpty())return null;
        return query.charAt(0)=='@'?parse(query,ZoneId.systemDefault()):literal(query);
    }

    static PhotoSearch parse(String query,ZoneId zone){
        if(query==null || query.isEmpty())return null;
        var token=TOKEN.matcher(query);
        if(token.find()){
            try{
                String start=token.group(1),end=token.group(2);
                LocalDate first,last;
                if(end!=null){
                    first=LocalDate.parse(start);
                    last=LocalDate.parse(end);
                }else if(start.length()==4){
                    first=LocalDate.of(Integer.parseInt(start),1,1);
                    last=first.plusYears(1).minusDays(1);
                }else if(start.length()==7){
                    YearMonth month=YearMonth.parse(start);
                    first=month.atDay(1);last=month.atEndOfMonth();
                }else first=last=LocalDate.parse(start);
                // Both the media index and the date picker only know positive Unix timestamps.
                if(!first.isAfter(last) && first.getYear()>=1970){
                    String name=query.substring(token.end());
                    // Use consecutive local midnights, not 24h offsets across daylight-saving changes.
                    long from=Math.max(1,first.atStartOfDay(zone).toInstant().toEpochMilli());
                    long until=last.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
                    return new PhotoSearch(name,NameSearch.likePattern(name),first,last,from,until);
                }
            }catch(DateTimeException malformed){ /* An incomplete token is a literal search. */ }
        }
        // Allow filenames beginning with a valid date token to be searched verbatim.
        return literal(query.startsWith("@@")?query.substring(1):query);
    }

    private static PhotoSearch literal(String name){
        String pattern=NameSearch.likePattern(name);
        return pattern==null?null:new PhotoSearch(name,pattern,null,null,0,0);
    }
}
