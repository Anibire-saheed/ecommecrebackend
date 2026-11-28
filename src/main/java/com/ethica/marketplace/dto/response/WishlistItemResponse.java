package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.WishlistItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Carries enough product summary info for a wishlist grid to render directly —
// a frontend shouldn't have to fetch each product individually just to show
// a saved-items page.
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WishlistItemResponse {
    private Long productId;
    private String productName;
    // lowest variant price, or null if the product has no variants yet
    private BigDecimal fromPrice;
    // first image by sortOrder, or null if none
    private String thumbnailUrl;
    private LocalDateTime addedAt;

    public static WishlistItemResponse fromEntity(WishlistItem item, BigDecimal fromPrice, String thumbnailUrl) {
        return WishlistItemResponse.builder()
                .productId(item.getProduct().getId())
                .productName(item.getProduct().getName())
                .fromPrice(fromPrice)
                .thumbnailUrl(thumbnailUrl)
                .addedAt(item.getAddedAt())
                .build();
    }
}
