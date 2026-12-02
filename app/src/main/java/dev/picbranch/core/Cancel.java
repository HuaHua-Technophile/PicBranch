package dev.picbranch.core;

import java.io.IOException;

@FunctionalInterface
public interface Cancel {
    void check() throws IOException;
}
