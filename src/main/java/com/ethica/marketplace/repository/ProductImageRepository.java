package com.ethica.marketplace.repository;

import com.ethica.marketplace.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {
    List<ProductImage> findByProductIdOrderBySortOrderAsc(Long productId);

    // Batch version for list endpoints — see ProductServiceImpl.toResponseBatch
    List<ProductImage> findByProductIdInOrderBySortOrderAsc(List<Long> productIds);
}
