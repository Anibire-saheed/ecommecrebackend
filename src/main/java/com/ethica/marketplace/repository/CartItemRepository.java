package com.ethica.marketplace.repository;

import com.ethica.marketplace.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByCartId(Long cartId);
    Optional<CartItem> findByCartIdAndVariantId(Long cartId, Long variantId);
    boolean existsByVariantId(Long variantId);
    void deleteByVariantId(Long variantId);
}
