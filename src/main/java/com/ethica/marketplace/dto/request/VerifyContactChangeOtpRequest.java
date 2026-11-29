package com.ethica.marketplace.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class VerifyContactChangeOtpRequest {
    @NotBlank(message = "OTP code is required")
    private String otpCode;
}
