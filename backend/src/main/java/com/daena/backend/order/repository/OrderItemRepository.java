package com.daena.backend.order.repository;

import com.daena.backend.order.model.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {
    
    List<OrderItem> findByOrderId(UUID orderId);
    
    List<OrderItem> findByProductId(UUID productId);
    
    List<OrderItem> findByVariantId(UUID variantId);
    
    @Query("SELECT oi FROM OrderItem oi WHERE oi.order.id = :orderId AND oi.wasOutOfStock = true")
    List<OrderItem> findOutOfStockItemsByOrderId(@Param("orderId") UUID orderId);
    
    @Query("SELECT SUM(oi.quantity) FROM OrderItem oi WHERE oi.variant.id = :variantId " +
           "AND oi.order.paymentStatus = 'SUCCEEDED'")
    Long getTotalSoldQuantityByVariant(@Param("variantId") UUID variantId);
}
