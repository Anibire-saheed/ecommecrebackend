package com.ethica.marketplace.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class ChangePhoneRequest {
    @NotBlank(message = "New phone number is required")
    @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "Phone must be a valid number")
    private String newPhone;

    @NotBlank(message = "Current password is required")
    private String currentPassword;

    @NotBlank(message = "OTP code is required")
    private String otpCode;
}
