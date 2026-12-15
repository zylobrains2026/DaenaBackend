package com.daena.backend.productCategory.serviceImpl;

import com.daena.backend.dto.ProductSizeGuideDTO;
import com.daena.backend.dto.SizeGuideTemplateDTO;
import com.daena.backend.dto.UpsertProductSizeGuideRequest;
import com.daena.backend.exception.ResourceNotFoundException;
import com.daena.backend.productCategory.model.Product;
import com.daena.backend.productCategory.model.ProductSizeGuide;
import com.daena.backend.productCategory.model.SizeGuideTemplate;
import com.daena.backend.productCategory.repository.ProductRepository;
import com.daena.backend.productCategory.repository.ProductSizeGuideRepository;
import com.daena.backend.productCategory.repository.SizeGuideTemplateRepository;
import com.daena.backend.productCategory.service.ProductSizeGuideService;
import com.daena.backend.productCategory.service.SizeGuideValidationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class ProductSizeGuideServiceImpl implements ProductSizeGuideService {

    private final ProductSizeGuideRepository productSizeGuideRepository;
    private final SizeGuideTemplateRepository templateRepository;
    private final ProductRepository productRepository;
    private final SizeGuideValidationService validationService;

    public ProductSizeGuideServiceImpl(ProductSizeGuideRepository productSizeGuideRepository,
                                       SizeGuideTemplateRepository templateRepository,
                                       ProductRepository productRepository,
                                       SizeGuideValidationService validationService) {
        this.productSizeGuideRepository = productSizeGuideRepository;
        this.templateRepository = templateRepository;
        this.productRepository = productRepository;
        this.validationService = validationService;
    }

    @Override
    @Transactional(readOnly = true)
    public ProductSizeGuideDTO getProductSizeGuide(UUID productId) {
        ProductSizeGuide guide = productSizeGuideRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("No size guide for product: " + productId));
        return toDTO(guide);
    }

    @Override
    public ProductSizeGuideDTO upsertProductSizeGuide(UUID productId, UpsertProductSizeGuideRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));

        SizeGuideTemplate template = templateRepository.findById(request.getTemplateId())
                .orElseThrow(() -> new ResourceNotFoundException("Template not found: " + request.getTemplateId()));

        // Validate & sanitize via shared service
        UpsertProductSizeGuideRequest sanitized = validationService.validateAndSanitize(request, template);

        ProductSizeGuide guide = productSizeGuideRepository.findByProductId(productId)
                .orElse(new ProductSizeGuide());

        guide.setProduct(product);
        guide.setTemplate(template);
        guide.setIsEnabled(sanitized.getIsEnabled());
        guide.setSelectedSizes(sanitized.getSelectedSizes());
        guide.setSelectedBodyParts(sanitized.getSelectedBodyParts());
        guide.setMeasurements(sanitized.getMeasurements());
        guide.setUnit(sanitized.getUnit());

        return toDTO(productSizeGuideRepository.save(guide));
    }

    @Override
    public void disableProductSizeGuide(UUID productId) {
        ProductSizeGuide guide = productSizeGuideRepository.findByProductId(productId)
                .orElseThrow(() -> new ResourceNotFoundException("No size guide for product: " + productId));
        guide.setIsEnabled(false);
        productSizeGuideRepository.save(guide);
    }

    @Override
    public void deleteProductSizeGuide(UUID productId) {
        productSizeGuideRepository.deleteByProductId(productId);
    }

    private ProductSizeGuideDTO toDTO(ProductSizeGuide guide) {
        ProductSizeGuideDTO dto = new ProductSizeGuideDTO(
                guide.getId(),
                guide.getProduct().getId(),
                guide.getTemplate().getId(),
                guide.getIsEnabled(),
                guide.getSelectedSizes(),
                guide.getSelectedBodyParts(),
                guide.getMeasurements(),
                guide.getUnit(),
                guide.getCreatedAt(),
                guide.getUpdatedAt()
        );

        SizeGuideTemplate t = guide.getTemplate();
        dto.setTemplate(new SizeGuideTemplateDTO(
                t.getId(), t.getName(), t.getDescription(),
                t.getSizes(), t.getBodyParts(), t.getIsFrozen(),
                t.getCreatedAt(), t.getUpdatedAt()));

        return dto;
    }
}
