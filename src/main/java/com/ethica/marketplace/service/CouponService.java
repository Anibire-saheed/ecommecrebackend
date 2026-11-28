package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.request.CouponRequest;
import com.ethica.marketplace.dto.response.CouponResponse;
import com.ethica.marketplace.entity.Coupon;

import java.math.BigDecimal;
import java.util.List;

public interface CouponService {
    CouponResponse create(CouponRequest request);
    List<CouponResponse> list();
    CouponResponse deactivate(String code);

    // Validates a coupon against a subtotal (active, not expired, usage limit
    // not reached, minOrderAmount met) and returns the entity if valid.
    // Throws IllegalStateException with a user-facing reason otherwise.
    // Does NOT increment usedCount — call recordUsage() once the order the
    // coupon applies to is actually created, not just previewed.
    Coupon validateForUse(String code, BigDecimal subtotal);

    BigDecimal computeDiscount(Coupon coupon, BigDecimal subtotal);

    void recordUsage(Coupon coupon);
}
