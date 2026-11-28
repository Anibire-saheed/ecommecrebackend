package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.ProductVariant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VariantResponse {
    private Long id;
    private String sku;
    private String size;
    private String color;
    private BigDecimal price;
    private int stock;

    public static VariantResponse fromEntity(ProductVariant v, int stock) {
        return VariantResponse.builder()
                .id(v.getId())
                .sku(v.getSku())
                .size(v.getSize())
                .color(v.getColor())
                .price(v.getPrice())
                .stock(stock)
                .build();
    }
}
