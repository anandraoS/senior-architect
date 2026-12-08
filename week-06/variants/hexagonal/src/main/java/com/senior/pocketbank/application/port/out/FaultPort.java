package com.senior.pocketbank.application.port.out;

/**
 * Output port (driven side): the failure-injection seam. The transfer service calls {@link #reach} at the two injection
 * points; the lab adapter decides whether the call throws. Without lab mode the adapter never throws.
 */
public interface FaultPort {

    /**
     * Declares that the transfer reached a point; throws a RuntimeException when this point is armed.
     *
     * @param point the point reached
     */
    void reach(FailurePoint point);
}
