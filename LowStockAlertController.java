package com.stockflow.alert.controller;

import com.stockflow.alert.dto.LowStockAlertDTO;
import com.stockflow.alert.service.LowStockAlertService;
import org.springframework.beans.factory.annotation="Autowired";
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST Controller for Low Stock Alerts.
 *
 * Endpoint: GET /api/companies/{company_id}/alerts/low-stock
 *
 * ═══════════════════════════════════════════════════════════════════
 * EDGE CASES HANDLED:
 * ───────────────────────────────────────────────────────────────────
 * 1. company_id doesn't exist       → returns empty alerts list (not 404)
 *    Reason: From client perspective, "no alerts" is valid response.
 *    Could return 404 if we want strict validation — ask product team.
 *
 * 2. Company has no warehouses      → returns empty alerts list
 *
 * 3. Product has no supplier        → supplier field is null in response
 *    Reason: Supplier is optional (LEFT JOIN in service query)
 *
 * 4. No recent sales activity       → product excluded from alerts
 *    Reason: Business rule — only alert for active products
 *
 * 5. days_until_stockout = null     → can't calculate (no sales data)
 *    Reason: Avoids divide-by-zero, returns null instead of crashing
 *
 * 6. Server error                   → returns 500 with clear message
 * ═══════════════════════════════════════════════════════════════════
 */
@RestController
@RequestMapping("/api/companies")
public class LowStockAlertController {

    @Autowired
    private LowStockAlertService alertService;

    /**
     * GET /api/companies/{company_id}/alerts/low-stock
     *
     * Returns all low-stock alerts for a company across all warehouses.
     * Only includes products with recent sales activity.
     *
     * @param companyId path variable from URL
     * @return JSON response matching the required format
     */
    @GetMapping("/{company_id}/alerts/low-stock")
    public ResponseEntity<?> getLowStockAlerts(
            @PathVariable("company_id") Long companyId) {

        // Edge case #6: Validate companyId is positive
        if (companyId == null || companyId <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid company ID"));
        }

        try {
            List<LowStockAlertDTO> alerts = alertService.getLowStockAlerts(companyId);

            // Build response matching exact required format:
            // { "alerts": [...], "total_alerts": N }
            Map<String, Object> response = new HashMap<>();
            response.put("alerts", alerts);
            response.put("total_alerts", alerts.size());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            // Edge case #6: Server error — return 500 with message
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Failed to fetch low stock alerts. Please try again."));
        }
    }
}
