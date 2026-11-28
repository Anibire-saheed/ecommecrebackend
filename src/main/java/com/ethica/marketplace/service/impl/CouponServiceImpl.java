package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.request.CouponRequest;
import com.ethica.marketplace.dto.response.CouponResponse;
import com.ethica.marketplace.entity.Coupon;
import com.ethica.marketplace.entity.enums.DiscountType;
import com.ethica.marketplace.exception.DuplicateResourceException;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.repository.CouponRepository;
import com.ethica.marketplace.service.CouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CouponServiceImpl implements CouponService {

    private final CouponRepository couponRepository;

    @Override
    @Transactional
    public CouponResponse create(CouponRequest request) {
        String code = request.getCode().trim().toUpperCase();
        if (couponRepository.existsByCode(code)) {
            throw new DuplicateResourceException("A coupon with this code already exists");
        }

        Coupon coupon = Coupon.builder()
                .code(code)
                .discountType(request.getDiscountType())
                .discountValue(request.getDiscountValue())
                .minOrderAmount(request.getMinOrderAmount() != null ? request.getMinOrderAmount() : BigDecimal.ZERO)
                .usageLimit(request.getUsageLimit())
                .usedCount(0)
                .expiresAt(request.getExpiresAt())
                .active(true)
                .build();
        coupon = couponRepository.save(coupon);

        return CouponResponse.fromEntity(coupon);
    }

    @Override
    public List<CouponResponse> list() {
        return couponRepository.findAll().stream().map(CouponResponse::fromEntity).toList();
    }

    @Override
    @Transactional
    public CouponResponse deactivate(String code) {
        Coupon coupon = couponRepository.findByCode(code.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Coupon not found"));
        coupon.setActive(false);
        coupon = couponRepository.save(coupon);
        return CouponResponse.fromEntity(coupon);
    }

    @Override
    public Coupon validateForUse(String code, BigDecimal subtotal) {
        Coupon coupon = couponRepository.findByCode(code.trim().toUpperCase())
                .orElseThrow(() -> new IllegalStateException("Invalid coupon code"));

        if (!coupon.isActive()) {
            throw new IllegalStateException("This coupon is no longer active");
        }
        if (coupon.getExpiresAt() != null && coupon.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("This coupon has expired");
        }
        if (coupon.getUsageLimit() != null && coupon.getUsedCount() >= coupon.getUsageLimit()) {
            throw new IllegalStateException("This coupon has reached its usage limit");
        }
        if (subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new IllegalStateException(
                    "This coupon requires a minimum order of " + coupon.getMinOrderAmount());
        }

        return coupon;
    }

    @Override
    public BigDecimal computeDiscount(Coupon coupon, BigDecimal subtotal) {
        BigDecimal discount;
        if (coupon.getDiscountType() == DiscountType.PERCENTAGE) {
            discount = subtotal.multiply(coupon.getDiscountValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else {
            discount = coupon.getDiscountValue();
        }
        // never let the discount exceed the subtotal it applies to
        return discount.min(subtotal);
    }

    @Override
    @Transactional
    public void recordUsage(Coupon coupon) {
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        couponRepository.save(coupon);
    }
}
