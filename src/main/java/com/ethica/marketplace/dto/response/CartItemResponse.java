package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.CartItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemResponse {
    private Long id;
    private Long variantId;
    private String sku;
    private String productName;
    private BigDecimal unitPrice;
    private int quantity;
    private BigDecimal lineTotal;

    public static CartItemResponse fromEntity(CartItem item) {
        BigDecimal unitPrice = item.getVariant().getPrice();
        return CartItemResponse.builder()
                .id(item.getId())
                .variantId(item.getVariant().getId())
                .sku(item.getVariant().getSku())
                .productName(item.getVariant().getProduct().getName())
                .unitPrice(unitPrice)
                .quantity(item.getQuantity())
                .lineTotal(unitPrice.multiply(BigDecimal.valueOf(item.getQuantity())))
                .build();
    }
}
