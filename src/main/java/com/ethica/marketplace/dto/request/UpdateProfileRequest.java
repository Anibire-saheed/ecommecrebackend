package com.ethica.marketplace.dto.request;

import lombok.Data;

// All fields optional — only non-null ones are applied. Email and phone
// changes require password + OTP verification via /change-email and /change-phone.
@Data
public class UpdateProfileRequest {
    private String firstName;
    private String lastName;
}
