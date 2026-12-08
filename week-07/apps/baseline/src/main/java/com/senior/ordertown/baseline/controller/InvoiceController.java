package com.senior.ordertown.baseline.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.baseline.config.ApiResponses;
import com.senior.ordertown.baseline.model.InvoiceRecord;
import com.senior.ordertown.baseline.service.BillingService;

/**
 * Controller (area billing): {@code GET /api/v1/invoices} and {@code GET /api/v1/invoices/{orderId}}.
 *
 * <p>BASELINE FLAW: the web layer holds the mutable {@link InvoiceRecord} of the billing area; in the modular app the
 * billing controller is private to {@code billing.internal.web} and shows an immutable {@code InvoiceView}.
 */
@RestController
@RequestMapping("/api/v1")
public class InvoiceController {

    private final BillingService billingService;

    /**
     * Creates the controller.
     *
     * @param billingService the billing service
     */
    public InvoiceController(BillingService billingService) {
        this.billingService = billingService;
    }

    /** All invoices ordered by invoice id. */
    @GetMapping("/invoices")
    public ResponseEntity<String> list() {
        List<Object> views = new ArrayList<>();
        for (InvoiceRecord invoice : billingService.list()) {
            views.add(invoice.toView());
        }
        return ApiResponses.ok(ApiResponses.field("invoices", views));
    }

    /**
     * The invoice of an order.
     *
     * @param orderId the order id
     * @return 200 with the invoice, or 404 invoice_not_found
     */
    @GetMapping("/invoices/{orderId}")
    public ResponseEntity<String> getByOrder(@PathVariable("orderId") String orderId) {
        return ApiResponses.ok(billingService.getByOrder(orderId).toView());
    }
}
