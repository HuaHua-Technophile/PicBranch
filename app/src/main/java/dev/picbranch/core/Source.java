package dev.picbranch.core;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;

public interface Source extends Closeable {
    String root();
    void list(String directory, Sink sink, Cancel cancel) throws IOException;
    InputStream open(String id) throws IOException;
    default void deleteFile(String id) throws IOException { throw new IOException("此来源不支持删除"); }
}
