package dev.picbranch.core;

/** A literal substring for a bound SQLite LIKE parameter. */
public final class NameSearch {
    private NameSearch(){}

    public static String likePattern(String query){
        if(query==null || query.codePoints().allMatch(c->Character.isWhitespace(c) || Character.isSpaceChar(c)))
            return null;
        return "%"+query.replace("\\","\\\\").replace("%","\\%").replace("_","\\_")+"%";
    }
}
