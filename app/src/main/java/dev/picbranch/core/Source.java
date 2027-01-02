package dev.picbranch.core;

import dev.picbranch.R;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;

public interface Source extends Closeable {
    String root();
    void list(String directory, Sink sink, Cancel cancel) throws IOException;
    InputStream open(String id) throws IOException;
    default boolean supportsPhotoMetadata(){return false;}
    default void deleteSelected(Entry entry) throws IOException {
        throw new LocalizedIOException(R.string.pb_source_provider_denied);
    }
    default String renameSelected(Entry entry,String name) throws IOException {
        throw new LocalizedIOException(R.string.pb_source_no_rename);
    }
    default void checkTransferFolder(String id,boolean copying) throws IOException {
        throw new LocalizedIOException(copying?R.string.pb_source_copy_unavailable:R.string.pb_source_move_unavailable);
    }
    default String moveFile(Entry file,String destination) throws IOException {
        throw new LocalizedIOException(R.string.pb_source_move_unavailable);
    }
    default String copyFile(Entry file,String destination) throws IOException {
        throw new LocalizedIOException(R.string.pb_source_copy_unavailable);
    }
}
