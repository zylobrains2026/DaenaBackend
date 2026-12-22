package com.daena.backend.wishlist.service;

import com.daena.backend.productCategory.model.Product;
import com.daena.backend.productCategory.model.ProductImage;
import com.daena.backend.productCategory.model.ProductVariant;
import com.daena.backend.productCategory.repository.ProductRepository;
import com.daena.backend.productCategory.repository.ProductVariantRepository;
import com.daena.backend.wishlist.dto.AddToWishlistRequest;
import com.daena.backend.wishlist.dto.WishlistItemDTO;
import com.daena.backend.wishlist.dto.WishlistResponse;
import com.daena.backend.wishlist.model.WishlistItem;
import com.daena.backend.wishlist.repository.WishlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;

    public WishlistService(WishlistRepository wishlistRepository,
                          ProductRepository productRepository,
                          ProductVariantRepository variantRepository) {
        this.wishlistRepository = wishlistRepository;
        this.productRepository = productRepository;
        this.variantRepository = variantRepository;
    }

    @Transactional(readOnly = true)
    public WishlistResponse getUserWishlist(UUID userId) {
        List<WishlistItem> items = wishlistRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<WishlistItemDTO> dtos = items.stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());
        return new WishlistResponse(dtos);
    }

    public WishlistItemDTO addToWishlist(UUID userId, AddToWishlistRequest request) {
        // Validate product exists
        Product product = productRepository.findById(request.getProductId())
            .orElseThrow(() -> new RuntimeException("Product not found"));

        // Check if already in wishlist
        Optional<WishlistItem> existing;
        if (request.getVariantId() != null) {
            existing = wishlistRepository.findByUserIdAndProductIdAndVariantId(
                userId, request.getProductId(), request.getVariantId());
        } else {
            existing = wishlistRepository.findByUserIdAndProductId(userId, request.getProductId());
        }

        if (existing.isPresent()) {
            throw new RuntimeException("ALREADY_IN_WISHLIST");
        }

        // Validate variant if provided
        if (request.getVariantId() != null) {
            variantRepository.findById(request.getVariantId())
                .orElseThrow(() -> new RuntimeException("Variant not found"));
        }

        // Create wishlist item
        WishlistItem item = new WishlistItem();
        item.setUserId(userId);
        item.setProductId(request.getProductId());
        item.setVariantId(request.getVariantId());
        item.setQuantity(request.getQuantity() != null ? request.getQuantity() : 1);
        item.setCustomMeasurements(request.getCustomMeasurements());

        WishlistItem saved = wishlistRepository.save(item);
        return convertToDTO(saved);
    }

    public WishlistItemDTO updateQuantity(UUID userId, UUID itemId, Integer quantity) {
        WishlistItem item = wishlistRepository.findById(itemId)
            .orElseThrow(() -> new RuntimeException("Wishlist item not found"));

        if (!item.getUserId().equals(userId)) {
            throw new RuntimeException("Unauthorized");
        }

        if (quantity < 1) {
            throw new RuntimeException("Quantity must be at least 1");
        }

        item.setQuantity(quantity);
        WishlistItem updated = wishlistRepository.save(item);
        return convertToDTO(updated);
    }

    public void removeItem(UUID userId, UUID itemId) {
        int deleted = wishlistRepository.deleteByIdAndUserId(itemId, userId);
        if (deleted == 0) {
            throw new RuntimeException("Wishlist item not found");
        }
    }

    public void clearWishlist(UUID userId) {
        wishlistRepository.deleteByUserId(userId);
    }

    private WishlistItemDTO convertToDTO(WishlistItem item) {
        WishlistItemDTO dto = new WishlistItemDTO();
        dto.setId(item.getId());
        dto.setVariantId(item.getVariantId());
        dto.setProductId(item.getProductId());
        dto.setQuantity(item.getQuantity());
        dto.setCustomMeasurements(item.getCustomMeasurements());

        // Fetch product details
        Product product = productRepository.findById(item.getProductId()).orElse(null);
        if (product != null) {
            dto.setName(product.getName());
            dto.setPrice(product.getBasePrice().doubleValue());
            dto.setSlug(product.getSlug());

            // Get first image
            if (!product.getImages().isEmpty()) {
                ProductImage firstImage = product.getImages().stream()
                    .filter(img -> img.getDisplayOrder() != null)
                    .min((a, b) -> Integer.compare(a.getDisplayOrder(), b.getDisplayOrder()))
                    .orElse(product.getImages().iterator().next());
                dto.setImage(firstImage.getUrl());
            }

            // Get variant details if variant_id is set
            if (item.getVariantId() != null) {
                ProductVariant variant = variantRepository.findById(item.getVariantId()).orElse(null);
                if (variant != null) {
                    dto.setColor(variant.getColor());
                    dto.setSize(variant.getSize());
                    dto.setStockQuantity(variant.getStockQuantity());
                    dto.setSku(variant.getSku());
                }
            }
        }

        return dto;
    }
}
