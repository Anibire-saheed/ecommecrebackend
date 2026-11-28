package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.Coupon;
import com.ethica.marketplace.entity.enums.DiscountType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponResponse {
    private String code;
    private DiscountType discountType;
    private BigDecimal discountValue;
    private BigDecimal minOrderAmount;
    private Integer usageLimit;
    private int usedCount;
    private LocalDateTime expiresAt;
    private boolean active;

    public static CouponResponse fromEntity(Coupon c) {
        return CouponResponse.builder()
                .code(c.getCode())
                .discountType(c.getDiscountType())
                .discountValue(c.getDiscountValue())
                .minOrderAmount(c.getMinOrderAmount())
                .usageLimit(c.getUsageLimit())
                .usedCount(c.getUsedCount())
                .expiresAt(c.getExpiresAt())
                .active(c.isActive())
                .build();
    }
}
