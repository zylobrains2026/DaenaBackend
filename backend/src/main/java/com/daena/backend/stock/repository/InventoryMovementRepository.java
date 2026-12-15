package com.daena.backend.stock.repository;

import com.daena.backend.stock.model.InventoryMovement;
import com.daena.backend.stock.model.InventoryMovement.MovementReason;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {

    /** Full history for a variant, newest first */
    List<InventoryMovement> findByVariantIdOrderByCreatedAtDesc(UUID variantId);

    /** Paginated history for a variant */
    Page<InventoryMovement> findByVariantIdOrderByCreatedAtDesc(UUID variantId, Pageable pageable);

    /** All movements for an order */
    List<InventoryMovement> findByOrderIdOrderByCreatedAtAsc(UUID orderId);

    /** RESERVE entries for a specific order (used to know what to release) */
    List<InventoryMovement> findByOrderIdAndReason(UUID orderId, MovementReason reason);

    /** Idempotency: check if a RESERVE already exists for this order+variant */
    Optional<InventoryMovement> findByOrderIdAndVariantIdAndReason(
        UUID orderId, UUID variantId, MovementReason reason);

    /** Sum of all deltas for a variant (net stock change from ledger) */
    @Query("SELECT COALESCE(SUM(m.delta), 0) FROM InventoryMovement m WHERE m.variant.id = :variantId")
    Integer sumDeltaByVariantId(@Param("variantId") UUID variantId);

    /** Count movements by reason (admin analytics) */
    long countByReason(MovementReason reason);

    /** All movements for an order and variant */
    List<InventoryMovement> findByOrderIdAndVariantId(UUID orderId, UUID variantId);
}
