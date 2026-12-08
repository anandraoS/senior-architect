package com.senior.coinledger.domain;

/**
 * Domain exception: the number of points of a command is outside {@link WalletRules#MIN_POINTS}..{@link WalletRules#MAX_POINTS}
 * (HTTP 422 {@code invalid_points}).
 */
public final class InvalidPointsException extends DomainException {

    private static final long serialVersionUID = 1L;

    private final long points;

    /**
     * Creates the exception.
     *
     * @param points the rejected value
     */
    public InvalidPointsException(long points) {
        super("points must be between " + WalletRules.MIN_POINTS + " and " + WalletRules.MAX_POINTS);
        this.points = points;
    }

    /**
     * The rejected value.
     *
     * @return the points that were refused
     */
    public long points() {
        return points;
    }
}
