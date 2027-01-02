package dev.picbranch.core;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.regex.Pattern;

/** A date token is optional. Bare years, malformed dates and ordinary filenames stay literal. */
public record PhotoSearch(String name,String like,LocalDate first,LocalDate last,long from,long until,Pixels pixels) {
    private static final Pattern SIZE=Pattern.compile("^@px:([0-9]{1,10}),([0-9]{1,10}),([0-9]{1,10}),([0-9]{1,10})(?: |$)");
    private static final Pixels ANY=new Pixels(0,0,0,0);

    /** Zero means no bound. Never treat unknown dimensions as a match. */
    public record Pixels(int minWidth,int maxWidth,int minHeight,int maxHeight){
        public Pixels{
            if(minWidth<0 || maxWidth<0 || minHeight<0 || maxHeight<0
                    || maxWidth>0 && minWidth>maxWidth || maxHeight>0 && minHeight>maxHeight)
                throw new IllegalArgumentException();
        }
        public boolean matches(int width,int height){
            return width>0 && height>0 && width>=minWidth && height>=minHeight
                    && (maxWidth==0 || width<=maxWidth) && (maxHeight==0 || height<=maxHeight);
        }
        public String sql(String width,String height){
            return "("+axis(width,minWidth,maxWidth)+" AND "+axis(height,minHeight,maxHeight)+")";
        }
        private static String axis(String column,int min,int max){
            return "("+column+")>="+Math.max(1,min)+(max==0?"":" AND ("+column+")<="+max);
        }
    }
    public boolean sized(){return !ANY.equals(pixels);}

    private static Pixels readPixels(java.util.regex.Matcher token){
        if(token.find())try{
            return new Pixels(Integer.parseInt(token.group(1)),Integer.parseInt(token.group(2)),
                    Integer.parseInt(token.group(3)),Integer.parseInt(token.group(4)));
        }catch(IllegalArgumentException malformed){ /* Preserve literal filenames. */ }
        return null;
    }

    public static String withPixels(String query,Pixels pixels){
        String rest=query==null?"":query;
        var token=SIZE.matcher(rest);
        if(readPixels(token)!=null)rest=rest.substring(token.end());
        if(pixels==null || ANY.equals(pixels))return rest;
        return "@px:"+pixels.minWidth+","+pixels.maxWidth+","+pixels.minHeight+","+pixels.maxHeight
                +(rest.isEmpty()?"":" "+rest);
    }

    private static final Pattern TOKEN=Pattern.compile(
            "^@([0-9]{4}(?:-[0-9]{2}(?:-[0-9]{2})?)?)(?:\\.\\.([0-9]{4}-[0-9]{2}-[0-9]{2}))?(?:\\s+|$)");

    public boolean dated(){return first!=null;}

    public static PhotoSearch parse(String query){
        if(query==null || query.isEmpty())return null;
        return query.charAt(0)=='@'?parse(query,ZoneId.systemDefault()):literal(query,ANY);
    }

    static PhotoSearch parse(String query,ZoneId zone){
        if(query==null || query.isEmpty())return null;
        var size=SIZE.matcher(query);
        Pixels pixels=readPixels(size);
        if(pixels!=null)query=query.substring(size.end());
        else pixels=ANY;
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
                    return new PhotoSearch(name,NameSearch.likePattern(name),first,last,from,until,pixels);
                }
            }catch(DateTimeException malformed){ /* An incomplete token is a literal search. */ }
        }
        // Allow filenames beginning with a valid date token to be searched verbatim.
        return literal(query.startsWith("@@")?query.substring(1):query,pixels);
    }

    private static PhotoSearch literal(String name,Pixels pixels){
        String pattern=NameSearch.likePattern(name);
        return pattern==null && ANY.equals(pixels)?null:new PhotoSearch(name,pattern,null,null,0,0,pixels);
    }
}
