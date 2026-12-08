package com.senior.coinledger.domain;

/**
 * Domain exception: a redeem asks for more points than the wallet holds (HTTP 422 {@code insufficient_points}). This is the
 * invariant "the balance never goes below zero".
 */
public final class InsufficientPointsException extends DomainException {

    private static final long serialVersionUID = 1L;

    private final long balance;
    private final long requested;

    /**
     * Creates the exception.
     *
     * @param balance   the balance at decision time
     * @param requested the points the command wanted to redeem
     */
    public InsufficientPointsException(long balance, long requested) {
        super("cannot redeem " + requested + " points, the balance is " + balance);
        this.balance = balance;
        this.requested = requested;
    }

    /**
     * The balance the decision was taken against.
     *
     * @return the balance
     */
    public long balance() {
        return balance;
    }

    /**
     * The points the command asked for.
     *
     * @return the requested points
     */
    public long requested() {
        return requested;
    }
}
