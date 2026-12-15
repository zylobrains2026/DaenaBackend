package com.daena.backend.stock.service.impl;

import com.daena.backend.order.service.StockService;
import com.daena.backend.productCategory.model.ProductVariant;
import com.daena.backend.productCategory.repository.ProductVariantRepository;
import com.daena.backend.stock.dto.InventoryMovementResponse;
import com.daena.backend.stock.dto.StockAdjustmentRequest;
import com.daena.backend.stock.dto.StockAdjustmentResponse;
import com.daena.backend.stock.dto.StockSummaryResponse;
import com.daena.backend.stock.dto.StockSummaryResponse.VariantStockDetail;
import com.daena.backend.stock.model.InventoryMovement;
import com.daena.backend.stock.repository.InventoryMovementRepository;
import com.daena.backend.stock.service.InventoryQueryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class InventoryQueryServiceImpl implements InventoryQueryService {

    @Autowired private InventoryMovementRepository movementRepository;
    @Autowired private ProductVariantRepository variantRepository;
    @Autowired private StockService stockService;

    @Override
    public List<InventoryMovementResponse> getVariantHistory(UUID variantId) {
        return movementRepository.findByVariantIdOrderByCreatedAtDesc(variantId)
                .stream()
                .map(this::mapMovement)
                .toList();
    }

    @Override
    public List<InventoryMovementResponse> getOrderMovements(UUID orderId) {
        return movementRepository.findByOrderIdOrderByCreatedAtAsc(orderId)
                .stream()
                .map(this::mapMovement)
                .toList();
    }

    @Override
    public StockSummaryResponse getProductStockSummary(UUID productId) {
        List<ProductVariant> variants = variantRepository.findByProductId(productId);

        int totalStock = variants.stream()
                .mapToInt(v -> v.getStockQuantity() != null ? v.getStockQuantity() : 0)
                .sum();
        int availableCount = (int) variants.stream().filter(v -> Boolean.TRUE.equals(v.getIsAvailable())).count();
        int oosCount = (int) variants.stream()
                .filter(v -> v.getStockQuantity() == null || v.getStockQuantity() == 0).count();

        List<VariantStockDetail> details = variants.stream().map(v -> {
            VariantStockDetail d = new VariantStockDetail();
            d.setVariantId(v.getId().toString());
            d.setSize(v.getSize() != null ? v.getSize() : null);
            d.setColor(v.getColor());
            d.setColorHex(v.getColorHex());
            d.setSku(v.getSku());
            d.setStockQuantity(v.getStockQuantity() != null ? v.getStockQuantity() : 0);
            d.setIsAvailable(v.getIsAvailable());
            return d;
        }).toList();

        StockSummaryResponse summary = new StockSummaryResponse();

        if (!variants.isEmpty() && variants.get(0).getProduct() != null) {
            summary.setProductId(variants.get(0).getProduct().getId().toString());
            summary.setProductName(variants.get(0).getProduct().getName());
            summary.setProductSlug(variants.get(0).getProduct().getSlug());
        } else {
            summary.setProductId(productId.toString());
        }

        summary.setTotalStock(totalStock);
        summary.setAvailableVariants(availableCount);
        summary.setOutOfStockVariants(oosCount);
        summary.setVariants(details);
        return summary;
    }

    @Override
    @Transactional
    public StockAdjustmentResponse adjustVariantStock(UUID variantId, StockAdjustmentRequest request, UUID actorId) {
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new RuntimeException("Variant not found: " + variantId));

        int oldQty = variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;
        int newQty = stockService.setVariantStock(variantId, request.getNewQuantity(),
                request.getReason(), request.getNote(), actorId);

        StockAdjustmentResponse resp = new StockAdjustmentResponse();
        resp.setVariantId(variantId.toString());
        resp.setSize(variant.getSize() != null ? variant.getSize() : null);
        resp.setColor(variant.getColor());
        resp.setProductName(variant.getProduct() != null ? variant.getProduct().getName() : null);
        resp.setPreviousQuantity(oldQty);
        resp.setNewQuantity(newQty);
        resp.setReason(request.getReason());
        resp.setNote(request.getNote());
        resp.setAdjustedAt(LocalDateTime.now());
        return resp;
    }

    // ── Mapper ────────────────────────────────────────────────────────────

    private InventoryMovementResponse mapMovement(InventoryMovement m) {
        InventoryMovementResponse r = new InventoryMovementResponse();
        r.setId(m.getId());
        r.setDelta(m.getDelta());
        r.setReason(m.getReason());
        r.setNote(m.getNote());
        r.setStockAfter(m.getStockAfter());
        r.setCreatedAt(m.getCreatedAt());

        if (m.getVariant() != null) {
            r.setVariantId(m.getVariant().getId().toString());
            String details = "";
            if (m.getVariant().getColor() != null) details += m.getVariant().getColor();
            if (m.getVariant().getSize() != null)  details += (details.isEmpty() ? "" : " / ") + m.getVariant().getSize();
            r.setVariantDetails(details.isEmpty() ? "Default" : details);
            if (m.getVariant().getProduct() != null) {
                r.setProductName(m.getVariant().getProduct().getName());
            }
        }

        if (m.getOrder() != null) {
            r.setOrderId(m.getOrder().getId().toString());
            r.setOrderNumber(m.getOrder().getOrderNumber());
        }

        if (m.getActor() != null) {
            r.setActorId(m.getActor().toString());
        }

        return r;
    }
}
