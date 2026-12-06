package dev.picbranch.core;

/** The whole source is unavailable. Retrying each remaining directory cannot advance this scan. */
public final class SourceUnavailableException extends LocalizedIOException {
    public SourceUnavailableException(String message) { super(message); }
    public SourceUnavailableException(int resource,Object... arguments) { super(resource,arguments); }
}
