package com.ethica.marketplace.dto.response;

import com.ethica.marketplace.entity.StaffInvite;
import com.ethica.marketplace.entity.enums.InviteStatus;
import com.ethica.marketplace.entity.enums.PermissionScope;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StaffInviteResponse {
    private Long id;
    private String email;
    private Set<PermissionScope> permissions;
    private InviteStatus status;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    // full URL for the admin to copy/forward — built from app.frontend-url + the token.
    // Null once accepted/expired/revoked, since the link no longer does anything useful.
    private String inviteLink;

    public static StaffInviteResponse fromEntity(StaffInvite invite, String inviteLink) {
        return StaffInviteResponse.builder()
                .id(invite.getId())
                .email(invite.getEmail())
                .permissions(invite.getPermissions())
                .status(invite.getStatus())
                .expiresAt(invite.getExpiresAt())
                .createdAt(invite.getCreatedAt())
                .inviteLink(invite.getStatus() == InviteStatus.PENDING ? inviteLink : null)
                .build();
    }
}
