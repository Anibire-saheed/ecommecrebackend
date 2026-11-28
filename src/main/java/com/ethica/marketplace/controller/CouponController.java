package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.ApplyCouponRequest;
import com.ethica.marketplace.dto.request.CouponRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.CouponPreviewResponse;
import com.ethica.marketplace.dto.response.CouponResponse;
import com.ethica.marketplace.entity.Coupon;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.CartService;
import com.ethica.marketplace.service.CouponService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Coupons", description = "Admin manages coupons; any logged-in user can preview a discount.")
@SecurityRequirement(name = "bearerAuth")
public class CouponController {

    private final CouponService couponService;
    private final CartService cartService;

    // ---- admin-only management ----

    @PostMapping("/api/admin/coupons")
    public ResponseEntity<ApiResponse<CouponResponse>> createCoupon(@Valid @RequestBody CouponRequest request) {
        CouponResponse coupon = couponService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Coupon created", coupon));
    }

    @GetMapping("/api/admin/coupons")
    public ResponseEntity<ApiResponse<List<CouponResponse>>> listCoupons() {
        return ResponseEntity.ok(ApiResponse.success("OK", couponService.list()));
    }

    @PatchMapping("/api/admin/coupons/{code}/deactivate")
    public ResponseEntity<ApiResponse<CouponResponse>> deactivateCoupon(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.success("Coupon deactivated", couponService.deactivate(code)));
    }

    // ---- any authenticated buyer — preview a discount against their current cart ----

    @PostMapping("/api/coupons/preview")
    public ResponseEntity<ApiResponse<CouponPreviewResponse>> previewCouponDiscount(@Valid @RequestBody ApplyCouponRequest request) {
        BigDecimal subtotal = cartService.getMyCart(SecurityUtil.currentUserId()).getTotal();
        Coupon coupon = couponService.validateForUse(request.getCode(), subtotal);
        BigDecimal discount = couponService.computeDiscount(coupon, subtotal);

        CouponPreviewResponse preview = CouponPreviewResponse.builder()
                .code(coupon.getCode())
                .subtotal(subtotal)
                .discountAmount(discount)
                .subtotalAfterDiscount(subtotal.subtract(discount))
                .build();
        return ResponseEntity.ok(ApiResponse.success("OK", preview));
    }
}
