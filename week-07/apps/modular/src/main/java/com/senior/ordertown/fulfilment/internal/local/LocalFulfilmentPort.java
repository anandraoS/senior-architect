package com.senior.ordertown.fulfilment.internal.local;

import java.util.Objects;

import com.senior.ordertown.fulfilment.FulfilmentPort;
import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentRequest;

/**
 * Module internal (fulfilment, adapter): the in-process implementation of {@link FulfilmentPort}. It "ships" by asking
 * its {@link LocalShipmentLedger} for the receipt of the order: ids {@code SHP-} and {@code TRK-} plus six digits,
 * carrier {@code SIMPOST}, status {@code SHIPPED}, idempotent per order id. It never fails.
 *
 * <p>Deliberate difference to the extracted service: this adapter does not compare the lines of a repeated request (the
 * service answers 409 {@code shipment_conflict} for different lines). The subscriber always sends the lines it
 * remembered, so the case cannot occur in the monolith; the difference is listed as a known parity gap.
 */
public final class LocalFulfilmentPort implements FulfilmentPort {

    private final LocalShipmentLedger ledger;

    /**
     * Creates the adapter.
     *
     * @param ledger the sequence and the receipts of this process
     */
    public LocalFulfilmentPort(LocalShipmentLedger ledger) {
        this.ledger = Objects.requireNonNull(ledger, "ledger");
    }

    @Override
    public ShipmentReceipt ship(ShipmentRequest request) {
        return ledger.shipmentFor(request.orderId());
    }
}
