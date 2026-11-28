package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.Payment;
import com.ethica.marketplace.entity.enums.PaymentMethod;
import com.ethica.marketplace.entity.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    private Long id;
    private Long orderId;
    private PaymentMethod method;
    private PaymentStatus status;
    private String txnRef;
    private BigDecimal amount;

    public static PaymentResponse fromEntity(Payment p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .orderId(p.getOrder().getId())
                .method(p.getMethod())
                .status(p.getStatus())
                .txnRef(p.getTxnRef())
                .amount(p.getAmount())
                .build();
    }
}
