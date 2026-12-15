package com.daena.backend.productCategory.service;

import com.daena.backend.dto.UpsertProductSizeGuideRequest;
import com.daena.backend.exception.ValidationException;
import com.daena.backend.productCategory.model.SizeGuideTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class SizeGuideValidationService {

    /**
     * Validates and sanitizes a product size guide against its template
     * 
     * @param request The size guide data to validate
     * @param template The template to validate against
     * @return Sanitized and validated request
     * @throws ValidationException if validation fails
     */
    public UpsertProductSizeGuideRequest validateAndSanitize(
            UpsertProductSizeGuideRequest request, 
            SizeGuideTemplate template) {
        
        // Template must exist
        if (template == null) {
            throw new ValidationException("Template not found");
        }

        List<String> templateSizes = template.getSizes();
        List<String> templateBodyParts = template.getBodyParts();
        
        if (templateSizes == null || templateSizes.isEmpty()) {
            throw new ValidationException("Template has no sizes defined");
        }
        
        if (templateBodyParts == null || templateBodyParts.isEmpty()) {
            throw new ValidationException("Template has no body parts defined");
        }

        // Get raw input
        List<String> rawSelectedSizes = request.getSelectedSizes() != null 
            ? request.getSelectedSizes() 
            : new ArrayList<>();
        
        List<String> rawSelectedBodyParts = request.getSelectedBodyParts() != null 
            ? request.getSelectedBodyParts() 
            : new ArrayList<>();
        
        Map<String, Map<String, String>> rawMeasurements = request.getMeasurements() != null 
            ? request.getMeasurements() 
            : new HashMap<>();

        // Validate selected sizes exist in template
        for (String size : rawSelectedSizes) {
            if (!templateSizes.contains(size)) {
                throw new ValidationException("Size '" + size + "' is not defined in template '" + template.getName() + "'");
            }
        }

        // Validate selected body parts exist in template
        for (String bodyPart : rawSelectedBodyParts) {
            if (!templateBodyParts.contains(bodyPart)) {
                throw new ValidationException("Body part '" + bodyPart + "' is not defined in template '" + template.getName() + "'");
            }
        }

        // If enabled, require at least one size and one body part
        if (Boolean.TRUE.equals(request.getIsEnabled())) {
            if (rawSelectedSizes.isEmpty()) {
                throw new ValidationException("At least one size must be selected when size guide is enabled");
            }
            if (rawSelectedBodyParts.isEmpty()) {
                throw new ValidationException("At least one body part must be selected when size guide is enabled");
            }
        }

        // Reorder selections to match template order
        List<String> orderedSizes = templateSizes.stream()
            .filter(rawSelectedSizes::contains)
            .collect(Collectors.toList());
        
        List<String> orderedBodyParts = templateBodyParts.stream()
            .filter(rawSelectedBodyParts::contains)
            .collect(Collectors.toList());

        // Sanitize measurements - only keep selected body parts and sizes
        Map<String, Map<String, String>> sanitizedMeasurements = new HashMap<>();
        
        for (Map.Entry<String, Map<String, String>> entry : rawMeasurements.entrySet()) {
            String bodyPart = entry.getKey();
            
            // Skip if body part not in selected list
            if (!orderedBodyParts.contains(bodyPart)) {
                continue;
            }
            
            Map<String, String> sizeMap = new HashMap<>();
            for (Map.Entry<String, String> sizeEntry : entry.getValue().entrySet()) {
                String size = sizeEntry.getKey();
                String value = sizeEntry.getValue();
                
                // Only keep if size is in selected list
                if (orderedSizes.contains(size)) {
                    sizeMap.put(size, value != null ? value.trim() : "");
                }
            }
            
            if (!sizeMap.isEmpty()) {
                sanitizedMeasurements.put(bodyPart, sizeMap);
            }
        }

        // Validate unit
        String unit = request.getUnit();
        if (unit == null || unit.isBlank()) {
            unit = "inches";
        }
        
        if (!unit.equals("inches") && !unit.equals("cm")) {
            throw new ValidationException("Unit must be either 'inches' or 'cm'");
        }

        // Build sanitized request
        UpsertProductSizeGuideRequest sanitized = new UpsertProductSizeGuideRequest();
        sanitized.setTemplateId(request.getTemplateId());
        sanitized.setIsEnabled(request.getIsEnabled() != null ? request.getIsEnabled() : false);
        sanitized.setSelectedSizes(orderedSizes);
        sanitized.setSelectedBodyParts(orderedBodyParts);
        sanitized.setMeasurements(sanitizedMeasurements);
        sanitized.setUnit(unit);
        
        return sanitized;
    }
}
