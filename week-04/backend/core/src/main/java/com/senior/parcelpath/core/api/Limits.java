package com.senior.parcelpath.core.api;

/** Shared numeric limits of the ParcelPath contract (brief sections 3.1 and 3.4). */
public final class Limits {

    /** Page size used when the client sends no limit. */
    public static final int DEFAULT_LIMIT = 20;
    /** Largest accepted page size. */
    public static final int MAX_LIMIT = 100;
    /** Largest accepted request body in bytes (413 above). */
    public static final int MAX_BODY_BYTES = 16384;

    /** Deadline budget used when the client sends no {@code X-Deadline-Ms}. */
    public static final long DEFAULT_DEADLINE_MS = 1000;
    /** Largest accepted {@code X-Deadline-Ms}. */
    public static final long MAX_DEADLINE_MS = 5000;
    /** Time kept back from the budget for the work around the courier call. */
    public static final long RESERVE_MS = 50;

    private Limits() {
    }
}
