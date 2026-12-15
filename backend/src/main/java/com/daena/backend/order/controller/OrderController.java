package com.daena.backend.order.controller;

import com.daena.backend.order.dto.OrderResponse;
import com.daena.backend.order.model.Order;
import com.daena.backend.order.repository.OrderRepository;
import com.daena.backend.order.service.OrderService;
import com.daena.backend.order.util.OrderAccessTokenGenerator;
import com.daena.backend.security.SecurityUtils;
import com.daena.backend.service.FileStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final OrderService orderService;
    private final SecurityUtils securityUtils;
    private final OrderAccessTokenGenerator tokenGenerator;
    private final OrderRepository orderRepository;
    private final FileStorageService fileStorageService;

    public OrderController(OrderService orderService, SecurityUtils securityUtils,
                           OrderAccessTokenGenerator tokenGenerator,
                           OrderRepository orderRepository,
                           FileStorageService fileStorageService) {
        this.orderService = orderService;
        this.securityUtils = securityUtils;
        this.tokenGenerator = tokenGenerator;
        this.orderRepository = orderRepository;
        this.fileStorageService = fileStorageService;
    }

    /** GET /api/orders — user's own orders */
    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<OrderResponse>> getMyOrders(
            Authentication auth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        UUID userId = securityUtils.resolveUserId(auth);
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(orderService.getUserOrders(userId, pageable));
    }

    /**
     * GET /api/orders/{orderNumber}
     *
     * Two access paths:
     *  1. Logged-in user  — JWT in Authorization header, ownership checked by userId
     *  2. Guest with token — ?token=<HMAC> query param, verified against order email (no JWT needed)
     */
    @GetMapping("/{orderNumber}")
    public ResponseEntity<?> getOrder(
            @PathVariable String orderNumber,
            @RequestParam(required = false) String token,
            Authentication auth) {

        // ── Guest path: token provided ────────────────────────────────────
        if (token != null && !token.isBlank()) {
            Order order = orderRepository.findByOrderNumber(orderNumber).orElse(null);
            if (order == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "Order not found"));
            }
            boolean valid = tokenGenerator.verify(orderNumber, order.getEmail(), token);
            if (!valid) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("error", "Invalid order access token"));
            }
            return ResponseEntity.ok(orderService.getOrderByNumberPublic(orderNumber));
        }

        // ── Authenticated path ────────────────────────────────────────────
        if (auth == null || !auth.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required"));
        }
        UUID userId = securityUtils.resolveUserId(auth);
        return ResponseEntity.ok(orderService.getOrderByNumber(orderNumber, userId));
    }

    /** POST /api/orders/track — guest tracking (no auth required) */
    @PostMapping("/track")
    public ResponseEntity<?> trackOrder(@RequestBody Map<String, String> body) {
        String orderNumber = body.get("order_number");
        String email       = body.get("email");
        if (orderNumber == null || email == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "order_number and email required"));
        }
        try {
            OrderResponse order = orderService.trackOrder(orderNumber, email);
            // Generate a fresh access token so the guest can use it for further requests
            String accessToken = tokenGenerator.generate(orderNumber, email);
            return ResponseEntity.ok(Map.of("success", true, "data", order, "token", accessToken));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    /**
     * POST /api/orders/{orderNumber}/upload-receipt
     *
     * Accepts payment screenshot. Available to:
     *  - Logged-in users (JWT)
     *  - Guests with valid ?token= query param (HMAC verified against order email)
     */
    @PostMapping("/{orderNumber}/upload-receipt")
    public ResponseEntity<?> uploadReceipt(
            @PathVariable String orderNumber,
            @RequestParam(required = false) String token,
            @RequestParam("receipt") MultipartFile receipt,
            Authentication auth) {

        // Resolve access
        Order order = orderRepository.findByOrderNumber(orderNumber).orElse(null);
        if (order == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Order not found"));
        }

        // Verify: either valid JWT owner OR valid guest token
        boolean allowed = false;
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            // Logged-in user — check ownership
            try {
                UUID userId = securityUtils.resolveUserId(auth);
                allowed = order.getUser() != null && order.getUser().getId().equals(userId);
            } catch (Exception ignored) {}
        }
        if (!allowed && token != null && !token.isBlank()) {
            // Guest with HMAC token
            allowed = tokenGenerator.verify(orderNumber, order.getEmail(), token);
        }

        if (!allowed) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Access denied"));
        }

        // Validate file
        if (receipt == null || receipt.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Receipt file is required"));
        }

        try {
            // Use centralized file storage service
            String url = fileStorageService.store(receipt, "receipts");

            // Update order
            order.setPaymentScreenshotUrl(url);
            order.setPaymentStatus(Order.PaymentStatus.PROCESSING);
            order.appendAdminNote("Payment screenshot uploaded by customer");
            orderRepository.save(order);

            log.info("Receipt uploaded for order {} → {}", orderNumber, url);
            return ResponseEntity.ok(Map.of("success", true, "url", url));

        } catch (IOException e) {
            log.error("Failed to save receipt for order {}", orderNumber, e);
            return ResponseEntity.internalServerError().body(Map.of("error", "Failed to save file"));
        }
    }
}
