package com.ethica.marketplace.repository;

import com.ethica.marketplace.entity.OrderItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrderId(Long orderId);
    // used to block deleting a variant/product that already has order history
    boolean existsByVariantId(Long variantId);

    // Backs a seller's "my sales" view — every line item across every order
    // that contains one of this seller's products. This was a real gap:
    // sellers previously had no way to see which orders contained their
    // products at all.
    Page<OrderItem> findByVariant_Product_Seller_UserId(Long sellerUserId, Pageable pageable);
}
