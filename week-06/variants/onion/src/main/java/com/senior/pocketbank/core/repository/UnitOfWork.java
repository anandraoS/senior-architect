package com.senior.pocketbank.core.repository;

import java.util.function.Supplier;

/**
 * Domain-services ring: the transaction boundary as an interface OWNED BY THE DOMAIN RING. The application service opens a
 * unit of work around a whole use case; the outer ring decides how (a Spring transaction for JDBC, a lock plus snapshot for
 * the memory adapter). The inner rings never see a transaction manager, an annotation or a connection.
 *
 * <p>Contract of both methods: the work runs once; if it throws, everything the work wrote through the repositories is
 * undone and the SAME exception is rethrown unchanged. Units of work are not nested.
 */
public interface UnitOfWork {

    /**
     * Runs a read-write unit of work.
     *
     * @param work the work, free to use the repositories
     * @param <T>  the result type
     * @return what the work returned
     */
    <T> T inTransaction(Supplier<T> work);

    /**
     * Runs a read-only unit of work that sees one consistent state (used by the audit, so a concurrent transfer can never
     * make the books look unbalanced). It has a different name than {@link #inTransaction} on purpose: two overloads taking
     * lambdas of the same shape would be ambiguous.
     *
     * @param work the work, must not write
     * @param <T>  the result type
     * @return what the work returned
     */
    <T> T inReadOnlyTransaction(Supplier<T> work);
}
