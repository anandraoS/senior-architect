package com.senior.pocketbank.usecase;

import com.senior.pocketbank.entity.Identifiers;
import com.senior.pocketbank.entity.TransferNotFoundException;

/** Use-case ring, interactor: read one stored transfer. */
public final class GetTransfer {

    private final TransferGateway transfers;

    /**
     * Creates the interactor.
     *
     * @param transfers transfer gateway
     */
    public GetTransfer(TransferGateway transfers) {
        this.transfers = transfers;
    }

    /**
     * Reads one transfer.
     *
     * @param id the transfer id as sent by the client
     * @return the transfer
     * @throws TransferNotFoundException when the id is ill-formed or no such transfer exists (the same answer for both)
     */
    public TransferResponse execute(String id) {
        if (!Identifiers.isTransferId(id)) {
            throw new TransferNotFoundException();
        }
        return transfers.findById(id).map(TransferResponse::from).orElseThrow(TransferNotFoundException::new);
    }
}
