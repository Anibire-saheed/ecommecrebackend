package com.ethica.marketplace.dto.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import lombok.Data;

@Data
public class RequestContactChangeOtpRequest {
    @Email(message = "Old email must be valid")
    @JsonAlias({"email", "currentEmail"})
    private String oldEmail;

    private String currentPassword;
}
