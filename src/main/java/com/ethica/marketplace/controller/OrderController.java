package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.CheckoutRequest;
import com.ethica.marketplace.dto.request.OrderStatusUpdateRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.OrderResponse;
import com.ethica.marketplace.dto.response.OrderTrackingResponse;
import com.ethica.marketplace.dto.response.PageResponse;
import com.ethica.marketplace.dto.response.SellerOrderItemResponse;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.function.Function;

@RestController
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Checkout, view, and cancel orders. Requires login.")
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/api/orders/checkout")
    public ResponseEntity<ApiResponse<OrderResponse>> placeOrder(@Valid @RequestBody CheckoutRequest request) {
        OrderResponse order = orderService.checkout(SecurityUtil.currentUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Order placed", order));
    }

    @GetMapping("/api/orders")
    public ResponseEntity<ApiResponse<PageResponse<OrderResponse>>> myOrders(Pageable pageable) {
        var page = orderService.getMyOrders(SecurityUtil.currentUserId(), pageable);
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(page, Function.identity())));
    }

    @GetMapping("/api/orders/{id}")
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(@PathVariable Long id) {
        OrderResponse order = orderService.getOrder(SecurityUtil.currentUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("OK", order));
    }

    @GetMapping("/api/orders/{id}/track")
    public ResponseEntity<ApiResponse<OrderTrackingResponse>> trackOrder(@PathVariable Long id) {
        OrderTrackingResponse tracking = orderService.trackOrder(SecurityUtil.currentUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("OK", tracking));
    }

    // Only allowed while the order is still PLACED (not yet CONFIRMED/SHIPPED).
    // Restocks inventory for every line item.
    @PostMapping("/api/orders/{id}/cancel")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelOrder(@PathVariable Long id) {
        OrderResponse order = orderService.cancelOrder(SecurityUtil.currentUserId(), id);
        return ResponseEntity.ok(ApiResponse.success("Order cancelled", order));
    }

    // A seller's "my sales" view — previously sellers had NO way to see which
    // orders contained their products at all. Route is under /api/seller/**
    // so SecurityConfig's existing hasAnyRole(SELLER, ADMIN) rule covers it.
    @GetMapping("/api/seller/orders")
    public ResponseEntity<ApiResponse<PageResponse<SellerOrderItemResponse>>> mySales(Pageable pageable) {
        var page = orderService.getSellerOrderItems(SecurityUtil.currentUserId(), pageable);
        return ResponseEntity.ok(ApiResponse.success("OK", PageResponse.from(page, Function.identity())));
    }

    // admin/seller fulfillment update — protected by /api/admin/** role rule
    @PatchMapping("/api/admin/orders/{id}/status")
    public ResponseEntity<ApiResponse<OrderResponse>> updateOrderFulfillmentStatus(
            @PathVariable Long id, @Valid @RequestBody OrderStatusUpdateRequest request) {
        OrderResponse order = orderService.updateStatus(id, request.getStatus());
        return ResponseEntity.ok(ApiResponse.success("Order status updated", order));
    }
}
