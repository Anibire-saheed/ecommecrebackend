package com.ethica.marketplace.dto.request;

import com.ethica.marketplace.validation.PasswordRules;
import com.ethica.marketplace.validation.TurnstileRequired;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class SignupRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @NotBlank(message = "Password is required")
    @Pattern(
            regexp = PasswordRules.STRONG_PASSWORD_REGEX,
            message = PasswordRules.STRONG_PASSWORD_MESSAGE
    )
    private String password;

    @NotBlank(message = "Confirm password is required")
    private String confirmPassword;

    @JsonAlias("cf-turnstile-response")
    @NotBlank(message = "Turnstile token is required", groups = TurnstileRequired.class)
    private String turnstileToken;
}
