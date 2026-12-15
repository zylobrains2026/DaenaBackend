package com.daena.backend.productCategory.serviceImpl;

import com.daena.backend.productCategory.DTO.SubcategoryCreateDTO;
import com.daena.backend.productCategory.DTO.SubcategoryDTO;
import com.daena.backend.productCategory.model.Category;
import com.daena.backend.productCategory.model.Subcategory;
import com.daena.backend.productCategory.repository.CategoryRepository;
import com.daena.backend.productCategory.repository.SubcategoryRepository;
import com.daena.backend.productCategory.service.SubcategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class SubcategoryServiceImpl implements SubcategoryService {

    @Autowired
    public SubcategoryServiceImpl(SubcategoryRepository subcategoryRepository, CategoryRepository categoryRepository) {
        this.subcategoryRepository = subcategoryRepository;
        this.categoryRepository = categoryRepository;
    }

    private SubcategoryRepository subcategoryRepository;
    private CategoryRepository categoryRepository;

    @Override
    public SubcategoryDTO createSubcategory(SubcategoryCreateDTO dto) {
        // Validate category exists
        Category category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("Category not found with id: " + dto.getCategoryId()));

        // Validate unique slug within category
        if (subcategoryRepository.existsByCategoryIdAndSlug(dto.getCategoryId(), dto.getSlug())) {
            throw new IllegalArgumentException("Subcategory with slug '" + dto.getSlug() + "' already exists in this category");
        }

        Subcategory subcategory = new Subcategory();
        subcategory.setCategory(category);
        subcategory.setName(dto.getName());
        subcategory.setSlug(dto.getSlug());
        subcategory.setDescription(dto.getDescription());
        subcategory.setDisplayOrder(dto.getDisplayOrder());
        subcategory.setIsActive(dto.getIsActive());
        subcategory.setIsAutoCollection(dto.getIsAutoCollection());
        
        if (dto.getAutoCollectionType() != null) {
            subcategory.setAutoCollectionType(
                Subcategory.AutoCollectionType.valueOf(dto.getAutoCollectionType().toUpperCase())
            );
        }
        subcategory.setMaterialFilter(dto.getMaterialFilter());

        Subcategory saved = subcategoryRepository.save(subcategory);
        return mapToDTO(saved);
    }

    @Override
    public SubcategoryDTO updateSubcategory(UUID id, SubcategoryCreateDTO dto) {
        Subcategory subcategory = subcategoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Subcategory not found with id: " + id));

        // Validate category exists if changed
        if (!subcategory.getCategory().getId().equals(dto.getCategoryId())) {
            Category category = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new IllegalArgumentException("Category not found with id: " + dto.getCategoryId()));
            subcategory.setCategory(category);
        }

        // Validate unique slug if changed
        if (!subcategory.getSlug().equals(dto.getSlug()) && 
            subcategoryRepository.existsByCategoryIdAndSlug(dto.getCategoryId(), dto.getSlug())) {
            throw new IllegalArgumentException("Subcategory with slug '" + dto.getSlug() + "' already exists in this category");
        }

        subcategory.setName(dto.getName());
        subcategory.setSlug(dto.getSlug());
        subcategory.setDescription(dto.getDescription());
        subcategory.setDisplayOrder(dto.getDisplayOrder());
        subcategory.setIsActive(dto.getIsActive());
        subcategory.setIsAutoCollection(dto.getIsAutoCollection());
        
        if (dto.getAutoCollectionType() != null) {
            subcategory.setAutoCollectionType(
                Subcategory.AutoCollectionType.valueOf(dto.getAutoCollectionType().toUpperCase())
            );
        } else {
            subcategory.setAutoCollectionType(null);
        }
        subcategory.setMaterialFilter(dto.getMaterialFilter());

        Subcategory updated = subcategoryRepository.save(subcategory);
        return mapToDTO(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public SubcategoryDTO getSubcategoryById(UUID id) {
        Subcategory subcategory = subcategoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Subcategory not found with id: " + id));
        return mapToDTO(subcategory);
    }

    @Override
    @Transactional(readOnly = true)
    public SubcategoryDTO getSubcategoryBySlug(String slug) {
        Subcategory subcategory = subcategoryRepository.findBySlug(slug)
                .orElseThrow(() -> new IllegalArgumentException("Subcategory not found with slug: " + slug));
        return mapToDTO(subcategory);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubcategoryDTO> getAllSubcategories() {
        return subcategoryRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubcategoryDTO> getSubcategoriesByCategory(UUID categoryId) {
        return subcategoryRepository.findByCategoryIdOrderByDisplayOrderAsc(categoryId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubcategoryDTO> getActiveSubcategoriesByCategory(UUID categoryId) {
        return subcategoryRepository.findByCategoryIdAndIsActiveTrueOrderByDisplayOrderAsc(categoryId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteSubcategory(UUID id) {
        if (!subcategoryRepository.existsById(id)) {
            throw new IllegalArgumentException("Subcategory not found with id: " + id);
        }
        subcategoryRepository.deleteById(id);
    }

    @Override
    public void toggleSubcategoryStatus(UUID id) {
        Subcategory subcategory = subcategoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Subcategory not found with id: " + id));
        subcategory.setIsActive(!subcategory.getIsActive());
        subcategoryRepository.save(subcategory);
    }

    private SubcategoryDTO mapToDTO(Subcategory subcategory) {
        SubcategoryDTO dto = new SubcategoryDTO();
        dto.setId(subcategory.getId());
        dto.setCategoryId(subcategory.getCategory().getId());
        dto.setCategoryName(subcategory.getCategory().getName());
        dto.setName(subcategory.getName());
        dto.setSlug(subcategory.getSlug());
        dto.setDescription(subcategory.getDescription());
        dto.setDisplayOrder(subcategory.getDisplayOrder());
        dto.setIsActive(subcategory.getIsActive());
        dto.setIsAutoCollection(subcategory.getIsAutoCollection());
        dto.setAutoCollectionType(subcategory.getAutoCollectionType() != null ? 
                subcategory.getAutoCollectionType().name() : null);
        dto.setMaterialFilter(subcategory.getMaterialFilter());
        dto.setCreatedAt(subcategory.getCreatedAt());
        dto.setUpdatedAt(subcategory.getUpdatedAt());
        return dto;
    }
}
