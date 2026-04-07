package com.stockflow.alert.service;

import com.stockflow.alert.dto.LowStockAlertDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;

/**
 * Service for generating low-stock alerts for a company.
 *
 * ═══════════════════════════════════════════════════════════════════
 * ASSUMPTIONS MADE (due to incomplete requirements):
 * ───────────────────────────────────────────────────────────────────
 * 1. "Recent sales activity" = product had at least 1 sale in last 30 days
 *    (only products with recent activity trigger alerts)
 *
 * 2. "Low stock threshold varies by product type" = stored as
 *    low_stock_threshold column in products table (set per product)
 *
 * 3. "Days until stockout" is calculated as:
 *    current_stock / avg_daily_sales (based on last 30 days)
 *    If no sales in last 30 days → returns null (no estimate possible)
 *
 * 4. A product can appear multiple times in alerts — once per warehouse
 *    where it is below threshold (multi-warehouse requirement)
 *
 * 5. If a product has no supplier linked → supplier field is null in response
 * ═══════════════════════════════════════════════════════════════════
 */
@Service
public class LowStockAlertService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Assumption #1: "recent" = last 30 days
    private static final int RECENT_SALES_DAYS = 30;

    /**
     * Returns all low-stock alerts for a given company.
     * Only includes products that:
     *  - Are below their low_stock_threshold in at least one warehouse
     *  - Have had at least one sale in the last RECENT_SALES_DAYS days
     *
     * @param companyId the company to generate alerts for
     * @return list of low stock alert DTOs
     */
    public List<LowStockAlertDTO> getLowStockAlerts(Long companyId) {

        // ─────────────────────────────────────────────────────────────
        // QUERY EXPLANATION:
        //
        // 1. JOIN products → inventory → warehouses → suppliers
        // 2. Filter: inventory.quantity < products.low_stock_threshold
        // 3. Filter: product had at least 1 sale in last 30 days
        //    (using subquery on inventory_logs with change_type = 'SALE')
        // 4. Calculate avg daily sales → estimate days until stockout
        // ─────────────────────────────────────────────────────────────
        String sql = """
            SELECT
                p.id                    AS product_id,
                p.name                  AS product_name,
                p.sku                   AS sku,
                w.id                    AS warehouse_id,
                w.name                  AS warehouse_name,
                i.quantity              AS current_stock,
                p.low_stock_threshold   AS threshold,
                s.id                    AS supplier_id,
                s.name                  AS supplier_name,
                s.contact_email         AS supplier_email,

                -- Assumption #3: days until stockout = stock / avg daily sales
                -- ABS used because sales are stored as negative quantity_change
                ROUND(
                    i.quantity /
                    NULLIF(
                        ABS(SUM(il.quantity_change)) / :days,
                        0
                    )
                ) AS days_until_stockout

            FROM products p
            JOIN inventory i        ON i.product_id   = p.id
            JOIN warehouses w       ON w.id            = i.warehouse_id
            LEFT JOIN suppliers s   ON s.id            = p.supplier_id

            -- Assumption #1: only include products with recent sales
            JOIN (
                SELECT DISTINCT product_id
                FROM inventory_logs
                WHERE change_type = 'SALE'
                  AND created_at >= DATE_SUB(NOW(), INTERVAL :days DAY)
            ) recent_sales ON recent_sales.product_id = p.id

            -- For avg daily sales calculation (last 30 days)
            LEFT JOIN inventory_logs il
                ON  il.product_id   = p.id
                AND il.warehouse_id = w.id
                AND il.change_type  = 'SALE'
                AND il.created_at  >= DATE_SUB(NOW(), INTERVAL :days DAY)

            WHERE
                w.company_id  = :companyId                          -- filter by company
                AND i.quantity < p.low_stock_threshold              -- below threshold (Assumption #2)

            GROUP BY
                p.id, p.name, p.sku, w.id, w.name,
                i.quantity, p.low_stock_threshold,
                s.id, s.name, s.contact_email

            ORDER BY i.quantity ASC  -- most critical (lowest stock) first
            """;

        // Execute query with named params
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            sql.replace(":companyId", companyId.toString())
               .replace(":days", String.valueOf(RECENT_SALES_DAYS))
        );

        // Map rows → DTOs
        List<LowStockAlertDTO> alerts = new ArrayList<>();
        for (Map<String, Object> row : rows) {

            // Supplier is optional (LEFT JOIN) — could be null
            LowStockAlertDTO.SupplierDTO supplier = null;
            if (row.get("supplier_id") != null) {
                supplier = new LowStockAlertDTO.SupplierDTO(
                    toLong(row.get("supplier_id")),
                    (String) row.get("supplier_name"),
                    (String) row.get("supplier_email")
                );
            }

            LowStockAlertDTO alert = new LowStockAlertDTO(
                toLong(row.get("product_id")),
                (String) row.get("product_name"),
                (String) row.get("sku"),
                toLong(row.get("warehouse_id")),
                (String) row.get("warehouse_name"),
                toInt(row.get("current_stock")),
                toInt(row.get("threshold")),
                toInt(row.get("days_until_stockout")),  // can be null
                supplier
            );
            alerts.add(alert);
        }

        return alerts;
    }

    // ── Helper methods ────────────────────────────────────────────
    private Long toLong(Object val) {
        return val == null ? null : ((Number) val).longValue();
    }

    private Integer toInt(Object val) {
        return val == null ? null : ((Number) val).intValue();
    }
}
