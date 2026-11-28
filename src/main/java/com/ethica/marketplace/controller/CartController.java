package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.CartItemRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.CartResponse;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@Tag(name = "Cart", description = "View and modify your own cart. Requires login.")
@SecurityRequirement(name = "bearerAuth")
public class CartController {

    private final CartService cartService;

    @GetMapping("/my-cart")
    public ResponseEntity<ApiResponse<CartResponse>> getMyCart() {
        return ResponseEntity.ok(ApiResponse.success("OK", cartService.getMyCart(SecurityUtil.currentUserId())));
    }

    @PostMapping("/add-item")
    public ResponseEntity<ApiResponse<CartResponse>> addItem(@Valid @RequestBody CartItemRequest request) {
        CartResponse cart = cartService.addItem(SecurityUtil.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Item added to cart", cart));
    }

    @PatchMapping("/update-item/{itemId}")
    public ResponseEntity<ApiResponse<CartResponse>> updateItem(
            @PathVariable Long itemId, @RequestParam int quantity) {
        CartResponse cart = cartService.updateItem(SecurityUtil.currentUserId(), itemId, quantity);
        return ResponseEntity.ok(ApiResponse.success("Cart updated", cart));
    }

    @DeleteMapping("/remove-item/{itemId}")
    public ResponseEntity<ApiResponse<CartResponse>> removeItem(@PathVariable Long itemId) {
        CartResponse cart = cartService.removeItem(SecurityUtil.currentUserId(), itemId);
        return ResponseEntity.ok(ApiResponse.success("Item removed", cart));
    }
}
