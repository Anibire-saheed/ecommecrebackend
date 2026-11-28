package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.request.CheckoutRequest;
import com.ethica.marketplace.dto.response.OrderResponse;
import com.ethica.marketplace.dto.response.OrderTrackingResponse;
import com.ethica.marketplace.dto.response.SellerOrderItemResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderService {
    OrderResponse checkout(Long userId, CheckoutRequest request);
    OrderResponse getOrder(Long userId, Long orderId);
    OrderTrackingResponse trackOrder(Long userId, Long orderId);
    Page<OrderResponse> getMyOrders(Long userId, Pageable pageable);
    OrderResponse updateStatus(Long orderId, com.ethica.marketplace.entity.enums.OrderStatus status);
    // every order across every buyer — for staff/admin monitoring
    Page<OrderResponse> getAllForStaff(Pageable pageable);

    // Buyer-initiated cancellation — only allowed while status is PLACED
    // (not yet CONFIRMED/SHIPPED). Restocks inventory for every line item.
    OrderResponse cancelOrder(Long userId, Long orderId);

    // Internal use (no ownership check) — called by PaymentService when a
    // payment fails, so that case also restocks inventory instead of just
    // flipping the order to CANCELLED with stock left decremented.
    void cancelAndRestock(Long orderId);

    // A seller's "my sales" view — every line item across every order that
    // contains one of their products. Leaner/privacy-conscious response
    // (see SellerOrderItemResponse) since the other party here is a buyer,
    // not the seller themselves.
    Page<SellerOrderItemResponse> getSellerOrderItems(Long sellerUserId, Pageable pageable);
}
