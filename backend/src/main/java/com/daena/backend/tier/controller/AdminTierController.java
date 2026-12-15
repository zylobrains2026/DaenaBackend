package com.daena.backend.tier.controller;

import com.daena.backend.tier.service.TierService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/customers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminTierController {

    private static final Logger log = LoggerFactory.getLogger(AdminTierController.class);

    private final TierService tierService;

    public AdminTierController(TierService tierService) {
        this.tierService = tierService;
    }

    /**
     * POST /api/admin/customers/{userId}/recalculate-tier
     * Recalculate tier stats for a specific user from their order history.
     */
    @PostMapping("/{userId}/recalculate-tier")
    public ResponseEntity<?> recalculateTier(@PathVariable UUID userId) {
        try {
            log.info("Admin triggered tier recalculation for user {}", userId);
            tierService.updateTierStats(userId);
            var stats = tierService.getTierStats(userId);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Tier stats recalculated",
                "data", stats
            ));
        } catch (Exception e) {
            log.error("Failed to recalculate tier for user {}: {}", userId, e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * POST /api/admin/customers/recalculate-all-tiers
     * Recalculate tier stats for ALL users.
     */
    @PostMapping("/recalculate-all-tiers")
    public ResponseEntity<?> recalculateAllTiers() {
        try {
            log.info("Admin triggered tier recalculation for ALL users");
            tierService.recalculateAllTiers();
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "All tier stats recalculated"
            ));
        } catch (Exception e) {
            log.error("Failed to recalculate all tiers: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
