package com.ethica.marketplace.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class Verify2faRequest {
    @Email(message = "Email must be valid")
    private String email;

    private String twoFactorToken;

    @NotBlank(message = "Email verification code is required")
    private String code;

    // Required only when twoFactorEnabled is true on the account.
    private String totpCode;
}
