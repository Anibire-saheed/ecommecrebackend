package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.response.*;
import com.ethica.marketplace.entity.enums.PermissionScope;
import com.ethica.marketplace.repository.PaymentRepository;
import com.ethica.marketplace.repository.ReviewRepository;
import com.ethica.marketplace.repository.SellerProfileRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.service.OrderService;
import com.ethica.marketplace.service.ProductService;
import com.ethica.marketplace.service.StaffMonitorService;
import com.ethica.marketplace.service.StaffService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class StaffMonitorServiceImpl implements StaffMonitorService {

    private final StaffService staffService;
    private final OrderService orderService;
    private final ProductService productService;
    private final SellerProfileRepository sellerProfileRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;

    @Override
    public Page<OrderResponse> monitorOrders(Long requestingUserId, Pageable pageable) {
        staffService.requirePermission(requestingUserId, PermissionScope.ORDERS);
        return orderService.getAllForStaff(pageable);
    }

    @Override
    public Page<SellerProfileResponse> monitorSellers(Long requestingUserId, Pageable pageable) {
        staffService.requirePermission(requestingUserId, PermissionScope.SELLERS);
        return sellerProfileRepository.findAll(pageable).map(SellerProfileResponse::fromEntity);
    }

    @Override
    public Page<ProductResponse> monitorProducts(Long requestingUserId, Pageable pageable) {
        staffService.requirePermission(requestingUserId, PermissionScope.PRODUCTS);
        return productService.searchForStaff(null, null, null, null, pageable);
    }

    @Override
    public Page<UserResponse> monitorUsers(Long requestingUserId, Pageable pageable) {
        staffService.requirePermission(requestingUserId, PermissionScope.USERS);
        return userRepository.findAll(pageable).map(UserResponse::fromEntity);
    }

    @Override
    public Page<PaymentResponse> monitorPayments(Long requestingUserId, Pageable pageable) {
        staffService.requirePermission(requestingUserId, PermissionScope.PAYMENTS);
        return paymentRepository.findAll(pageable).map(PaymentResponse::fromEntity);
    }

    @Override
    public Page<ReviewResponse> monitorReviews(Long requestingUserId, Pageable pageable) {
        staffService.requirePermission(requestingUserId, PermissionScope.REVIEWS);
        return reviewRepository.findAll(pageable).map(ReviewResponse::fromEntity);
    }
}
