package dev.picbranch.core;

import dev.picbranch.AppLanguage;
import dev.picbranch.R;

/** A sort key shared by the indexed file browser and the system media provider. */
public enum BrowseOrder {
    DEFAULT(R.string.pb_sort_original, "slot"),
    NAME(R.string.pb_file_name_header, "name"),
    MODIFIED(R.string.pb_file_modified_time, "modified"),
    CREATED(R.string.pb_file_created_time, "created"),
    ACCESSED(R.string.pb_file_accessed_time, "accessed"),
    CHANGED(R.string.pb_sort_attributes_changed, "changed"),
    ADDED(R.string.pb_sort_added, "added"),
    TAKEN(R.string.pb_file_taken_time, "taken"),
    SIZE(R.string.pb_file_size_header, "bytes");

    private final int labelRes;
    public final String column;
    BrowseOrder(int labelRes,String column){this.labelRes=labelRes;this.column=column;}
    public String label(){return AppLanguage.text(labelRes);}
    public static BrowseOrder read(String value){
        if(value!=null)try{return valueOf(value);}catch(IllegalArgumentException ignored){}
        return DEFAULT;
    }
    public boolean isTime(){
        return this==TAKEN || this==MODIFIED || this==ADDED || this==CREATED || this==ACCESSED || this==CHANGED;
    }
    /** A binary-sortable key for SQLite and MediaStore. Keep SQLite NOCASE's ASCII folding. */
    public static String nameKey(String name){
        StringBuilder key=new StringBuilder(name.length());
        for(int i=0;i<name.length();){
            char c=name.charAt(i++);
            if(c<'0' || c>'9'){
                key.append(c>='A' && c<='Z'?(char)(c+32):c);
                continue;
            }
            int start=i-1;
            while(i<name.length() && name.charAt(i)>='0' && name.charAt(i)<='9')i++;
            int significant=start;
            while(significant<i-1 && name.charAt(significant)=='0')significant++;
            // Compare magnitude, digits, then padding. Never parse a potentially unbounded number.
            key.append('0');
            appendLength(key,i-significant);
            key.append(name,significant,i);
            appendLength(key,significant-start);
        }
        return key.toString();
    }

    // A leading 9 continues the length, so 8 < 90 < 91 and no length can prefix another.
    private static void appendLength(StringBuilder key,int length){
        while(length>=9){key.append('9');length-=9;}
        key.append((char)('0'+length));
    }

    public String indexSql(boolean descending){
        String direction=descending?" DESC":" ASC";
        if(this==DEFAULT)return "dir DESC,slot"+direction+",name,id";
        if(this==NAME)return "name_key"+direction+",dir DESC,id";
        return "("+column+"<0),"+column+direction+",name COLLATE NOCASE,dir DESC,id";
    }
}
