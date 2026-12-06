package dev.picbranch.source;

import dev.picbranch.AppLanguage;
import dev.picbranch.R;
import dev.picbranch.core.Entry;
import dev.picbranch.core.AlbumStats;

/** One Android MediaStore bucket on a particular storage volume. */
public final class SystemAlbum {
    public final String key, volume, directory;
    private final String displayName;
    public final int count,videoCount;
    public final Entry cover;
    public final AlbumStats stats;

    SystemAlbum(String key,String label,String volume,String directory,int count,int videoCount,Entry cover,AlbumStats stats) {
        this.key=key; this.displayName=label; this.volume=volume; this.directory=directory;this.count=count; this.cover=cover;
        this.videoCount=videoCount;
        this.stats=stats;
    }

    public String label(){return displayName.isEmpty()?AppLanguage.text(R.string.pb_home_system):displayName;}
}
