package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.PaymentConfirmRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.PaymentResponse;
import com.ethica.marketplace.config.SecurityUtil;
import com.ethica.marketplace.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@Tag(name = "Payments", description = "View payment status; admin-only manual confirm.")
@SecurityRequirement(name = "bearerAuth")
public class PaymentController {

    private final PaymentService paymentService;

    // the order's own buyer, or an ADMIN — anyone else gets a 401
    @GetMapping("/api/orders/{orderId}/payment")
    public ResponseEntity<ApiResponse<PaymentResponse>> getOrderPayment(@PathVariable Long orderId) {
        PaymentResponse payment = paymentService.getByOrderId(SecurityUtil.currentUserId(), orderId);
        return ResponseEntity.ok(ApiResponse.success("OK", payment));
    }

    // Manual confirm — ADMIN only (route-gated by /api/admin/** in
    // SecurityConfig). For CASH_ON_DELIVERY or testing. A real payment
    // gateway's callback should hit POST /api/webhooks/payment instead
    // (see PaymentWebhookController) — that one is signature-verified rather
    // than role-gated, since the caller there is the gateway, not a logged-in user.
    @PostMapping("/api/admin/orders/{orderId}/payment/confirm")
    public ResponseEntity<ApiResponse<PaymentResponse>> confirmOrderPayment(
            @PathVariable Long orderId, @Valid @RequestBody PaymentConfirmRequest request) {
        PaymentResponse payment = paymentService.confirm(orderId, request);
        return ResponseEntity.ok(ApiResponse.success("Payment status updated", payment));
    }
}
