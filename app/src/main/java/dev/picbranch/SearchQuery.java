package dev.picbranch;

import java.text.Normalizer;
import java.util.Locale;

/** Case and width insensitive matching of search words across visible fields. */
final class SearchQuery {
    private final String text;
    private final String[] words;

    SearchQuery(String input){
        text=normalize(input).trim();
        words=text.isEmpty()?new String[0]:text.split("\\s+");
    }

    boolean isEmpty(){return words.length==0;}
    boolean sameAs(SearchQuery other){return text.equals(other.text);}

    boolean contains(String phrase){return text.contains(normalize(phrase));}

    boolean matches(String... fields){
        if(isEmpty())return true;
        StringBuilder searchable=new StringBuilder();
        for(String field:fields)if(field!=null)searchable.append(field).append(' ');
        String normalized=normalize(searchable);
        for(String word:words)if(!normalized.contains(word))return false;
        return true;
    }

    private static String normalize(CharSequence text){
        return Normalizer.normalize(text,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
    }
}
