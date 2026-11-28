package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.request.CartItemRequest;
import com.ethica.marketplace.dto.response.CartResponse;

public interface CartService {
    CartResponse getMyCart(Long userId);
    CartResponse addItem(Long userId, CartItemRequest request);
    CartResponse updateItem(Long userId, Long cartItemId, int quantity);
    CartResponse removeItem(Long userId, Long cartItemId);
}
