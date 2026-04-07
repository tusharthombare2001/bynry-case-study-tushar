package com.stockflow.product.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

/**
 * DTO for creating a new product.
 * FIX #2: Added validation annotations to handle missing/null fields.
 * FIX #4: Using BigDecimal for price to support decimal values correctly.
 */
public class CreateProductRequest {

    @NotBlank(message = "Product name is required")       // FIX #2
    private String name;

    @NotBlank(message = "SKU is required")                // FIX #2
    private String sku;

    @NotNull(message = "Price is required")               // FIX #2
    @DecimalMin(value = "0.0", inclusive = false, message = "Price must be greater than 0")
    private BigDecimal price;                              // FIX #4 - BigDecimal not float/String

    @NotNull(message = "Warehouse ID is required")        // FIX #2
    private Long warehouseId;

    // Optional field - defaults to 0 if not provided
    @Min(value = 0, message = "Initial quantity cannot be negative")
    private Integer initialQuantity = 0;                  // FIX #2 - safe default

    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public Integer getInitialQuantity() { return initialQuantity; }
    public void setInitialQuantity(Integer initialQuantity) { this.initialQuantity = initialQuantity; }
}
