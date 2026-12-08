package com.senior.pocketbank.usecase;

/**
 * Use-case ring, port: the framework-free seam for failure injection (ADR-011). The transfer interactor calls
 * {@link #reach} at the two injection points; an implementation in the outermost ring (the lab bean) decides whether to
 * throw. In production nothing arms it, so the call is a no-op.
 */
public interface FaultPoint {

    /**
     * Announces that the transfer reached a point.
     *
     * @param point the point reached
     * @throws RuntimeException when the lab armed exactly this point (the use case then rolls back and reports a failure)
     */
    void reach(FailurePoint point);
}
