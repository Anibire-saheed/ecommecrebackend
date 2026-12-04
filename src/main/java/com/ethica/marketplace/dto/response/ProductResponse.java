package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.Product;
import com.ethica.marketplace.entity.enums.ProductStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {
    private Long id;
    private String name;
    private String description;
    private String imageUrl;
    private ProductStatus status;
    private Long categoryId;
    private String categoryName;
    private Long sellerId;
    private String sellerBusinessName;
    private List<VariantResponse> variants;
    private List<ProductImageResponse> images;
    // null when the product has no reviews yet — a frontend should show
    // "no ratings yet" rather than a 0-star rating in that case
    private Double averageRating;
    private long reviewCount;

    public static ProductResponse fromEntity(Product p, List<VariantResponse> variants,
                                              List<ProductImageResponse> images,
                                              Double averageRating, long reviewCount) {
        return ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .description(p.getDescription())
                .imageUrl(p.getImageUrl())
                .status(p.getStatus())
                .categoryId(p.getCategory().getId())
                .categoryName(p.getCategory().getName())
                .sellerId(p.getSeller().getId())
                .sellerBusinessName(p.getSeller().getBusinessName())
                .variants(variants)
                .images(images)
                .averageRating(averageRating)
                .reviewCount(reviewCount)
                .build();
    }
}
