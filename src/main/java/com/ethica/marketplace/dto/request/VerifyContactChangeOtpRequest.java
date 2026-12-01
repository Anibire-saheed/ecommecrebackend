package com.ethica.marketplace.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class VerifyContactChangeOtpRequest {
    @NotBlank(message = "OTP code is required")
    @JsonAlias({"code", "otp"})
    private String otpCode;
}
