package com.senior.pocketbank.usecase;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Test helper (hand-written fake): a {@link FaultPoint} that throws when the armed point is reached. It is the fault
 * injection of the use-case tests, the same role the lab bean plays in the running application, without any framework.
 */
public final class ScriptedFaultPoint implements FaultPoint {

    private volatile FailurePoint armed = FailurePoint.NONE;
    private final AtomicInteger reached = new AtomicInteger();

    /** Arms a point; NONE disarms. */
    public void arm(FailurePoint point) {
        armed = point;
    }

    /** How many times any point was announced. */
    public int reachedCount() {
        return reached.get();
    }

    @Override
    public void reach(FailurePoint point) {
        reached.incrementAndGet();
        if (point != FailurePoint.NONE && point == armed) {
            throw new IllegalStateException("scripted failure at " + point);
        }
    }
}
