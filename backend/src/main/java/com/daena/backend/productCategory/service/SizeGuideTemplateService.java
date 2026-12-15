package com.daena.backend.productCategory.service;

import com.daena.backend.dto.CreateSizeGuideTemplateRequest;
import com.daena.backend.dto.SizeGuideTemplateDTO;
import com.daena.backend.dto.UpdateSizeGuideTemplateRequest;

import java.util.List;
import java.util.UUID;

public interface SizeGuideTemplateService {

    List<SizeGuideTemplateDTO> getAllTemplates();

    SizeGuideTemplateDTO getTemplateById(UUID id);

    SizeGuideTemplateDTO createTemplate(CreateSizeGuideTemplateRequest request);

    SizeGuideTemplateDTO updateTemplate(UUID id, UpdateSizeGuideTemplateRequest request);

    void deleteTemplate(UUID id);
}
