package com.ethica.marketplace.dto.request;

import com.ethica.marketplace.entity.enums.OtpPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VerifyOtpRequest {

    @NotBlank(message = "Email is required")
    private String email;

    @NotBlank(message = "OTP code is required")
    private String code;

    @NotNull(message = "Purpose is required")
    private OtpPurpose purpose;
}
