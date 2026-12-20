package dev.picbranch.core;

import java.util.Locale;

/** Source-native opaque identity. Identically named files may have different IDs. */
public final class Entry {
    public final String id, name, mime;
    public final String parentId, parentName;
    /** Explorer traversal path relative to its scope. Empty means the current directory. */
    public final String relativeFolder;
    public final boolean directory;
    public final long size, modified;
    public final long created, accessed, changed;
    public final long taken;
    private final Kind kind;

    private enum Kind { DIRECTORY, IMAGE, VIDEO, FILE }

    public Entry(String id, String name, String mime, boolean directory, long size, long modified) {
        this(id, name, mime, directory, size, modified, null, null);
    }

    public Entry(String id, String name, String mime, boolean directory, long size, long modified,
                 String parentId, String parentName) {
        this(id,name,mime,directory,size,modified,parentId,parentName,-1,-1,-1);
    }

    public Entry(String id,String name,String mime,boolean directory,long size,long modified,
                 String parentId,String parentName,long created,long accessed,long changed) {
        this(id,name,mime,directory,size,modified,parentId,parentName,created,accessed,changed,-1,null,kind(name,mime,directory));
    }

    private Entry(String id,String name,String mime,boolean directory,long size,long modified,
                  String parentId,String parentName,long created,long accessed,long changed,long taken,String relativeFolder,Kind kind) {
        this.id = id;
        this.name = name;
        this.mime = mime;
        this.directory = directory;
        this.size = size;
        this.modified = modified;
        this.parentId = parentId;
        this.parentName = parentName;
        this.relativeFolder = relativeFolder;
        this.created=created;
        this.accessed=accessed;
        this.changed=changed;
        this.taken=taken;
        this.kind=kind;
    }

    /** Only use on MediaStore rows whose collection and MIME were checked by the provider query. */
    public Entry asSystemMedia(){
        if(directory || mime==null)return this;
        Kind typed=mime.startsWith("image/")?Kind.IMAGE:mime.startsWith("video/")?Kind.VIDEO:kind;
        return typed==kind?this:new Entry(id,name,mime,false,size,modified,parentId,parentName,
                created,accessed,changed,taken,relativeFolder,typed);
    }

    public Entry withRelativeFolder(String folder) {
        return new Entry(id,name,mime,directory,size,modified,parentId,parentName,created,accessed,changed,taken,folder,kind);
    }

    public Entry renamed(String itemId,String newName){
        return new Entry(itemId,newName,mime,directory,size,modified,parentId,parentName,created,accessed,changed,taken,relativeFolder,kind);
    }

    public Entry withIdentity(String itemId) {
        return new Entry(itemId,name,mime,directory,size,modified,parentId,parentName,created,accessed,changed,taken,relativeFolder,kind);
    }

    public Entry inDirectory(String id,String name) {
        return new Entry(this.id,this.name,mime,directory,size,modified,id,name,created,accessed,changed,taken,relativeFolder,kind);
    }

    public Entry withTaken(long timestamp){
        long value=timestamp>0?timestamp:-1;
        return value==taken?this:new Entry(id,name,mime,directory,size,modified,parentId,parentName,created,accessed,changed,
                value,relativeFolder,kind);
    }

    public boolean isImage(){return kind==Kind.IMAGE;}
    public boolean isVideo(){return kind==Kind.VIDEO;}

    private static Kind kind(String name,String mime,boolean directory){
        if(directory)return Kind.DIRECTORY;
        int dot=name==null?-1:name.lastIndexOf('.');
        String type=mime==null?"":mime.toLowerCase(Locale.ROOT);
        if(dot<0){
            switch(type){
                case "image/jpeg","image/png","image/gif","image/webp","image/bmp","image/x-ms-bmp",
                        "image/heif","image/heic","image/avif":return Kind.IMAGE;
                default: return type.startsWith("video/")?Kind.VIDEO:Kind.FILE;
            }
        }
        return switch(name.substring(dot+1).toLowerCase(Locale.ROOT)){
            case "jpg","jpeg","jpe","png","webp","gif","bmp","heif","heic","avif" -> Kind.IMAGE;
            case "ts" -> type.startsWith("text/") || "application/typescript".equals(type)?Kind.FILE:Kind.VIDEO;
            case "mp4","m4v","mkv","mov","webm","3gp","3g2","avi","mpeg","mpg","m2v","mts","m2ts",
                    "wmv","flv","ogv","asf","vob","rm","rmvb" -> Kind.VIDEO;
            default -> type.startsWith("video/")?Kind.VIDEO:Kind.FILE;
        };
    }
}
