package com.stockflow.alert.dto;

/**
 * DTO representing a single low-stock alert in the API response.
 * Maps exactly to the required JSON format in the specification.
 */
public class LowStockAlertDTO {

    private Long productId;
    private String productName;
    private String sku;
    private Long warehouseId;
    private String warehouseName;
    private Integer currentStock;
    private Integer threshold;
    private Integer daysUntilStockout;   // estimated days before stock hits 0
    private SupplierDTO supplier;

    // ── Nested DTO for supplier info ──────────────────────────────
    public static class SupplierDTO {
        private Long id;
        private String name;
        private String contactEmail;

        public SupplierDTO(Long id, String name, String contactEmail) {
            this.id = id;
            this.name = name;
            this.contactEmail = contactEmail;
        }

        public Long getId() { return id; }
        public String getName() { return name; }
        public String getContactEmail() { return contactEmail; }
    }

    // Constructor
    public LowStockAlertDTO(Long productId, String productName, String sku,
                             Long warehouseId, String warehouseName,
                             Integer currentStock, Integer threshold,
                             Integer daysUntilStockout, SupplierDTO supplier) {
        this.productId = productId;
        this.productName = productName;
        this.sku = sku;
        this.warehouseId = warehouseId;
        this.warehouseName = warehouseName;
        this.currentStock = currentStock;
        this.threshold = threshold;
        this.daysUntilStockout = daysUntilStockout;
        this.supplier = supplier;
    }

    // Getters
    public Long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public String getSku() { return sku; }
    public Long getWarehouseId() { return warehouseId; }
    public String getWarehouseName() { return warehouseName; }
    public Integer getCurrentStock() { return currentStock; }
    public Integer getThreshold() { return threshold; }
    public Integer getDaysUntilStockout() { return daysUntilStockout; }
    public SupplierDTO getSupplier() { return supplier; }
}
