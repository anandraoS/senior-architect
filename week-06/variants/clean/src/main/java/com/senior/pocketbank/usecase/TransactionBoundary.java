package com.senior.pocketbank.usecase;

import java.util.function.Supplier;

/**
 * Use-case ring, port: the transaction scope. The interactor decides WHAT belongs in one all-or-nothing unit and wraps it
 * with {@link #execute}; the outermost ring decides HOW (a JDBC transaction, or a snapshot with rollback in memory). The
 * interface is owned by this ring, so the use case never imports a transaction API.
 */
public interface TransactionBoundary {

    /**
     * Runs the work as one unit: if it throws, every change it made is undone and the exception propagates unchanged.
     *
     * @param work the unit of work
     * @param <T>  result type
     * @return what the work returned
     */
    <T> T execute(Supplier<T> work);
}
