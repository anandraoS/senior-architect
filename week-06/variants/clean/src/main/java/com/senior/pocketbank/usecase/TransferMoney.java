package com.senior.pocketbank.usecase;

/**
 * Use-case ring, INPUT boundary: the way the outside asks for a money transfer. The controller (outer ring) depends on this
 * interface and on {@link TransferOutputBoundary}; it does not know the interactor class.
 *
 * <p>Deviation from the brief's sketch {@code TransferResponse execute(TransferRequest)}: the result is DELIVERED through
 * the output boundary passed per call, because the web presenter is a per-request object that collects the HTTP reply. The
 * return type is therefore void.
 */
public interface TransferMoney {

    /**
     * Executes one transfer request and reports the outcome to {@code output}. Never throws for a business or storage
     * failure: those arrive at {@link TransferOutputBoundary#presentFailure}.
     *
     * @param request the request
     * @param output  where exactly one result is delivered
     */
    void execute(TransferRequest request, TransferOutputBoundary output);
}
