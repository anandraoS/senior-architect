package com.senior.coinledger.domain;

/**
 * Domain event of the wallet aggregate: an immutable fact that already happened, named in the past tense.
 *
 * <p>The event is the CURRENT-schema shape (points and reason). Older stored shapes are upcast to this type on read
 * by the application layer; the domain never sees a legacy shape. The interface is sealed so that every
 * {@code switch} over events is checked for completeness by the compiler.
 */
public sealed interface WalletEvent permits PointsEarned, PointsRedeemed {

    /**
     * The number of points this event moves (always positive; the event type gives the sign).
     *
     * @return the points
     */
    long points();

    /**
     * The business reason of the movement ({@link WalletRules#LEGACY_REASON} for upcast legacy events).
     *
     * @return the reason text
     */
    String reason();
}
