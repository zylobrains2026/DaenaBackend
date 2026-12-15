package com.daena.backend.tier.controller;

import com.daena.backend.security.SecurityUtils;
import com.daena.backend.tier.dto.TierStatsDTO;
import com.daena.backend.tier.dto.VipEligibilityDTO;
import com.daena.backend.tier.model.VipInvitation;
import com.daena.backend.tier.service.TierService;
import com.daena.backend.tier.service.VipInvitationService;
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
@RequestMapping("/api/vip")
public class VipController {

    private static final Logger log = LoggerFactory.getLogger(VipController.class);

    private final TierService tierService;
    private final VipInvitationService invitationService;
    private final SecurityUtils securityUtils;

    public VipController(TierService tierService, VipInvitationService invitationService,
                         SecurityUtils securityUtils) {
        this.tierService = tierService;
        this.invitationService = invitationService;
        this.securityUtils = securityUtils;
    }

    /** POST /api/vip/check-eligibility */
    @PostMapping("/check-eligibility")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<VipEligibilityDTO> checkEligibility(@RequestBody Map<String, String> request) {
        UUID userId = UUID.fromString(request.get("user_id"));
        return ResponseEntity.ok(tierService.checkVipEligibility(userId));
    }

    /** GET /api/vip/invitation */
    @GetMapping("/invitation")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> getPendingInvitation(Authentication auth) {
        UUID userId = securityUtils.resolveUserId(auth);
        VipInvitation invitation = invitationService.getPendingInvitation(userId);

        if (invitation == null) {
            return ResponseEntity.ok(Map.of("success", true, "hasInvitation", false));
        }
        return ResponseEntity.ok(Map.of(
            "success", true,
            "hasInvitation", true,
            "invitation", Map.of(
                "id", invitation.getId().toString(),
                "type", invitation.getInvitationType(),
                "invitedAt", invitation.getInvitedAt().toString()
            )
        ));
    }

    /** POST /api/vip/accept-invitation */
    @PostMapping("/accept-invitation")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> acceptInvitation(
            @RequestBody Map<String, String> request, Authentication auth) {
        UUID userId = securityUtils.resolveUserId(auth);
        UUID invitationId = UUID.fromString(request.get("invitation_id"));
        try {
            invitationService.acceptInvitation(invitationId, userId);
            return ResponseEntity.ok(Map.of("success", true, "message", "VIP invitation accepted successfully"));
        } catch (Exception e) {
            log.error("Failed to accept VIP invitation", e);
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    /** POST /api/vip/decline-invitation */
    @PostMapping("/decline-invitation")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> declineInvitation(
            @RequestBody Map<String, String> request, Authentication auth) {
        UUID userId = securityUtils.resolveUserId(auth);
        UUID invitationId = UUID.fromString(request.get("invitation_id"));
        try {
            invitationService.declineInvitation(invitationId, userId);
            return ResponseEntity.ok(Map.of("success", true, "message", "VIP invitation declined"));
        } catch (Exception e) {
            log.error("Failed to decline VIP invitation", e);
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    /** GET /api/vip/candidates — admin only */
    @GetMapping("/candidates")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getVipCandidates() {
        List<TierStatsDTO> candidates = tierService.getVipCandidates();
        return ResponseEntity.ok(Map.of("success", true, "data", candidates));
    }

    /** POST /api/vip/promote — admin only */
    @PostMapping("/promote")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> promoteToVip(
            @RequestBody Map<String, String> request, Authentication auth) {
        UUID userId = UUID.fromString(request.get("user_id"));
        UUID adminId = securityUtils.resolveUserId(auth);
        String notes = request.getOrDefault("notes", "");
        try {
            tierService.promoteToVip(userId, adminId, notes);
            return ResponseEntity.ok(Map.of("success", true, "message", "User promoted to VIP successfully"));
        } catch (Exception e) {
            log.error("Failed to promote user to VIP", e);
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    /** POST /api/vip/revoke — admin only */
    @PostMapping("/revoke")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> revokeVip(@RequestBody Map<String, String> request) {
        UUID userId = UUID.fromString(request.get("user_id"));
        try {
            tierService.revokeVip(userId);
            return ResponseEntity.ok(Map.of("success", true, "message", "VIP status revoked successfully"));
        } catch (Exception e) {
            log.error("Failed to revoke VIP status", e);
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getMessage()));
        }
    }
}
