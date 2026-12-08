package com.senior.ordertown.baseline.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.senior.ordertown.baseline.config.ApiResponses;
import com.senior.ordertown.baseline.model.ProductRecord;
import com.senior.ordertown.baseline.service.CatalogService;

/**
 * Controller (area catalog): {@code GET /api/v1/products} and {@code GET /api/v1/products/{id}}.
 *
 * <p>BASELINE FLAW: the controller serializes the shared mutable {@link ProductRecord} (through its own {@code toView()})
 * instead of an immutable view type owned by the catalog's public API.
 */
@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final CatalogService catalogService;

    /**
     * Creates the controller.
     *
     * @param catalogService the catalog service
     */
    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    /** All products ordered by id. */
    @GetMapping("/products")
    public ResponseEntity<String> list() {
        List<Object> views = new ArrayList<>();
        for (ProductRecord product : catalogService.list()) {
            views.add(product.toView());
        }
        return ApiResponses.ok(ApiResponses.field("products", views));
    }

    /**
     * One product.
     *
     * @param id the product id
     * @return 200 with the product, or 404 product_not_found
     */
    @GetMapping("/products/{id}")
    public ResponseEntity<String> get(@PathVariable("id") String id) {
        return ApiResponses.ok(catalogService.get(id).toView());
    }
}
