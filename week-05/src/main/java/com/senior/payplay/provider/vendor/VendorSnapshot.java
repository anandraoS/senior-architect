package com.senior.payplay.provider.vendor;

/**
 * A point-in-time view of one vendor's own ledger and mode (what {@code GET /lab/vendors} shows).
 *
 * <p>{@code charges} counts every accepted charge call that created a charge, {@code uniqueMerchantRefs} the distinct
 * merchant references among them: {@code charges > uniqueMerchantRefs} proves a double charge.</p>
 */
public record VendorSnapshot(String name, String mode, long delayMs, int charges, long chargedTotal,
                             int uniqueMerchantRefs, int refunds, long refundedTotal) {

    static VendorSnapshot of(String name, VendorControl control, VendorLedger.Totals totals) {
        return new VendorSnapshot(name, control.mode().name(), control.delayMs(), totals.charges(),
                totals.chargedTotal(), totals.uniqueRefs(), totals.refunds(), totals.refundedTotal());
    }
}
