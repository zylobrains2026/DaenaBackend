package com.daena.backend.productCategory.service;

import com.daena.backend.productCategory.DTO.ProductCreateDTO;
import com.daena.backend.productCategory.DTO.ProductDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ProductService {
    
    ProductDTO createProduct(ProductCreateDTO productCreateDTO);
    
    ProductDTO updateProduct(UUID id, ProductCreateDTO productCreateDTO);
    
    ProductDTO getProductById(UUID id);
    
    ProductDTO getProductBySlug(String slug);
    
    Page<ProductDTO> getAllProducts(Pageable pageable);
    
    Page<ProductDTO> getProductsBySubcategory(UUID subcategoryId, Pageable pageable);
    
    Page<ProductDTO> getProductsByCategory(UUID categoryId, Pageable pageable);
    
    Page<ProductDTO> getFeaturedProducts(Pageable pageable);
    
    Page<ProductDTO> getBestSellerProducts(Pageable pageable);
    
    Page<ProductDTO> getNewArrivals(Pageable pageable);

    Page<ProductDTO> searchProducts(String query, Pageable pageable);
    
    void deleteProduct(UUID id);
    
    void toggleProductStatus(UUID id);
}
