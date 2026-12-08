package com.senior.pocketbank.domain;

/** How a transfer moves money. See week-03/GENERATION_BRIEF.md section 4 (Strategies). */
public enum Strategy {
    /** Default and correct: guarded single-statement UPDATEs in a fixed lock order. */
    CONDITIONAL_UPDATE,
    /** Row locks first (SELECT ... FOR UPDATE), checks in Java, then plain updates. */
    PESSIMISTIC,
    /** No locks while reading; version-checked writes; a stale version is a retryable conflict. */
    OPTIMISTIC,
    /** Flawed lab baseline: read, decide in Java, write absolute values (lost update). Lab mode only. */
    UNSAFE_READ_MODIFY_WRITE
}
