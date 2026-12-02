package dev.picbranch.core;

import java.io.IOException;

@FunctionalInterface
public interface Sink {
    void accept(Entry entry) throws IOException;
}
