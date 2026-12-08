package com.senior.ordertown.shared;

/**
 * Shared kernel port: implemented by every module store (and every subscriber that keeps state such as its processed-event
 * set). The lab reset in the composition root calls {@link #reset()} on every bean of this type, so a module can be reset
 * without the platform knowing its internals.
 */
public interface Resettable {

    /** Restores the fixture state: forget everything a test could observe and restart every sequence. */
    void reset();
}
