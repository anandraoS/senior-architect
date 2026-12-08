package com.senior.ordertown.fulfilment.probe;

import java.util.Optional;

import com.senior.ordertown.billing.BillingApi;
import com.senior.ordertown.billing.InvoiceView;

/**
 * PROBE (test-only, never instantiated, never a Spring bean, no Spring annotation). A class of the fulfilment module that
 * asks the billing module for the invoice with a synchronous call, instead of reacting to the {@code InvoiceIssued}
 * event: the two modules are now coupled in a way the module map does not declare.
 *
 * <p>Violates MR3 (fulfilment depends only on shared, rule {@code ArchitectureRules.mr3FulfilmentDependsOnSharedOnly}). It
 * uses only the billing API root package, so MR1 stays satisfied. Used only by {@code ModuleBoundaryViolationProbeTest}.
 */
public final class FulfilmentDependsOnBilling {

    private BillingApi billing;

    /** Calls the billing API, so that the dependency is a real field type and a real call in the class file. */
    public Optional<InvoiceView> invoiceOf(String orderId) {
        return billing.findByOrder(orderId);
    }
}
