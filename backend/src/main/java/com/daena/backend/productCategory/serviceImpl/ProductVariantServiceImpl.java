package com.daena.backend.productCategory.serviceImpl;

import com.daena.backend.exception.ResourceNotFoundException;
import com.daena.backend.productCategory.DTO.ProductVariantCreateDTO;
import com.daena.backend.productCategory.DTO.ProductVariantDTO;
import com.daena.backend.productCategory.model.Product;
import com.daena.backend.productCategory.model.ProductVariant;
import com.daena.backend.productCategory.repository.ProductRepository;
import com.daena.backend.productCategory.repository.ProductVariantRepository;
import com.daena.backend.productCategory.service.ProductVariantService;
import com.daena.backend.stock.model.InventoryMovement;
import com.daena.backend.stock.repository.InventoryMovementRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProductVariantServiceImpl implements ProductVariantService {

    private final ProductVariantRepository variantRepository;
    private final ProductRepository productRepository;
    private final InventoryMovementRepository inventoryMovementRepository;

    @Autowired
    public ProductVariantServiceImpl(ProductVariantRepository variantRepository,
                                     ProductRepository productRepository,
                                     InventoryMovementRepository inventoryMovementRepository) {
        this.variantRepository = variantRepository;
        this.productRepository = productRepository;
        this.inventoryMovementRepository = inventoryMovementRepository;
    }

    @Override
    public ProductVariantDTO createVariant(ProductVariantCreateDTO dto) {
        Product product = productRepository.findById(dto.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + dto.getProductId()));

        if (variantRepository.existsByProductIdAndSizeAndColor(dto.getProductId(), dto.getSize(), dto.getColor())) {
            throw new IllegalArgumentException("Variant already exists for this size and color combination");
        }

        if (dto.getSku() != null && !dto.getSku().isBlank() && variantRepository.existsBySku(dto.getSku())) {
            throw new IllegalArgumentException("SKU already exists: " + dto.getSku());
        }

        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSize(dto.getSize());
        variant.setColor(dto.getColor());
        variant.setColorHex(dto.getColorHex());
        variant.setStockQuantity(dto.getStockQuantity() != null ? dto.getStockQuantity() : 0);
        variant.setIsAvailable(dto.getIsAvailable() != null ? dto.getIsAvailable() : true);
        variant.setWeightGrams(dto.getWeightGrams());
        variant.setSku(dto.getSku());

        ProductVariant saved = variantRepository.save(variant);
        return mapToDTO(saved);
    }

    @Override
    public ProductVariantDTO updateVariant(UUID id, ProductVariantCreateDTO dto) {
        ProductVariant variant = variantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Variant not found with id: " + id));

        if (dto.getSku() != null && !dto.getSku().isBlank() && !dto.getSku().equals(variant.getSku())
                && variantRepository.existsBySku(dto.getSku())) {
            throw new IllegalArgumentException("SKU already exists: " + dto.getSku());
        }

        // If stock changes, route through updateStock so a ledger entry is written
        if (dto.getStockQuantity() != null && !dto.getStockQuantity().equals(variant.getStockQuantity())) {
            updateStock(id, dto.getStockQuantity());
        }

        variant.setSize(dto.getSize());
        variant.setColor(dto.getColor());
        variant.setColorHex(dto.getColorHex());
        variant.setIsAvailable(dto.getIsAvailable() != null ? dto.getIsAvailable() : variant.getIsAvailable());
        variant.setWeightGrams(dto.getWeightGrams());
        variant.setSku(dto.getSku());

        ProductVariant updated = variantRepository.save(variant);
        return mapToDTO(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductVariantDTO getVariantById(UUID id) {
        ProductVariant variant = variantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Variant not found with id: " + id));
        return mapToDTO(variant);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductVariantDTO> getVariantsByProduct(UUID productId) {
        return variantRepository.findByProductId(productId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductVariantDTO> getAvailableVariantsByProduct(UUID productId) {
        return variantRepository.findByProductIdAndIsAvailableTrue(productId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteVariant(UUID id) {
        ProductVariant variant = variantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Variant not found with id: " + id));
        variantRepository.delete(variant);
    }

    @Override
    public void updateStock(UUID variantId, Integer quantity) {
        if (quantity == null || quantity < 0) {
            throw new IllegalArgumentException("Stock quantity must be >= 0");
        }

        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Variant not found with id: " + variantId));

        int oldQty = variant.getStockQuantity() != null ? variant.getStockQuantity() : 0;
        int delta = quantity - oldQty;

        variant.setStockQuantity(quantity);
        variant.setIsAvailable(quantity > 0);
        variantRepository.save(variant);

        // Write ledger entry when quantity actually changes
        if (delta != 0) {
            InventoryMovement movement = new InventoryMovement();
            movement.setVariant(variant);
            movement.setDelta(delta);
            movement.setReason(InventoryMovement.MovementReason.ADJUSTMENT);
            movement.setStockAfter(quantity);
            movement.setNote(delta > 0
                ? "Manual stock increase via variant update"
                : "Manual stock decrease via variant update");
            inventoryMovementRepository.save(movement);
        }
    }

    private ProductVariantDTO mapToDTO(ProductVariant variant) {
        ProductVariantDTO dto = new ProductVariantDTO();
        dto.setId(variant.getId());
        dto.setProductId(variant.getProduct().getId());
        dto.setSize(variant.getSize());
        dto.setColor(variant.getColor());
        dto.setColorHex(variant.getColorHex());
        dto.setStockQuantity(variant.getStockQuantity());
        dto.setIsAvailable(variant.getIsAvailable());
        dto.setWeightGrams(variant.getWeightGrams());
        dto.setSku(variant.getSku());
        dto.setCreatedAt(variant.getCreatedAt());
        dto.setUpdatedAt(variant.getUpdatedAt());
        return dto;
    }
}
