package com.daena.backend.order.controller;

import com.daena.backend.order.dto.CheckoutResponse;
import com.daena.backend.order.dto.CreateOrderRequest;
import com.daena.backend.order.dto.OrderResponse;
import com.daena.backend.order.service.OrderService;
import com.daena.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

    private static final Logger log = LoggerFactory.getLogger(CheckoutController.class);

    private final OrderService orderService;
    private final UserRepository userRepository;

    public CheckoutController(OrderService orderService, UserRepository userRepository) {
        this.orderService = orderService;
        this.userRepository = userRepository;
    }

    @PostMapping("/create-order")
    public ResponseEntity<?> createOrder(
            @RequestBody CreateOrderRequest request,
            Authentication auth) {
        try {
            UUID userId = null;
            if (auth != null && auth.isAuthenticated()
                    && !"anonymousUser".equals(auth.getPrincipal())) {
                userId = userRepository.findByEmail(auth.getName())
                        .map(u -> u.getId())
                        .orElse(null);
            }
            CheckoutResponse response = orderService.createOrder(request, userId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Order creation failed", e);
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * POST /api/checkout/verify-stripe-session
     *
     * Called by the confirmation page when Stripe redirects back with ?session_id=...
     * Verifies the session directly with Stripe API and confirms the order.
     * This handles local dev where webhooks can't reach localhost.
     */
    @PostMapping("/verify-stripe-session")
    public ResponseEntity<?> verifyStripeSession(@RequestBody Map<String, String> body) {
        String sessionId   = body.get("session_id");
        String orderNumber = body.get("order_number");

        log.info("[CHECKOUT CTRL] ==========================================");
        log.info("[CHECKOUT CTRL] verify-stripe-session CALLED");
        log.info("[CHECKOUT CTRL] sessionId={}", sessionId);
        log.info("[CHECKOUT CTRL] orderNumber={}", orderNumber);
        log.info("[CHECKOUT CTRL] ==========================================");

        if (sessionId == null || sessionId.isBlank()) {
            log.warn("[CHECKOUT CTRL] REJECTED — sessionId is null/blank");
            return ResponseEntity.badRequest().body(Map.of("error", "session_id required"));
        }

        try {
            log.info("[CHECKOUT CTRL] Calling orderService.handleStripeCheckoutCompleted...");
            orderService.handleStripeCheckoutCompleted(sessionId);
            log.info("[CHECKOUT CTRL] handleStripeCheckoutCompleted returned OK");

            if (orderNumber != null && !orderNumber.isBlank()) {
                log.info("[CHECKOUT CTRL] Fetching updated order: {}", orderNumber);
                OrderResponse order = orderService.getOrderByNumberPublic(orderNumber);
                log.info("[CHECKOUT CTRL] Order fetched: status={} paymentStatus={}",
                    order.getOrderStatus(), order.getPaymentStatus());
                return ResponseEntity.ok(Map.of("success", true, "order", order));
            }
            return ResponseEntity.ok(Map.of("success", true));

        } catch (Exception e) {
            log.error("[CHECKOUT CTRL] EXCEPTION: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** POST /api/checkout/cancel-stripe */
    @PostMapping("/cancel-stripe")
    public ResponseEntity<?> cancelStripe(@RequestBody Map<String, String> body) {
        String orderNumber = body.get("order_number");
        String email       = body.get("email");
        if (orderNumber == null || email == null) {
            return ResponseEntity.badRequest().body(
                Map.of("error", "order_number and email required"));
        }
        return ResponseEntity.ok(Map.of("message", "Stripe session cancelled"));
    }
}
