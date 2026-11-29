package com.ethica.marketplace.dto.request;

import com.ethica.marketplace.entity.enums.OtpPurpose;
import jakarta.validation.constraints.Email;
import lombok.Data;

@Data
public class ResendOtpRequest {
    @Email(message = "Email must be valid")
    private String email;

    private OtpPurpose purpose;

    private String twoFactorToken;
}
