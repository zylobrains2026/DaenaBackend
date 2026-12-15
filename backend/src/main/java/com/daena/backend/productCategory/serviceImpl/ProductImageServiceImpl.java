package com.daena.backend.productCategory.serviceImpl;

import com.daena.backend.productCategory.DTO.ProductImageCreateDTO;
import com.daena.backend.productCategory.DTO.ProductImageDTO;
import com.daena.backend.productCategory.model.Product;
import com.daena.backend.productCategory.model.ProductImage;
import com.daena.backend.productCategory.repository.ProductImageRepository;
import com.daena.backend.productCategory.repository.ProductRepository;
import com.daena.backend.productCategory.service.ProductImageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProductImageServiceImpl implements ProductImageService {

    @Autowired
    public ProductImageServiceImpl(ProductImageRepository imageRepository, ProductRepository productRepository) {
        this.imageRepository = imageRepository;
        this.productRepository = productRepository;
    }

    private ProductImageRepository imageRepository;
    private ProductRepository productRepository;

    @Override
    public ProductImageDTO addImage(ProductImageCreateDTO dto) {
        Product product = productRepository.findById(dto.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + dto.getProductId()));

        // Check max 6 images
        long imageCount = imageRepository.countByProductId(dto.getProductId());
        if (imageCount >= 6) {
            throw new IllegalArgumentException("Maximum 6 images allowed per product");
        }

        // Check display order unique
        if (imageRepository.existsByProductIdAndDisplayOrder(dto.getProductId(), dto.getDisplayOrder())) {
            throw new IllegalArgumentException("Display order " + dto.getDisplayOrder() + " already exists for this product");
        }

        // If setting as primary, unset other primary images
        if (dto.getIsPrimary()) {
            imageRepository.findByProductIdAndIsPrimaryTrue(dto.getProductId())
                    .ifPresent(img -> {
                        img.setIsPrimary(false);
                        imageRepository.save(img);
                    });
        }

        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setUrl(dto.getUrl());
        image.setAltText(dto.getAltText());
        image.setColorName(dto.getColorName());
        image.setDisplayOrder(dto.getDisplayOrder());
        image.setIsPrimary(dto.getIsPrimary());

        ProductImage saved = imageRepository.save(image);
        return mapToDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductImageDTO getImageById(UUID id) {
        ProductImage image = imageRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Image not found with id: " + id));
        return mapToDTO(image);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductImageDTO> getImagesByProduct(UUID productId) {
        return imageRepository.findByProductIdOrderByDisplayOrderAsc(productId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ProductImageDTO getPrimaryImage(UUID productId) {
        ProductImage image = imageRepository.findByProductIdAndIsPrimaryTrue(productId)
                .orElseThrow(() -> new IllegalArgumentException("No primary image found for product"));
        return mapToDTO(image);
    }

    @Override
    public void deleteImage(UUID id) {
        if (!imageRepository.existsById(id)) {
            throw new IllegalArgumentException("Image not found with id: " + id);
        }
        imageRepository.deleteById(id);
    }

    @Override
    public void setPrimaryImage(UUID imageId) {
        ProductImage image = imageRepository.findById(imageId)
                .orElseThrow(() -> new IllegalArgumentException("Image not found with id: " + imageId));

        // Unset current primary
        imageRepository.findByProductIdAndIsPrimaryTrue(image.getProduct().getId())
                .ifPresent(img -> {
                    img.setIsPrimary(false);
                    imageRepository.save(img);
                });

        // Set new primary
        image.setIsPrimary(true);
        imageRepository.save(image);
    }

    private ProductImageDTO mapToDTO(ProductImage image) {
        ProductImageDTO dto = new ProductImageDTO();
        dto.setId(image.getId());
        dto.setProductId(image.getProduct().getId());
        dto.setUrl(image.getUrl());
        dto.setAltText(image.getAltText());
        dto.setColorName(image.getColorName());
        dto.setDisplayOrder(image.getDisplayOrder());
        dto.setIsPrimary(image.getIsPrimary());
        dto.setCreatedAt(image.getCreatedAt());
        return dto;
    }
}
