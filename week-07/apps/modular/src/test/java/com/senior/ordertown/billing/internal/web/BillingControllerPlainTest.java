package com.senior.ordertown.billing.internal.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.senior.ordertown.billing.BillingApi;
import com.senior.ordertown.billing.InvoiceView;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Plain unit tests (no Spring context) of the billing controller against a hand-written {@link BillingApi}. The
 * controller returns the framework's response entity; the tests read it through {@code var} so that this file needs no
 * framework import.
 */
class BillingControllerPlainTest {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private static final InvoiceView FIRST =
            new InvoiceView("INV-000001", "ORD-000001", 50000, 9000, 59000, "INR", "2026-01-15T10:00:00Z");
    private static final InvoiceView SECOND =
            new InvoiceView("INV-000002", "ORD-000002", 120000, 21600, 141600, "INR", "2026-01-15T10:00:01Z");

    /** Hand-written fake of the module API. */
    private static final class FakeBilling implements BillingApi {
        private final List<InvoiceView> invoices;

        FakeBilling(InvoiceView... invoices) {
            this.invoices = List.of(invoices);
        }

        @Override
        public Optional<InvoiceView> findByOrder(String orderId) {
            return invoices.stream().filter(i -> i.orderId().equals(orderId)).findFirst();
        }

        @Override
        public List<InvoiceView> list() {
            return invoices;
        }

        @Override
        public long duplicateEventsIgnored() {
            return 0;
        }
    }

    @Test
    void listAnswers200WithAnInvoicesArray() throws Exception {
        var response = new BillingController(new FakeBilling(FIRST, SECOND)).list();

        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getHeaders().getFirst("Content-Type").startsWith("application/json"));
        JsonNode root = MAPPER.readTree(response.getBody());
        assertEquals(2, root.get("invoices").size());
        assertEquals("INV-000001", root.get("invoices").get(0).get("invoiceId").stringValue());
        assertEquals("INV-000002", root.get("invoices").get(1).get("invoiceId").stringValue());
    }

    @Test
    void emptyListAnswersAnEmptyArray() throws Exception {
        var response = new BillingController(new FakeBilling()).list();

        JsonNode root = MAPPER.readTree(response.getBody());
        assertTrue(root.get("invoices").isArray());
        assertEquals(0, root.get("invoices").size());
    }

    @Test
    void getAnswersTheInvoiceWithTheContractFieldOrder() throws Exception {
        var response = new BillingController(new FakeBilling(FIRST)).get("ORD-000001");

        assertEquals(200, response.getStatusCode().value());
        JsonNode root = MAPPER.readTree(response.getBody());
        List<String> names = new ArrayList<>();
        for (String name : root.propertyNames()) {
            names.add(name);
        }
        assertEquals(List.of("invoiceId", "orderId", "subtotalMinor", "taxMinor", "totalMinor", "currency", "issuedAt"),
                names);
        assertEquals(59000, root.get("totalMinor").longValue());
        assertEquals("INR", root.get("currency").stringValue());
    }

    @Test
    void getOfAnOrderWithoutInvoiceIsNotFound() {
        BillingController controller = new BillingController(new FakeBilling(FIRST));

        DomainException e = assertThrows(DomainException.class, () -> controller.get("ORD-000009"));
        assertEquals(ErrorKind.NOT_FOUND, e.kind());
        assertEquals("invoice_not_found", e.code());
    }

    @Test
    void notFoundMessageDoesNotEchoTheRequestedId() {
        BillingController controller = new BillingController(new FakeBilling());

        DomainException e = assertThrows(DomainException.class, () -> controller.get("<script>alert(1)</script>"));
        assertFalse(e.getMessage().contains("script"));
    }
}
