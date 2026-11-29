package com.ethica.marketplace.dto.request;

import com.ethica.marketplace.validation.PasswordRules;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class ResetPasswordRequest {
    @NotBlank(message = "Code is required")
    private String code;

    @NotBlank(message = "New password is required")
    @Pattern(
            regexp = PasswordRules.STRONG_PASSWORD_REGEX,
            message = PasswordRules.STRONG_PASSWORD_MESSAGE
    )
    private String newPassword;

    @NotBlank(message = "Confirm password is required")
    private String confirmPassword;
}
