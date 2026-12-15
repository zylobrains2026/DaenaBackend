package com.daena.backend.productCategory.controller;

import com.daena.backend.productCategory.DTO.SubcategoryCreateDTO;
import com.daena.backend.productCategory.DTO.SubcategoryDTO;
import com.daena.backend.productCategory.service.SubcategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/subcategories")
@CrossOrigin(origins = "http://localhost:3000")
public class SubcategoryController {

    private final SubcategoryService subcategoryService;

    public SubcategoryController(SubcategoryService subcategoryService) {
        this.subcategoryService = subcategoryService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<SubcategoryDTO> createSubcategory(@Valid @RequestBody SubcategoryCreateDTO subcategoryCreateDTO) {
        SubcategoryDTO created = subcategoryService.createSubcategory(subcategoryCreateDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<SubcategoryDTO> updateSubcategory(
            @PathVariable UUID id,
            @Valid @RequestBody SubcategoryCreateDTO subcategoryCreateDTO) {
        SubcategoryDTO updated = subcategoryService.updateSubcategory(id, subcategoryCreateDTO);
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubcategoryDTO> getSubcategoryById(@PathVariable UUID id) {
        SubcategoryDTO subcategory = subcategoryService.getSubcategoryById(id);
        return ResponseEntity.ok(subcategory);
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<SubcategoryDTO> getSubcategoryBySlug(@PathVariable String slug) {
        SubcategoryDTO subcategory = subcategoryService.getSubcategoryBySlug(slug);
        return ResponseEntity.ok(subcategory);
    }

    @GetMapping
    public ResponseEntity<List<SubcategoryDTO>> getAllSubcategories() {
        List<SubcategoryDTO> subcategories = subcategoryService.getAllSubcategories();
        return ResponseEntity.ok(subcategories);
    }

    @GetMapping("/category/{categoryId}")
    public ResponseEntity<List<SubcategoryDTO>> getSubcategoriesByCategory(@PathVariable UUID categoryId) {
        List<SubcategoryDTO> subcategories = subcategoryService.getSubcategoriesByCategory(categoryId);
        return ResponseEntity.ok(subcategories);
    }

    @GetMapping("/category/{categoryId}/active")
    public ResponseEntity<List<SubcategoryDTO>> getActiveSubcategoriesByCategory(@PathVariable UUID categoryId) {
        List<SubcategoryDTO> subcategories = subcategoryService.getActiveSubcategoriesByCategory(categoryId);
        return ResponseEntity.ok(subcategories);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> deleteSubcategory(@PathVariable UUID id) {
        subcategoryService.deleteSubcategory(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/toggle-status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> toggleSubcategoryStatus(@PathVariable UUID id) {
        subcategoryService.toggleSubcategoryStatus(id);
        return ResponseEntity.ok().build();
    }
}
