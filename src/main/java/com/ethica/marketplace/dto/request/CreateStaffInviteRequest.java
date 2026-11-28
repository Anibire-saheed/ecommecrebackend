package com.ethica.marketplace.dto.request;

import com.ethica.marketplace.entity.enums.PermissionScope;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class CreateStaffInviteRequest {
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    // which areas this staff member will be able to monitor the moment they
    // accept the invite — at least one required, since a staff account with
    // zero access isn't useful to send an invite for
    @NotEmpty(message = "At least one permission scope is required")
    private Set<PermissionScope> permissions;
}
