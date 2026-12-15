package com.daena.backend.productCategory.controller;

import com.daena.backend.productCategory.DTO.CategoryCreateDTO;
import com.daena.backend.productCategory.DTO.CategoryDTO;
import com.daena.backend.productCategory.DTO.SubcategoryDTO;
import com.daena.backend.productCategory.service.CategoryService;
import com.daena.backend.productCategory.service.SubcategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/categories")
@CrossOrigin(origins = "http://localhost:3000")
public class CategoryController {

    private final CategoryService categoryService;
    private final SubcategoryService subcategoryService;

    public CategoryController(CategoryService categoryService, SubcategoryService subcategoryService) {
        this.categoryService = categoryService;
        this.subcategoryService = subcategoryService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<CategoryDTO> createCategory(@Valid @RequestBody CategoryCreateDTO categoryCreateDTO) {
        CategoryDTO created = categoryService.createCategory(categoryCreateDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<CategoryDTO> updateCategory(
            @PathVariable UUID id,
            @Valid @RequestBody CategoryCreateDTO categoryCreateDTO) {
        CategoryDTO updated = categoryService.updateCategory(id, categoryCreateDTO);
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoryDTO> getCategoryById(
            @PathVariable("id") UUID id) {
        CategoryDTO category = categoryService.getCategoryById(id);
        return ResponseEntity.ok(category);
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<CategoryDTO> getCategoryBySlug(@PathVariable String slug) {
        CategoryDTO category = categoryService.getCategoryBySlug(slug);
        return ResponseEntity.ok(category);
    }

    @GetMapping
    public ResponseEntity<List<CategoryDTO>> getAllCategories() {
        List<CategoryDTO> categories = categoryService.getAllCategories();
        return ResponseEntity.ok(categories);
    }

    @GetMapping("/active")
    public ResponseEntity<List<CategoryDTO>> getActiveCategories() {
        List<CategoryDTO> categories = categoryService.getActiveCategories();
        return ResponseEntity.ok(categories);
    }

    /**
     * Returns all active categories with their active subcategories embedded.
     * Used by MenMegaMenu on the frontend.
     * Response shape: [ { id, name, slug, subcategories: [ { id, name, slug } ] } ]
     */
    @GetMapping("/all/with-subcategories")
    public ResponseEntity<List<Map<String, Object>>> getCategoriesWithSubcategories() {
        List<CategoryDTO> categories = categoryService.getActiveCategories();
        List<Map<String, Object>> result = categories.stream().map(cat -> {
            List<SubcategoryDTO> subs = subcategoryService.getActiveSubcategoriesByCategory(cat.getId());
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", cat.getId());
            entry.put("name", cat.getName());
            entry.put("slug", cat.getSlug());
            entry.put("subcategories", subs.stream().map(sub -> {
                Map<String, Object> s = new LinkedHashMap<>();
                s.put("id", sub.getId());
                s.put("name", sub.getName());
                s.put("slug", sub.getSlug());
                return s;
            }).collect(Collectors.toList()));
            return entry;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> deleteCategory(@PathVariable UUID id) {
        categoryService.deleteCategory(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/toggle-status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    public ResponseEntity<Void> toggleCategoryStatus(@PathVariable UUID id) {
        categoryService.toggleCategoryStatus(id);
        return ResponseEntity.ok().build();
    }
}
