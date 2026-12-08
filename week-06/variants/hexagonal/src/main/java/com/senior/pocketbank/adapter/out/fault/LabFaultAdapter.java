package com.senior.pocketbank.adapter.out.fault;

import com.senior.pocketbank.application.port.out.FailurePoint;
import com.senior.pocketbank.application.port.out.FaultPort;
import com.senior.pocketbank.domain.InjectedFailureException;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Driven adapter implementing {@link FaultPort}: holds the armed failure point and throws an
 * {@link InjectedFailureException} when a transfer reaches exactly that point. It starts disarmed and only the lab
 * controller (present only in lab mode) ever arms it. Thread-safe: the armed point is one atomic reference.
 */
public final class LabFaultAdapter implements FaultPort {

    private final AtomicReference<FailurePoint> armed = new AtomicReference<>(FailurePoint.NONE);

    @Override
    public void reach(FailurePoint point) {
        if (point != FailurePoint.NONE && armed.get() == point) {
            throw new InjectedFailureException(point.name());
        }
    }

    /**
     * Arms a failure point (or disarms with {@link FailurePoint#NONE}).
     *
     * @param point the point to arm
     */
    public void arm(FailurePoint point) {
        armed.set(point);
    }

    /**
     * The currently armed point.
     *
     * @return the point, NONE when disarmed
     */
    public FailurePoint armed() {
        return armed.get();
    }
}
