package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.PageResponse;
import com.ethica.marketplace.dto.response.ProductResponse;
import com.ethica.marketplace.dto.response.StoreResponse;
import com.ethica.marketplace.entity.enums.ApprovalStatus;
import com.ethica.marketplace.entity.enums.ProductStatus;
import com.ethica.marketplace.entity.enums.StoreType;
import com.ethica.marketplace.repository.SellerProfileRepository;
import com.ethica.marketplace.service.ProductService;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

@RestController
@RequiredArgsConstructor
@Validated
public class StoreDiscoveryController {

    private final SellerProfileRepository sellerProfileRepository;
    private final ProductService productService;

    @GetMapping("/api/stores")
    public ResponseEntity<ApiResponse<PageResponse<StoreResponse>>> findStores(
            @RequestParam(required = false) StoreType type,
            @RequestParam(required = false) String name,
            Pageable pageable) {
        var stores = sellerProfileRepository.findDiscoverableStores(
                ApprovalStatus.APPROVED, ProductStatus.ACTIVE, type,
                name == null || name.isBlank() ? null : name.trim(), pageable);
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(stores, StoreResponse::fromEntity)));
    }

    @GetMapping("/api/stores/nearby")
    public ResponseEntity<ApiResponse<PageResponse<StoreResponse>>> findNearbyStores(
            @RequestParam @DecimalMin(value = "-90.0") @DecimalMax(value = "90.0") BigDecimal latitude,
            @RequestParam @DecimalMin(value = "-180.0") @DecimalMax(value = "180.0") BigDecimal longitude,
            @RequestParam(defaultValue = "10") @DecimalMin(value = "0.1") @DecimalMax(value = "100.0") BigDecimal radiusKm,
            @RequestParam(required = false) StoreType type,
            Pageable pageable) {
        var stores = sellerProfileRepository.findNearbyStores(
                latitude, longitude, radiusKm.doubleValue(), type == null ? null : type.name(),
                PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()));
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(stores, StoreResponse::fromNearbyProjection)));
    }

    @GetMapping("/api/stores/{storeId}/products")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> listStoreProducts(
            @PathVariable Long storeId, Pageable pageable) {
        var products = productService.searchStoreProducts(storeId, pageable);
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(products, java.util.function.Function.identity())));
    }
}
