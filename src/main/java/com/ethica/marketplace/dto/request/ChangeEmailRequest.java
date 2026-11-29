package com.ethica.marketplace.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChangeEmailRequest {
    @NotBlank(message = "Contact change token is required")
    private String contactChangeToken;

    @NotBlank(message = "New email is required")
    @Email(message = "New email must be valid")
    private String newEmail;

    @NotBlank(message = "Confirm email is required")
    @Email(message = "Confirm email must be valid")
    private String confirmEmail;
}
