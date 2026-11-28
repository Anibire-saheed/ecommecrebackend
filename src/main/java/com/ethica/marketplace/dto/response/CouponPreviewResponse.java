package com.ethica.marketplace.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponPreviewResponse {
    private String code;
    private BigDecimal subtotal;
    private BigDecimal discountAmount;
    private BigDecimal subtotalAfterDiscount;
}
