package com.daena.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getDashboard(Authentication authentication) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Welcome to Admin Dashboard");
        response.put("user", authentication.getName());
        response.put("authorities", authentication.getAuthorities());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", 150);
        stats.put("totalOrders", 450);
        stats.put("totalRevenue", "$45,890");
        stats.put("activeProducts", 320);
        return ResponseEntity.ok(stats);
    }

    // Seller-level endpoints — accessible by both ADMIN and SELLER roles
    @GetMapping("/products/overview")
    @PreAuthorize("hasAnyRole('ADMIN', 'SELLER')")
    public ResponseEntity<?> getProductsOverview() {
        Map<String, Object> overview = new HashMap<>();
        overview.put("message", "Seller product overview");
        overview.put("totalProducts", 320);
        overview.put("lowStock", 12);
        return ResponseEntity.ok(overview);
    }
}
