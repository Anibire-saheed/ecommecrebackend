package com.ethica.marketplace.dto.request;

import com.ethica.marketplace.entity.enums.DiscountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CouponRequest {
    @NotBlank(message = "Code is required")
    private String code;

    @NotNull(message = "discountType is required")
    private DiscountType discountType;

    @NotNull(message = "discountValue is required")
    @DecimalMin(value = "0.0", inclusive = false, message = "discountValue must be greater than 0")
    private BigDecimal discountValue;

    private BigDecimal minOrderAmount;

    // null = unlimited uses
    private Integer usageLimit;

    // null = never expires
    private LocalDateTime expiresAt;
}
