package com.daena.backend.productCategory.service;

import com.daena.backend.productCategory.DTO.CategoryCreateDTO;
import com.daena.backend.productCategory.DTO.CategoryDTO;

import java.util.List;
import java.util.UUID;

public interface CategoryService {
    
    CategoryDTO createCategory(CategoryCreateDTO categoryCreateDTO);
    
    CategoryDTO updateCategory(UUID id, CategoryCreateDTO categoryCreateDTO);
    
    CategoryDTO getCategoryById(UUID id);
    
    CategoryDTO getCategoryBySlug(String slug);
    
    List<CategoryDTO> getAllCategories();
    
    List<CategoryDTO> getActiveCategories();
    
    void deleteCategory(UUID id);
    
    void toggleCategoryStatus(UUID id);
}
