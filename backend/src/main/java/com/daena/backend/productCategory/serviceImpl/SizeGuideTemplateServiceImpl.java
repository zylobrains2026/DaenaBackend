package com.daena.backend.productCategory.serviceImpl;

import com.daena.backend.dto.CreateSizeGuideTemplateRequest;
import com.daena.backend.dto.SizeGuideTemplateDTO;
import com.daena.backend.dto.UpdateSizeGuideTemplateRequest;
import com.daena.backend.exception.ResourceNotFoundException;
import com.daena.backend.productCategory.model.SizeGuideTemplate;
import com.daena.backend.productCategory.repository.ProductSizeGuideRepository;
import com.daena.backend.productCategory.repository.SizeGuideTemplateRepository;
import com.daena.backend.productCategory.service.SizeGuideTemplateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class SizeGuideTemplateServiceImpl implements SizeGuideTemplateService {

    private final SizeGuideTemplateRepository templateRepository;
    private final ProductSizeGuideRepository productSizeGuideRepository;

    public SizeGuideTemplateServiceImpl(SizeGuideTemplateRepository templateRepository,
                                        ProductSizeGuideRepository productSizeGuideRepository) {
        this.templateRepository = templateRepository;
        this.productSizeGuideRepository = productSizeGuideRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SizeGuideTemplateDTO> getAllTemplates() {
        return templateRepository.findAll().stream().map(t -> {
            SizeGuideTemplateDTO dto = toDTO(t);
            dto.setProductCount(productSizeGuideRepository.countByTemplateId(t.getId()));
            return dto;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public SizeGuideTemplateDTO getTemplateById(UUID id) {
        SizeGuideTemplate template = templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Size guide template not found: " + id));
        SizeGuideTemplateDTO dto = toDTO(template);
        dto.setProductCount(productSizeGuideRepository.countByTemplateId(id));
        return dto;
    }

    @Override
    public SizeGuideTemplateDTO createTemplate(CreateSizeGuideTemplateRequest request) {
        if (templateRepository.existsByName(request.getName())) {
            throw new IllegalArgumentException("A template named '" + request.getName() + "' already exists");
        }
        SizeGuideTemplate template = new SizeGuideTemplate(
                request.getName(),
                request.getDescription(),
                request.getSizes(),
                request.getBodyParts()
        );
        SizeGuideTemplateDTO dto = toDTO(templateRepository.save(template));
        dto.setProductCount(0L);
        return dto;
    }

    @Override
    public SizeGuideTemplateDTO updateTemplate(UUID id, UpdateSizeGuideTemplateRequest request) {
        SizeGuideTemplate template = templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Size guide template not found: " + id));

        if (request.getName() != null && !request.getName().isBlank()) {
            if (!template.getName().equals(request.getName())
                    && templateRepository.existsByName(request.getName())) {
                throw new IllegalArgumentException("A template named '" + request.getName() + "' already exists");
            }
            template.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            template.setDescription(request.getDescription());
        }

        SizeGuideTemplateDTO dto = toDTO(templateRepository.save(template));
        dto.setProductCount(productSizeGuideRepository.countByTemplateId(id));
        return dto;
    }

    @Override
    public void deleteTemplate(UUID id) {
        SizeGuideTemplate template = templateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Size guide template not found: " + id));

        long productCount = productSizeGuideRepository.countByTemplateId(id);
        if (productCount > 0) {
            throw new IllegalStateException(
                "Cannot delete template — it is assigned to " + productCount + " product(s). " +
                "Remove all product size guides first.");
        }
        templateRepository.delete(template);
    }

    private SizeGuideTemplateDTO toDTO(SizeGuideTemplate t) {
        return new SizeGuideTemplateDTO(
                t.getId(), t.getName(), t.getDescription(),
                t.getSizes(), t.getBodyParts(), t.getIsFrozen(),
                t.getCreatedAt(), t.getUpdatedAt());
    }
}
