package com.senior.payplay.provider.vendor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The thread-safe book of one simulated vendor: charges (approved and declined), refunds, and the totals that feed a
 * {@link VendorSnapshot}. All state is guarded by one private lock; no vendor sleeps while holding it.
 */
final class VendorLedger {

    /** One recorded charge attempt. {@code vendorRef} is the vendor's own transaction id (empty for a decline). */
    record Entry(String ref, long amount, boolean approved, String code, String vendorRef) {
    }

    /** Consistent totals read under the lock. */
    record Totals(int charges, long chargedTotal, int uniqueRefs, int refunds, long refundedTotal) {
    }

    private final String idPrefix;
    private final Object lock = new Object();
    /** Best entry per merchant reference: the first one, except that an approval replaces an earlier decline. */
    private final Map<String, Entry> byRef = new HashMap<>();
    private final Set<String> chargedRefs = new HashSet<>();
    private final Set<String> refundRefs = new HashSet<>();
    private int charges;
    private long chargedTotal;
    private int refunds;
    private long refundedTotal;
    private long seq;

    VendorLedger(String idPrefix) {
        this.idPrefix = idPrefix;
    }

    /** Idempotent recording: when the reference is already known, the earlier entry is returned and nothing changes. */
    Entry recordChargeOnce(String ref, long amount, boolean approved, String code) {
        synchronized (lock) {
            Entry existing = byRef.get(ref);
            if (existing != null) {
                return existing;
            }
            return store(ref, amount, approved, code);
        }
    }

    /** Non-idempotent recording: every call creates an entry (and a charge when approved). */
    Entry recordCharge(String ref, long amount, boolean approved, String code) {
        synchronized (lock) {
            return store(ref, amount, approved, code);
        }
    }

    // the lock is held by the callers
    private Entry store(String ref, long amount, boolean approved, String code) {
        String vendorRef = approved ? idPrefix + "-" + String.format(java.util.Locale.ROOT, "%06d", ++seq) : "";
        Entry entry = new Entry(ref, amount, approved, code, vendorRef);
        Entry current = byRef.get(ref);
        if (current == null || (!current.approved() && approved)) {
            byRef.put(ref, entry);
        }
        if (approved) {
            charges++;
            chargedTotal += amount;
            chargedRefs.add(ref);
        }
        return entry;
    }

    Optional<Entry> find(String ref) {
        synchronized (lock) {
            return Optional.ofNullable(byRef.get(ref));
        }
    }

    /**
     * Records a refund against an approved charge; idempotent by {@code refundRef}.
     *
     * @return false when the vendor never approved a charge for {@code ref}
     */
    boolean recordRefund(String ref, String refundRef, long amount) {
        synchronized (lock) {
            if (!chargedRefs.contains(ref)) {
                return false;
            }
            if (refundRefs.add(refundRef)) {
                refunds++;
                refundedTotal += amount;
            }
            return true;
        }
    }

    Totals totals() {
        synchronized (lock) {
            return new Totals(charges, chargedTotal, chargedRefs.size(), refunds, refundedTotal);
        }
    }

    void reset() {
        synchronized (lock) {
            byRef.clear();
            chargedRefs.clear();
            refundRefs.clear();
            charges = 0;
            chargedTotal = 0;
            refunds = 0;
            refundedTotal = 0;
            seq = 0;
        }
    }
}
