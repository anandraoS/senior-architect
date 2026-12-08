package com.senior.coinledger.domain;

import java.util.List;

/**
 * Aggregate state of one member's wallet: the fold of the member's events (a value object, immutable).
 *
 * <p>The state is never stored as the source of truth; it is always recomputed from events (optionally starting from a
 * snapshot). {@link #apply(WalletEvent)} only records what happened and NEVER validates: validation belongs to the
 * decision ({@link WalletRules}), before the event exists. That is what lets history written under older rules be
 * replayed without being rejected.
 *
 * @param memberId the member id
 * @param balance  the points held after the last applied event
 * @param version  the number of events applied (0 for a member without events)
 */
public record WalletState(String memberId, long balance, int version) {

    /**
     * The state of a member without events.
     *
     * @param memberId the member id
     * @return balance 0, version 0
     */
    public static WalletState empty(String memberId) {
        return new WalletState(memberId, 0L, 0);
    }

    /**
     * Applies one event: earned adds, redeemed subtracts, the version grows by one. Never validates.
     *
     * @param event the event
     * @return the next state
     */
    public WalletState apply(WalletEvent event) {
        long next = switch (event) {
            case PointsEarned earned -> balance + earned.points();
            case PointsRedeemed redeemed -> balance - redeemed.points();
        };
        return new WalletState(memberId, next, version + 1);
    }

    /**
     * Folds events onto a starting state (a snapshot or the empty state).
     *
     * @param memberId the member id (used when {@code from} is null)
     * @param from     the starting state, or null for the empty state
     * @param events   the events AFTER the starting state, in version order
     * @return the resulting state
     * @throws IllegalArgumentException when {@code from} belongs to another member
     */
    public static WalletState rehydrate(String memberId, WalletState from, List<? extends WalletEvent> events) {
        WalletState state = from == null ? empty(memberId) : from;
        if (!state.memberId().equals(memberId)) {
            throw new IllegalArgumentException("the starting state belongs to another member");
        }
        for (WalletEvent event : events) {
            state = state.apply(event);
        }
        return state;
    }
}
