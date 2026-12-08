package com.senior.phonerush.service;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;

import com.senior.phonerush.admission.Admission;
import com.senior.phonerush.api.ApiException;
import com.senior.phonerush.api.RequestContext;
import com.senior.phonerush.domain.CartLine;
import com.senior.phonerush.repo.CartRepository;
import com.senior.phonerush.repo.InventoryRepository;

/**
 * Cart operations. Adding to a cart is only a statement of intent and never reserves stock, so all ten shoppers can fill
 * their carts even though only three phones exist (ADR-005). Cart work shares the {@code read} lane.
 */
@Service
public class CartService {

    private final Admission admission;
    private final CartRepository carts;
    private final InventoryRepository inventory;
    private final Clock clock;

    public CartService(Admission admission, CartRepository carts, InventoryRepository inventory, Clock clock) {
        this.admission = admission;
        this.carts = carts;
        this.inventory = inventory;
        this.clock = clock;
    }

    public CartLine put(String shopperId, String sku, int qty) {
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(), () -> {
            if (inventory.findProduct(sku).isEmpty()) {
                throw new ApiException(404, "unknown_sku", "unknown product");
            }
            carts.upsert(shopperId, sku, qty, clock.instant());
            return new CartLine(sku, qty);
        });
    }

    public List<CartLine> lines(String shopperId) {
        RequestContext.requireTime();
        return admission.read().execute(RequestContext.remainingMs(), () -> carts.lines(shopperId));
    }
}
