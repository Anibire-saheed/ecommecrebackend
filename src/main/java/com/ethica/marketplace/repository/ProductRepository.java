package com.ethica.marketplace.repository;

import com.ethica.marketplace.entity.Product;
import com.ethica.marketplace.entity.enums.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findBySellerId(Long sellerId);
    List<Product> findByCategoryId(Long categoryId);
    Page<Product> findBySellerIdAndStatus(Long sellerId, ProductStatus status, Pageable pageable);

    // Backs GET /api/products — every filter is optional (pass null to skip
    // it). Price filtering matches if ANY variant of the product falls in
    // range, which is why it's a join+DISTINCT rather than a plain column
    // filter (Product itself has no single "price").
    @Query(value = "SELECT DISTINCT p FROM Product p LEFT JOIN p.variants v WHERE "
            + "(:status IS NULL OR p.status = :status) AND "
            + "(:categoryId IS NULL OR p.category.id = :categoryId) AND "
            + "(:name IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND "
            + "(:minPrice IS NULL OR v.price >= :minPrice) AND "
            + "(:maxPrice IS NULL OR v.price <= :maxPrice)",
            countQuery = "SELECT COUNT(DISTINCT p) FROM Product p LEFT JOIN p.variants v WHERE "
            + "(:status IS NULL OR p.status = :status) AND "
            + "(:categoryId IS NULL OR p.category.id = :categoryId) AND "
            + "(:name IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND "
            + "(:minPrice IS NULL OR v.price >= :minPrice) AND "
            + "(:maxPrice IS NULL OR v.price <= :maxPrice)")
    Page<Product> search(
            @Param("status") ProductStatus status,
            @Param("categoryId") Long categoryId,
            @Param("name") String name,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            Pageable pageable);
}
