package com.daena.backend.order.service;

import com.daena.backend.order.dto.CheckoutResponse;
import com.daena.backend.order.dto.CreateOrderRequest;
import com.daena.backend.order.dto.ManualOrderRequest;
import com.daena.backend.order.dto.OrderResponse;
import com.daena.backend.order.model.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface OrderService {
    
    /**
     * Create a new order from checkout
     */
    CheckoutResponse createOrder(CreateOrderRequest request, UUID userId);
    
    /**
     * Get order by order number (authenticated user)
     */
    OrderResponse getOrderByNumber(String orderNumber, UUID userId);

    /**
     * Get order by order number without ownership check (token-verified guest access)
     */
    OrderResponse getOrderByNumberPublic(String orderNumber);
    
    /**
     * Get order by order number and email (guest tracking)
     */
    OrderResponse trackOrder(String orderNumber, String email);
    
    /**
     * Get all orders for a user
     */
    Page<OrderResponse> getUserOrders(UUID userId, Pageable pageable);
    
    /**
     * Get order by ID (admin)
     */
    Order getOrderById(UUID orderId);
    
    /**
     * Get all orders (admin, with filters)
     */
    Page<Order> getAllOrders(
        Order.OrderStatus status,
        Order.PaymentProvider provider,
        Order.OrderSource source,
        String startDate,
        String endDate,
        String searchTerm,
        Pageable pageable
    );
    
    /**
     * Update order status (admin)
     */
    Order updateOrderStatus(UUID orderId, Order.OrderStatus newStatus, Order.PaymentStatus paymentStatus);
    
    /**
     * Cancel order
     */
    void cancelOrder(UUID orderId, String reason);
    
    /**
     * Confirm payment (admin for QR orders)
     */
    void confirmPayment(UUID orderId);
    
    /**
     * Add tracking number and mark as shipped
     */
    void shipOrder(UUID orderId, String trackingNumber);
    
    /**
     * Mark order as delivered
     */
    void deliverOrder(UUID orderId);
    
    /**
     * Process Stripe webhook - checkout completed
     */
    void handleStripeCheckoutCompleted(String sessionId);
    
    /**
     * Process Stripe webhook - checkout expired
     */
    void handleStripeCheckoutExpired(String sessionId);
    
    /**
     * Process Stripe webhook - charge refunded
     */
    void handleStripeChargeRefunded(String paymentIntentId, boolean isFullRefund);
    
    /**
     * Clean up stale pending orders for a user
     */
    void cleanupStalePendingOrders(UUID userId);
    
    /**
     * Generate unique order number
     */
    String generateOrderNumber();

    /**
     * Create an in-store (manual) order — admin-only
     */
    Map<String, Object> createManualOrder(ManualOrderRequest request, UUID adminId);
}
