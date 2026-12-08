package com.senior.ordertown.catalog.internal.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.catalog.CatalogApi;
import com.senior.ordertown.catalog.ProductView;
import com.senior.ordertown.shared.DomainException;
import com.senior.ordertown.shared.ErrorKind;
import com.senior.ordertown.shared.Fixture;
import com.senior.ordertown.shared.web.ApiJson;

/**
 * Module internal (catalog web): {@code GET /api/v1/products} and {@code GET /api/v1/products/{id}}.
 *
 * <p>Role: HTTP adapter of the catalog module. It talks to the module through {@link CatalogApi} only and builds the
 * response text itself (maps in contract field order), so property order does not depend on converter selection.
 * An id that does not match the id pattern is simply unknown: 404 {@code product_not_found}.
 */
@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final CatalogApi catalog;

    /**
     * Creates the controller.
     *
     * @param catalog the catalog module API
     */
    public CatalogController(CatalogApi catalog) {
        this.catalog = catalog;
    }

    /**
     * All products.
     *
     * @return 200 {@code {"products":[...]}} ordered by id
     */
    @GetMapping("/products")
    public ResponseEntity<String> list() {
        List<Map<String, Object>> items = new ArrayList<>();
        for (ProductView product : catalog.list()) {
            items.add(productJson(product));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("products", items);
        return ok(ApiJson.write(body));
    }

    /**
     * One product.
     *
     * @param id the product id from the path
     * @return 200 with the product, or (through the exception handler) 404 {@code product_not_found}
     */
    @GetMapping("/products/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        ProductView product = catalog.find(id)
                .orElseThrow(() -> new DomainException(ErrorKind.NOT_FOUND, "product_not_found", "product not found"));
        return ok(ApiJson.write(productJson(product)));
    }

    /** The contract shape of one product: {@code id, name, priceMinor, currency}. */
    static Map<String, Object> productJson(ProductView product) {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("id", product.id());
        json.put("name", product.name());
        json.put("priceMinor", product.priceMinor());
        json.put("currency", Fixture.CURRENCY);
        return json;
    }

    private static ResponseEntity<String> ok(String json) {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(json);
    }
}
