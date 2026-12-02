package dev.picbranch.core;

import java.io.IOException;

/** The whole source is unavailable. Retrying each remaining directory cannot advance this scan. */
public final class SourceUnavailableException extends IOException {
    public SourceUnavailableException(String message) { super(message); }
}
