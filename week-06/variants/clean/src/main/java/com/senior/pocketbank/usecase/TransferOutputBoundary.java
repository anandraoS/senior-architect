package com.senior.pocketbank.usecase;

/**
 * Use-case ring, OUTPUT boundary: the interface the interactor calls to deliver its result. The use case owns it (that is
 * the dependency inversion of Clean Architecture): the interactor depends on this interface, the web adapter's presenter
 * implements it. The interactor calls exactly ONE of the three methods, exactly once, per request.
 */
public interface TransferOutputBoundary {

    /**
     * A new transfer was applied and committed.
     *
     * @param response the transfer
     */
    void presentSuccess(TransferResponse response);

    /**
     * The same request had already been applied; nothing moved this time.
     *
     * @param response the stored transfer
     */
    void presentReplay(TransferResponse response);

    /**
     * The transfer did not happen and nothing was changed.
     *
     * @param failure the classified failure
     */
    void presentFailure(TransferFailure failure);
}
