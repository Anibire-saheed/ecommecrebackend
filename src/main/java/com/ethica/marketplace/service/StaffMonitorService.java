package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.response.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

// Read-only views gated by AdminPermission (see StaffService.requirePermission).
// Backs the /api/staff/** monitor endpoints a STAFF user can be granted
// access to, one scope at a time. All paginated.
public interface StaffMonitorService {
    Page<OrderResponse> monitorOrders(Long requestingUserId, Pageable pageable);
    Page<SellerProfileResponse> monitorSellers(Long requestingUserId, Pageable pageable);
    Page<ProductResponse> monitorProducts(Long requestingUserId, Pageable pageable);
    Page<UserResponse> monitorUsers(Long requestingUserId, Pageable pageable);
    Page<PaymentResponse> monitorPayments(Long requestingUserId, Pageable pageable);
    Page<ReviewResponse> monitorReviews(Long requestingUserId, Pageable pageable);
}
