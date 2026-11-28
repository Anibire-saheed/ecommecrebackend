package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.response.*;
import com.ethica.marketplace.entity.enums.PermissionScope;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.StaffMonitorService;
import com.ethica.marketplace.service.StaffService;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.function.Function;

// Route-level access is STAFF or ADMIN (see SecurityConfig "/api/staff/**").
// Which specific endpoint a STAFF user can actually use beyond that depends
// on which PermissionScope(s) an admin has granted them — enforced inside
// StaffMonitorService via StaffService.requirePermission(), which throws a
// 401 for a scope the caller doesn't hold.
@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
@Tag(name = "Staff Monitor", description = "Read-only monitoring for STAFF/ADMIN, gated by granted permission scope.")
@SecurityRequirement(name = "bearerAuth")
public class StaffMonitorController {

    private final StaffMonitorService monitorService;
    private final StaffService staffService;

    @GetMapping("/my-permissions")
    public ResponseEntity<ApiResponse<List<PermissionScope>>> myPermissions() {
        return ResponseEntity.ok(ApiResponse.success("OK", staffService.getMyPermissions(SecurityUtil.currentUserId())));
    }

    @GetMapping("/orders")
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> listOrdersForMonitoring(Pageable pageable) {
        var page = monitorService.monitorOrders(SecurityUtil.currentUserId(), pageable);
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(page, Function.identity())));
    }

    @GetMapping("/sellers")
    public ResponseEntity<ApiResponse<PageResponse<SellerProfileResponse>>> listSellersForMonitoring(Pageable pageable) {
        var page = monitorService.monitorSellers(SecurityUtil.currentUserId(), pageable);
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(page, Function.identity())));
    }

    @GetMapping("/products")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> listProductsForMonitoring(Pageable pageable) {
        var page = monitorService.monitorProducts(SecurityUtil.currentUserId(), pageable);
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(page, Function.identity())));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> listUsersForMonitoring(Pageable pageable) {
        var page = monitorService.monitorUsers(SecurityUtil.currentUserId(), pageable);
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(page, Function.identity())));
    }

    @GetMapping("/payments")
    public ResponseEntity<ApiResponse<PageResponse<PaymentResponse>>> listPaymentsForMonitoring(Pageable pageable) {
        var page = monitorService.monitorPayments(SecurityUtil.currentUserId(), pageable);
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(page, Function.identity())));
    }

    @GetMapping("/reviews")
    public ResponseEntity<ApiResponse<PageResponse<ReviewResponse>>> listReviewsForMonitoring(Pageable pageable) {
        var page = monitorService.monitorReviews(SecurityUtil.currentUserId(), pageable);
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(page, Function.identity())));
    }
}
