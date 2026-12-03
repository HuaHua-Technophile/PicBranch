package dev.picbranch.core;

/** A sort key shared by the indexed file browser and the system media provider. */
public enum BrowseOrder {
    DEFAULT("原始顺序", "slot"),
    NAME("名称", "name"),
    MODIFIED("修改时间", "modified"),
    CREATED("创建时间", "created"),
    ACCESSED("访问时间", "accessed"),
    CHANGED("属性变更时间", "changed"),
    ADDED("入库时间", "added"),
    TAKEN("拍摄时间", "taken"),
    SIZE("大小", "bytes");

    public final String label, column;
    BrowseOrder(String label,String column){this.label=label;this.column=column;}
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
