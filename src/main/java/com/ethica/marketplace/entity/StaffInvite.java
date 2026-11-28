package com.ethica.marketplace.entity;

import com.ethica.marketplace.entity.enums.InviteStatus;
import com.ethica.marketplace.entity.enums.PermissionScope;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

// Admin creates one of these with the intended permission scopes attached
// up front; the invite link (built from the token) is what gets sent to the
// prospective staff member. They complete their own signup via the link —
// the account doesn't exist until they accept — and the permissions on the
// invite are applied automatically the moment it's accepted.
@Entity
@Table(name = "staff_invites")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StaffInvite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false, unique = true)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InviteStatus status;

    // the scopes this staff member will have the moment they accept —
    // see StaffInviteServiceImpl.acceptInvite
    @Builder.Default
    @ElementCollection(targetClass = PermissionScope.class)
    @CollectionTable(name = "staff_invite_permissions", joinColumns = @JoinColumn(name = "invite_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "scope")
    private Set<PermissionScope> permissions = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invited_by_id", nullable = false)
    private User invitedBy;

    // set once the invite is accepted — the staff account that was created
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_user_id")
    private User createdUser;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    private LocalDateTime acceptedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = InviteStatus.PENDING;
        }
    }
}
