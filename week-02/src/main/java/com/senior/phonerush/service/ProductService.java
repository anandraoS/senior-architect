package com.senior.phonerush.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.api.RequestContext;
import com.senior.phonerush.config.PhoneRushProperties;
import com.senior.phonerush.domain.Product;
import com.senior.phonerush.repo.InventoryRepository;

/**
 * The product read path (uncached on purpose: every call reads the database, which is what exhausts a small pool in the
 * read-saturation scenarios). {@code holdMs} is a lab-only knob that keeps the connection busy inside PostgreSQL first,
 * emulating a slow query; outside lab mode it is rejected.
 */
@Service
public class ProductService {

    private static final int MAX_HOLD_MS = 5000;

    private final Admission admission;
    private final InventoryRepository inventory;
    private final TransactionTemplate readTx;
    private final boolean lab;

    public ProductService(
            Admission admission, InventoryRepository inventory, PlatformTransactionManager txManager,
            PhoneRushProperties props) {
        this.admission = admission;
        this.inventory = inventory;
        this.readTx = new TransactionTemplate(txManager);
        this.readTx.setReadOnly(true);
        // Inside a transaction Spring applies the REMAINING transaction time as the statement timeout, which overrides
        // spring.jdbc.template.query-timeout; 10 s leaves room for the largest lab hold (5000 ms) plus the follow-up query.
        this.readTx.setTimeout(10);
        this.lab = props.lab().enabled();
    }

    public Product get(String sku, int holdMs) {
        if (holdMs != 0 && !lab) {
            throw new ApiException(400, "lab_only", "holdMs is only available when lab mode is enabled");
        }
        if (holdMs < 0 || holdMs > MAX_HOLD_MS) {
            throw new ApiException(400, "invalid_request", "holdMs must be 0.." + MAX_HOLD_MS);
        }
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(), () -> {
            if (holdMs == 0) {
                return inventory.findProduct(sku).orElseThrow(ProductService::unknown);
            }
            return readTx.execute(status -> {
                inventory.sleep(holdMs / 1000.0);
                return inventory.findProduct(sku).orElseThrow(ProductService::unknown);
            });
        });
    }

    private static ApiException unknown() {
        return new ApiException(404, "unknown_sku", "unknown product");
    }
}
