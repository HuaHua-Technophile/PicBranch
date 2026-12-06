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
    public String indexSql(boolean descending){
        String direction=descending?" DESC":" ASC";
        if(this==DEFAULT)return "dir DESC,slot"+direction+",name,id";
        if(this==NAME)return "name COLLATE NOCASE"+direction+",dir DESC,id";
        return "("+column+"<0),"+column+direction+",name COLLATE NOCASE,dir DESC,id";
    }
}
