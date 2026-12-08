package com.senior.phonerush.service;

import org.springframework.stereotype.Service;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.api.RequestContext;
import com.senior.phonerush.domain.StockView;
import com.senior.phonerush.repo.InventoryRepository;

/** Reconciliation read: checks invariant INV-STOCK with one consistent SQL statement. */
@Service
public class InventoryService {

    private final Admission admission;
    private final InventoryRepository inventory;

    public InventoryService(Admission admission, InventoryRepository inventory) {
        this.admission = admission;
        this.inventory = inventory;
    }

    public StockView view(String sku) {
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(),
                () -> inventory.view(sku).orElseThrow(() -> new ApiException(404, "unknown_sku", "unknown product")));
    }
}
