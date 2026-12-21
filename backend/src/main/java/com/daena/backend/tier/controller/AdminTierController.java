package com.daena.backend.tier.controller;

import com.daena.backend.tier.model.MembershipTier;
import com.daena.backend.tier.repository.CustomerProfileRepository;
import com.daena.backend.tier.service.TierService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@PreAuthorize("hasRole('ADMIN')")
public class AdminTierController {

    private static final Logger log = LoggerFactory.getLogger(AdminTierController.class);

    private final TierService tierService;
    private final CustomerProfileRepository profileRepository;

    public AdminTierController(TierService tierService, CustomerProfileRepository profileRepository) {
        this.tierService = tierService;
        this.profileRepository = profileRepository;
    }

    /**
     * GET /api/admin/tiers/summary
     * Returns count of customers per tier.
     */
    @GetMapping("/api/admin/tiers/summary")
    public ResponseEntity<Map<String, Object>> getTierSummary() {
        Map<String, Long> tierCounts = new LinkedHashMap<>();
        long total = 0;
        for (MembershipTier tier : MembershipTier.values()) {
            long count = profileRepository.countByTier(tier);
            tierCounts.put(tier.name(), count);
            total += count;
        }
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("tierCounts", tierCounts);
        resp.put("total", total);
        return ResponseEntity.ok(resp);
    }

    /**
     * POST /api/admin/customers/{userId}/recalculate-tier
     */
    @PostMapping("/api/admin/customers/{userId}/recalculate-tier")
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
     */
    @PostMapping("/api/admin/customers/recalculate-all-tiers")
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
