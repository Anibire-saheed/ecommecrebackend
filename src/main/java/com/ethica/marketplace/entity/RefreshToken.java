package com.ethica.marketplace.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "refresh_tokens")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    // Set once when a session begins (login, or invite-acceptance) and
    // carried forward unchanged through every rotation of that same session
    // — this is what lets TokenIssuanceService enforce an absolute session
    // ceiling (app.jwt.absolute-session-max-days) on top of the per-token
    // sliding expiresAt above. Without this, a token refreshed periodically
    // would never actually force re-authentication, no matter how long ago
    // the user (or an attacker holding a stolen refresh token) first logged in.
    @Column(nullable = false)
    private LocalDateTime sessionStartedAt;

    @Column(nullable = false)
    private boolean revoked = false;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
