package com.daena.backend.shipping.controller;

import com.daena.backend.security.SecurityUtils;
import com.daena.backend.shipping.dto.ShippingQuoteRequest;
import com.daena.backend.shipping.dto.ShippingQuoteResponse;
import com.daena.backend.shipping.service.ShippingService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/shipping")
@CrossOrigin(origins = "http://localhost:3000")
public class ShippingController {

    private final ShippingService shippingService;
    private final SecurityUtils securityUtils;

    public ShippingController(ShippingService shippingService, SecurityUtils securityUtils) {
        this.shippingService = shippingService;
        this.securityUtils = securityUtils;
    }

    @PostMapping("/quote")
    public ResponseEntity<ShippingQuoteResponse> getShippingQuote(
            @RequestBody ShippingQuoteRequest request,
            Authentication authentication) {
        try {
            // Get user ID if logged in, null for guests
            UUID userId = null;
            if (authentication != null && authentication.isAuthenticated()) {
                try {
                    userId = securityUtils.resolveUserId(authentication);
                } catch (Exception e) {
                    // Guest user - proceed with null userId
                }
            }

            ShippingQuoteResponse quote = shippingService.calculateQuote(request, userId);
            return ResponseEntity.ok(quote);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).build();
        }
    }
}
