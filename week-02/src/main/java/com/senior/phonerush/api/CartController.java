package com.senior.phonerush.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.domain.CartLine;
import com.senior.phonerush.service.CartService;

/** Cart endpoints. Adding a line never reserves stock. */
@RestController
public class CartController {

    /** Request body of the cart upsert. {@code qty} is boxed so a missing field is detected. */
    public record CartItemRequest(Integer qty) {
    }

    /** Response of the cart upsert. */
    public record CartItemResponse(String shopperId, String sku, int qty) {
    }

    /** Response of the cart read. */
    public record CartResponse(String shopperId, List<CartLine> lines) {
    }

    private final CartService carts;

    public CartController(CartService carts) {
        this.carts = carts;
    }

    @PutMapping("/carts/{shopperId}/items/{sku}")
    public CartItemResponse put(
            @PathVariable String shopperId, @PathVariable String sku, @RequestBody CartItemRequest body) {
        String shopper = Ids.shopper(shopperId);
        String checkedSku = Ids.sku(sku);
        if (body == null || body.qty() == null || body.qty() < 1 || body.qty() > 2) {
            throw new ApiException(400, "invalid_request", "qty must be 1 or 2");
        }
        CartLine line = carts.put(shopper, checkedSku, body.qty());
        return new CartItemResponse(shopper, line.sku(), line.qty());
    }

    @GetMapping("/carts/{shopperId}")
    public CartResponse get(@PathVariable String shopperId) {
        String shopper = Ids.shopper(shopperId);
        return new CartResponse(shopper, carts.lines(shopper));
    }
}
