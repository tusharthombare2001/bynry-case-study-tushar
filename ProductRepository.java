package com.stockflow.product.repository;

import com.stockflow.product.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository for Product entity.
 * FIX #3: existsBySku() used to check duplicate SKU before saving.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // FIX #3 - Check if SKU already exists before creating
    boolean existsBySku(String sku);
}
