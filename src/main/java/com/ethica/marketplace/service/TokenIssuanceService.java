package com.ethica.marketplace.service;

import com.ethica.marketplace.dto.response.AuthResponse;
import com.ethica.marketplace.entity.RefreshToken;
import com.ethica.marketplace.entity.User;

// Extracted from AuthServiceImpl/StaffInviteServiceImpl, which each used to
// duplicate this logic — now also the single place the absolute session
// ceiling (app.jwt.absolute-session-max-days) is enforced, so it can't drift
// between the two call sites.
public interface TokenIssuanceService {

    // Starts a brand new session (login, or invite-acceptance) — the
    // session's absolute ceiling begins counting from now.
    AuthResponse issueNewSession(User user);

    // Rotates a refresh token within an EXISTING session — the new token's
    // sliding expiresAt is capped at the original session's absolute
    // ceiling, so periodic refreshing can never extend a session indefinitely.
    AuthResponse rotateSession(RefreshToken oldToken);
}
