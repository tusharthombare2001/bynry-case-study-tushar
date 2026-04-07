-- ═══════════════════════════════════════════════════════════════════
-- StockFlow - Database Schema Design
-- Part 2: Database Design
-- ═══════════════════════════════════════════════════════════════════

-- ───────────────────────────────────────────────────────────────────
-- TABLE: companies
-- Represents a business using StockFlow (B2B customer)
-- ───────────────────────────────────────────────────────────────────
CREATE TABLE companies (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    name          VARCHAR(255) NOT NULL,
    email         VARCHAR(255) NOT NULL UNIQUE,
    phone         VARCHAR(20),
    created_at    DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- ───────────────────────────────────────────────────────────────────
-- TABLE: warehouses
-- A company can have multiple warehouses (one-to-many)
-- ───────────────────────────────────────────────────────────────────
CREATE TABLE warehouses (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    company_id    BIGINT NOT NULL,
    name          VARCHAR(255) NOT NULL,
    location      VARCHAR(500),
    created_at    DATETIME DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
    INDEX idx_warehouse_company (company_id)   -- fast lookup by company
);

-- ───────────────────────────────────────────────────────────────────
-- TABLE: suppliers
-- Suppliers are linked to companies (a company's supplier list)
-- ───────────────────────────────────────────────────────────────────
CREATE TABLE suppliers (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    company_id    BIGINT NOT NULL,
    name          VARCHAR(255) NOT NULL,
    contact_email VARCHAR(255),
    contact_phone VARCHAR(20),
    created_at    DATETIME DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
    INDEX idx_supplier_company (company_id)
);

-- ───────────────────────────────────────────────────────────────────
-- TABLE: products
-- Core product catalog for a company
-- SKU is unique platform-wide (requirement from Part 1)
-- ───────────────────────────────────────────────────────────────────
CREATE TABLE products (
    id                  BIGINT PRIMARY KEY AUTO_INCREMENT,
    company_id          BIGINT NOT NULL,
    supplier_id         BIGINT,                       -- which supplier provides this product
    name                VARCHAR(255) NOT NULL,
    sku                 VARCHAR(100) NOT NULL UNIQUE, -- unique across entire platform
    price               DECIMAL(10, 2) NOT NULL,      -- FIX: BigDecimal equivalent in SQL
    product_type        VARCHAR(50) DEFAULT 'STANDARD', -- STANDARD or BUNDLE
    low_stock_threshold INT DEFAULT 10,               -- threshold varies per product type
    created_at          DATETIME DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
    FOREIGN KEY (supplier_id) REFERENCES suppliers(id) ON DELETE SET NULL,
    INDEX idx_product_company (company_id),
    INDEX idx_product_sku (sku)                       -- fast SKU lookup
);

-- ───────────────────────────────────────────────────────────────────
-- TABLE: product_bundles
-- Handles "some products might be bundles containing other products"
-- Self-referencing relationship: bundle_product → child products
-- ───────────────────────────────────────────────────────────────────
CREATE TABLE product_bundles (
    bundle_product_id   BIGINT NOT NULL,   -- the parent bundle product
    child_product_id    BIGINT NOT NULL,   -- product inside the bundle
    quantity            INT NOT NULL DEFAULT 1,

    PRIMARY KEY (bundle_product_id, child_product_id),
    FOREIGN KEY (bundle_product_id) REFERENCES products(id) ON DELETE CASCADE,
    FOREIGN KEY (child_product_id)  REFERENCES products(id) ON DELETE CASCADE
);

-- ───────────────────────────────────────────────────────────────────
-- TABLE: inventory
-- Tracks current stock of a product in a specific warehouse
-- A product can exist in multiple warehouses (requirement)
-- ───────────────────────────────────────────────────────────────────
CREATE TABLE inventory (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_id    BIGINT NOT NULL,
    warehouse_id  BIGINT NOT NULL,
    quantity      INT NOT NULL DEFAULT 0,
    updated_at    DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uq_product_warehouse (product_id, warehouse_id), -- one record per product per warehouse
    FOREIGN KEY (product_id)   REFERENCES products(id) ON DELETE CASCADE,
    FOREIGN KEY (warehouse_id) REFERENCES warehouses(id) ON DELETE CASCADE,
    INDEX idx_inventory_warehouse (warehouse_id)
);

-- ───────────────────────────────────────────────────────────────────
-- TABLE: inventory_logs
-- Tracks EVERY change in inventory levels (audit trail)
-- Requirement: "Track when inventory levels change"
-- ───────────────────────────────────────────────────────────────────
CREATE TABLE inventory_logs (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_id      BIGINT NOT NULL,
    warehouse_id    BIGINT NOT NULL,
    change_type     VARCHAR(50) NOT NULL,   -- SALE, RESTOCK, ADJUSTMENT, RETURN
    quantity_change INT NOT NULL,           -- negative for sales, positive for restocks
    quantity_before INT NOT NULL,
    quantity_after  INT NOT NULL,
    created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (product_id)   REFERENCES products(id),
    FOREIGN KEY (warehouse_id) REFERENCES warehouses(id),
    INDEX idx_log_product   (product_id),
    INDEX idx_log_warehouse (warehouse_id),
    INDEX idx_log_created   (created_at)    -- fast date-range queries for sales activity
);


-- ═══════════════════════════════════════════════════════════════════
-- GAPS IDENTIFIED — Questions for the Product Team
-- ═══════════════════════════════════════════════════════════════════

/*
1. MULTI-COMPANY SKU:
   - Should SKUs be unique per company or globally across the platform?
   - Current assumption: globally unique (as stated in requirements)

2. BUNDLE PRICING:
   - Is bundle price set manually or calculated from child product prices?
   - What happens to bundle price when a child product price changes?

3. SUPPLIER PER WAREHOUSE:
   - Can the same product have different suppliers per warehouse?
   - Current assumption: one supplier per product

4. LOW STOCK THRESHOLD:
   - What defines "by product type"? Is it a fixed config or per product?
   - Current assumption: stored per product row (low_stock_threshold column)

5. SALES ACTIVITY WINDOW:
   - What counts as "recent sales activity"? Last 7 days? 30 days? 90 days?
   - Current assumption: Last 30 days (configurable)

6. USER/AUTH:
   - Are there users within a company (multi-user SaaS)?
   - Do we need role-based access control?

7. SOFT DELETE:
   - Should products/warehouses be soft deleted (is_active flag)?
   - Or hard deleted?

8. CURRENCY:
   - Is price always in one currency or multi-currency support needed?
*/
