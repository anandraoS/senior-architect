package com.senior.payplay.domain;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Enums, exceptions and the order catalog: the small value types of the domain. */
class DomainBasicsTest {

    @Test
    void terminalStatusesAreExactlyDeclinedFailedRefunded() {
        Set<PaymentStatus> terminal = EnumSet.noneOf(PaymentStatus.class);
        for (PaymentStatus s : PaymentStatus.values()) {
            if (s.terminal()) {
                terminal.add(s);
            }
        }
        assertEquals(EnumSet.of(PaymentStatus.DECLINED, PaymentStatus.FAILED, PaymentStatus.REFUNDED), terminal);
    }

    @Test
    void settledStatusesAreEverythingExceptCreatedPendingUnknown() {
        Set<PaymentStatus> settled = EnumSet.noneOf(PaymentStatus.class);
        for (PaymentStatus s : PaymentStatus.values()) {
            if (s.settled()) {
                settled.add(s);
            }
        }
        assertEquals(EnumSet.of(PaymentStatus.SUCCEEDED, PaymentStatus.DECLINED, PaymentStatus.FAILED,
                PaymentStatus.PARTIALLY_REFUNDED, PaymentStatus.REFUNDED), settled);
    }

    @Test
    void enumsHaveTheContractSizes() {
        assertEquals(3, PaymentMethod.values().length);
        assertEquals(8, PaymentStatus.values().length);
        assertEquals(10, PaymentTrigger.values().length);
    }

    @Test
    void paymentMethodParseAcceptsOnlyTheExactUpperCaseName() {
        assertEquals(Optional.of(PaymentMethod.CARD), PaymentMethod.parse("CARD"));
        assertEquals(Optional.of(PaymentMethod.UPI), PaymentMethod.parse("UPI"));
        assertEquals(Optional.of(PaymentMethod.WALLET), PaymentMethod.parse("WALLET"));
    }

    @Test
    void paymentMethodParseRejectsNullBlankLowerCaseAndPaddedValues() {
        assertTrue(PaymentMethod.parse(null).isEmpty());
        assertTrue(PaymentMethod.parse("").isEmpty());
        assertTrue(PaymentMethod.parse("card").isEmpty());
        assertTrue(PaymentMethod.parse(" CARD").isEmpty());
        assertTrue(PaymentMethod.parse("CRYPTO").isEmpty());
    }

    @Test
    void payPlayExceptionCarriesStatusAndCode() {
        PayPlayException ex = new PayPlayException(422, "amount_mismatch", "msg");
        assertEquals(422, ex.httpStatus());
        assertEquals("amount_mismatch", ex.code());
        assertEquals("msg", ex.getMessage());
        assertTrue(new IllegalTransitionException(PaymentStatus.CREATED, PaymentTrigger.REFUND_FULL)
                instanceof PayPlayException);
    }

    @Test
    void orderCatalogHoldsTheThreeFixtureOrders() {
        OrderCatalog catalog = new OrderCatalog();
        assertEquals(new Order("O1", 99_900L, "INR"), catalog.find("O1").orElseThrow());
        assertEquals(new Order("O2", 250_000L, "INR"), catalog.find("O2").orElseThrow());
        assertEquals(new Order("O3", 4_950L, "INR"), catalog.find("O3").orElseThrow());
    }

    @Test
    void orderCatalogAllIsAscendingAndAllInr() {
        List<Order> all = new OrderCatalog().all();
        assertEquals(List.of("O1", "O2", "O3"), all.stream().map(Order::orderId).toList());
        for (Order o : all) {
            assertEquals("INR", o.currency());
        }
    }

    @Test
    void orderCatalogFindRejectsUnknownNullAndWrongCase() {
        OrderCatalog catalog = new OrderCatalog();
        assertTrue(catalog.find("O4").isEmpty());
        assertTrue(catalog.find(null).isEmpty());
        assertTrue(catalog.find("o1").isEmpty());
        assertTrue(catalog.find("").isEmpty());
    }

    @Test
    void orderCatalogListIsUnmodifiable() {
        List<Order> all = new OrderCatalog().all();
        assertThrows(UnsupportedOperationException.class, () -> all.add(new Order("O9", 1, "INR")));
        assertFalse(all.isEmpty());
    }
}
