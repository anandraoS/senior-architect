package com.senior.coinledger.application;

/**
 * Result type of {@link ProjectionService#deliver}: what the projector did with ONE delivered event.
 *
 * <p>The three outcomes are the whole delivery contract of an at-least-once, possibly reordered feed:
 * apply what is next, ignore what was already applied, hold what arrived too early.
 */
public enum DeliveryOutcome {
    /** The event was exactly the next version of its member: it was written to the read model. */
    APPLIED,
    /** The read model already contains this version (or the same event is already held): nothing changed. */
    DUPLICATE_IGNORED,
    /** The event skips ahead: it is kept in memory until its predecessors have been applied. */
    HELD_OUT_OF_ORDER
}
