package com.senior.pocketbank.config;

import org.springframework.stereotype.Component;

import com.senior.pocketbank.model.InjectedFailureException;
import com.senior.pocketbank.service.FailurePoint;
import com.senior.pocketbank.service.FaultPoint;

/**
 * The lab implementation of the failure seam (architectural role: outer-layer bean implementing the service layer's
 * {@link FaultPoint}; ADR-011). It always exists, so the transfer service has a collaborator in every run; while the lab
 * is disabled nobody can arm it and {@link #reach} never throws. The armed point is one volatile field: it is set by the
 * lab controller and read by transfer threads.
 */
@Component
public class LabFaultPoint implements FaultPoint {

    private volatile FailurePoint failureAt = FailurePoint.NONE;

    /**
     * Arms a failure point ({@link FailurePoint#NONE} disarms).
     *
     * @param point the point where every following transfer fails
     */
    public void setFailureAt(FailurePoint point) {
        this.failureAt = point;
    }

    /** The armed point, {@link FailurePoint#NONE} when none is armed. */
    public FailurePoint failureAt() {
        return failureAt;
    }

    @Override
    public void reach(FailurePoint point) {
        if (point != FailurePoint.NONE && point == failureAt) {
            throw new InjectedFailureException(point.name());
        }
    }
}
