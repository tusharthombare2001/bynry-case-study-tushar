package com.stockflow.product.controller;

import com.stockflow.product.dto.CreateProductRequest;
import com.stockflow.product.exception.DuplicateSkuException;
import com.stockflow.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST Controller for Product API.
 *
 * ═══════════════════════════════════════════════════════════════════
 * ORIGINAL BUGGY CODE (Python) — What was wrong:
 * ───────────────────────────────────────────────────────────────────
 *
 * @app.route('/api/products', methods=['POST'])
 * def create_product():
 *     data = request.json                          ← BUG #2: No validation, data could be null
 *
 *     product = Product(
 *         name=data['name'],                       ← BUG #2: Crashes if 'name' missing
 *         sku=data['sku'],                         ← BUG #3: No duplicate SKU check
 *         price=data['price'],                     ← BUG #4: No type check, could be string
 *         warehouse_id=data['warehouse_id']        ← BUG #2: Crashes if missing
 *     )
 *     db.session.add(product)
 *     db.session.commit()                          ← BUG #1: First commit — no transaction!
 *
 *     inventory = Inventory(
 *         product_id=product.id,
 *         warehouse_id=data['warehouse_id'],
 *         quantity=data['initial_quantity']        ← BUG #2: Crashes if 'initial_quantity' missing
 *     )
 *     db.session.add(inventory)
 *     db.session.commit()                          ← BUG #1: If this fails, product already saved!
 *
 *     return {"message": "Product created", "product_id": product.id}  ← BUG #5: Always 200 OK
 *
 * ═══════════════════════════════════════════════════════════════════
 * FIXES APPLIED:
 * ───────────────────────────────────────────────────────────────────
 * FIX #1 → @Transactional in ProductService — atomic save of product + inventory
 * FIX #2 → @Valid + CreateProductRequest DTO — validates all required fields
 * FIX #3 → existsBySku() check in service — prevents duplicate SKUs
 * FIX #4 → BigDecimal for price in DTO and Entity — handles decimals properly
 * FIX #5 → Proper HTTP status codes — 400 for bad input, 500 for server error
 * ═══════════════════════════════════════════════════════════════════
 */
@RestController
@RequestMapping("/api/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    /**
     * POST /api/products
     * Creates a new product with its initial inventory record.
     *
     * @param request         validated request body
     * @param bindingResult   holds validation errors
     * @return 200 with product_id on success, 400 on bad input, 500 on server error
     */
    @PostMapping
    public ResponseEntity<?> createProduct(
            @Valid @RequestBody CreateProductRequest request,  // FIX #2 - @Valid triggers validation
            BindingResult bindingResult) {

        // FIX #5 — Return 400 with clear error messages if validation fails
        if (bindingResult.hasErrors()) {
            Map<String, String> errors = new HashMap<>();
            bindingResult.getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage())
            );
            return ResponseEntity.badRequest().body(errors);
        }

        try {
            // FIX #1 — createProduct() is @Transactional in service layer
            // FIX #3 — duplicate SKU check happens inside service
            Long productId = productService.createProduct(request);

            // FIX #5 — Return proper success response
            Map<String, Object> response = new HashMap<>();
            response.put("message", "Product created successfully");
            response.put("product_id", productId);
            return ResponseEntity.ok(response);

        } catch (DuplicateSkuException e) {
            // FIX #3 — Return 400 with clear message when SKU already exists
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));

        } catch (Exception e) {
            // FIX #5 — Return 500 instead of silent failure
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "An unexpected error occurred. Please try again."));
        }
    }
}
