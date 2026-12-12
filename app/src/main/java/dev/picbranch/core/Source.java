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
    default void deleteFile(String id) throws IOException { throw new LocalizedIOException(R.string.pb_source_no_delete); }
    default void deleteFolder(String id) throws IOException { throw new LocalizedIOException(R.string.pb_source_no_folder_delete); }
    default void deleteSelected(Entry entry) throws IOException {
        throw new LocalizedIOException(R.string.pb_source_provider_denied);
    }
    default String rename(String id,String name,boolean directory) throws IOException {
        throw new LocalizedIOException(R.string.pb_source_no_rename);
    }
    default String renameSelected(Entry entry,String name) throws IOException {
        throw new LocalizedIOException(R.string.pb_source_no_rename);
    }
    default void checkMoveFolder(String id) throws IOException {
        throw new LocalizedIOException(R.string.pb_source_move_unavailable);
    }
    default String moveFile(Entry file,String destination) throws IOException {
        throw new LocalizedIOException(R.string.pb_source_move_unavailable);
    }
    default void checkCopyFolder(String id) throws IOException {
        throw new LocalizedIOException(R.string.pb_source_copy_unavailable);
    }
    default String copyFile(Entry file,String destination) throws IOException {
        throw new LocalizedIOException(R.string.pb_source_copy_unavailable);
    }
}
