package com.ethica.marketplace.repository;

import com.ethica.marketplace.entity.Inventory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {
    Optional<Inventory> findByVariantId(Long variantId);

    // Batch version — fetches every variant's stock for a whole page of
    // products in ONE query instead of one query per variant. See
    // ProductServiceImpl.toResponseBatch for why this matters: without it, a
    // page of 20 products with ~3 variants each fired roughly 140 separate
    // queries for a single listing request.
    List<Inventory> findByVariantIdIn(List<Long> variantIds);
}
