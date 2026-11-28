package com.ethica.marketplace.controller;

import com.ethica.marketplace.dto.request.PaymentConfirmRequest;
import com.ethica.marketplace.dto.request.WebhookPaymentConfirmRequest;
import com.ethica.marketplace.dto.response.ApiResponse;
import com.ethica.marketplace.dto.response.PaymentResponse;
import com.ethica.marketplace.exception.UnauthorizedException;
import com.ethica.marketplace.service.PaymentService;
import com.ethica.marketplace.util.WebhookSignatureUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

// Public endpoint (see SecurityConfig PUBLIC_ENDPOINTS) — no JWT, because the
// caller is a payment gateway, not a logged-in user. Security instead comes
// from the X-Webhook-Signature header, an HMAC-SHA256 of
// "orderId:status:txnRef" using app.payment.webhook-secret.
//
// IMPORTANT: this is a generic, WORKING signing scheme for wiring your own
// gateway integration or testing — it is NOT Paystack's/Flutterwave's/
// Stripe's actual signature format. Swap the signing logic below to match
// whichever real gateway you integrate (their docs will specify the header
// name, hash algorithm, and exactly what string gets signed — usually the
// raw request body, which needs a bit more plumbing than this field-based
// approach to access).
@RestController
@RequiredArgsConstructor
@Tag(name = "Payment Webhooks", description = "Gateway callback endpoint, HMAC signature verified, not JWT.")
public class PaymentWebhookController {

    private final PaymentService paymentService;
    private final WebhookSignatureUtil signatureUtil;

    @Value("${app.payment.webhook-secret}")
    private String webhookSecret;

    @PostMapping("/api/webhooks/payment")
    public ResponseEntity<ApiResponse<PaymentResponse>> handlePaymentWebhook(
            @RequestHeader(value = "X-Webhook-Signature", required = false) String signature,
            @Valid @RequestBody WebhookPaymentConfirmRequest request) {

        String signedData = request.getOrderId() + ":" + request.getStatus() + ":"
                + (request.getTxnRef() == null ? "" : request.getTxnRef());

        if (!signatureUtil.matches(webhookSecret, signedData, signature)) {
            throw new UnauthorizedException("Invalid webhook signature");
        }

        PaymentConfirmRequest confirmRequest = new PaymentConfirmRequest();
        confirmRequest.setStatus(request.getStatus());
        confirmRequest.setTxnRef(request.getTxnRef());

        PaymentResponse payment = paymentService.confirmFromWebhook(request.getOrderId(), confirmRequest);
        return ResponseEntity.ok(ApiResponse.success("Payment status updated", payment));
    }
}
