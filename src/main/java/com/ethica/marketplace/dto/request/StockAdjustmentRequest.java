package com.ethica.marketplace.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StockAdjustmentRequest {
    // positive to add stock, negative to remove it
    @NotNull(message = "delta is required")
    private Integer delta;
}
