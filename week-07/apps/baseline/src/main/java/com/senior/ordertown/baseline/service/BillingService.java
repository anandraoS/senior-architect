package com.senior.ordertown.baseline.service;

import java.time.Clock;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.config.FailureSwitch;
import com.senior.ordertown.baseline.config.Fixture;
import com.senior.ordertown.baseline.config.Timestamps;
import com.senior.ordertown.baseline.model.InvoiceRecord;
import com.senior.ordertown.baseline.model.OrderRecord;
import com.senior.ordertown.baseline.repository.InvoiceRepository;

/**
 * Service (area billing): issues the simulated invoice and reads invoices for the web layer.
 *
 * <p>BASELINE FLAW 1 (cycle): {@link #issueInvoice} is called by {@code OrderService.place} and calls BACK into
 * {@code OrderService.markInvoiced} to move the order to {@code INVOICED}. {@code OrderService -> BillingService ->
 * OrderService} cannot even be built with constructor injection, so the back reference is a setter with {@code @Lazy}.
 * The modular app has no such edge: billing publishes {@code InvoiceIssued} and the ordering module's own subscriber moves
 * the order.
 *
 * <p>BASELINE FLAW 2 (no isolation, no compensation): while {@code billing} is armed in the lab ({@code POST /lab/fail}), this method
 * throws, the exception travels up through {@code OrderService.place} to the client, and the order stays {@code CONFIRMED}
 * with its stock reserved, because nobody undoes the earlier steps and nobody can retry later.
 */
@Service
public class BillingService {

    private final InvoiceRepository invoiceRepository;
    private final FailureSwitch failureSwitch;
    private final Clock clock;
    private OrderService orderService;

    /**
     * Creates the service (the order service is attached by {@link #setOrderService}).
     *
     * @param invoiceRepository the invoice store
     * @param failureSwitch     the lab failure switch
     * @param clock             the injected clock
     */
    public BillingService(InvoiceRepository invoiceRepository, FailureSwitch failureSwitch, Clock clock) {
        this.invoiceRepository = invoiceRepository;
        this.failureSwitch = failureSwitch;
        this.clock = clock;
    }

    /**
     * Attaches the order service: the setter and the lazy proxy are the price of the {@code OrderService <->
     * BillingService} cycle (BASELINE FLAW).
     *
     * @param orderService the order service (a lazy proxy under Spring)
     */
    @Autowired
    public void setOrderService(@Lazy OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * The tax rule: 18 percent of the subtotal, rounded half up with integer arithmetic.
     *
     * @param subtotalMinor the subtotal in minor units
     * @return the tax in minor units
     */
    public static long taxFor(long subtotalMinor) {
        return (subtotalMinor * 18 + 50) / 100;
    }

    /**
     * Issues the invoice of an order and moves the order to INVOICED.
     *
     * @param order the stored order (the same shared object the order service holds)
     * @return the new invoice
     * @throws com.senior.ordertown.baseline.config.InjectedFailureException while {@code billing} is armed
     */
    public InvoiceRecord issueInvoice(OrderRecord order) {
        failureSwitch.failIfArmed(FailureSwitch.BILLING);
        long subtotal = order.getTotalMinor();
        long tax = taxFor(subtotal);
        InvoiceRecord invoice = new InvoiceRecord(invoiceRepository.nextId(), order.getOrderId(), subtotal, tax,
                subtotal + tax, Fixture.CURRENCY, Timestamps.now(clock));
        invoiceRepository.save(invoice);
        orderService.markInvoiced(order.getOrderId()); // BASELINE FLAW: call back into the order area
        return invoice;
    }

    /** All invoices ordered by invoice id. */
    public List<InvoiceRecord> list() {
        return invoiceRepository.findAll();
    }

    /**
     * The invoice of an order.
     *
     * @param orderId the order id as given in the path
     * @return the invoice
     * @throws com.senior.ordertown.baseline.config.ApiException 404 invoice_not_found
     */
    public InvoiceRecord getByOrder(String orderId) {
        InvoiceRecord invoice = invoiceRepository.findByOrder(orderId);
        if (invoice == null) {
            throw Errors.invoiceNotFound();
        }
        return invoice;
    }
}
