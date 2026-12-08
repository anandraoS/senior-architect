package com.senior.pocketbank.domain;

/** Order in which the two account rows are locked or written. {@link #REQUEST} is lab only (it can deadlock). */
public enum LockOrder {
    /** Smaller account id first, whatever the direction of the transfer. Cannot deadlock between transfers. */
    ID,
    /** Source account first, then target. Opposite-direction transfers can deadlock. */
    REQUEST
}
