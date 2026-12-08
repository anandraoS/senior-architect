package com.senior.phonerush.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.phonerush.domain.Product;
import com.senior.phonerush.service.ProductService;

/** Product read endpoint (the uncached read path). */
@RestController
public class ProductController {

    private final ProductService products;

    public ProductController(ProductService products) {
        this.products = products;
    }

    /** {@code holdMs} (lab mode only) keeps the database connection busy first to emulate a slow query. */
    @GetMapping("/products/{sku}")
    public Product get(@PathVariable String sku, @RequestParam(name = "holdMs", defaultValue = "0") int holdMs) {
        return products.get(Ids.sku(sku), holdMs);
    }
}
