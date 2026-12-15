package com.daena.backend.order.service.impl;

import com.daena.backend.order.model.Order;
import com.daena.backend.order.model.OrderItem;
import com.daena.backend.order.repository.OrderItemRepository;
import com.daena.backend.order.repository.OrderRepository;
import com.daena.backend.order.service.StockService;
import com.daena.backend.productCategory.model.ProductVariant;
import com.daena.backend.productCategory.repository.ProductVariantRepository;
import com.daena.backend.stock.exception.InsufficientStockException;
import com.daena.backend.stock.model.InventoryMovement;
import com.daena.backend.stock.model.InventoryMovement.MovementReason;
import com.daena.backend.stock.repository.InventoryMovementRepository;
import com.daena.backend.tier.model.MembershipTier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class StockServiceImpl implements StockService {

    private static final Logger log = LoggerFactory.getLogger(StockServiceImpl.class);

    @Autowired private OrderRepository orderRepository;
    @Autowired private OrderItemRepository orderItemRepository;
    @Autowired private ProductVariantRepository variantRepository;
    @Autowired private InventoryMovementRepository movementRepository;

    // ── Phase 1: soft check ───────────────────────────────────────────────

    @Override
    public boolean canPurchaseProduct(Integer stockQuantity, MembershipTier userTier) {
        if (stockQuantity == null) return false;
        // PREMIUM and VIP can purchase even when stock = 0 (special/made-to-order)
        if (userTier == MembershipTier.PREMIUM || userTier == MembershipTier.VIP) return true;
        return stockQuantity > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> validateOrderStock(List<OrderStockCheck> items, MembershipTier userTier) {
        List<String> errors = new ArrayList<>();
        for (OrderStockCheck item : items) {
            if (!canPurchaseProduct(item.availableStock(), userTier)) {
                errors.add(String.format("%s %s is out of stock",
                        item.productName(), item.variantDetails()));
                continue;
            }
            if (item.availableStock() > 0 && item.requestedQuantity() > item.availableStock()) {
                errors.add(String.format("%s %s: only %d available (requested %d)",
                        item.productName(), item.variantDetails(),
                        item.availableStock(), item.requestedQuantity()));
            }
        }
        return errors;
    }

    // ── Phase 2: reserve ─────────────────────────────────────────────────

    @Override
    public void reserveStock(UUID orderId) {
        Order order = findOrder(orderId);

        // Idempotency guard
        if (Boolean.TRUE.equals(order.getStockReserved())) {
            log.info("Order {} stock already reserved — skipping", order.getOrderNumber());
            return;
        }

        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        List<String> errors = new ArrayList<>();

        for (OrderItem item : items) {
            if (item.getVariant() == null || Boolean.TRUE.equals(item.getWasOutOfStock())) {
                // Special/out-of-stock items are NOT reserved in the ledger
                log.debug("Skipping reserve for OOS item in order {}", order.getOrderNumber());
                continue;
            }

            // Idempotency: skip if RESERVE already written for this variant
            Optional<InventoryMovement> existing = movementRepository
                    .findByOrderIdAndVariantIdAndReason(orderId, item.getVariant().getId(), MovementReason.RESERVE);
            if (existing.isPresent()) {
                log.debug("Reserve ledger entry already exists for variant {} in order {}",
                        item.getVariant().getId(), order.getOrderNumber());
                continue;
            }

            // Lock the variant row and check stock atomically
            ProductVariant variant = variantRepository.findById(item.getVariant().getId())
                    .orElseThrow(() -> new RuntimeException("Variant not found: " + item.getVariant().getId()));

            int available = variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;
            if (available < item.getQuantity()) {
                errors.add(String.format("INSUFFICIENT_STOCK:%s — %s %s: %d requested, %d available",
                        variant.getId(), item.getProductName(), item.getVariantDetails(),
                        item.getQuantity(), available));
                continue;
            }

            // Atomic deduct
            int newStock = available - item.getQuantity();
            variant.setStockQuantity(newStock);
            variant.setIsAvailable(newStock > 0);
            variantRepository.save(variant);

            // Write RESERVE ledger entry
            writeLedger(variant, -item.getQuantity(), MovementReason.RESERVE, order, null,
                    "Reserved for order " + order.getOrderNumber(), newStock);

            log.info("Reserved {} units of variant {} for order {}. Stock now: {}",
                    item.getQuantity(), variant.getId(), order.getOrderNumber(), newStock);
        }

        if (!errors.isEmpty()) {
            // Roll back any partial reservations already done in this call
            // (transaction will be rolled back by Spring on exception)
            throw new InsufficientStockException(errors);
        }

        // Mark order as reserved
        order.setStockReserved(true);
        order.appendAdminNote("Stock reserved for all items");
        orderRepository.save(order);
        log.info("Order {} stock reservation complete", order.getOrderNumber());
    }

    // ── Phase 3: payment confirmed — stock already deducted at reservation ──

    @Override
    public void deductStock(UUID orderId) {
        // Stock was already deducted atomically during reserveStock().
        // This method is a no-op for the reserve/release flow.
        // It only writes an admin note for audit purposes.
        Order order = findOrder(orderId);
        if (Boolean.TRUE.equals(order.getStockReserved())) {
            order.appendAdminNote("Payment confirmed — stock was pre-reserved at order creation");
            orderRepository.save(order);
            log.info("Order {} payment confirmed; stock was already reserved", order.getOrderNumber());
        } else {
            // Fallback for legacy orders created without reservation (e.g., migrated data)
            log.warn("Order {} has no reservation — performing direct deduct (legacy path)", order.getOrderNumber());
            directDeductFallback(order, orderId);
        }
    }

    // ── Phase 4: release on cancellation ─────────────────────────────────

    @Override
    public void releaseStock(UUID orderId) {
        Order order = findOrder(orderId);

        // Guard: nothing to release if stock was never reserved
        if (!Boolean.TRUE.equals(order.getStockReserved())) {
            log.debug("Order {} was not reserved — nothing to release", order.getOrderNumber());
            return;
        }
        // Guard: idempotent — don't release twice
        if (Boolean.TRUE.equals(order.getStockReleased())) {
            log.info("Order {} stock already released — skipping", order.getOrderNumber());
            return;
        }

        // Find all RESERVE entries for this order to know exactly what to give back
        List<InventoryMovement> reserves = movementRepository
                .findByOrderIdAndReason(orderId, MovementReason.RESERVE);

        for (InventoryMovement reserve : reserves) {
            ProductVariant variant = variantRepository.findById(reserve.getVariant().getId())
                    .orElse(null);
            if (variant == null) continue;

            // Idempotency: skip if RELEASE already written for this variant
            Optional<InventoryMovement> existing = movementRepository
                    .findByOrderIdAndVariantIdAndReason(orderId, variant.getId(), MovementReason.RELEASE);
            if (existing.isPresent()) {
                log.debug("Release entry already exists for variant {} in order {}",
                        variant.getId(), order.getOrderNumber());
                continue;
            }

            int releaseQty = Math.abs(reserve.getDelta()); // reserve delta is negative
            int newStock = (variant.getStockQuantity() != null ? variant.getStockQuantity() : 0) + releaseQty;
            variant.setStockQuantity(newStock);
            variant.setIsAvailable(true);
            variantRepository.save(variant);

            writeLedger(variant, releaseQty, MovementReason.RELEASE, order, null,
                    "Released for cancelled order " + order.getOrderNumber(), newStock);

            log.info("Released {} units of variant {} for order {}. Stock now: {}",
                    releaseQty, variant.getId(), order.getOrderNumber(), newStock);
        }

        order.setStockReleased(true);
        order.appendAdminNote("Stock released due to cancellation");
        orderRepository.save(order);
        log.info("Order {} stock release complete", order.getOrderNumber());
    }

    // ── Manual admin adjustment ───────────────────────────────────────────

    @Override
    public int setVariantStock(UUID variantId, int newQty, String reason, String note, UUID actorId) {
        if (newQty < 0) throw new IllegalArgumentException("NEGATIVE_STOCK: quantity cannot be negative");

        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new RuntimeException("Variant not found: " + variantId));

        int oldQty = variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;
        int delta = newQty - oldQty;

        variant.setStockQuantity(newQty);
        variant.setIsAvailable(newQty > 0);
        variantRepository.save(variant);

        MovementReason movementReason = parseReason(reason, MovementReason.ADJUSTMENT);
        String resolvedNote = note != null ? note : "Admin stock adjustment: " + oldQty + " → " + newQty;
        writeLedger(variant, delta, movementReason, null, actorId, resolvedNote, newQty);

        log.info("Admin set variant {} stock: {} → {} (reason: {})", variantId, oldQty, newQty, reason);
        return newQty;
    }

    // ── Other queries ─────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public boolean hasOutOfStockItems(UUID orderId) {
        return !orderItemRepository.findOutOfStockItemsByOrderId(orderId).isEmpty();
    }

    // ── Private helpers ───────────────────────────────────────────────────

    private Order findOrder(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    }

    private void writeLedger(ProductVariant variant, int delta, MovementReason reason,
                              Order order, UUID actorId, String note, int stockAfter) {
        InventoryMovement m = new InventoryMovement();
        m.setVariant(variant);
        m.setDelta(delta);
        m.setReason(reason);
        m.setOrder(order);
        m.setActor(actorId);
        m.setNote(note);
        m.setStockAfter(stockAfter);
        movementRepository.save(m);
    }

    /** Legacy fallback: direct deduct without reservation (for old orders). */
    private void directDeductFallback(Order order, UUID orderId) {
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        for (OrderItem item : items) {
            if (item.getVariant() != null && !Boolean.TRUE.equals(item.getWasOutOfStock())) {
                ProductVariant v = item.getVariant();
                int newStock = Math.max(0, (v.getStockQuantity() != null ? v.getStockQuantity() : 0) - item.getQuantity());
                v.setStockQuantity(newStock);
                v.setIsAvailable(newStock > 0);
                variantRepository.save(v);
                writeLedger(v, -item.getQuantity(), MovementReason.ADJUSTMENT, order, null,
                        "Legacy direct deduct (no prior reservation)", newStock);
            }
        }
        order.setStockReserved(true);
        order.appendAdminNote("Legacy stock deduct applied at payment confirmation");
        orderRepository.save(order);
    }

    private MovementReason parseReason(String reason, MovementReason defaultReason) {
        if (reason == null) return defaultReason;
        try {
            return MovementReason.valueOf(reason.toUpperCase());
        } catch (IllegalArgumentException e) {
            return defaultReason;
        }
    }
}
