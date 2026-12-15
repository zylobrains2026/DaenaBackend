package com.daena.backend.productCategory.controller;

import com.daena.backend.dto.CreateSizeGuideTemplateRequest;
import com.daena.backend.dto.SizeGuideTemplateDTO;
import com.daena.backend.dto.UpdateSizeGuideTemplateRequest;
import com.daena.backend.productCategory.service.SizeGuideTemplateService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Admin-only CRUD for size guide templates.
 *
 * GET  /api/admin/size-guide-templates          → list all (with productCount)
 * POST /api/admin/size-guide-templates          → create new frozen template
 * GET  /api/admin/size-guide-templates/{id}     → get single template
 * PATCH /api/admin/size-guide-templates/{id}    → update name/description only
 * DELETE /api/admin/size-guide-templates/{id}   → delete if unused
 */
@RestController
@RequestMapping("/api/admin/size-guide-templates")
@CrossOrigin(origins = "http://localhost:3000")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class SizeGuideTemplateController {

    private final SizeGuideTemplateService templateService;

    public SizeGuideTemplateController(SizeGuideTemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping
    public ResponseEntity<List<SizeGuideTemplateDTO>> getAllTemplates() {
        return ResponseEntity.ok(templateService.getAllTemplates());
    }

    @PostMapping
    public ResponseEntity<SizeGuideTemplateDTO> createTemplate(
            @Valid @RequestBody CreateSizeGuideTemplateRequest request) {
        SizeGuideTemplateDTO created = templateService.createTemplate(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SizeGuideTemplateDTO> getTemplateById(@PathVariable UUID id) {
        return ResponseEntity.ok(templateService.getTemplateById(id));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<SizeGuideTemplateDTO> updateTemplate(
            @PathVariable UUID id,
            @RequestBody UpdateSizeGuideTemplateRequest request) {
        return ResponseEntity.ok(templateService.updateTemplate(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTemplate(@PathVariable UUID id) {
        templateService.deleteTemplate(id);
        return ResponseEntity.noContent().build();
    }
}
