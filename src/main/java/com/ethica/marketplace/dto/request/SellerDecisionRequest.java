package com.ethica.marketplace.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class SellerDecisionRequest {
    @NotNull(message = "approve is required")
    private Boolean approve;

    @Size(max = 500, message = "rejectionReason must be at most 500 characters")
    private String rejectionReason;
}
