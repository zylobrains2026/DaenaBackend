package com.daena.backend.productCategory.service;

import com.daena.backend.productCategory.DTO.SubcategoryCreateDTO;
import com.daena.backend.productCategory.DTO.SubcategoryDTO;

import java.util.List;
import java.util.UUID;

public interface SubcategoryService {
    
    SubcategoryDTO createSubcategory(SubcategoryCreateDTO subcategoryCreateDTO);
    
    SubcategoryDTO updateSubcategory(UUID id, SubcategoryCreateDTO subcategoryCreateDTO);
    
    SubcategoryDTO getSubcategoryById(UUID id);
    
    SubcategoryDTO getSubcategoryBySlug(String slug);
    
    List<SubcategoryDTO> getAllSubcategories();
    
    List<SubcategoryDTO> getSubcategoriesByCategory(UUID categoryId);
    
    List<SubcategoryDTO> getActiveSubcategoriesByCategory(UUID categoryId);
    
    void deleteSubcategory(UUID id);
    
    void toggleSubcategoryStatus(UUID id);
}
