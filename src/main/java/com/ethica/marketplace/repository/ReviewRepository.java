package com.ethica.marketplace.repository;

import com.ethica.marketplace.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByProductId(Long productId);
    Page<Review> findByProductId(Long productId, Pageable pageable);

    // Backs the star rating shown on product cards/detail pages — a real
    // storefront frontend needs this on every listing, not just the detail
    // page, so it has to be cheap (one aggregate query, not fetching every
    // review per product). Null when a product has no reviews yet.
    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.product.id = :productId")
    Double findAverageRatingByProductId(@Param("productId") Long productId);

    long countByProductId(Long productId);

    // Batch version for list endpoints — one GROUP BY query for a whole
    // page's ratings instead of 2 queries per product. Each row is
    // [productId, averageRating, reviewCount] — see
    // ProductServiceImpl.toResponseBatch for how it's consumed.
    @Query("SELECT r.product.id, AVG(r.rating), COUNT(r) FROM Review r WHERE r.product.id IN :productIds GROUP BY r.product.id")
    List<Object[]> findRatingStatsByProductIdIn(@Param("productIds") List<Long> productIds);
}
