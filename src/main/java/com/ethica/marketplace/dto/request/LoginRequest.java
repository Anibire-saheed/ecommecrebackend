package com.ethica.marketplace.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.ethica.marketplace.validation.TurnstileRequired;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;

    // Email OTP code (Step 2 of login)
    private String code;

    // Google Authenticator code (required only when twoFactorEnabled is true)
    private String totpCode;

    @JsonAlias("cf-turnstile-response")
    @NotBlank(message = "Turnstile token is required", groups = TurnstileRequired.class)
    private String turnstileToken;
}
