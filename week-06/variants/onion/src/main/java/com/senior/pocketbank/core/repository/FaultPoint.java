package com.senior.pocketbank.core.repository;

/**
 * Domain-services ring: the failure-injection seam (ADR-011). The transfer code calls {@link #reach} at the two injection
 * points; the lab bean of the outer ring throws when that point is armed. In production wiring nothing is ever armed.
 */
@FunctionalInterface
public interface FaultPoint {

    /**
     * Called by the transfer code when it reaches a point. May throw a {@link RuntimeException} to simulate a crash.
     *
     * @param point the point reached
     */
    void reach(FailurePoint point);
}
