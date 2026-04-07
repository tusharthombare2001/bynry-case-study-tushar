package com.stockflow.product.service;

import com.stockflow.product.dto.CreateProductRequest;
import com.stockflow.product.exception.DuplicateSkuException;
import com.stockflow.product.model.Inventory;
import com.stockflow.product.model.Product;
import com.stockflow.product.repository.InventoryRepository;
import com.stockflow.product.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service layer for product operations.
 *
 * ORIGINAL BUGS FIXED:
 * ─────────────────────────────────────────────────────────────────────
 * FIX #1: @Transactional added → both Product and Inventory saves happen
 *         in ONE transaction. If inventory save fails, product save is
 *         automatically rolled back. No orphan data in production.
 *
 * FIX #2: Validation handled in DTO (CreateProductRequest) using @NotBlank,
 *         @NotNull, @DecimalMin — missing fields return 400 Bad Request
 *         instead of crashing with NullPointerException.
 *
 * FIX #3: existsBySku() check before saving prevents duplicate SKUs.
 *         Throws DuplicateSkuException which controller handles with 400.
 *
 * FIX #4: BigDecimal used for price instead of raw string/float —
 *         supports decimal values and avoids floating point precision issues.
 *
 * FIX #5: Proper exceptions thrown → controller returns correct HTTP status
 *         codes instead of always returning 200 OK even on failures.
 * ─────────────────────────────────────────────────────────────────────
 */
@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private InventoryRepository inventoryRepository;

    /**
     * Creates a new product and its initial inventory record atomically.
     *
     * @param request validated request DTO
     * @return ID of the newly created product
     * @throws DuplicateSkuException if SKU already exists
     */
    @Transactional  // FIX #1 — wraps BOTH saves in a single transaction
    public Long createProduct(CreateProductRequest request) {

        // FIX #3 — Check for duplicate SKU before saving
        if (productRepository.existsBySku(request.getSku())) {
            throw new DuplicateSkuException(
                "A product with SKU '" + request.getSku() + "' already exists."
            );
        }

        // Create and save Product
        Product product = new Product();
        product.setName(request.getName());
        product.setSku(request.getSku());
        product.setPrice(request.getPrice());   // FIX #4 — BigDecimal price

        productRepository.save(product);

        // Create and save Inventory
        // FIX #1 — if this line throws, the product save above is ROLLED BACK
        Inventory inventory = new Inventory();
        inventory.setProductId(product.getId());
        inventory.setWarehouseId(request.getWarehouseId());
        inventory.setQuantity(request.getInitialQuantity()); // FIX #2 — defaults to 0 if not sent

        inventoryRepository.save(inventory);

        return product.getId();
    }
}
