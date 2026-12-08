package com.senior.ordertown.baseline.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Model (area billing): a simulated invoice, a SHARED MUTABLE class.
 *
 * <p>BASELINE FLAW: the order service looks invoices up through the invoice repository to decide whether to bill, and the
 * consistency check counts them per order; the fields have setters so any holder may rewrite a stored invoice. The modular
 * app keeps invoices private to the billing module and shows other modules an immutable {@code InvoiceView}.
 */
public class InvoiceRecord {

    private final String invoiceId;
    private final String orderId;
    private long subtotalMinor;
    private long taxMinor;
    private long totalMinor;
    private final String currency;
    private final String issuedAt;

    /**
     * Creates an invoice.
     *
     * @param invoiceId     {@code INV-} plus six digits
     * @param orderId       the billed order
     * @param subtotalMinor sum of the order's line totals
     * @param taxMinor      18 percent of the subtotal, rounded half up
     * @param totalMinor    subtotal plus tax
     * @param currency      currency code
     * @param issuedAt      contract timestamp
     */
    public InvoiceRecord(String invoiceId, String orderId, long subtotalMinor, long taxMinor, long totalMinor,
                         String currency, String issuedAt) {
        this.invoiceId = invoiceId;
        this.orderId = orderId;
        this.subtotalMinor = subtotalMinor;
        this.taxMinor = taxMinor;
        this.totalMinor = totalMinor;
        this.currency = currency;
        this.issuedAt = issuedAt;
    }

    /** Invoice id. */
    public String getInvoiceId() {
        return invoiceId;
    }

    /** Billed order id. */
    public String getOrderId() {
        return orderId;
    }

    /** Subtotal in minor units. */
    public long getSubtotalMinor() {
        return subtotalMinor;
    }

    /** Replaces the subtotal (BASELINE FLAW). */
    public void setSubtotalMinor(long subtotalMinor) {
        this.subtotalMinor = subtotalMinor;
    }

    /** Tax in minor units. */
    public long getTaxMinor() {
        return taxMinor;
    }

    /** Replaces the tax (BASELINE FLAW). */
    public void setTaxMinor(long taxMinor) {
        this.taxMinor = taxMinor;
    }

    /** Total in minor units. */
    public long getTotalMinor() {
        return totalMinor;
    }

    /** Replaces the total (BASELINE FLAW). */
    public void setTotalMinor(long totalMinor) {
        this.totalMinor = totalMinor;
    }

    /** Currency code. */
    public String getCurrency() {
        return currency;
    }

    /** Issue timestamp. */
    public String getIssuedAt() {
        return issuedAt;
    }

    /** The contract JSON shape: invoiceId, orderId, subtotalMinor, taxMinor, totalMinor, currency, issuedAt. */
    public Map<String, Object> toView() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("invoiceId", invoiceId);
        view.put("orderId", orderId);
        view.put("subtotalMinor", subtotalMinor);
        view.put("taxMinor", taxMinor);
        view.put("totalMinor", totalMinor);
        view.put("currency", currency);
        view.put("issuedAt", issuedAt);
        return view;
    }
}
