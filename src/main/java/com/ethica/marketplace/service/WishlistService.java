package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.response.WishlistItemResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface WishlistService {
    // idempotent — adding a product already on the wishlist is a no-op, not an error
    void add(Long userId, Long productId);
    void remove(Long userId, Long productId);
    Page<WishlistItemResponse> getMyWishlist(Long userId, Pageable pageable);
    boolean isWishlisted(Long userId, Long productId);
}
