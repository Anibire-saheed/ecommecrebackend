package com.ethica.marketplace.dto.request;

import com.ethica.marketplace.entity.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CheckoutRequest {
    @NotNull(message = "addressId is required")
    private Long addressId;

    @NotNull(message = "paymentMethod is required")
    private PaymentMethod paymentMethod;

    // optional — validated against the cart subtotal at checkout time
    private String couponCode;
}
