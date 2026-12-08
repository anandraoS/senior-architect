package com.senior.ordertown.fulfilment.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.fulfilment.FulfilmentPort;
import com.senior.ordertown.fulfilment.ShipmentReceipt;
import com.senior.ordertown.fulfilment.ShipmentRequest;
import com.senior.ordertown.fulfilment.internal.local.LocalFulfilmentPort;
import com.senior.ordertown.fulfilment.internal.local.LocalShipmentLedger;
import com.senior.ordertown.fulfilment.internal.remote.HttpFulfilmentPort;
import com.senior.ordertown.shared.Resettable;
import com.senior.ordertown.shared.StockLine;

/**
 * Plain unit tests of the bean methods of {@link PortSelection}, called directly without a Spring context. Which method
 * runs for which {@code ordertown.fulfilment.mode} is the framework's job (the conditional annotations) and is covered
 * by the context tests of the behaviour suite; here the factories themselves are checked.
 */
class PortSelectionPlainTest {

    private static final ShipmentRequest REQUEST =
            new ShipmentRequest("ORD-000001", java.util.List.of(new StockLine("P1", 2)));

    private final PortSelection selection = new PortSelection();

    @Test
    void inProcessPortShipsThroughTheLedgerItWasGiven() {
        LocalShipmentLedger ledger = selection.localShipmentLedger();
        FulfilmentPort port = selection.localFulfilmentPort(ledger);

        assertInstanceOf(LocalFulfilmentPort.class, port);
        ShipmentReceipt receipt = port.ship(REQUEST);
        assertEquals("SHP-000001", receipt.shipmentId());
        assertEquals(1, ledger.size());
    }

    @Test
    void theLedgerIsResettableSoALabResetRestartsTheSequence() {
        LocalShipmentLedger ledger = selection.localShipmentLedger();
        FulfilmentPort port = selection.localFulfilmentPort(ledger);
        port.ship(REQUEST);

        Resettable resettable = ledger;
        resettable.reset();

        assertEquals("SHP-000001", port.ship(REQUEST).shipmentId());
    }

    @Test
    void remoteBeanMethodBuildsTheHttpAdapter() {
        FulfilmentPort port = selection.httpFulfilmentPort("http://127.0.0.1:20703", 500, 2000);
        assertInstanceOf(HttpFulfilmentPort.class, port);
    }

    @Test
    void anUnsupportedModeIsRefusedWithAMessageThatNamesTheProperty() {
        IllegalStateException refusal =
                assertThrows(IllegalStateException.class, () -> selection.unsupportedFulfilmentMode("bogus"));
        assertEquals("ordertown.fulfilment.mode must be in-process or remote", refusal.getMessage());
    }

    @Test
    void remoteBeanMethodRejectsNonPositiveTimeouts() {
        assertThrows(IllegalArgumentException.class, () -> selection.httpFulfilmentPort("http://127.0.0.1:20703", 0, 2000));
        assertThrows(IllegalArgumentException.class, () -> selection.httpFulfilmentPort("http://127.0.0.1:20703", 500, -1));
    }
}
