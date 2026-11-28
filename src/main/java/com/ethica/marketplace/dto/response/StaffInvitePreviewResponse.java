package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.enums.PermissionScope;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

// What the public "preview an invite" endpoint returns — deliberately
// leaner than StaffInviteResponse (no id, no who invited them) since this
// is shown to someone who doesn't have an account yet.
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffInvitePreviewResponse {
    private String email;
    private Set<PermissionScope> permissions;
    private LocalDateTime expiresAt;
}
