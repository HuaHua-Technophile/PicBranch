package dev.picbranch;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Case and width insensitive matching of search words across searchable fields. */
final class SearchQuery {
    private static final Pattern PRESET_SPACE=Pattern.compile("(?<=\\p{Nd})\\s+(?=sp\\b|px\\b|[列行])");
    private final String text;
    private final String[] words;
    private final boolean presets;

    SearchQuery(String input){this(input,false);}

    private SearchQuery(String input,boolean presets){
        this.presets=presets;
        text=normalized(input).trim();
        words=text.isEmpty()?new String[0]:text.split("\\s+");
    }

    boolean isEmpty(){return words.length==0;}
    boolean sameAs(SearchQuery other){return text.equals(other.text);}

    boolean contains(String phrase){return text.contains(normalized(phrase));}

    SearchQuery forSettings(){return presets?this:new SearchQuery(text,true);}

    int titleRank(String title){
        String value=normalized(title);
        if(value.equals(text))return 500;
        if(value.startsWith(text))return 400;
        if(value.contains(text))return 300;
        int rank=0;
        for(String word:words){
            if(value.equals(word))return 490;
            if(value.startsWith(word))rank=Math.max(rank,390);
            else if(value.contains(word))rank=Math.max(rank,290);
        }
        return rank;
    }

    boolean needsLocation(String title,String location){
        return !isEmpty() && !matches(title) && matches(title,location);
    }

    boolean matches(String... fields){
        if(isEmpty())return true;
        StringBuilder searchable=new StringBuilder();
        for(String field:fields)if(field!=null)searchable.append(field).append(' ');
        String normalized=normalized(searchable);
        for(String word:words)if(!normalized.contains(word))return false;
        return true;
    }

    private String normalized(CharSequence text){
        String value=Normalizer.normalize(text,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        return presets?PRESET_SPACE.matcher(value).replaceAll(""):value;
    }
}
