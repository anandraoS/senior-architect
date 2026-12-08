package com.senior.pocketbank.application.service;

import com.senior.pocketbank.application.port.in.QueryTransferUseCase;
import com.senior.pocketbank.application.port.in.TransferView;
import com.senior.pocketbank.application.port.out.TransferStorePort;
import com.senior.pocketbank.domain.DomainException;

/** Application service implementing {@link QueryTransferUseCase}. Plain class. */
public class QueryTransferService implements QueryTransferUseCase {

    private final TransferStorePort transfers;

    /**
     * Creates the service.
     *
     * @param transfers transfer store port
     */
    public QueryTransferService(TransferStorePort transfers) {
        this.transfers = transfers;
    }

    @Override
    public TransferView getTransfer(String id) {
        return transfers.findTransfer(id).map(Views::transfer).orElseThrow(DomainException.TransferNotFound::new);
    }
}
