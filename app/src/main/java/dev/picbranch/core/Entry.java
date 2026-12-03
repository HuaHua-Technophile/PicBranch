package dev.picbranch.core;

/** Source-native opaque identity. Identically named files may have different IDs. */
public final class Entry {
    public final String id, name, mime;
    public final String parentId, parentName;
    public final boolean directory;
    public final long size, modified;
    public final long created, accessed, changed;

    public Entry(String id, String name, String mime, boolean directory, long size, long modified) {
        this(id, name, mime, directory, size, modified, null, null);
    }

    public Entry(String id, String name, String mime, boolean directory, long size, long modified,
                 String parentId, String parentName) {
        this(id,name,mime,directory,size,modified,parentId,parentName,-1,-1,-1);
    }

    public Entry(String id,String name,String mime,boolean directory,long size,long modified,
                 String parentId,String parentName,long created,long accessed,long changed) {
        this.id = id;
        this.name = name;
        this.mime = mime;
        this.directory = directory;
        this.size = size;
        this.modified = modified;
        this.parentId = parentId;
        this.parentName = parentName;
        this.created=created;
        this.accessed=accessed;
        this.changed=changed;
    }
}
