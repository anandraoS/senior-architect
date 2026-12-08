package com.senior.coinledger.crud;

/**
 * Role: one row of a member's transaction list in the CRUD baseline (mutable entity).
 *
 * <p>BASELINE FLAW (mutable history): {@link #setPoints} rewrites the row in place. Nothing links the row to the member's
 * balance except the code path that wrote it, so a rewritten row and the balance silently disagree and nothing records which
 * of the two is right. The event-sourced app stores immutable events instead. {@code balanceAfter} is a copy taken at write
 * time and is not recomputed either.
 */
public final class TransactionRecord {

    /** Type text of an earn row (the same text the event-sourced app uses for its event type). */
    public static final String EARNED = "PointsEarned";

    /** Type text of a redeem row. */
    public static final String REDEEMED = "PointsRedeemed";

    private final String transactionId;
    private final int version;
    private final String type;
    private long points;
    private final String reason;
    private final String recordedAt;
    private final long balanceAfter;

    /**
     * Creates a row.
     *
     * @param transactionId the id {@code TX-} plus six digits from the global counter
     * @param version       the 1-based position in the member's list
     * @param type          {@link #EARNED} or {@link #REDEEMED}
     * @param points        the points of the row (mutable afterwards)
     * @param reason        the reason text
     * @param recordedAt    the UTC ISO-8601 timestamp text
     * @param balanceAfter  the balance after this row at the time it was written
     */
    public TransactionRecord(String transactionId, int version, String type, long points, String reason,
                             String recordedAt, long balanceAfter) {
        this.transactionId = transactionId;
        this.version = version;
        this.type = type;
        this.points = points;
        this.reason = reason;
        this.recordedAt = recordedAt;
        this.balanceAfter = balanceAfter;
    }

    /**
     * Returns the transaction id.
     *
     * @return {@code TX-000001} style id
     */
    public String transactionId() {
        return transactionId;
    }

    /**
     * Returns the version (position in the member's list, from 1).
     *
     * @return the version
     */
    public int version() {
        return version;
    }

    /**
     * Returns the type text.
     *
     * @return {@link #EARNED} or {@link #REDEEMED}
     */
    public String type() {
        return type;
    }

    /**
     * Returns the current points of the row (they may have been rewritten).
     *
     * @return the points
     */
    public long points() {
        return points;
    }

    /**
     * Rewrites the points of the row. BASELINE FLAW: the balance is NOT touched.
     *
     * @param points the new points
     */
    public void setPoints(long points) {
        this.points = points;
    }

    /**
     * Returns the reason text.
     *
     * @return the reason
     */
    public String reason() {
        return reason;
    }

    /**
     * Returns the timestamp text.
     *
     * @return UTC ISO-8601 with seconds
     */
    public String recordedAt() {
        return recordedAt;
    }

    /**
     * Returns the balance after the row as it was when the row was written.
     *
     * @return the stored balance copy
     */
    public long balanceAfter() {
        return balanceAfter;
    }

    /**
     * Returns the signed effect of the row on a balance.
     *
     * @return plus the points for an earn row, minus for a redeem row
     */
    public long signedPoints() {
        return EARNED.equals(type) ? points : -points;
    }
}
