package com.senior.pocketbank.application;

import com.senior.pocketbank.core.repository.FailurePoint;

/**
 * Application ring port: the lab's remote control of the failure-injection seam. The application ring owns this small
 * interface so the web adapter can arm a failure through the application service without ever touching the lab bean that
 * implements both this switch and the domain ring's {@code FaultPoint}.
 */
public interface FaultSwitch {

    /**
     * The armed point.
     *
     * @return the current failure point, {@code NONE} when nothing is armed
     */
    FailurePoint current();

    /**
     * Arms a point.
     *
     * @param point the point to arm, {@code NONE} disarms
     */
    void arm(FailurePoint point);
}
