package com.senior.parcelpath.core.domain;

import java.util.Optional;

/**
 * Lifecycle status of a parcel. The only legal moves are CREATED to IN_TRANSIT, IN_TRANSIT to IN_TRANSIT (another
 * scan) or DELIVERED; DELIVERED is final. Nothing can ever move back to CREATED.
 */
public enum ParcelStatus {
    CREATED,
    IN_TRANSIT,
    DELIVERED;

    /**
     * Tells whether an event with status {@code next} may follow the current status.
     *
     * @param next the status of the proposed event
     * @return true when the transition is legal
     */
    public boolean canBeFollowedBy(ParcelStatus next) {
        return switch (this) {
            case CREATED -> next == IN_TRANSIT;
            case IN_TRANSIT -> next == IN_TRANSIT || next == DELIVERED;
            case DELIVERED -> false;
        };
    }

    /**
     * Parses a status name. Only the exact upper-case enum name is accepted (no trimming, no case folding).
     *
     * @param s the text, may be {@code null}
     * @return the status, or empty when {@code s} is null or not an exact name
     */
    public static Optional<ParcelStatus> parse(String s) {
        if (s == null) {
            return Optional.empty();
        }
        for (ParcelStatus status : values()) {
            if (status.name().equals(s)) {
                return Optional.of(status);
            }
        }
        return Optional.empty();
    }
}
