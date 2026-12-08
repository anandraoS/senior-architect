package com.senior.coinledger.domain;

import java.util.regex.Pattern;

/**
 * The business rules of the wallet (domain service of pure static functions).
 *
 * <p>A decision takes the current state and a request and either returns the event that now happens or throws a
 * {@link DomainException}. No I/O, no clock, no ids: the same inputs always give the same answer, which is what makes
 * given-when-then tests trivial. Also owns the id and text formats of the contract.
 */
public final class WalletRules {

    /** Smallest points value of one command. */
    public static final long MIN_POINTS = 1;

    /** Largest points value of one command. */
    public static final long MAX_POINTS = 1_000_000;

    /** The reason used when a command gives none. */
    public static final String DEFAULT_REASON = "UNSPECIFIED";

    /** The reason of an event upcast from the legacy schema. */
    public static final String LEGACY_REASON = "LEGACY";

    private static final Pattern MEMBER_ID = Pattern.compile("M[0-9]{1,6}");
    private static final Pattern REASON = Pattern.compile("[A-Za-z0-9 _.-]{1,40}");
    private static final Pattern COMMAND_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private WalletRules() {
    }

    /**
     * Decides an earn command.
     *
     * @param state  the current state (not consulted: earning never fails on the balance)
     * @param points the points requested
     * @param reason the reason, or null for {@link #DEFAULT_REASON}
     * @return the event that happens
     * @throws InvalidPointsException   when the points are outside the range
     * @throws IllegalArgumentException when a non-null reason does not match the reason format (the web layer validates first)
     */
    public static WalletEvent decideEarn(WalletState state, long points, String reason) {
        requirePointsInRange(points);
        return new PointsEarned(points, resolveReason(reason));
    }

    /**
     * Decides a redeem command.
     *
     * @param state  the current state
     * @param points the points requested
     * @param reason the reason, or null for {@link #DEFAULT_REASON}
     * @return the event that happens
     * @throws InvalidPointsException      when the points are outside the range
     * @throws InsufficientPointsException when the points are greater than the balance (the balance never goes below zero)
     * @throws IllegalArgumentException    when a non-null reason does not match the reason format
     */
    public static WalletEvent decideRedeem(WalletState state, long points, String reason) {
        requirePointsInRange(points);
        if (points > state.balance()) {
            throw new InsufficientPointsException(state.balance(), points);
        }
        return new PointsRedeemed(points, resolveReason(reason));
    }

    /**
     * Checks the points range only (used by callers that must report {@code invalid_points} before any other check).
     *
     * @param points the points
     * @throws InvalidPointsException when outside {@link #MIN_POINTS}..{@link #MAX_POINTS}
     */
    public static void requirePointsInRange(long points) {
        if (points < MIN_POINTS || points > MAX_POINTS) {
            throw new InvalidPointsException(points);
        }
    }

    /**
     * Tests a member id.
     *
     * @param value the candidate
     * @return true for {@code M} plus one to six digits
     */
    public static boolean validMemberId(String value) {
        return value != null && MEMBER_ID.matcher(value).matches();
    }

    /**
     * Tests a reason.
     *
     * @param value the candidate
     * @return true for 1..40 characters of letters, digits, space, underscore, dot and hyphen
     */
    public static boolean validReason(String value) {
        return value != null && REASON.matcher(value).matches();
    }

    /**
     * Tests a command id (idempotency key).
     *
     * @param value the candidate
     * @return true for 1..64 characters of letters, digits, underscore and hyphen
     */
    public static boolean validCommandId(String value) {
        return value != null && COMMAND_ID.matcher(value).matches();
    }

    private static String resolveReason(String reason) {
        if (reason == null) {
            return DEFAULT_REASON;
        }
        if (!validReason(reason)) {
            throw new IllegalArgumentException("the reason does not match the reason format");
        }
        return reason;
    }
}
