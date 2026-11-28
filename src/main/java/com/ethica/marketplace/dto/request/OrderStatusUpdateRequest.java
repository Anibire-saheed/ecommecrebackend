package com.ethica.marketplace.dto.request;

import com.ethica.marketplace.entity.enums.OrderStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderStatusUpdateRequest {
    @NotNull(message = "status is required")
    private OrderStatus status;
}
