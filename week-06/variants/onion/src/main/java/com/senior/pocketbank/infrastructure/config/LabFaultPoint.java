package com.senior.pocketbank.infrastructure.config;

import com.senior.pocketbank.application.FaultSwitch;
import com.senior.pocketbank.core.repository.FailurePoint;
import com.senior.pocketbank.core.repository.FaultPoint;

/**
 * Infrastructure (configuration adapter): the lab bean behind the failure-injection seam (ADR-011). It implements the
 * domain ring's {@link FaultPoint} (called by the transfer code) and the application ring's {@link FaultSwitch} (used by the
 * lab application service to arm it). While a point is armed every transfer that reaches it fails; nothing is armed at
 * start, and without lab mode nothing can arm it.
 */
public final class LabFaultPoint implements FaultPoint, FaultSwitch {

    private volatile FailurePoint armed = FailurePoint.NONE;

    @Override
    public void reach(FailurePoint point) {
        FailurePoint current = armed;
        if (current != FailurePoint.NONE && current == point) {
            throw new InjectedFailureException(point);
        }
    }

    @Override
    public FailurePoint current() {
        return armed;
    }

    @Override
    public void arm(FailurePoint point) {
        this.armed = point;
    }
}
