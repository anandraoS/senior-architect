package com.senior.payplay.port;

/**
 * Interface Segregation: the read-only status query that reconciliation uses.
 *
 * <p>Answers APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED (the vendor has no record) or UNKNOWN (the vendor
 * could not be asked, so nothing may be concluded).</p>
 */
public interface StatusPort {

    ProviderResult queryStatus(String merchantRef);
}
