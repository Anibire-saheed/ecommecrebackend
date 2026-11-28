package com.ethica.marketplace.dto.request;

import com.ethica.marketplace.entity.enums.PaymentStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PaymentConfirmRequest {
    @NotNull(message = "status is required")
    private PaymentStatus status;

    // reference/ID returned by the payment gateway
    private String txnRef;
}
