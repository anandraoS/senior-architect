package com.senior.coinledger.application;

/**
 * Application exception: the stream is not at the version the caller expected (optimistic concurrency), HTTP 409
 * {@code version_conflict}. The message names the current version so a client can re-read and decide again.
 */
public final class VersionConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int currentVersion;

    /**
     * Creates the exception.
     *
     * @param currentVersion the actual current version of the member's stream
     */
    public VersionConflictException(int currentVersion) {
        super("the member stream is at version " + currentVersion);
        this.currentVersion = currentVersion;
    }

    /**
     * The actual version of the stream.
     *
     * @return the current version
     */
    public int currentVersion() {
        return currentVersion;
    }
}
