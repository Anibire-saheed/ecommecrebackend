package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.AddProductImageRequest;
import com.ethica.marketplace.dto.request.ProductRequest;
import com.ethica.marketplace.dto.request.StockAdjustmentRequest;
import com.ethica.marketplace.dto.request.VariantRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.PageResponse;
import com.ethica.marketplace.dto.response.ProductResponse;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

@RestController
@RequiredArgsConstructor
@Tag(name = "Products", description = "Browse/search products (public) and manage them (seller).")
public class ProductController {

    private final ProductService productService;

    // Shorter than the category cache (products change more often — stock,
    // price, new listings) but still enough to absorb repeat requests from
    // someone paging through or refreshing a listing.
    private static final CacheControl BROWSE_CACHE = CacheControl.maxAge(30, TimeUnit.SECONDS).cachePublic();

    // ---- public catalog browsing (no auth) ----
    // All filters optional: ?name=shoe&categoryId=3&minPrice=1000&maxPrice=50000&page=0&size=20

    @GetMapping("/api/products")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> browseProducts(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            Pageable pageable) {
        var page = productService.search(name, categoryId, minPrice, maxPrice, pageable);
        return ResponseEntity.ok().cacheControl(BROWSE_CACHE)
                .body(ApiResponse.success("OK", PageResponse.from(page, Function.identity())));
    }

    @GetMapping("/api/products/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductDetails(@PathVariable Long id) {
        return ResponseEntity.ok().cacheControl(BROWSE_CACHE)
                .body(ApiResponse.success("OK", productService.getById(id)));
    }

    // kept for convenience/backward compatibility — same as /api/products?categoryId=
    @GetMapping("/api/products/category/{categoryId}")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> browseProductsByCategory(
            @PathVariable Long categoryId, Pageable pageable) {
        var page = productService.search(null, categoryId, null, null, pageable);
        return ResponseEntity.ok().cacheControl(BROWSE_CACHE)
                .body(ApiResponse.success("OK", PageResponse.from(page, Function.identity())));
    }

    // ---- seller-only management (under /api/seller/** — SELLER or ADMIN role required) ----

    @PostMapping(value = "/api/seller/products", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> createProductListing(@Valid @RequestBody ProductRequest request) {
        ProductResponse product = productService.createProduct(SecurityUtil.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Product created as draft", product));
    }

    @PostMapping(value = "/api/seller/products", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> createProductListingWithImage(
            @Valid @RequestPart("product") ProductRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        ProductResponse product = productService.createProduct(SecurityUtil.currentUserId(), request, image);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Product created as draft", product));
    }

    // no @Valid here on purpose — this is a partial update (any field may be
    // omitted); ProductRequest's @NotBlank/@NotNull constraints only apply
    // to the create endpoint above
    @PatchMapping(value = "/api/seller/products/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> updateProductListing(
            @PathVariable Long id, @RequestBody ProductRequest request) {
        ProductResponse product = productService.updateProduct(SecurityUtil.currentUserId(), id, request);
        return ResponseEntity.ok(ApiResponse.success("Product updated", product));
    }

    @PatchMapping(value = "/api/seller/products/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProductResponse>> updateProductListingWithImage(
            @PathVariable Long id,
            @RequestPart("product") ProductRequest request,
            @RequestPart(value = "image", required = false) MultipartFile image) {
        ProductResponse product = productService.updateProduct(SecurityUtil.currentUserId(), id, request, image);
        return ResponseEntity.ok(ApiResponse.success("Product updated", product));
    }

    // blocked with a clear message if any variant has order history — delist
    // it (publish is a one-way ACTIVE flip currently; see README) instead
    @DeleteMapping("/api/seller/products/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteProductListing(@PathVariable Long id) {
        productService.deleteProduct(SecurityUtil.currentUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Product deleted"));
    }

    @PostMapping("/api/seller/products/{id}/variants")
    public ResponseEntity<ApiResponse<ProductResponse>> addProductVariant(
            @PathVariable Long id, @Valid @RequestBody VariantRequest request) {
        ProductResponse product = productService.addVariant(SecurityUtil.currentUserId(), id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Variant added", product));
    }

    // no @Valid — partial update; SKU is immutable (ignored if sent) and
    // initialStock/warehouse are ignored too — use the /stock endpoint below
    @PatchMapping("/api/seller/products/{id}/variants/{variantId}")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProductVariant(
            @PathVariable Long id, @PathVariable Long variantId, @RequestBody VariantRequest request) {
        ProductResponse product = productService.updateVariant(SecurityUtil.currentUserId(), id, variantId, request);
        return ResponseEntity.ok(ApiResponse.success("Variant updated", product));
    }

    // blocked with a clear message if this variant has order history
    @DeleteMapping("/api/seller/products/{id}/variants/{variantId}")
    public ResponseEntity<ApiResponse<Void>> deleteProductVariant(@PathVariable Long id, @PathVariable Long variantId) {
        productService.deleteVariant(SecurityUtil.currentUserId(), id, variantId);
        return ResponseEntity.ok(ApiResponse.success("Variant deleted"));
    }

    @PatchMapping("/api/seller/products/{id}/variants/{variantId}/stock")
    public ResponseEntity<ApiResponse<ProductResponse>> adjustProductVariantStock(
            @PathVariable Long id, @PathVariable Long variantId, @Valid @RequestBody StockAdjustmentRequest request) {
        ProductResponse product = productService.adjustStock(SecurityUtil.currentUserId(), id, variantId, request.getDelta());
        return ResponseEntity.ok(ApiResponse.success("Stock updated", product));
    }

    @PostMapping("/api/seller/products/{id}/images")
    public ResponseEntity<ApiResponse<ProductResponse>> addProductImage(
            @PathVariable Long id, @Valid @RequestBody AddProductImageRequest request) {
        ProductResponse product = productService.addImage(SecurityUtil.currentUserId(), id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Image added", product));
    }

    @DeleteMapping("/api/seller/products/{id}/images/{imageId}")
    public ResponseEntity<ApiResponse<Void>> deleteProductImage(@PathVariable Long id, @PathVariable Long imageId) {
        productService.deleteImage(SecurityUtil.currentUserId(), id, imageId);
        return ResponseEntity.ok(ApiResponse.success("Image removed"));
    }

    @PostMapping("/api/seller/products/{id}/publish")
    public ResponseEntity<ApiResponse<ProductResponse>> publishProductListing(@PathVariable Long id) {
        ProductResponse product = productService.publish(SecurityUtil.currentUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Product published", product));
    }

    @GetMapping("/api/seller/products/mine")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> myProducts() {
        return ResponseEntity.ok(ApiResponse.success("OK", productService.getMyProducts(SecurityUtil.currentUserId())));
    }
}
