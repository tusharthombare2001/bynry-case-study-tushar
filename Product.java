package com.stockflow.product.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Product entity representing a product in the StockFlow system.
 * FIX #3: Added unique constraint on SKU at the database level.
 * FIX #4: Using BigDecimal for price to handle decimal values correctly.
 */
@Entity
@Table(name = "products",
        uniqueConstraints = @UniqueConstraint(columnNames = "sku")) // FIX #3 - unique SKU at DB level
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)                  // FIX #2 - name is required
    private String name;

    @Column(nullable = false, unique = true)   // FIX #3 - SKU must be unique
    private String sku;

    @Column(nullable = false, precision = 10, scale = 2)  // FIX #4 - BigDecimal for price
    private BigDecimal price;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
