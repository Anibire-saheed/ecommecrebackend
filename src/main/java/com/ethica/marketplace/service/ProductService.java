package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.request.AddProductImageRequest;
import com.ethica.marketplace.dto.request.ProductRequest;
import com.ethica.marketplace.dto.request.VariantRequest;
import com.ethica.marketplace.dto.response.ProductResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

public interface ProductService {
    ProductResponse createProduct(Long sellerUserId, ProductRequest request);
    ProductResponse createProduct(Long sellerUserId, ProductRequest request, MultipartFile image);
    ProductResponse updateProduct(Long sellerUserId, Long productId, ProductRequest request);
    ProductResponse updateProduct(Long sellerUserId, Long productId, ProductRequest request, MultipartFile image);
    void deleteProduct(Long sellerUserId, Long productId);

    ProductResponse addVariant(Long sellerUserId, Long productId, VariantRequest request);
    ProductResponse updateVariant(Long sellerUserId, Long productId, Long variantId, VariantRequest request);
    void deleteVariant(Long sellerUserId, Long productId, Long variantId);
    // positive delta adds stock, negative removes it (e.g. a manual correction)
    ProductResponse adjustStock(Long sellerUserId, Long productId, Long variantId, int delta);

    ProductResponse addImage(Long sellerUserId, Long productId, AddProductImageRequest request);
    void deleteImage(Long sellerUserId, Long productId, Long imageId);

    ProductResponse publish(Long sellerUserId, Long productId);
    ProductResponse getById(Long productId);

    // public catalog browsing — ACTIVE products only. Every filter is optional.
    Page<ProductResponse> search(String name, Long categoryId, BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable);

    Page<ProductResponse> searchStoreProducts(Long storeId, Pageable pageable);

    // same filters, but every status — for staff/admin monitoring
    Page<ProductResponse> searchForStaff(String name, Long categoryId, BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable);

    List<ProductResponse> getMyProducts(Long sellerUserId);
}
