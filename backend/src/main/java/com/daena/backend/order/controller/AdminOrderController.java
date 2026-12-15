package com.daena.backend.order.controller;

import com.daena.backend.order.dto.ManualOrderRequest;
import com.daena.backend.order.model.Order;
import com.daena.backend.order.service.OrderService;
import com.daena.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/orders")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

    private static final Logger log = LoggerFactory.getLogger(AdminOrderController.class);

    @Autowired
    private OrderService orderService;

    @Autowired
    private UserRepository userRepository;

    /** POST /api/admin/orders/manual — create in-store sale */
    @PostMapping("/manual")
    public ResponseEntity<?> createManualOrder(
            @RequestBody ManualOrderRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        try {
            // Resolve admin user ID from token (optional)
            UUID adminId = null;
            if (userDetails != null) {
                adminId = userRepository.findByEmail(userDetails.getUsername())
                    .map(u -> u.getId())
                    .orElse(null);
            }
            Map<String, Object> result = orderService.createManualOrder(request, adminId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Failed to create manual order: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** GET /api/admin/orders/customer-lookup — look up customer by email */
    @GetMapping("/customer-lookup")
    public ResponseEntity<?> customerLookup(@RequestParam String email) {
        return ResponseEntity.ok(
            userRepository.findByEmail(email.toLowerCase().trim())
                .map(u -> {
                    Map<String, Object> data = new java.util.HashMap<>();
                    data.put("found", true);
                    data.put("id", u.getId());
                    data.put("email", u.getEmail());
                    data.put("firstName", u.getFirstName());
                    data.put("lastName", u.getLastName());
                    return data;
                })
                .orElseGet(() -> Map.of("found", false, "email", email))
        );
    }

    /** GET /api/admin/orders */
    @GetMapping
    public ResponseEntity<Page<Order>> listOrders(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String provider,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        Order.OrderStatus statusEnum   = status   != null ? Order.OrderStatus.valueOf(status.toUpperCase())   : null;
        Order.PaymentProvider provEnum = provider != null ? Order.PaymentProvider.valueOf(provider.toUpperCase()) : null;
        Order.OrderSource sourceEnum   = source   != null ? Order.OrderSource.valueOf(source.toUpperCase())   : null;

        // No Sort here — the native query already has ORDER BY o.created_at DESC
        PageRequest pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(orderService.getAllOrders(statusEnum, provEnum, sourceEnum, startDate, endDate, search, pageable));
    }

    /** GET /api/admin/orders/{id} */
    @GetMapping("/{id}")
    public ResponseEntity<Order> getOrder(@PathVariable UUID id) {
        return ResponseEntity.ok(orderService.getOrderById(id));
    }

    /** PATCH /api/admin/orders/{id} — update status */
    @PatchMapping("/{id}")
    public ResponseEntity<?> updateStatus(
            @PathVariable UUID id,
            @RequestBody Map<String, String> body) {
        try {
            Order.OrderStatus   newStatus     = body.containsKey("status")
                ? Order.OrderStatus.valueOf(body.get("status").toUpperCase()) : null;
            Order.PaymentStatus paymentStatus = body.containsKey("payment_status")
                ? Order.PaymentStatus.valueOf(body.get("payment_status").toUpperCase()) : null;

            if (newStatus == null) {
                return ResponseEntity.badRequest().body(Map.of("error", "status is required"));
            }

            Order updated = orderService.updateOrderStatus(id, newStatus, paymentStatus);
            return ResponseEntity.ok(Map.of("success", true, "order", updated));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /** POST /api/admin/orders/{id} — ship with tracking (auto-generated if not provided) */
    @PostMapping("/{id}/ship")
    public ResponseEntity<?> shipOrder(
            @PathVariable UUID id,
            @RequestBody(required = false) Map<String, String> body) {
        String tracking = body != null ? body.get("tracking_number") : null;
        // Auto-generate tracking number if not provided
        orderService.shipOrder(id, tracking);
        return ResponseEntity.ok(Map.of("success", true));
    }

    /** POST /api/admin/orders/{id}/deliver */
    @PostMapping("/{id}/deliver")
    public ResponseEntity<?> deliverOrder(@PathVariable UUID id) {
        orderService.deliverOrder(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    /** POST /api/admin/orders/{id}/cancel */
    @PostMapping("/{id}/cancel")
    public ResponseEntity<?> cancelOrder(
            @PathVariable UUID id,
            @RequestBody(required = false) Map<String, String> body) {
        String reason = body != null ? body.get("reason") : null;
        orderService.cancelOrder(id, reason);
        return ResponseEntity.ok(Map.of("success", true));
    }

    /** POST /api/admin/orders/{id}/confirm-payment — for QR orders */
    @PostMapping("/{id}/confirm-payment")
    public ResponseEntity<?> confirmPayment(@PathVariable UUID id) {
        orderService.confirmPayment(id);
        return ResponseEntity.ok(Map.of("success", true, "message", "Payment confirmed"));
    }
}
