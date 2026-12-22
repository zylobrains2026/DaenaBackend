package com.daena.backend.productCategory.serviceImpl;

import com.daena.backend.exception.ResourceNotFoundException;
import com.daena.backend.productCategory.DTO.ProductCreateDTO;
import com.daena.backend.productCategory.DTO.ProductDTO;
import com.daena.backend.productCategory.model.Category;
import com.daena.backend.productCategory.model.Product;
import com.daena.backend.productCategory.model.Subcategory;
import com.daena.backend.productCategory.repository.CategoryRepository;
import com.daena.backend.productCategory.repository.ProductRepository;
import com.daena.backend.productCategory.repository.SubcategoryRepository;
import com.daena.backend.productCategory.service.ProductService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProductServiceImpl implements ProductService {

    @Autowired
    public ProductServiceImpl(ProductRepository productRepository,
                              SubcategoryRepository subcategoryRepository,
                              CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.subcategoryRepository = subcategoryRepository;
        this.categoryRepository = categoryRepository;
    }

    private ProductRepository productRepository;
    private SubcategoryRepository subcategoryRepository;
    private CategoryRepository categoryRepository;

    @Override
    public ProductDTO createProduct(ProductCreateDTO dto) {
        // Resolve taxonomy: subcategory, else category, else none
        Subcategory subcategory = null;
        Category category = null;

        if (dto.getSubcategoryId() != null) {
            subcategory = subcategoryRepository.findById(dto.getSubcategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Subcategory not found with id: " + dto.getSubcategoryId()));
            category = subcategory.getCategory();
        } else if (dto.getCategoryId() != null) {
            category = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + dto.getCategoryId()));
        } else {
            throw new IllegalArgumentException("Either subcategoryId or categoryId must be provided");
        }

        // Validate unique slug
        if (productRepository.existsBySlug(dto.getSlug())) {
            throw new IllegalArgumentException("Product with slug '" + dto.getSlug() + "' already exists");
        }

        Product product = new Product();
        product.setName(dto.getName());
        product.setSlug(dto.getSlug());
        product.setDescription(dto.getDescription());
        product.setSubcategory(subcategory);
        product.setCategory(category);
        product.setBasePrice(dto.getBasePrice());
        product.setMaterial(dto.getMaterial());
        product.setCareInstructions(dto.getCareInstructions());
        product.setFitNotes(dto.getFitNotes());
        product.setWeightGrams(dto.getWeightGrams());
        product.setMetaTitle(dto.getMetaTitle());
        product.setMetaDescription(dto.getMetaDescription());
        product.setIsActive(dto.getIsActive());
        product.setIsFeatured(dto.getIsFeatured());
        product.setIsBestSeller(dto.getIsBestSeller());
        
        if (dto.getEarlyAccessTier() != null) {
            product.setEarlyAccessTier(Product.EarlyAccessTier.valueOf(dto.getEarlyAccessTier().toUpperCase()));
        }
        product.setEarlyAccessStartDate(dto.getEarlyAccessStartDate());
        product.setEarlyAccessEndDate(dto.getEarlyAccessEndDate());
        product.setIsVipExclusive(dto.getIsVipExclusive());
        product.setHasReservedInventory(dto.getHasReservedInventory());
        product.setReservedQuantity(dto.getReservedQuantity());
        product.setPublicQuantity(dto.getPublicQuantity());

        Product saved = productRepository.save(product);
        return mapToDTO(saved);
    }

    @Override
    public ProductDTO updateProduct(UUID id, ProductCreateDTO dto) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        // Resolve taxonomy (subcategory or category), null-safe for legacy rows
        Subcategory newSub = null;
        Category newCat = null;
        if (dto.getSubcategoryId() != null) {
            newSub = subcategoryRepository.findById(dto.getSubcategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Subcategory not found with id: " + dto.getSubcategoryId()));
            newCat = newSub.getCategory();
        } else if (dto.getCategoryId() != null) {
            newCat = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + dto.getCategoryId()));
        }
        product.setSubcategory(newSub);
        product.setCategory(newCat);

        // Validate unique slug if changed
        if (!product.getSlug().equals(dto.getSlug()) && productRepository.existsBySlug(dto.getSlug())) {
            throw new IllegalArgumentException("Product with slug '" + dto.getSlug() + "' already exists");
        }

        product.setName(dto.getName());
        product.setSlug(dto.getSlug());
        product.setDescription(dto.getDescription());
        product.setBasePrice(dto.getBasePrice());
        product.setMaterial(dto.getMaterial());
        product.setCareInstructions(dto.getCareInstructions());
        product.setFitNotes(dto.getFitNotes());
        product.setWeightGrams(dto.getWeightGrams());
        product.setMetaTitle(dto.getMetaTitle());
        product.setMetaDescription(dto.getMetaDescription());
        product.setIsActive(dto.getIsActive());
        product.setIsFeatured(dto.getIsFeatured());
        product.setIsBestSeller(dto.getIsBestSeller());
        
        if (dto.getEarlyAccessTier() != null) {
            product.setEarlyAccessTier(Product.EarlyAccessTier.valueOf(dto.getEarlyAccessTier().toUpperCase()));
        }
        product.setEarlyAccessStartDate(dto.getEarlyAccessStartDate());
        product.setEarlyAccessEndDate(dto.getEarlyAccessEndDate());
        product.setIsVipExclusive(dto.getIsVipExclusive());
        product.setHasReservedInventory(dto.getHasReservedInventory());
        product.setReservedQuantity(dto.getReservedQuantity());
        product.setPublicQuantity(dto.getPublicQuantity());

        Product updated = productRepository.save(product);
        return mapToDTO(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDTO getProductById(UUID id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        return mapToDTO(product);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDTO getProductBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with slug: " + slug));
        return mapToDTO(product);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> getAllProducts(Pageable pageable) {
        return productRepository.findByIsActiveTrueOrderByCreatedAtDesc(pageable)
                .map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> getProductsBySubcategory(UUID subcategoryId, Pageable pageable) {
        return productRepository.findBySubcategoryIdAndIsActiveTrue(subcategoryId, pageable)
                .map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> getProductsByCategory(UUID categoryId, Pageable pageable) {
        return productRepository.findByCategoryIdAndIsActiveTrue(categoryId, pageable)
                .map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> getFeaturedProducts(Pageable pageable) {
        return productRepository.findByIsFeaturedTrueAndIsActiveTrue(pageable)
                .map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> getBestSellerProducts(Pageable pageable) {
        return productRepository.findByIsBestSellerTrueAndIsActiveTrue(pageable)
                .map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> getNewArrivals(Pageable pageable) {
        return productRepository.findNewArrivalsPageable(pageable)
                .map(this::mapToDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> searchProducts(String query, Pageable pageable) {
        return productRepository.searchProducts(query, pageable)
                .map(this::mapToDTO);
    }

    @Override
    public void deleteProduct(UUID id) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Product not found with id: " + id);
        }
        productRepository.deleteById(id);
    }

    @Override
    public void toggleProductStatus(UUID id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
        product.setIsActive(!product.getIsActive());
        productRepository.save(product);
    }

    private ProductDTO mapToDTO(Product product) {
        ProductDTO dto = new ProductDTO();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setSlug(product.getSlug());
        dto.setDescription(product.getDescription());
        Subcategory sub = product.getSubcategory();
        Category cat = product.getCategory() != null ? product.getCategory()
                : (sub != null ? sub.getCategory() : null);
        dto.setSubcategoryId(sub != null ? sub.getId() : null);
        dto.setSubcategoryName(sub != null ? sub.getName() : null);
        dto.setCategoryId(cat != null ? cat.getId() : null);
        dto.setCategoryName(cat != null ? cat.getName() : null);
        dto.setBasePrice(product.getBasePrice());
        dto.setMaterial(product.getMaterial());
        dto.setCareInstructions(product.getCareInstructions());
        dto.setFitNotes(product.getFitNotes());
        dto.setWeightGrams(product.getWeightGrams());
        dto.setMetaTitle(product.getMetaTitle());
        dto.setMetaDescription(product.getMetaDescription());
        dto.setIsActive(product.getIsActive());
        dto.setIsFeatured(product.getIsFeatured());
        dto.setIsBestSeller(product.getIsBestSeller());
        dto.setEarlyAccessTier(product.getEarlyAccessTier() != null ? 
                product.getEarlyAccessTier().name() : null);
        dto.setEarlyAccessStartDate(product.getEarlyAccessStartDate());
        dto.setEarlyAccessEndDate(product.getEarlyAccessEndDate());
        dto.setIsVipExclusive(product.getIsVipExclusive());
        dto.setHasReservedInventory(product.getHasReservedInventory());
        dto.setReservedQuantity(product.getReservedQuantity());
        dto.setPublicQuantity(product.getPublicQuantity());
        dto.setCreatedAt(product.getCreatedAt());
        dto.setUpdatedAt(product.getUpdatedAt());
        
        // Map variants and images if needed
        dto.setVariants(product.getVariants().stream()
                .map(this::mapVariantToDTO)
                .collect(Collectors.toList()));
        dto.setImages(product.getImages().stream()
                .map(this::mapImageToDTO)
                .collect(Collectors.toList()));
        
        return dto;
    }

    private com.daena.backend.productCategory.DTO.ProductVariantDTO mapVariantToDTO(com.daena.backend.productCategory.model.ProductVariant variant) {
        com.daena.backend.productCategory.DTO.ProductVariantDTO dto = new com.daena.backend.productCategory.DTO.ProductVariantDTO();
        dto.setId(variant.getId());
        dto.setProductId(variant.getProduct().getId());
        dto.setSize(variant.getSize());
        dto.setColor(variant.getColor());
        dto.setColorHex(variant.getColorHex());
        dto.setStockQuantity(variant.getStockQuantity());
        dto.setIsAvailable(variant.getIsAvailable());
        dto.setWeightGrams(variant.getWeightGrams());
        dto.setSku(variant.getSku());
        dto.setCreatedAt(variant.getCreatedAt());
        dto.setUpdatedAt(variant.getUpdatedAt());
        return dto;
    }

    private com.daena.backend.productCategory.DTO.ProductImageDTO mapImageToDTO(com.daena.backend.productCategory.model.ProductImage image) {
        com.daena.backend.productCategory.DTO.ProductImageDTO dto = new com.daena.backend.productCategory.DTO.ProductImageDTO();
        dto.setId(image.getId());
        dto.setProductId(image.getProduct().getId());
        dto.setUrl(image.getUrl());
        dto.setAltText(image.getAltText());
        dto.setColorName(image.getColorName());
        dto.setDisplayOrder(image.getDisplayOrder());
        dto.setIsPrimary(image.getIsPrimary());
        dto.setCreatedAt(image.getCreatedAt());
        return dto;
    }
}
