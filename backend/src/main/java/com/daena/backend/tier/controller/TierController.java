package com.daena.backend.tier.controller;

import com.daena.backend.security.SecurityUtils;
import com.daena.backend.tier.dto.TierBenefitsDTO;
import com.daena.backend.tier.dto.TierProgressDTO;
import com.daena.backend.tier.dto.TierStatsDTO;
import com.daena.backend.tier.service.TierService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/tiers")
public class TierController {

    private static final Logger log = LoggerFactory.getLogger(TierController.class);

    private final TierService tierService;
    private final SecurityUtils securityUtils;

    public TierController(TierService tierService, SecurityUtils securityUtils) {
        this.tierService = tierService;
        this.securityUtils = securityUtils;
    }

    /** GET /api/tiers/current */
    @GetMapping("/current")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getCurrentTier(Authentication auth) {
        UUID userId = securityUtils.resolveUserId(auth);
        TierStatsDTO stats = tierService.getTierStats(userId);
        return ResponseEntity.ok(Map.of("success", true, "data", stats));
    }

    /** GET /api/tiers/progress */
    @GetMapping("/progress")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getTierProgress(Authentication auth) {
        UUID userId = securityUtils.resolveUserId(auth);
        TierProgressDTO progress = tierService.getTierProgress(userId);
        return ResponseEntity.ok(Map.of("success", true, "data", progress));
    }

    /** GET /api/tiers/benefits */
    @GetMapping("/benefits")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getCurrentBenefits(Authentication auth) {
        UUID userId = securityUtils.resolveUserId(auth);
        TierBenefitsDTO benefits = tierService.getTierBenefits(userId);
        return ResponseEntity.ok(Map.of("success", true, "data", benefits));
    }

    /** GET /api/tiers/all — public */
    @GetMapping("/all")
    public ResponseEntity<Map<String, Object>> getAllTierBenefits() {
        List<TierBenefitsDTO> allBenefits = tierService.getAllTierBenefits();
        return ResponseEntity.ok(Map.of("success", true, "data", allBenefits));
    }

    /** GET /api/tiers/discount */
    @GetMapping("/discount")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getDiscount(Authentication auth) {
        UUID userId = securityUtils.resolveUserId(auth);
        int discount = tierService.getDiscountPercentage(userId);
        return ResponseEntity.ok(Map.of("success", true, "discount", discount));
    }
}
