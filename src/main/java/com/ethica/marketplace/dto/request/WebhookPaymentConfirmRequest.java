package com.ethica.marketplace.dto.request;

import com.ethica.marketplace.entity.enums.PaymentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

// Separate from PaymentConfirmRequest because the webhook endpoint is a
// single POST (not per-order like /api/admin/orders/{orderId}/payment/confirm),
// so orderId has to travel in the body instead of the path.
@Data
public class WebhookPaymentConfirmRequest {
    @NotNull(message = "orderId is required")
    private Long orderId;

    @NotNull(message = "status is required")
    private PaymentStatus status;

    private String txnRef;
}
