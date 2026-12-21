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

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class ProductServiceImpl implements ProductService {

    @Autowired
    public ProductServiceImpl(ProductRepository productRepository, SubcategoryRepository subcategoryRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.subcategoryRepository = subcategoryRepository;
        this.categoryRepository = categoryRepository;
    }

    private ProductRepository productRepository;
    private SubcategoryRepository subcategoryRepository;
    private CategoryRepository categoryRepository;

    /**
     * Resolves a subcategoryId that could be:
     *  - null → returns null (product has no category)
     *  - a valid Subcategory ID → returns that Subcategory
     *  - a valid Category ID → returns the first subcategory of that category,
     *    or null if the category has no subcategories yet
     */
    private Subcategory resolveSubcategory(UUID id) {
        if (id == null) return null;
        // Try subcategory first
        Optional<Subcategory> sub = subcategoryRepository.findById(id);
        if (sub.isPresent()) return sub.get();
        // Try as category ID → pick first subcategory
        Optional<Category> cat = categoryRepository.findById(id);
        if (cat.isPresent()) {
            return cat.get().getSubcategories().stream().findFirst().orElse(null);
        }
        return null;
    }

    @Override
    public ProductDTO createProduct(ProductCreateDTO dto) {
        // Resolve subcategory — accepts null, subcategory ID, or category ID
        Subcategory subcategory = resolveSubcategory(dto.getSubcategoryId());

        // Validate unique slug
        if (productRepository.existsBySlug(dto.getSlug())) {
            throw new IllegalArgumentException("Product with slug '" + dto.getSlug() + "' already exists");
        }

        Product product = new Product();
        product.setName(dto.getName());
        product.setSlug(dto.getSlug());
        product.setDescription(dto.getDescription());
        product.setSubcategory(subcategory);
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

        // Update subcategory — accepts null, subcategory ID, or category ID
        UUID incomingId = dto.getSubcategoryId();
        UUID currentId = product.getSubcategory() != null ? product.getSubcategory().getId() : null;
        if (incomingId == null || !incomingId.equals(currentId)) {
            product.setSubcategory(resolveSubcategory(incomingId));
        }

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
        dto.setSubcategoryId(product.getSubcategory() != null ? product.getSubcategory().getId() : null);
        dto.setSubcategoryName(product.getSubcategory() != null ? product.getSubcategory().getName() : null);
        dto.setCategoryName(product.getSubcategory() != null && product.getSubcategory().getCategory() != null
                ? product.getSubcategory().getCategory().getName() : null);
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
