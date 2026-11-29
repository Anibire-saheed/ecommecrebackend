package com.ethica.marketplace.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TwoFactorToggleRequest {
    @NotBlank(message = "Current password is required")
    private String currentPassword;

    // Required when enabling 2FA to confirm Google Authenticator setup.
    private String totpCode;
}
