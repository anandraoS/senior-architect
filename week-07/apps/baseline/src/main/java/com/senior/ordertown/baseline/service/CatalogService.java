package com.senior.ordertown.baseline.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.senior.ordertown.baseline.config.Errors;
import com.senior.ordertown.baseline.model.ProductRecord;
import com.senior.ordertown.baseline.repository.ProductRepository;

/**
 * Service (area catalog): reads the product list and single products for the web layer.
 *
 * <p>BASELINE FLAW: it is a thin pass-through in front of {@link ProductRepository}, and {@code OrderService} does not even
 * use it: it goes to the repository directly. A service layer that is sometimes bypassed protects nothing. In the modular app
 * the {@code CatalogApi} interface is the only way in, and {@code ordering} uses it.
 */
@Service
public class CatalogService {

    private final ProductRepository productRepository;

    /**
     * Creates the service.
     *
     * @param productRepository the product store
     */
    public CatalogService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /** All products ordered by id. */
    public List<ProductRecord> list() {
        return productRepository.findAll();
    }

    /**
     * One product.
     *
     * @param id the product id as given in the path
     * @return the product
     * @throws com.senior.ordertown.baseline.config.ApiException 404 product_not_found (also for a malformed id)
     */
    public ProductRecord get(String id) {
        ProductRecord product = productRepository.find(id);
        if (product == null) {
            throw Errors.productNotFound();
        }
        return product;
    }
}
