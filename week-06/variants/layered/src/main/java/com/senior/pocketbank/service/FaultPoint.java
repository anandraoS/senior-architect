package com.senior.pocketbank.service;

/**
 * The failure-injection seam (architectural role: interface of the service layer, implemented by a lab bean in the
 * {@code config} package; ADR-011). The transfer code calls {@link #reach(FailurePoint)} at the two injection points;
 * an implementation either returns or throws an unchecked exception that rolls the transaction back. In the layered
 * variant this is the ONE interface a business class depends on for its own sake: everything else is concrete.
 */
public interface FaultPoint {

    /**
     * Called by the transfer code when it reaches an injection point.
     *
     * @param point the point that was reached ({@link FailurePoint#AFTER_DEBIT} or {@link FailurePoint#AFTER_CREDIT})
     */
    void reach(FailurePoint point);
}
