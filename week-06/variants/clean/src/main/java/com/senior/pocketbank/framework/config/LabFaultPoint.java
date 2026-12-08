package com.senior.pocketbank.framework.config;

import java.util.concurrent.atomic.AtomicReference;

import com.senior.pocketbank.usecase.FailurePoint;
import com.senior.pocketbank.usecase.FaultPoint;

/**
 * Framework ring: implements the use-case ring's {@link FaultPoint} seam (ADR-011). Holds the armed failure point; while it
 * is armed, EVERY transfer that reaches that point throws an {@link InjectedFailureException}. The bean always exists (the
 * interactor needs a FaultPoint) but only the lab controller can arm it, so without lab mode it stays at NONE.
 */
public final class LabFaultPoint implements FaultPoint {

    private final AtomicReference<FailurePoint> armed = new AtomicReference<>(FailurePoint.NONE);

    @Override
    public void reach(FailurePoint point) {
        if (point != FailurePoint.NONE && armed.get() == point) {
            throw new InjectedFailureException(point);
        }
    }

    /**
     * The currently armed point.
     *
     * @return the point, NONE when disarmed
     */
    public FailurePoint current() {
        return armed.get();
    }

    /**
     * Arms or disarms a point.
     *
     * @param point the new point, NONE disarms
     */
    public void arm(FailurePoint point) {
        armed.set(point);
    }
}
