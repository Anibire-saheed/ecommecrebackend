package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.request.AddProductImageRequest;
import com.ethica.marketplace.dto.request.ProductRequest;
import com.ethica.marketplace.dto.request.VariantRequest;
import com.ethica.marketplace.dto.response.ProductImageResponse;
import com.ethica.marketplace.dto.response.ProductResponse;
import com.ethica.marketplace.dto.response.VariantResponse;
import com.ethica.marketplace.entity.*;
import com.ethica.marketplace.entity.enums.ApprovalStatus;
import com.ethica.marketplace.entity.enums.ProductStatus;
import com.ethica.marketplace.exception.DuplicateResourceException;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.exception.UnauthorizedException;
import com.ethica.marketplace.repository.*;
import com.ethica.marketplace.service.ProductService;
import com.ethica.marketplace.service.ImageService;
import com.ethica.marketplace.util.HtmlSanitizer;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final InventoryRepository inventoryRepository;
    private final CategoryRepository categoryRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final ProductImageRepository productImageRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartItemRepository cartItemRepository;
    private final ReviewRepository reviewRepository;
    private final HtmlSanitizer htmlSanitizer;
    private final ImageService imageService;

    @Override
    @Transactional
    public ProductResponse createProduct(Long sellerUserId, ProductRequest request) {
        return createProduct(sellerUserId, request, null);
    }

    @Override
    @Transactional
    public ProductResponse createProduct(Long sellerUserId, ProductRequest request, MultipartFile image) {
        SellerProfile seller = getApprovedSeller(sellerUserId);
        Category category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));

        Product product = Product.builder()
                .seller(seller)
                .category(category)
                .name(request.getName())
                .description(htmlSanitizer.stripTags(request.getDescription()))
                .imageUrl(image == null || image.isEmpty() ? null : imageService.upload(image))
                .status(ProductStatus.DRAFT)
                .build();
        product = productRepository.save(product);

        // brand new — no variants/images/reviews yet
        return ProductResponse.fromEntity(product, List.of(), List.of(), null, 0);
    }

    @Override
    @Transactional
    @CacheEvict(value = "productById", key = "#productId")
    public ProductResponse updateProduct(Long sellerUserId, Long productId, ProductRequest request) {
        return updateProduct(sellerUserId, productId, request, null);
    }

    @Override
    @Transactional
    @CacheEvict(value = "productById", key = "#productId")
    public ProductResponse updateProduct(Long sellerUserId, Long productId, ProductRequest request, MultipartFile image) {
        Product product = getOwnedProduct(sellerUserId, productId);
        String previousImageUrl = product.getImageUrl();

        if (request.getCategoryId() != null) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            product.setCategory(category);
        }
        if (request.getName() != null) {
            product.setName(request.getName());
        }
        if (request.getDescription() != null) {
            product.setDescription(htmlSanitizer.stripTags(request.getDescription()));
        }
        if (image != null && !image.isEmpty()) {
            product.setImageUrl(imageService.upload(image));
        }
        productRepository.save(product);
        if (image != null && !image.isEmpty() && previousImageUrl != null) {
            try {
                imageService.delete(previousImageUrl);
            } catch (RuntimeException e) {
                // The product now references the replacement URL; a cleanup failure
                // should not roll back the successful product update.
            }
        }
    
        return getByIdUncached(product.getId());
    }

    @Override
    @Transactional
    @CacheEvict(value = "productById", key = "#productId")
    public void deleteProduct(Long sellerUserId, Long productId) {
        Product product = getOwnedProduct(sellerUserId, productId);

        List<ProductVariant> variants = variantRepository.findByProductId(productId);
        for (ProductVariant variant : variants) {
            if (orderItemRepository.existsByVariantId(variant.getId())) {
                throw new IllegalStateException(
                        "Can't delete a product with order history — set it to DELISTED instead");
            }
        }
        // no order history on any variant — safe to hard-delete. Cart items
        // referencing these variants are just removed from whoever's cart;
        // nobody has paid for them yet.
        for (ProductVariant variant : variants) {
            cartItemRepository.deleteByVariantId(variant.getId());
        }
        productRepository.delete(product); // cascades variants, inventory, images (see migrations)
    }

    @Override
    @Transactional
    @CacheEvict(value = "productById", key = "#productId")
    public ProductResponse addVariant(Long sellerUserId, Long productId, VariantRequest request) {
        Product product = getOwnedProduct(sellerUserId, productId);

        if (variantRepository.findBySku(request.getSku()).isPresent()) {
            throw new DuplicateResourceException("A variant with this SKU already exists");
        }

        ProductVariant variant = ProductVariant.builder()
                .product(product)
                .sku(request.getSku())
                .size(request.getSize())
                .color(request.getColor())
                .price(request.getPrice())
                .build();
        variant = variantRepository.save(variant);

        Inventory inventory = Inventory.builder()
                .variant(variant)
                .quantity(request.getInitialStock())
                .warehouse(request.getWarehouse())
                .build();
        inventoryRepository.save(inventory);

        return getByIdUncached(product.getId());
    }

    @Override
    @Transactional
    @CacheEvict(value = "productById", key = "#productId")
    public ProductResponse updateVariant(Long sellerUserId, Long productId, Long variantId, VariantRequest request) {
        Product product = getOwnedProduct(sellerUserId, productId);
        ProductVariant variant = getOwnedVariant(product, variantId);

        // SKU is intentionally immutable here — it's the stable identifier
        // used across cart/order history; changing it would be confusing
        // for anything that already references it by SKU externally
        if (request.getSize() != null) variant.setSize(request.getSize());
        if (request.getColor() != null) variant.setColor(request.getColor());
        if (request.getPrice() != null) variant.setPrice(request.getPrice());
        variantRepository.save(variant);

        // note: initialStock/warehouse on this request are ignored on update —
        // use adjustStock() for stock changes so they're an explicit, auditable action
        return getByIdUncached(product.getId());
    }

    @Override
    @Transactional
    @CacheEvict(value = "productById", key = "#productId")
    public void deleteVariant(Long sellerUserId, Long productId, Long variantId) {
        Product product = getOwnedProduct(sellerUserId, productId);
        ProductVariant variant = getOwnedVariant(product, variantId);

        if (orderItemRepository.existsByVariantId(variantId)) {
            throw new IllegalStateException(
                    "Can't delete a variant with order history — remove its stock instead");
        }
        cartItemRepository.deleteByVariantId(variantId);
        inventoryRepository.findByVariantId(variantId).ifPresent(inventoryRepository::delete);
        variantRepository.delete(variant);
    }

    @Override
    @Transactional
    @CacheEvict(value = "productById", key = "#productId")
    public ProductResponse adjustStock(Long sellerUserId, Long productId, Long variantId, int delta) {
        Product product = getOwnedProduct(sellerUserId, productId);
        ProductVariant variant = getOwnedVariant(product, variantId);

        Inventory inventory = inventoryRepository.findByVariantId(variant.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Inventory record not found for this variant"));
        int newQuantity = inventory.getQuantity() + delta;
        if (newQuantity < 0) {
            throw new IllegalStateException("That would bring stock below zero (currently " + inventory.getQuantity() + ")");
        }
        inventory.setQuantity(newQuantity);
        inventoryRepository.save(inventory);

        return getByIdUncached(product.getId());
    }

    @Override
    @Transactional
    @CacheEvict(value = "productById", key = "#productId")
    public ProductResponse addImage(Long sellerUserId, Long productId, AddProductImageRequest request) {
        Product product = getOwnedProduct(sellerUserId, productId);

        ProductImage image = ProductImage.builder()
                .product(product)
                .imageUrl(request.getImageUrl())
                .sortOrder(request.getSortOrder())
                .build();
        productImageRepository.save(image);

        return getByIdUncached(product.getId());
    }

    @Override
    @Transactional
    @CacheEvict(value = "productById", key = "#productId")
    public void deleteImage(Long sellerUserId, Long productId, Long imageId) {
        Product product = getOwnedProduct(sellerUserId, productId);
        ProductImage image = productImageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found"));
        if (!image.getProduct().getId().equals(product.getId())) {
            throw new UnauthorizedException("This image does not belong to this product");
        }
        productImageRepository.delete(image);
    }

    @Override
    @Transactional
    @CacheEvict(value = "productById", key = "#productId")
    public ProductResponse publish(Long sellerUserId, Long productId) {
        Product product = getOwnedProduct(sellerUserId, productId);
        if (variantRepository.findByProductId(productId).isEmpty()) {
            throw new IllegalStateException("Add at least one variant before publishing");
        }
        product.setStatus(ProductStatus.ACTIVE);
        productRepository.save(product);
        return getByIdUncached(productId);
    }

    // Explicit readOnly transaction boundaries below (getById, search,
    // searchForStaff, getMyProducts) rather than relying on Spring Boot's
    // "Open Session In View" default to keep lazy associations (variant ->
    // product, product -> category/seller) accessible after the repository
    // call returns. OSIV happens to paper over that even without this
    // annotation — but it's a known scaling anti-pattern in its own right
    // (holds a DB connection for the whole request, not just the query),
    // and this codebase doesn't disable it (spring.jpa.open-in-view isn't
    // set, so it's on by default). Explicit @Transactional here is correct
    // either way and doesn't depend on that default — see the README's
    // scaling section for the honest note on OSIV itself not being disabled
    // project-wide, which would be a larger, separate change.
    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "productById", key = "#productId")
    public ProductResponse getById(Long productId) {
        return getByIdUncached(productId);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> search(String name, Long categoryId, BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        Page<Product> page = productRepository.search(ProductStatus.ACTIVE, categoryId, blankToNull(name), minPrice, maxPrice, pageable);
        return page.isEmpty() ? Page.empty(pageable)
                : new PageImpl<>(toResponseBatch(page.getContent()), pageable, page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> searchStoreProducts(Long storeId, Pageable pageable) {
        SellerProfile store = sellerProfileRepository.findById(storeId)
                .filter(seller -> seller.getApprovalStatus() == com.ethica.marketplace.entity.enums.ApprovalStatus.APPROVED)
                .orElseThrow(() -> new ResourceNotFoundException("Store not found"));
        Page<Product> page = productRepository.findBySellerIdAndStatus(store.getId(), ProductStatus.ACTIVE, pageable);
        return page.isEmpty() ? Page.empty(pageable)
                : new PageImpl<>(toResponseBatch(page.getContent()), pageable, page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> searchForStaff(String name, Long categoryId, BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        Page<Product> page = productRepository.search(null, categoryId, blankToNull(name), minPrice, maxPrice, pageable);
        return page.isEmpty() ? Page.empty(pageable)
                : new PageImpl<>(toResponseBatch(page.getContent()), pageable, page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getMyProducts(Long sellerUserId) {
        SellerProfile seller = sellerProfileRepository.findByUserId(sellerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("No seller profile found"));
        return toResponseBatch(productRepository.findBySellerId(seller.getId()));
    }

    // ---------- helpers ----------

    // Internal entry point used by every write path above to return the
    // fresh response without going through the @Cacheable proxy (calling
    // getById(...) from within the same class bypasses Spring's caching
    // proxy entirely, which would serve a stale cached copy instead of the
    // value just written).
    private ProductResponse getByIdUncached(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        return toResponse(product);
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }

    // Used for single-product lookups (getById) — fine to do one-query-per-
    // related-entity here since it's exactly one product, and getById is
    // cached on top of that anyway (see @Cacheable on getById).
    private ProductResponse toResponse(Product product) {
        List<VariantResponse> variants = variantRepository.findByProductId(product.getId()).stream()
                .map(v -> {
                    int stock = inventoryRepository.findByVariantId(v.getId())
                            .map(Inventory::getQuantity)
                            .orElse(0);
                    return VariantResponse.fromEntity(v, stock);
                })
                .toList();
        List<ProductImageResponse> images = productImageRepository.findByProductIdOrderBySortOrderAsc(product.getId())
                .stream()
                .map(ProductImageResponse::fromEntity)
                .toList();
        Double averageRating = reviewRepository.findAverageRatingByProductId(product.getId());
        long reviewCount = reviewRepository.countByProductId(product.getId());
        return ProductResponse.fromEntity(product, variants, images, averageRating, reviewCount);
    }

    // Used for LIST endpoints (search/searchForStaff/getMyProducts) — the
    // method above, called once per product, used to fire roughly 4-6
    // queries PER PRODUCT (one of them, inventory, was actually once PER
    // VARIANT). For a page of 20 products with ~3 variants each, that was
    // around 140 queries for a single listing request. This does the same
    // assembly with 4 queries total for the WHOLE page, regardless of how
    // many products or variants are in it.
    private List<ProductResponse> toResponseBatch(List<Product> products) {
        if (products.isEmpty()) {
            return List.of();
        }
        List<Long> productIds = products.stream().map(Product::getId).toList();

        // one query: every variant for every product in this batch
        List<ProductVariant> allVariants = variantRepository.findByProductIdIn(productIds);
        Map<Long, List<ProductVariant>> variantsByProduct = allVariants.stream()
                .collect(Collectors.groupingBy(v -> v.getProduct().getId()));

        // one query: every variant's stock in this batch, keyed by variant id
        List<Long> variantIds = allVariants.stream().map(ProductVariant::getId).toList();
        Map<Long, Integer> stockByVariant = variantIds.isEmpty() ? Map.of()
                : inventoryRepository.findByVariantIdIn(variantIds).stream()
                        .collect(Collectors.toMap(inv -> inv.getVariant().getId(), Inventory::getQuantity));

        // one query: every image for every product in this batch
        Map<Long, List<ProductImageResponse>> imagesByProduct = productImageRepository
                .findByProductIdInOrderBySortOrderAsc(productIds).stream()
                .collect(Collectors.groupingBy(
                        img -> img.getProduct().getId(),
                        Collectors.mapping(ProductImageResponse::fromEntity, Collectors.toList())));

        // one query: average rating + review count for every product in this batch
        Map<Long, Double> avgRatingByProduct = new HashMap<>();
        Map<Long, Long> reviewCountByProduct = new HashMap<>();
        for (Object[] row : reviewRepository.findRatingStatsByProductIdIn(productIds)) {
            Long productId = (Long) row[0];
            avgRatingByProduct.put(productId, (Double) row[1]);
            reviewCountByProduct.put(productId, (Long) row[2]);
        }

        return products.stream().map(product -> {
            List<VariantResponse> variants = variantsByProduct.getOrDefault(product.getId(), List.of()).stream()
                    .map(v -> VariantResponse.fromEntity(v, stockByVariant.getOrDefault(v.getId(), 0)))
                    .toList();
            List<ProductImageResponse> images = imagesByProduct.getOrDefault(product.getId(), List.of());
            Double avgRating = avgRatingByProduct.get(product.getId());
            long reviewCount = reviewCountByProduct.getOrDefault(product.getId(), 0L);
            return ProductResponse.fromEntity(product, variants, images, avgRating, reviewCount);
        }).toList();
    }

    private SellerProfile getApprovedSeller(Long userId) {
        SellerProfile seller = sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No seller profile found — apply first"));
        if (seller.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new UnauthorizedException("Your seller application is not approved yet");
        }
        return seller;
    }

    private Product getOwnedProduct(Long sellerUserId, Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
        if (!product.getSeller().getUser().getId().equals(sellerUserId)) {
            throw new UnauthorizedException("This product does not belong to you");
        }
        return product;
    }

    private ProductVariant getOwnedVariant(Product product, Long variantId) {
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new ResourceNotFoundException("Variant not found"));
        if (!variant.getProduct().getId().equals(product.getId())) {
            throw new UnauthorizedException("This variant does not belong to this product");
        }
        return variant;
    }
}
