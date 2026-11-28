package com.ethica.marketplace.repository;

import com.ethica.marketplace.entity.SellerProfile;
import com.ethica.marketplace.entity.enums.ApprovalStatus;
import com.ethica.marketplace.entity.enums.ProductStatus;
import com.ethica.marketplace.entity.enums.StoreType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface SellerProfileRepository extends JpaRepository<SellerProfile, Long> {
    String DISTANCE_KM_SQL = "6371.0088 * ACOS(LEAST(1.0, GREATEST(-1.0, "
            + "SIN(RADIANS(:latitude)) * SIN(RADIANS(s.latitude)) + "
            + "COS(RADIANS(:latitude)) * COS(RADIANS(s.latitude)) * "
            + "COS(RADIANS(s.longitude) - RADIANS(:longitude)))))";

    Optional<SellerProfile> findByUserId(Long userId);

    @Query(value = "SELECT s FROM SellerProfile s WHERE s.approvalStatus = :approvalStatus "
            + "AND (:storeType IS NULL OR s.storeType = :storeType) "
            + "AND (:name IS NULL OR LOWER(s.businessName) LIKE LOWER(CONCAT('%', :name, '%'))) "
            + "AND EXISTS (SELECT p.id FROM Product p WHERE p.seller = s AND p.status = :productStatus)",
            countQuery = "SELECT COUNT(s) FROM SellerProfile s WHERE s.approvalStatus = :approvalStatus "
                    + "AND (:storeType IS NULL OR s.storeType = :storeType) "
                    + "AND (:name IS NULL OR LOWER(s.businessName) LIKE LOWER(CONCAT('%', :name, '%'))) "
                    + "AND EXISTS (SELECT p.id FROM Product p WHERE p.seller = s AND p.status = :productStatus)")
    Page<SellerProfile> findDiscoverableStores(
            @Param("approvalStatus") ApprovalStatus approvalStatus,
            @Param("productStatus") ProductStatus productStatus,
            @Param("storeType") StoreType storeType,
            @Param("name") String name,
            Pageable pageable);

    @Query(value = "SELECT s.id AS id, s.business_name AS name, s.store_type AS storeType, "
            + "s.location_address AS locationAddress, s.city AS city, s.state AS state, "
            + "s.latitude AS latitude, s.longitude AS longitude, " + DISTANCE_KM_SQL + " AS distanceKm "
            + "FROM seller_profiles s "
            + "WHERE s.approval_status = 'APPROVED' AND s.latitude IS NOT NULL AND s.longitude IS NOT NULL "
            + "AND (:storeType IS NULL OR s.store_type = :storeType) "
            + "AND EXISTS (SELECT 1 FROM products p WHERE p.seller_id = s.id AND p.status = 'ACTIVE') "
            + "AND " + DISTANCE_KM_SQL + " <= :radiusKm ORDER BY distanceKm ASC",
            countQuery = "SELECT COUNT(*) FROM seller_profiles s "
                    + "WHERE s.approval_status = 'APPROVED' AND s.latitude IS NOT NULL AND s.longitude IS NOT NULL "
                    + "AND (:storeType IS NULL OR s.store_type = :storeType) "
                    + "AND EXISTS (SELECT 1 FROM products p WHERE p.seller_id = s.id AND p.status = 'ACTIVE') "
                    + "AND " + DISTANCE_KM_SQL + " <= :radiusKm",
            nativeQuery = true)
    Page<NearbyStoreProjection> findNearbyStores(
            @Param("latitude") BigDecimal latitude,
            @Param("longitude") BigDecimal longitude,
            @Param("radiusKm") double radiusKm,
            @Param("storeType") String storeType,
            Pageable pageable);
}
