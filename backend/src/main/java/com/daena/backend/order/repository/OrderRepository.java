package com.daena.backend.order.repository;

import com.daena.backend.order.model.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID>, JpaSpecificationExecutor<Order> {
    
    Optional<Order> findByOrderNumber(String orderNumber);
    
    Optional<Order> findByOrderNumberAndEmail(String orderNumber, String email);
    
    Optional<Order> findByStripeCheckoutSessionId(String sessionId);
    
    Optional<Order> findByStripePaymentIntentId(String paymentIntentId);
    
    @Query("SELECT o FROM Order o WHERE o.user.id = :userId ORDER BY o.createdAt DESC")
    List<Order> findByUserId(@Param("userId") UUID userId);
    
    @Query("SELECT o FROM Order o WHERE o.user.id = :userId")
    Page<Order> findPageByUserId(@Param("userId") UUID userId, Pageable pageable);
    
    Page<Order> findByOrderStatus(Order.OrderStatus status, Pageable pageable);
    
    Page<Order> findByPaymentProvider(Order.PaymentProvider provider, Pageable pageable);
    
    // Find stale pending Stripe orders for cleanup
    @Query("SELECT o FROM Order o WHERE o.paymentProvider = com.daena.backend.order.model.Order$PaymentProvider.STRIPE " +
           "AND o.orderStatus = com.daena.backend.order.model.Order$OrderStatus.PENDING " +
           "AND o.paymentStatus = com.daena.backend.order.model.Order$PaymentStatus.PENDING " +
           "AND o.user.id = :userId")
    List<Order> findStalePendingStripeOrders(@Param("userId") UUID userId);
    
    // Find expired orders
    @Query("SELECT o FROM Order o WHERE o.paymentExpiresAt < :now " +
           "AND o.orderStatus = com.daena.backend.order.model.Order$OrderStatus.PENDING " +
           "AND o.paymentStatus = com.daena.backend.order.model.Order$PaymentStatus.PENDING")
    List<Order> findExpiredOrders(@Param("now") LocalDateTime now);
    
    // Admin queries — use JpaSpecificationExecutor (see OrderServiceImpl) for filtering
    // This avoids lower(bytea) issues with jsonb columns in PostgreSQL
    
    // Count orders by status
    long countByOrderStatus(Order.OrderStatus status);
    
    // Count orders by user (via user.id)
    @Query("SELECT COUNT(o) FROM Order o WHERE o.user.id = :userId")
    long countByUserId(@Param("userId") UUID userId);

    // ── Tier stats queries ──────────────────────────────────────────────────

    // Lifetime: count of all succeeded orders for a user
    @Query("SELECT COUNT(o) FROM Order o WHERE o.user.id = :userId AND o.paymentStatus = com.daena.backend.order.model.Order$PaymentStatus.SUCCEEDED")
    int countSucceededByUserId(@Param("userId") UUID userId);

    // Lifetime: sum of all succeeded order totals for a user
    @Query("SELECT COALESCE(SUM(o.total), 0) FROM Order o WHERE o.user.id = :userId AND o.paymentStatus = com.daena.backend.order.model.Order$PaymentStatus.SUCCEEDED")
    java.math.BigDecimal sumSucceededTotalByUserId(@Param("userId") UUID userId);

    // Annual: count of succeeded orders in rolling 12 months
    @Query("SELECT COUNT(o) FROM Order o WHERE o.user.id = :userId AND o.paymentStatus = com.daena.backend.order.model.Order$PaymentStatus.SUCCEEDED AND o.createdAt >= :since")
    int countSucceededByUserIdSince(@Param("userId") UUID userId, @Param("since") java.time.LocalDateTime since);

    // Annual: sum of succeeded order totals in rolling 12 months
    @Query("SELECT COALESCE(SUM(o.total), 0) FROM Order o WHERE o.user.id = :userId AND o.paymentStatus = com.daena.backend.order.model.Order$PaymentStatus.SUCCEEDED AND o.createdAt >= :since")
    java.math.BigDecimal sumSucceededTotalByUserIdSince(@Param("userId") UUID userId, @Param("since") java.time.LocalDateTime since);

    // Check if order exists
    boolean existsByOrderNumber(String orderNumber);
}
