package dev.picbranch.core;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;

public interface Source extends Closeable {
    String root();
    void list(String directory, Sink sink, Cancel cancel) throws IOException;
    InputStream open(String id) throws IOException;
    default boolean supportsPhotoMetadata(){return false;}
    default void deleteFile(String id) throws IOException { throw new IOException("此来源不支持删除"); }
    default void deleteFolder(String id) throws IOException { throw new IOException("此来源不支持删除文件夹"); }
    default String rename(String id,String name,boolean directory) throws IOException {
        throw new IOException("此来源不支持重命名");
    }
}
