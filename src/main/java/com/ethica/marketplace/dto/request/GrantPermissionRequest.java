package com.ethica.marketplace.dto.request;

import com.ethica.marketplace.entity.enums.PermissionScope;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GrantPermissionRequest {
    @NotNull(message = "scope is required")
    private PermissionScope scope;
}
