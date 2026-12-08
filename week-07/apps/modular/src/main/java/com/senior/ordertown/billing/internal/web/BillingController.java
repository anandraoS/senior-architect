package com.senior.ordertown.billing.internal.web;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.billing.BillingApi;
import com.senior.ordertown.billing.InvoiceView;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Module internal (billing, web adapter): the read-only HTTP endpoints of the module, {@code GET /api/v1/invoices} and
 * {@code GET /api/v1/invoices/{orderId}}. It talks to the module through the public {@link BillingApi} and builds the JSON
 * text itself with {@link ApiJson}, so the field order and the status are under the module's control. Failures are
 * {@link DomainException}s; the platform's exception handler turns them into the contract error body.
 */
@RestController
@RequestMapping("/api/v1")
public class BillingController {

    private final BillingApi billing;

    /**
     * Creates the controller.
     *
     * @param billing the module API
     */
    public BillingController(BillingApi billing) {
        this.billing = billing;
    }

    /**
     * All invoices ordered by invoice id.
     *
     * @return 200 with {@code {"invoices":[...]}}
     */
    @GetMapping("/invoices")
    public ResponseEntity<String> list() {
        return json(ApiJson.write(Map.of("invoices", billing.list())));
    }

    /**
     * The invoice of one order.
     *
     * @param orderId the order id from the path (any text: an unknown value is simply not found)
     * @return 200 with the invoice
     * @throws DomainException 404 {@code invoice_not_found} when the order has no invoice
     */
    @GetMapping("/invoices/{orderId}")
    public ResponseEntity<String> get(@PathVariable("orderId") String orderId) {
        InvoiceView invoice = billing.findByOrder(orderId)
                .orElseThrow(() -> new DomainException(ErrorKind.NOT_FOUND, "invoice_not_found",
                        "no invoice exists for this order"));
        return json(ApiJson.write(invoice));
    }

    private static ResponseEntity<String> json(String body) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
