package com.senior.ordertown.catalog;

import java.util.List;
import java.util.Optional;

/**
 * Module API (catalog): the only way other modules read the product catalog.
 *
 * <p>Role: published interface of the {@code catalog} module. The {@code ordering} module calls it synchronously to
 * resolve a product and its price (one of the two allowed synchronous module edges). No Spring annotation sits on this
 * type: the implementation in {@code catalog.internal} is a Spring bean, the contract is not.
 */
public interface CatalogApi {

    /**
     * All products.
     *
     * @return the products ordered by id (never null, immutable)
     */
    List<ProductView> list();

    /**
     * One product.
     *
     * @param productId the product id (any text; an unknown or malformed id is simply absent)
     * @return the product, or empty when there is none with that id
     */
    Optional<ProductView> find(String productId);
}
