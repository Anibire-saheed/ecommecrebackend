package com.ethica.marketplace.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class Verify2faRequest {
    @Email(message = "Email must be valid")
    private String email;

    private String twoFactorToken;

    @NotBlank(message = "2FA code is required")
    private String code;
}
