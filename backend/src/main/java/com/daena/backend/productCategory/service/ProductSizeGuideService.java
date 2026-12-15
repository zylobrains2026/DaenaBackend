package com.daena.backend.productCategory.service;

import com.daena.backend.dto.ProductSizeGuideDTO;
import com.daena.backend.dto.UpsertProductSizeGuideRequest;

import java.util.UUID;

public interface ProductSizeGuideService {

    ProductSizeGuideDTO getProductSizeGuide(UUID productId);

    ProductSizeGuideDTO upsertProductSizeGuide(UUID productId, UpsertProductSizeGuideRequest request);

    void disableProductSizeGuide(UUID productId);

    void deleteProductSizeGuide(UUID productId);
}
