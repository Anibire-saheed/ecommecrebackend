package com.ethica.marketplace.repository;

import com.ethica.marketplace.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {
    List<ProductVariant> findByProductId(Long productId);
    Optional<ProductVariant> findBySku(String sku);
    // "From ₦X" price shown on a wishlist/product card — the cheapest variant
    Optional<ProductVariant> findFirstByProductIdOrderByPriceAsc(Long productId);

    // Batch version for list endpoints — see ProductServiceImpl.toResponseBatch
    List<ProductVariant> findByProductIdIn(List<Long> productIds);
}
