package com.ethica.marketplace.service.impl;

import com.ethica.marketplace.dto.request.PaymentConfirmRequest;
import com.ethica.marketplace.dto.response.PaymentResponse;
import com.ethica.marketplace.entity.OrderRecord;
import com.ethica.marketplace.entity.Payment;
import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.OrderStatus;
import com.ethica.marketplace.entity.enums.PaymentStatus;
import com.ethica.marketplace.entity.enums.Role;
import com.ethica.marketplace.exception.ResourceNotFoundException;
import com.ethica.marketplace.exception.UnauthorizedException;
import com.ethica.marketplace.repository.OrderRepository;
import com.ethica.marketplace.repository.PaymentRepository;
import com.ethica.marketplace.repository.UserRepository;
import com.ethica.marketplace.service.OrderService;
import com.ethica.marketplace.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final UserRepository userRepository;

    @Override
    public PaymentResponse getByOrderId(Long requestingUserId, Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("No payment found for this order"));

        User requester = userRepository.findById(requestingUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        boolean isOwner = payment.getOrder().getUser().getId().equals(requestingUserId);
        if (!isOwner && requester.getRole() != Role.ADMIN) {
            throw new UnauthorizedException("This payment does not belong to you");
        }

        return PaymentResponse.fromEntity(payment);
    }

    @Override
    @Transactional
    public PaymentResponse confirm(Long orderId, PaymentConfirmRequest request) {
        return applyConfirmation(orderId, request);
    }

    @Override
    @Transactional
    public PaymentResponse confirmFromWebhook(Long orderId, PaymentConfirmRequest request) {
        return applyConfirmation(orderId, request);
    }

    private PaymentResponse applyConfirmation(Long orderId, PaymentConfirmRequest request) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("No payment found for this order"));

        payment.setStatus(request.getStatus());
        payment.setTxnRef(request.getTxnRef());
        payment = paymentRepository.save(payment);

        if (request.getStatus() == PaymentStatus.SUCCESSFUL) {
            OrderRecord order = payment.getOrder();
            order.setStatus(OrderStatus.CONFIRMED);
            orderRepository.save(order);
        } else if (request.getStatus() == PaymentStatus.FAILED) {
            // delegates to OrderService so inventory is restocked instead of
            // just being left decremented on a dead order
            orderService.cancelAndRestock(payment.getOrder().getId());
        }

        return PaymentResponse.fromEntity(payment);
    }
}
