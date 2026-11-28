package com.ethica.marketplace.controller;

import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.PageResponse;
import com.ethica.marketplace.dto.response.WishlistItemResponse;
import com.ethica.marketplace.service.WishlistService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.function.Function;

// The "save for later" / heart-icon feature — was entirely missing.
@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
@Tag(name = "Wishlist", description = "Save/unsave products for later. Requires login.")
@SecurityRequirement(name = "bearerAuth")
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping("/my-wishlist")
    public ResponseEntity<ApiResponse<PageResponse<WishlistItemResponse>>> myWishlist(Pageable pageable) {
        var page = wishlistService.getMyWishlist(SecurityUtil.currentUserId(), pageable);
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(page, Function.identity())));
    }

    // Idempotent — saving something already on the wishlist is a no-op, not an error
    @PostMapping("/add-product/{productId}")
    public ResponseEntity<ApiResponse<Void>> addProductToWishlist(@PathVariable Long productId) {
        wishlistService.add(SecurityUtil.currentUserId(), productId);
        return ResponseEntity.ok(ApiResponse.success("Added to wishlist"));
    }

    @DeleteMapping("/remove-product/{productId}")
    public ResponseEntity<ApiResponse<Void>> removeProductFromWishlist(@PathVariable Long productId) {
        wishlistService.remove(SecurityUtil.currentUserId(), productId);
        return ResponseEntity.ok(ApiResponse.success("Removed from wishlist"));
    }

    @GetMapping("/check-product/{productId}")
    public ResponseEntity<ApiResponse<Map<String, Boolean>>> getWishlistStatus(@PathVariable Long productId) {
        boolean wishlisted = wishlistService.isWishlisted(SecurityUtil.currentUserId(), productId);
        return ResponseEntity.ok(ApiResponse.success("OK", Map.of("wishlisted", wishlisted)));
    }
}
